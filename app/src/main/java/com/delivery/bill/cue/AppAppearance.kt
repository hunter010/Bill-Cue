package com.delivery.bill.cue

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit

object AppAppearance {
    fun preference(context: Context): String = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
        .getString("display_mode", "system") ?: "system"

    fun set(context: Context, value: String) {
        require(value in listOf("system", "light", "dark"))
        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit { putString("display_mode", value) }
    }

    fun wrap(context: Context): Context {
        val nightMode = when (preference(context)) {
            "light" -> Configuration.UI_MODE_NIGHT_NO
            "dark" -> Configuration.UI_MODE_NIGHT_YES
            else -> return context
        }
        return context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
        })
    }
}
