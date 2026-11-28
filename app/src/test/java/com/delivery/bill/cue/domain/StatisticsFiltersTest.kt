package com.delivery.bill.cue.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class StatisticsFiltersTest {
    @Test fun quickRangesAreInclusiveCalendarRanges() {
        val end = LocalDate.of(2026, 11, 25)
        val weeks = statisticsRange(StatisticsPeriod.THREE_WEEKS, end)
        assertEquals(21L, ChronoUnit.DAYS.between(weeks.first, weeks.second) + 1)
        assertEquals(LocalDate.of(2026, 8, 26), statisticsRange(StatisticsPeriod.THREE_MONTHS, end).first)
        assertEquals(LocalDate.of(2025, 11, 26), statisticsRange(StatisticsPeriod.ONE_YEAR, end).first)
        assertEquals(LocalDate.of(2023, 11, 26), statisticsRange(StatisticsPeriod.THREE_YEARS, end).first)
    }
    @Test fun monthEndAndLeapYearRangesRemainValid() {
        assertEquals(LocalDate.of(2026, 1, 1), statisticsRange(StatisticsPeriod.THREE_MONTHS, LocalDate.of(2026, 3, 31)).first)
        assertEquals(LocalDate.of(2023, 3, 1), statisticsRange(StatisticsPeriod.ONE_YEAR, LocalDate.of(2024, 2, 29)).first)
    }
    @Test fun typedNamesAreTrimmedAndCaseInsensitive() {
        val filter = StatisticsFilter(name = " MUSIC ")
        assertTrue(filter.matches("a", "My Music Plan", BillKind.SUBSCRIPTION))
        assertFalse(filter.matches("b", "Home internet", BillKind.BILL))
    }
    @Test fun selectingAnIdDoesNotMergeDuplicateNames() {
        val filter = StatisticsFilter(projectId = "a", name = "Music")
        assertTrue(filter.matches("a", "Music", BillKind.SUBSCRIPTION))
        assertFalse(filter.matches("b", "Music", BillKind.SUBSCRIPTION))
        assertFalse(filter.copy(category = StatisticsCategory.BILLS).matches("a", "Music", BillKind.SUBSCRIPTION))
    }
    @Test fun customRangeRejectsReversedDatesButAllowsOneDay() {
        val date = LocalDate.of(2026, 11, 25)
        assertTrue(StatisticsFilter(start = date, end = date).valid)
        assertFalse(StatisticsFilter(start = date.plusDays(1), end = date).valid)
    }
}
