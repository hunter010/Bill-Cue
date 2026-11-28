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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delivery.bill.cue.reminder.notificationsAllowed
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.window.layout.*
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.domain.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable internal fun Header(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 27.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
        action?.invoke()
    }
}
internal fun dateLabel(date: String): String {
    val value = LocalDate.parse(date)
    val prefix = when (ChronoUnit.DAYS.between(LocalDate.now(), value)) { 0L -> t(R.string.today_prefix); 1L -> t(R.string.tomorrow_prefix); else -> "" }
    return prefix + value.format(DateTimeFormatter.ofPattern(t(R.string.date_pattern), com.delivery.bill.cue.AppStrings.locale()))
}
@Composable internal fun BillIcon(bill: Bill, large: Boolean = false) {
    Surface(shape = RoundedCornerShape(if (large) 20.dp else 14.dp), color = if (bill.kind == BillKind.BILL) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer) {
        Icon(if (bill.kind == BillKind.BILL) Icons.AutoMirrored.Outlined.ReceiptLong else Icons.Outlined.Subscriptions, null, Modifier.size(if (large) 64.dp else 46.dp).padding(if (large) 17.dp else 12.dp), tint = if (bill.kind == BillKind.BILL) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary)
    }
}
@Composable internal fun BillCard(bill: Bill, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = Shape, border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BillIcon(bill)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(bill.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("${bill.kind.localizedLabel} · ${bill.cycle.localizedLabel}${if (!bill.active) " · " + t(R.string.inactive) else ""}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(localizedMoney(bill.amountCents, bill.currency), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(if (LocalDate.parse(bill.dueDate).isBefore(LocalDate.now()) && bill.active) t(R.string.pending) else dateLabel(bill.dueDate), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
@Composable internal fun EmptyState(title: String, subtitle: String, actionLabel: String? = null, action: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 42.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.primaryContainer) { Icon(Icons.Outlined.EventRepeat, null, Modifier.padding(28.dp).size(52.dp), tint = MaterialTheme.colorScheme.primary) }
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (actionLabel != null) Button(onClick = action, shape = RoundedCornerShape(16.dp), modifier = Modifier.heightIn(min = 52.dp)) { Icon(Icons.Outlined.Add, null); Text(actionLabel) }
    }
}
@Composable internal fun Note(text: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(17.dp)) { Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Outlined.Info, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } }
}
@Composable internal fun BackButton(
    modifier: Modifier = Modifier.padding(horizontal = 12.dp),
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    onBack: () -> Unit
) {
    TextButton(onClick = onBack, modifier = modifier, contentPadding = contentPadding) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
        Text(t(R.string.back), Modifier.padding(start = 6.dp))
    }
}

@Composable internal fun FieldLabel(label: String) { Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
@Composable internal fun notificationEnabled(): Boolean {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    var enabled by remember { mutableStateOf(notificationsAllowed(context)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) enabled = notificationsAllowed(context) }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    return enabled
}
