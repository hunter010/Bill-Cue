package com.delivery.bill.cue
import android.content.Context
import androidx.core.content.edit
import java.time.LocalTime
object ReminderPreferences {
    fun get(context:Context):String = context.getSharedPreferences("appearance",Context.MODE_PRIVATE).getString("reminder_time","09:00")
        ?.takeIf { runCatching { LocalTime.parse(it) }.isSuccess } ?: "09:00"
    fun set(context:Context,value:String) { require(value.matches(Regex("([01]\\d|2[0-3]):[0-5]\\d")));context.getSharedPreferences("appearance",Context.MODE_PRIVATE).edit { putString("reminder_time",value) } }
}
