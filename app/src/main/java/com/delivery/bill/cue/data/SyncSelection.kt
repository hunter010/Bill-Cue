package com.delivery.bill.cue.data

import android.content.Context

/** The chosen Drive content; historical backups without selection contain every category. */
data class SyncSelection(val bills:Boolean=true,val templates:Boolean=true,val icons:Boolean=true,val preferences:Boolean=true,val notifications:Boolean=false){
    companion object {
        fun read(context:Context):SyncSelection {
            val p=context.getSharedPreferences("drive_selection",Context.MODE_PRIVATE)
            return SyncSelection(p.getBoolean("bills",true),p.getBoolean("templates",true),p.getBoolean("icons",true),p.getBoolean("preferences",true),p.getBoolean("notifications",false))
        }
    }
    fun save(context:Context){context.getSharedPreferences("drive_selection",Context.MODE_PRIVATE).edit().apply {
        putBoolean("bills",bills);putBoolean("templates",templates);putBoolean("icons",icons);putBoolean("preferences",preferences);putBoolean("notifications",notifications)
    }.apply()}
}
