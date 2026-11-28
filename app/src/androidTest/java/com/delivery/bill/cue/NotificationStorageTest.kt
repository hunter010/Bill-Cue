package com.delivery.bill.cue

import android.content.ContentValues
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.delivery.bill.cue.data.*
import com.delivery.bill.cue.domain.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class NotificationStorageTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun versionOneMigrationPreservesExistingBills() = runBlocking {
        val name = "migration-${UUID.randomUUID()}.db"
        val legacySchema = InstrumentationRegistry.getInstrumentation().context.assets
            .open("com.delivery.bill.cue.data.BillDatabase/1.json").bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
                old.execSQL(legacySchema.getJSONArray("entities").getJSONObject(0).getString("createSql").replace("\${TABLE_NAME}", "bills"))
                old.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                old.execSQL("INSERT INTO room_master_table (id,identity_hash) VALUES(42,?)", arrayOf(legacySchema.getString("identityHash")))
                old.insertOrThrow("bills", null, ContentValues().apply {
                    put("id", "legacy"); put("name", "Legacy Music"); put("kind", "SUBSCRIPTION")
                    put("amountCents", 1549L); put("currency", "USD"); put("dueDate", "2026-11-26")
                    put("cycle", "MONTHLY"); put("remindDays", 3); put("active", 1); put("reminderEnabled", 1)
                    put("anchorDay", 26); put("anchorMonth", 11)
                })
                old.version = 1
            }
            val migrated = Room.databaseBuilder(context, BillDatabase::class.java, name).addMigrations(BillDatabase.MIGRATION_1_2).build()
            try {
                val bill = migrated.bills().get("legacy")!!
                assertEquals("Legacy Music", bill.name)
                assertEquals(1549L, bill.amountCents)
                assertEquals(Cycle.MONTHLY, bill.cycle)
                assertTrue(migrated.inbox().all().isEmpty())
                migrated.inbox().insert(InboxNotification("migration-entry", bill.id, bill.name, bill.dueDate, bill.amountCents, bill.currency, 100))
                assertEquals(1, migrated.inbox().all().size)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun deletedNotificationsStayDeletedAndFutureRemindersRemainEnabled() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, BillDatabase::class.java).build()
        try {
            val repository = InboxRepository(db, NotificationManagerCompat.from(context))
            val now = ZonedDateTime.parse("2026-11-26T10:00:00Z")
            val bill = Bill("dedup-test", "Music", BillKind.SUBSCRIPTION, 1549, dueDate = "2026-11-26", cycle = Cycle.MONTHLY, anchorDay = 26, anchorMonth = 11)
            db.bills().upsert(bill)
            val first = repository.recordReminder(bill.id, bill.dueDate, now)!!
            assertNull(repository.recordReminder(bill.id, bill.dueDate, now))
            repository.delete(first.id)
            assertTrue(db.inbox().all().isEmpty())
            var delivered = false
            repository.deliverIfUnread(first.id) { delivered = true }
            assertFalse(delivered)
            assertNull(repository.recordReminder(bill.id, bill.dueDate, now))
            val next = bill.copy(dueDate = "2026-12-26", notifiedDate = null)
            db.bills().upsert(next)
            assertNotNull(repository.recordReminder(next.id, next.dueDate, now.plusMonths(1)))
            repository.clear()
            assertTrue(db.inbox().all().isEmpty())
            assertTrue(db.bills().get(bill.id)!!.active)
            assertTrue(db.bills().get(bill.id)!!.reminderEnabled)
            assertEquals(next.dueDate, db.bills().get(bill.id)!!.notifiedDate)
        } finally { db.close() }
    }

    @Test fun onlyEligibleCurrentOccurrencesProduceSnapshotsAndReadStatePersists() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, BillDatabase::class.java).build()
        try {
            val repository = InboxRepository(db, NotificationManagerCompat.from(context))
            val before = ZonedDateTime.parse("2026-11-26T08:00:00Z")
            val bill = Bill("eligibility-test", "Original name", BillKind.BILL, null, dueDate = "2026-11-29", cycle = Cycle.MONTHLY, remindDays = 3, anchorDay = 29, anchorMonth = 11)
            db.bills().upsert(bill)
            assertNull(repository.recordReminder(bill.id, bill.dueDate, before))
            assertNull(repository.recordReminder(bill.id, "2026-12-29", before.plusHours(2)))
            db.bills().upsert(bill.copy(active = false))
            assertNull(repository.recordReminder(bill.id, bill.dueDate, before.plusHours(2)))
            db.bills().upsert(bill.copy(reminderEnabled = false))
            assertNull(repository.recordReminder(bill.id, bill.dueDate, before.plusHours(2)))
            db.bills().upsert(bill)
            val entry = repository.recordReminder(bill.id, bill.dueDate, before.plusHours(2))!!
            assertNull(entry.amountCents)
            assertFalse(entry.isRead)
            db.bills().upsert(bill.copy(name = "Edited name"))
            repository.markRead(entry.id)
            assertTrue(db.inbox().get(entry.id)!!.isRead)
            var delivered = false
            repository.deliverIfUnread(entry.id) { delivered = true }
            assertFalse(delivered)
            assertEquals("Original name", db.inbox().get(entry.id)!!.billName)
            db.bills().delete(bill.id)
            assertNotNull(db.inbox().get(entry.id))
        } finally { db.close() }
    }
}
