package com.delivery.bill.cue

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.delivery.bill.cue.data.*
import com.delivery.bill.cue.domain.*
import com.delivery.bill.cue.reminder.ReminderScheduler
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DataMigrationTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun migrationPreservesVersionTwoBillsAndInbox()=runBlocking {
        val name="migration-${UUID.randomUUID()}.db"
        val schema=JSONObject(InstrumentationRegistry.getInstrumentation().context.assets.open("com.delivery.bill.cue.data.BillDatabase/2.json").bufferedReader().use{it.readText()}).getJSONObject("database")
        try {
            context.openOrCreateDatabase(name,Context.MODE_PRIVATE,null).use{old->
                val entities=schema.getJSONArray("entities")
                for(i in 0 until entities.length()){val entity=entities.getJSONObject(i);old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}",entity.getString("tableName")))}
                old.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)");old.execSQL("INSERT INTO room_master_table VALUES(42,?)",arrayOf(schema.getString("identityHash")))
                old.execSQL("INSERT INTO bills(id,name,kind,amountCents,currency,dueDate,cycle,remindDays,active,reminderEnabled,anchorDay,anchorMonth) VALUES('old','Existing','BILL',1234,'USD','2026-12-01','MONTHLY',3,1,0,1,12)")
                old.execSQL("INSERT INTO inbox_notifications VALUES('inbox','old','Existing','2026-12-01',1234,'USD',100,0)")
                old.version=2
            }
            val db=Room.databaseBuilder(context,BillDatabase::class.java,name).addMigrations(BillDatabase.MIGRATION_2_3).build()
            try{val b=db.bills().get("old")!!;assertEquals("09:00",b.reminderTime);assertEquals(1234L,b.amountCents);assertNull(b.iconData);assertEquals(1,db.inbox().all().size);assertTrue(db.expenses().all().isEmpty())}finally{db.close()}
        }finally{context.deleteDatabase(name)}
    }
    @Test fun handledSnapshotsAreImmutableAndOldDateCannotDoubleAdvance()=runBlocking{
        val db=Room.inMemoryDatabaseBuilder(context,BillDatabase::class.java).build()
        try{
            val repository=BillRepository(db,ReminderScheduler(context));val date=java.time.LocalDate.now().toString()
            val bill=Bill("history","Music",BillKind.SUBSCRIPTION,1999,"USD",date,Cycle.MONTHLY,reminderEnabled=false,anchorDay=java.time.LocalDate.now().dayOfMonth,anchorMonth=java.time.LocalDate.now().monthValue)
            repository.save(bill);repository.handle(bill.id,date);repository.handle(bill.id,date)
            assertEquals(1,db.expenses().all().size);assertEquals(1999L,db.expenses().all().single().amountCents)
            repository.save(db.bills().get(bill.id)!!.copy(name="Renamed",amountCents=2999));assertEquals("Music",db.expenses().all().single().name)
            repository.delete(bill.id);assertEquals(1,db.expenses().all().size)
        }finally{db.close()}
    }
    @Test fun csvMergeIsDeduplicatedAndLeavesOldCurrencyAndTime()=runBlocking{
        val db=Room.inMemoryDatabaseBuilder(context,BillDatabase::class.java).build()
        try{
            val repository=BillRepository(db,ReminderScheduler(context));val old=Bill("old","Old",BillKind.BILL,100,"USD","2026-12-01",Cycle.MONTHLY,reminderEnabled=false,anchorDay=1,anchorMonth=12,reminderTime="14:35")
            db.bills().upsert(old)
            val duplicate=old.copy(id="duplicate",reminderTime="18:15");val fresh=old.copy(id="new",name="New",currency="CNY")
            assertEquals(1 to 2,repository.importCsv(listOf(duplicate,fresh,fresh.copy(id="new2"))))
            assertEquals(2,db.bills().all().size);assertEquals("14:35",db.bills().get("old")!!.reminderTime);assertEquals("USD",db.bills().get("old")!!.currency)
        }finally{db.close()}
    }
    @Test fun backupCodecPreservesImagesAndRejectsInvalidData(){
        val bitmap=android.graphics.Bitmap.createBitmap(2,2,android.graphics.Bitmap.Config.ARGB_8888)
        val image=Images.crop(bitmap,1f,1f,1f)
        val bill=Bill("id","Name",BillKind.BILL,100,"USD","2026-12-01",Cycle.MONTHLY,anchorDay=1,anchorMonth=12,iconData=image,reminderTime="18:15")
        val template=ItemTemplate("custom-1","Custom",kind=BillKind.BILL,iconData=image)
        val data=BackupData(listOf(bill),listOf(template),emptyList(),emptyList(),mapOf("language" to "en","display_mode" to "dark","currency_country" to "US","reminder_time" to "18:15"))
        val encoded=BackupRepository.encode(data);val restored=BackupRepository.decode(encoded)
        assertEquals(bill,restored.data.bills.single());assertEquals(template,restored.data.templates.single());assertEquals("18:15",restored.data.preferences["reminder_time"])
        assertEquals(BackupRepository.sha256(encoded),restored.hash)
        try{BackupRepository.decode(encoded.toString(Charsets.UTF_8).replace("USD","XXX").toByteArray());fail()}catch(_:InvalidBackupException){}
    }
    @Test fun remindersUseSavedTimeAndBackupRestoreIsAtomic()=runBlocking {
        val app=context.applicationContext as BillApplication
        check(context.packageName.endsWith(".qa"))
        val db=Room.inMemoryDatabaseBuilder(context,BillDatabase::class.java).build()
        try {
            val bill=Bill("time", "Timed", BillKind.BILL, 100, "USD", "2026-12-01", Cycle.MONTHLY, remindDays=0,anchorDay=1,anchorMonth=12,reminderTime="18:15")
            db.bills().upsert(bill)
            val inbox=InboxRepository(db,androidx.core.app.NotificationManagerCompat.from(context))
            assertNull(inbox.recordReminder("time","2026-12-01",java.time.ZonedDateTime.parse("2026-12-01T18:14:00Z")))
            assertNotNull(inbox.recordReminder("time","2026-12-01",java.time.ZonedDateTime.parse("2026-12-01T18:15:00Z")))
        }finally{db.close()}
        val original=app.backups.snapshot()
        val imported=original.data.copy(bills=listOf(Bill("restored", "Restored", BillKind.BILL, 500, "USD", "2026-12-15", Cycle.MONTHLY, reminderEnabled=false,anchorDay=15,anchorMonth=12,reminderTime="14:35")))
        val backup=BackupRepository.decode(BackupRepository.encode(imported))
        try {
            app.backups.restore(backup,original.hash)
            assertEquals("14:35",app.database.bills().get("restored")!!.reminderTime)
            val current=app.backups.snapshot()
            app.database.bills().upsert(app.database.bills().get("restored")!!.copy(name="Changed"))
            try{app.backups.restore(original,current.hash);fail()}catch(_:DataChangedException){}
            assertEquals("Changed",app.database.bills().get("restored")!!.name)
        }finally{app.backups.restore(original,app.backups.snapshot().hash)}
    }
    @Test fun uploadRejectsBackupsThatCannotBeReadBack() {
        val data=BackupData(emptyList(),emptyList(),emptyList(),emptyList(),mapOf("language" to "en","display_mode" to "system","currency_country" to "US","reminder_time" to "09:00"))
        val tooLarge=BackupSnapshot(ByteArray(20*1024*1024+1),"invalid",data)
        try{com.delivery.bill.cue.sync.DriveService().upload("not-a-real-token",tooLarge,null);fail()}catch(_:InvalidBackupException){}
        val invalid=data.copy(expenses=(0..10000).map{ExpenseRecord("id$it","bill","Name",BillKind.BILL,100,"USD","2026-12-01",1)})
        val bytes=BackupRepository.encode(invalid)
        try{com.delivery.bill.cue.sync.DriveService().upload("not-a-real-token",BackupSnapshot(bytes,"invalid",invalid),null);fail()}catch(_:InvalidBackupException){}
    }
}
