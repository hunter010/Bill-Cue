package com.delivery.bill.cue.domain

import java.time.LocalDate

enum class StatisticsCategory { ALL, BILLS, SUBSCRIPTIONS, INACTIVE }
enum class StatisticsPeriod { THREE_WEEKS, THREE_MONTHS, SIX_MONTHS, ONE_YEAR, THREE_YEARS, CUSTOM }

data class StatisticsFilter(
    val category: StatisticsCategory = StatisticsCategory.ALL,
    val period: StatisticsPeriod = StatisticsPeriod.THREE_MONTHS,
    val start: LocalDate = LocalDate.now().minusMonths(3).plusDays(1),
    val end: LocalDate = LocalDate.now(),
    val projectId: String? = null,
    val name: String = ""
) {
    val valid get() = !start.isAfter(end)
    fun matches(id: String, projectName: String, kind: BillKind, active: Boolean = true): Boolean {
        val categoryMatches = when (category) {
            StatisticsCategory.ALL -> true
            StatisticsCategory.BILLS -> kind == BillKind.BILL
            StatisticsCategory.SUBSCRIPTIONS -> kind == BillKind.SUBSCRIPTION
            StatisticsCategory.INACTIVE -> !active
        }
        return categoryMatches && if (projectId != null) id == projectId
        else name.isBlank() || projectName.contains(name.trim(), ignoreCase = true)
    }
}

/** Inclusive calendar ranges ending today: 21 days, 3 months, 1 year or 3 years. */
fun statisticsRange(period: StatisticsPeriod, end: LocalDate): Pair<LocalDate, LocalDate> {
    require(period != StatisticsPeriod.CUSTOM)
    val start = when (period) {
        StatisticsPeriod.THREE_WEEKS -> end.minusDays(20)
        StatisticsPeriod.THREE_MONTHS -> end.minusMonths(3).plusDays(1)
        StatisticsPeriod.SIX_MONTHS -> end.minusMonths(6).plusDays(1)
        StatisticsPeriod.ONE_YEAR -> end.minusYears(1).plusDays(1)
        StatisticsPeriod.THREE_YEARS -> end.minusYears(3).plusDays(1)
        StatisticsPeriod.CUSTOM -> error("Custom ranges are chosen by the user")
    }
    return start to end
}
