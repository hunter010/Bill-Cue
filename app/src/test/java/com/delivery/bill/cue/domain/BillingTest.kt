package com.delivery.bill.cue.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BillingTest {
    @Test fun monthlyKeepsOriginalDayAfterShortMonth() {
        val feb = nextOccurrence(LocalDate.of(2026, 1, 31), Cycle.MONTHLY, 31, 1)
        assertEquals(LocalDate.of(2026, 2, 28), feb)
        assertEquals(LocalDate.of(2026, 3, 31), nextOccurrence(feb, Cycle.MONTHLY, 31, 1))
    }
    @Test fun leapDayReturnsInLeapYear() {
        var date = LocalDate.of(2024, 2, 29)
        repeat(4) { date = nextOccurrence(date, Cycle.YEARLY, 29, 2) }
        assertEquals(LocalDate.of(2028, 2, 29), date)
    }
    @Test fun weeklyCrossesYearBoundary() {
        assertEquals(LocalDate.of(2027, 1, 5), nextOccurrence(LocalDate.of(2026, 12, 29), Cycle.WEEKLY, 29, 12))
    }
    @Test fun amountUsesExactCents() {
        assertEquals(1549L, parseAmount("15.49"))
        assertEquals(0L, parseAmount("0"))
        assertEquals(99999999999L, parseAmount("999999999.99"))
    }
    @Test fun invalidAmountsRejected() {
        listOf("-1", "NaN", "1e3", "0.001", "1000000000", "abc").forEach {
            assertThrows(IllegalArgumentException::class.java) { parseAmount(it) }
        }
    }
    @Test fun monthlyEstimateRespectsCycle() {
        assertEquals(1549L, monthlyCents(1549, Cycle.MONTHLY))
        assertEquals(1000L, monthlyCents(12000, Cycle.YEARLY))
        assertEquals(433L, monthlyCents(100, Cycle.WEEKLY))
        assertEquals(0L, monthlyCents(100, Cycle.ONCE))
    }
}
