package com.delivery.bill.cue.data

import androidx.room.withTransaction
import com.delivery.bill.cue.domain.*
import com.delivery.bill.cue.reminder.ReminderScheduler
import java.time.LocalDate

class BillRepository(private val database: BillDatabase, private val scheduler: ReminderScheduler) {
    private val dao get() = database.bills()
    val bills = dao.observe()
    suspend fun save(bill: Bill) { dao.upsert(bill); scheduler.schedule(bill) }
    suspend fun toggle(id: String) { dao.get(id)?.let { save(it.copy(active = !it.active, reminderEnabled = if (!it.active) true else it.reminderEnabled)) } }
    suspend fun handle(id: String) {
        database.withTransaction {
            val bill = dao.get(id) ?: return@withTransaction
            var next = LocalDate.parse(bill.dueDate)
            if (bill.cycle != Cycle.ONCE) {
                do { next = nextOccurrence(next, bill.cycle, bill.anchorDay, bill.anchorMonth) }
                while (!next.isAfter(LocalDate.now()))
            }
            dao.upsert(bill.copy(
                dueDate = next.toString(), handledDate = bill.dueDate,
                active = bill.active && bill.cycle != Cycle.ONCE,
                notifiedDate = if (bill.cycle == Cycle.ONCE) bill.notifiedDate else null
            ))
        }
        dao.get(id)?.let(scheduler::schedule)
    }
    suspend fun delete(id: String) { dao.delete(id); scheduler.cancel(id) }
    suspend fun deleteAll() { dao.all().forEach { scheduler.cancel(it.id) }; dao.deleteAll() }
    suspend fun export(writer: java.io.Writer) { writeCsv(dao.all(), writer) }
    suspend fun reschedule() { dao.all().forEach(scheduler::schedule) }
}
