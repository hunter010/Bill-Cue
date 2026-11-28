package com.delivery.bill.cue

import android.app.Application
import androidx.room.Room
import androidx.core.app.NotificationManagerCompat
import com.delivery.bill.cue.data.*
import com.delivery.bill.cue.reminder.ReminderScheduler

class BillApplication : Application() {
    val database by lazy { Room.databaseBuilder(this, BillDatabase::class.java, "bills.db").addMigrations(BillDatabase.MIGRATION_1_2).build() }
    val inboxRepository by lazy { InboxRepository(database, NotificationManagerCompat.from(this)) }
    val scheduler by lazy { ReminderScheduler(this) }
    val repository by lazy { BillRepository(database, scheduler) }
    override fun onCreate() { super.onCreate(); AppStrings.initialize(this); scheduler.initialize() }
}
