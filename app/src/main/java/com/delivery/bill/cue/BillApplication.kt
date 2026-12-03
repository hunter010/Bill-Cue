package com.delivery.bill.cue

import android.app.Application
import kotlinx.coroutines.launch
import androidx.room.Room
import androidx.core.app.NotificationManagerCompat
import com.delivery.bill.cue.data.*
import com.delivery.bill.cue.reminder.ReminderScheduler

class BillApplication : Application() {
    val database by lazy { Room.databaseBuilder(this, BillDatabase::class.java, "bills.db").addMigrations(BillDatabase.MIGRATION_1_2, BillDatabase.MIGRATION_2_3).build() }
    val inboxRepository by lazy { InboxRepository(database, NotificationManagerCompat.from(this)) }
    val backups by lazy { BackupRepository(this) }
    val purchase by lazy { BillCuePurchase(this) }
    val canUseProFeatures get() = !PurchaseConfig.ENABLED || purchase.unlocked.value
    val scheduler by lazy { ReminderScheduler(this) }
    val repository by lazy { BillRepository(database, scheduler) }
    val appScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    override fun onCreate() { super.onCreate(); appScope.launch { database.templates().seed(builtInTemplates()) }; AppStrings.initialize(this); scheduler.initialize() }
}
