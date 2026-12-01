@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.q
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.localizedLabel

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.*
import androidx.window.layout.*
import com.delivery.bill.cue.MainActivity
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.domain.*

@Composable internal fun DetailPane(bill: Bill?, model: BillViewModel, activity: MainActivity, modifier: Modifier, missing: Boolean = false) {
    var confirmDelete by rememberSaveable(bill?.id) { mutableStateOf(false) }
    if (bill == null) { Box(modifier, contentAlignment = Alignment.Center) { EmptyState(if (missing) t(R.string.missing_title) else t(R.string.detail_empty_title), if (missing) t(R.string.missing_body) else t(R.string.detail_empty_body)) }; return }
    Column(modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BillIcon(bill, true)
                Text(bill.name, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("${bill.kind.localizedLabel} · ${bill.cycle.localizedLabel}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Text(localizedMoney(bill.amountCents, bill.currency), fontSize = 36.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                Text(t(if (bill.kind == BillKind.BILL) R.string.date_bill else R.string.date_subscription, dateLabel(bill.dueDate)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val permitted = notificationEnabled()
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.NotificationsNone, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(when { !bill.active -> t(R.string.inactive); !bill.reminderEnabled -> t(R.string.item_reminder_off); !permitted -> t(R.string.permission_off); else -> t(R.string.reminder_on) }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
        Surface(shape = Shape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow(t(R.string.reminder_label), if (bill.remindDays == 0) t(R.string.same_day) else q(R.plurals.days_before, bill.remindDays))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(t(R.string.reminder_time),bill.reminderTime)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(t(R.string.annual_estimate), if (bill.cycle == Cycle.ONCE || bill.amountCents == null) "—" else localizedMoney(bill.amountCents * bill.cycle.annualFactor.toLong(), bill.currency))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(t(R.string.payment_status), t(R.string.manual_status))
                bill.handledDate?.let { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant); InfoRow(t(R.string.last_handled), it) }
            }
        }
        Text(t(R.string.next_steps), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Button(onClick = { model.handle(bill) }, enabled = bill.active, modifier = Modifier.fillMaxWidth().heightIn(min = 53.dp), shape = RoundedCornerShape(17.dp)) { Text(if (bill.cycle == Cycle.ONCE && bill.handledDate != null) t(R.string.handled) else t(R.string.mark_handled)) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { activity.edit(bill) }, modifier = Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(16.dp)) { Text(t(R.string.edit_item)) }
            OutlinedButton(onClick = { model.toggle(bill) }, modifier = Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(16.dp)) { Text(if (bill.active) t(R.string.disable_reminder) else t(R.string.enable_reminder)) }
        }
        Note(t(R.string.detail_note))
        TextButton(onClick = { confirmDelete = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(t(R.string.delete_item), color = MaterialTheme.colorScheme.error) }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text(t(R.string.delete_item_title)) }, text = { Text(t(R.string.delete_item_body, bill.name)) }, confirmButton = { TextButton(onClick = { confirmDelete = false; model.delete(bill) { activity.primary("list") } }) { Text(t(R.string.delete), color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(t(R.string.cancel)) } })
}
@Composable internal fun InfoRow(label: String, value: String) { Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) { Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f)); Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) } }

