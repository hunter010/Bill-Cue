package com.delivery.bill.cue.reminder

import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.q
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.localizedLabel

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.delivery.bill.cue.*
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.domain.money
import java.time.*
import java.util.concurrent.TimeUnit

private const val CHANNEL = "bill_reminders"
fun notificationsAllowed(context: Context): Boolean {
    val manager = context.getSystemService(NotificationManager::class.java)
    return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
}
class ReminderScheduler(private val context: Context) {
    private val work get() = WorkManager.getInstance(context)
    fun initialize() {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, t(R.string.channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = t(R.string.channel_description)
            }
        )
        work.enqueueUniquePeriodicWork("reminder-reconcile", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReconcileWorker>(12, TimeUnit.HOURS).build())
    }
    fun schedule(bill: Bill) {
        cancel(bill.id)
        if (!bill.active || !bill.reminderEnabled || bill.notifiedDate == bill.dueDate) return
        val date = LocalDate.parse(bill.dueDate)
        if (date.isBefore(LocalDate.now())) return
        val now = ZonedDateTime.now()
        val planned = date.minusDays(bill.remindDays.toLong()).atTime(java.time.LocalTime.parse(bill.reminderTime)).atZone(ZoneId.systemDefault())
        val delay = Duration.between(now, planned).toMillis().coerceAtLeast(0)
        work.enqueueUniqueWork("bill-${bill.id}", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInputData(workDataOf("id" to bill.id)).setInitialDelay(delay, TimeUnit.MILLISECONDS).build())
    }
    fun cancel(id: String) { work.cancelUniqueWork("bill-$id") }
}
class ReconcileWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        (applicationContext as BillApplication).repository.reschedule(); Result.success()
    } catch (_: Exception) { Result.retry() }
}
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as BillApplication
        val bill = app.database.bills().get(inputData.getString("id") ?: return Result.success()) ?: return Result.success()
        if (!bill.active || !bill.reminderEnabled || bill.notifiedDate == bill.dueDate) return Result.success()
        val now = ZonedDateTime.now()
        val due = LocalDate.parse(bill.dueDate)
        val planned = due.minusDays(bill.remindDays.toLong()).atTime(java.time.LocalTime.parse(bill.reminderTime)).atZone(ZoneId.systemDefault())
        if (now.isBefore(planned) || due.isBefore(now.toLocalDate())) return Result.success()
        val entry = app.inboxRepository.recordReminder(bill.id, bill.dueDate, now) ?: return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success()
        val manager = NotificationManagerCompat.from(app)
        if (!notificationsAllowed(app)) return Result.success()
        val intent = Intent(app, MainActivity::class.java)
            .putExtra("billId", entry.billId).putExtra("notificationId", entry.id)
            .setData(android.net.Uri.parse("billcue://notification/${android.net.Uri.encode(entry.id)}"))
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(app, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try {
            app.inboxRepository.deliverIfUnread(entry.id) {
            manager.notify(entry.id, 0, NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification).setContentTitle(t(R.string.notification_title, entry.billName))
                .setContentText(t(R.string.notification_body, entry.dueDate, localizedMoney(entry.amountCents, entry.currency)))
                .setContentIntent(pending).setAutoCancel(true).build())
            }
        } catch (_: SecurityException) { /* The in-app reminder remains available if permission is revoked. */ }
        return Result.success()
    }
}
