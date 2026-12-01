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
    suspend fun handle(id: String, expectedDate: String? = null) {
        database.withTransaction {
            val bill = dao.get(id) ?: return@withTransaction
            if (!bill.active || (expectedDate != null && expectedDate != bill.dueDate)) return@withTransaction
            database.expenses().insert(ExpenseRecord("${bill.id}:${bill.dueDate}", bill.id, bill.name, bill.kind, bill.amountCents, bill.currency, bill.dueDate, System.currentTimeMillis()))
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
    suspend fun deleteAll() { dao.all().forEach { scheduler.cancel(it.id) }; dao.deleteAll(); database.expenses().clear(); database.templates().clearCustom() }
    suspend fun importCsv(items: List<Bill>): Pair<Int,Int> = database.withTransaction {
        val keys = dao.all().map(::csvRecordKey).toMutableSet()
        var added = 0
        items.forEach { if (keys.add(csvRecordKey(it))) { dao.upsert(it.copy(reminderEnabled = false)); added++ } }
        added to (items.size - added)
    }
    suspend fun export(writer: java.io.Writer) { writeCsv(dao.all(), writer) }
    suspend fun reschedule() { dao.all().forEach(scheduler::schedule) }
}
