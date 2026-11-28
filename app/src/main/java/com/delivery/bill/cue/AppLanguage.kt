package com.delivery.bill.cue

import android.annotation.SuppressLint
import android.app.Application
import androidx.core.content.edit
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.delivery.bill.cue.domain.BillKind
import com.delivery.bill.cue.domain.Cycle
import com.delivery.bill.cue.domain.money
import java.util.Locale

/** A missing preference always follows the device, with English resource fallback. */
object AppLanguage {
    fun preference(context: Context): String = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
        .getString("language", "system") ?: "system"
    fun locales(context: Context): LocaleList = when (preference(context)) {
        "en" -> LocaleList.forLanguageTags("en")
        "zh" -> LocaleList.forLanguageTags("zh-CN")
        else -> Resources.getSystem().configuration.locales
    }
    fun wrap(context: Context): Context = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
        setLocales(locales(context))
        setLayoutDirection(locales(context)[0])
    })
    fun set(context: Context, value: String) {
        require(value in listOf("system", "en", "zh"))
        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit { putString("language", value) }
        if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = when (value) {
                "en" -> LocaleList.forLanguageTags("en")
                "zh" -> LocaleList.forLanguageTags("zh-CN")
                else -> LocaleList.getEmptyLocaleList()
            }
        }
    }
}
/** Application-only context. Screen recreation refreshes UI; workers read the same language. */
@SuppressLint("StaticFieldLeak") // Cached configuration contexts derive only from Application, never Activity.
object AppStrings {
    private lateinit var application: Application
    private var key: String? = null
    private var localized: Context? = null
    fun initialize(context: Application) { application = context }
    @Synchronized fun context(): Context {
        val current = AppLanguage.locales(application).toLanguageTags()
        if (key != current || localized == null) { localized = AppLanguage.wrap(application); key = current }
        return localized!!
    }
    fun locale(): Locale = AppLanguage.locales(application)[0]
}
fun t(@StringRes id: Int, vararg args: Any): String = AppStrings.context().getString(id, *args)
fun q(@PluralsRes id: Int, count: Int): String = AppStrings.context().resources.getQuantityString(id, count, count)
fun localizedMoney(cents: Long?, currency: String = "USD"): String = if (cents == null) t(R.string.amount_not_set) else money(cents, currency)
val BillKind.localizedLabel: String get() = t(when (this) {
    BillKind.SUBSCRIPTION -> R.string.kind_subscription
    BillKind.BILL -> R.string.kind_bill
})
val Cycle.localizedLabel: String get() = t(when (this) {
    Cycle.MONTHLY -> R.string.cycle_monthly
    Cycle.WEEKLY -> R.string.cycle_weekly
    Cycle.YEARLY -> R.string.cycle_yearly
    Cycle.ONCE -> R.string.cycle_once
})
