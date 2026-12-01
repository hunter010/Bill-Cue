package com.delivery.bill.cue.domain
import com.delivery.bill.cue.data.*
import org.junit.Assert.*
import org.junit.Test
class CsvImportTest {
    private val header = "Name,Type,Amount,Currency,Next date,Cycle,Reminder days,Active\r\n"
    @Test fun quotesCurrencyAndReminderDefaults() {
        val rows = parseBillCsv(header + "\"Water, \"\"Home\"\"\",Bill,12.34,CNY,2026-12-15,Monthly,3,true\r\n", "18:15")
        assertEquals("Water, \"Home\"", rows.single().name)
        assertEquals(1234L, rows.single().amountCents)
        assertEquals("CNY", rows.single().currency)
        assertEquals("18:15", rows.single().reminderTime)
        assertFalse(rows.single().reminderEnabled)
    }
    @Test fun malformedFileDoesNotReturnPartialImport() {
        try { parseBillCsv(header + "OK,Bill,1,USD,2026-12-01,Monthly,1,true\nBad,Bill,-2,USD,2026-12-02,Monthly,1,true", "09:00"); fail() }
        catch (e: CsvImportException) { assertEquals(3, e.row) }
    }
    @Test fun rejectsInvalidCalendarDateAndUnclosedQuote() {
        for (line in listOf("Bad,Bill,1,USD,2026-02-30,Monthly,1,true", "\"unclosed")) {
            try { parseBillCsv(header + line, "09:00"); fail() } catch (_: CsvImportException) {}
        }
    }
    @Test fun exportRoundtripPreservesNamesAndAmounts() {
        val bill = com.delivery.bill.cue.data.Bill("id", "=SUM(1,2)", BillKind.BILL, 199, "USD", "2026-12-01", Cycle.MONTHLY, anchorDay=1, anchorMonth=12)
        val out = java.io.StringWriter();writeCsv(listOf(bill),out)
        val imported = parseBillCsv(out.toString(),"09:00").single()
        assertEquals(bill.name, imported.name);assertEquals(bill.amountCents, imported.amountCents)
    }
}
