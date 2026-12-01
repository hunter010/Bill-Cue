package com.delivery.bill.cue.data

import androidx.core.app.NotificationManagerCompat
import androidx.room.withTransaction
import java.time.LocalDate
import java.time.ZonedDateTime

class InboxRepository(private val database: BillDatabase, private val notificationManager: NotificationManagerCompat) {
    private val dao get() = database.inbox()
    val notifications = dao.observe()

    /** Claim a due occurrence once, atomically with bill deduplication, including when OS permission is off. */
    suspend fun recordReminder(billId: String, expectedDueDate: String, now: ZonedDateTime = ZonedDateTime.now()): InboxNotification? = database.withTransaction {
        val bill = database.bills().get(billId) ?: return@withTransaction null
        if (!bill.active || !bill.reminderEnabled || bill.dueDate != expectedDueDate || bill.notifiedDate == bill.dueDate) return@withTransaction null
        val due = LocalDate.parse(bill.dueDate)
        val planned = due.minusDays(bill.remindDays.toLong()).atTime(java.time.LocalTime.parse(bill.reminderTime)).atZone(now.zone)
        if (now.isBefore(planned) || due.isBefore(now.toLocalDate())) return@withTransaction null
        val entry = InboxNotification(
            id = "${bill.id}:${bill.dueDate}", billId = bill.id, billName = bill.name,
            dueDate = bill.dueDate, amountCents = bill.amountCents, currency = bill.currency,
            createdAt = now.toInstant().toEpochMilli()
        )
        val inserted = dao.insert(entry)
        database.bills().markNotified(bill.id, bill.dueDate)
        if (inserted == -1L) null else entry
    }
    /** Serialize posting with delete/read so a cleared or already-read alert cannot reappear. */
    suspend fun deliverIfUnread(id: String, deliver: (InboxNotification) -> Unit) = database.withTransaction {
        dao.get(id)?.takeIf { !it.isRead }?.let(deliver)
    }
    suspend fun markRead(id: String) { dao.markRead(id); notificationManager.cancel(id, 0) }
    suspend fun delete(id: String) {
        dao.delete(id)
        notificationManager.cancel(id, 0)
    }
    suspend fun clear() {
        val removed = database.withTransaction { dao.all().also { dao.clear() } }
        removed.forEach { notificationManager.cancel(it.id, 0) }
    }
}
