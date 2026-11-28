package com.delivery.bill.cue.domain

import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.data.writeCsv
import org.junit.Assert.*
import org.junit.Test
import java.io.StringWriter

class CsvExportTest {
    @Test fun quotesCommasNewlinesAndFormulaPrefixes() {
        val bills = listOf("A,\"B\"\nC", "=HYPERLINK(\"bad\")").mapIndexed { index, name ->
            Bill("$index", name, BillKind.BILL, 1549L, dueDate = "2026-11-26", cycle = Cycle.MONTHLY, anchorDay = 26, anchorMonth = 11)
        }
        val text = StringWriter().also { writeCsv(bills, it) }.toString()
        assertTrue(text.startsWith("\uFEFF"))
        assertTrue(text.contains("\"A,\"\"B\"\"\nC\""))
        assertTrue(text.contains("\"'=HYPERLINK(\"\"bad\"\")\""))
        assertTrue(text.contains("\"15.49\",\"USD\""))
    }
}
