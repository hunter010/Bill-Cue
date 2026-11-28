package com.delivery.bill.cue.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.util.Currency
import java.util.Locale
import java.text.NumberFormat

enum class BillKind(val label: String) { SUBSCRIPTION("Subscription"), BILL("Bill") }
enum class Cycle(val label: String, val annualFactor: BigDecimal) {
    MONTHLY("Monthly", BigDecimal(12)), WEEKLY("Weekly", BigDecimal(52)),
    YEARLY("Yearly", BigDecimal.ONE), ONCE("Does not repeat", BigDecimal.ZERO)
}

/** Keep the original day/month so Jan 31 -> Feb 28 -> Mar 31, including leap years. */
fun nextOccurrence(date: LocalDate, cycle: Cycle, anchorDay: Int, anchorMonth: Int): LocalDate = when (cycle) {
    Cycle.MONTHLY -> YearMonth.from(date).plusMonths(1).let { it.atDay(minOf(anchorDay, it.lengthOfMonth())) }
    Cycle.WEEKLY -> date.plusWeeks(1)
    Cycle.YEARLY -> YearMonth.of(date.year + 1, anchorMonth).let { it.atDay(minOf(anchorDay, it.lengthOfMonth())) }
    Cycle.ONCE -> date
}

fun parseAmount(text: String): Long? {
    require(text.matches(Regex("\\d{1,9}(\\.\\d{1,2})?"))) { "Enter a non-negative amount with up to 2 decimal places" }
    return BigDecimal(text).movePointRight(2).longValueExact()
}

fun money(cents: Long?, currency: String = "USD"): String {
    if (cents == null) return "Amount not set"
    return NumberFormat.getCurrencyInstance(Locale.US).apply {
        this.currency = Currency.getInstance(currency)
    }.format(BigDecimal.valueOf(cents, 2))
}
fun monthlyCents(cents: Long, cycle: Cycle): Long = BigDecimal(cents)
    .multiply(cycle.annualFactor).divide(BigDecimal(12), 0, RoundingMode.HALF_UP).longValueExact()
