package com.delivery.bill.cue.data

import java.io.Writer
import java.math.BigDecimal

private fun csvCell(value: String): String {
    val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$value" else value
    return "\"${safe.replace("\"", "\"\"")}\""
}
fun writeCsv(bills: List<Bill>, writer: Writer) {
    writer.write("\uFEFFName,Type,Amount,Currency,Next date,Cycle,Reminder days,Active\r\n")
    bills.forEach { bill ->
        writer.write(listOf(
            bill.name, bill.kind.label,
            bill.amountCents?.let { BigDecimal.valueOf(it, 2).toPlainString() } ?: "",
            bill.currency, bill.dueDate, bill.cycle.label, bill.remindDays.toString(), bill.active.toString()
        ).joinToString(",", transform = ::csvCell) + "\r\n")
    }
}
