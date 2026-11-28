package com.delivery.bill.cue.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.room.withTransaction
import com.delivery.bill.cue.BillApplication
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.data.InboxNotification
import com.delivery.bill.cue.domain.BillKind
import com.delivery.bill.cue.domain.Cycle
import kotlinx.coroutines.*
import java.time.LocalDate

/** Debug-only, adb-shell protected fixture setup; never clears or overwrites existing data. */
class DemoDataReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as BillApplication
                val today = LocalDate.now()
                val specs = listOf(
                    Triple("netflix", "Netflix (Demo)", 1549L),
                    Triple("internet", "Home internet (Demo)", 5500L),
                    Triple("music", "Music membership (Demo)", 1099L),
                    Triple("storage", "Cloud storage (Demo)", 549L)
                )
                val now = System.currentTimeMillis()
                app.database.withTransaction {
                    specs.forEachIndexed { index, (key, name, amount) ->
                        val id = "demo-bill-$key"
                        val due = today.plusDays(index * 4L + 1)
                        if (app.database.bills().get(id) == null) app.database.bills().upsert(Bill(
                            id, name, if (key == "internet") BillKind.BILL else BillKind.SUBSCRIPTION,
                            amount, dueDate = due.toString(), cycle = Cycle.MONTHLY, reminderEnabled = false,
                            anchorDay = due.dayOfMonth, anchorMonth = due.monthValue
                        ))
                        if (index < 3) {
                            val bill = app.database.bills().get(id)!!
                            app.database.inbox().insert(InboxNotification(
                                id = "demo-notification-$key", billId = bill.id, billName = bill.name,
                                dueDate = bill.dueDate, amountCents = bill.amountCents, currency = bill.currency,
                                createdAt = now - listOf(300_000L, 3_600_000L, 86_400_000L)[index], isRead = index == 2
                            ))
                        }
                    }
                    pending.resultCode = 0
                    pending.resultData = "Demo data retained. Bills=${app.database.bills().all().size}; Notifications=${app.database.inbox().all().size}"
                }
            } catch (_: Exception) {
                pending.resultCode = 1
                pending.resultData = "Could not prepare demo data"
            } finally { pending.finish() }
        }
    }
}
