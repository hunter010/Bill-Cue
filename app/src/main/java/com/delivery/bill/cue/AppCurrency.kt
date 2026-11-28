package com.delivery.bill.cue

import android.content.Context
import androidx.core.content.edit
import java.util.Currency
import java.util.Locale

/** A display preference; it never rewrites existing financial records. */
object AppCurrency {
    fun country(context: Context): String = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
        .getString("currency_country", "US") ?: "US"
    fun setCountry(context: Context, country: String) {
        require(currencyCountries.any { it.country == country })
        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit { putString("currency_country", country) }
    }
    fun code(context: Context): String = currencyCountries.firstOrNull { it.country == country(context) }?.code ?: "USD"
}

data class CurrencyCountry(val country: String, val code: String) {
    val flag: String get() = country.map { Character.toChars(0x1F1E6 + it.code - 'A'.code).concatToString() }.joinToString("")
    fun name(locale: Locale): String = Currency.getInstance(code).getDisplayName(locale)
    fun countryName(locale: Locale): String = Locale("", country).getDisplayCountry(locale)
    fun symbol(locale: Locale): String = Currency.getInstance(code).getSymbol(locale)
    fun matches(query: String, locale: Locale): Boolean = query.trim().let { value ->
        value.isEmpty() || listOf(country, code, name(locale), countryName(locale),
            name(Locale.ENGLISH), countryName(Locale.ENGLISH), symbol(locale)).any { it.contains(value, ignoreCase = true) }
    }
}

val currencyCountries: List<CurrencyCountry> by lazy {
    Locale.getISOCountries().mapNotNull { country ->
        runCatching { Currency.getInstance(Locale("", country))?.currencyCode?.let { CurrencyCountry(country, it) } }.getOrNull()
    }.sortedBy { it.country }
}
