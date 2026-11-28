@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delivery.bill.cue.AppStrings
import com.delivery.bill.cue.R
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.data.InboxNotification
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.q
import com.delivery.bill.cue.t
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private fun InboxNotification.title() = t(R.string.notification_title, billName)
private fun InboxNotification.body() = t(R.string.notification_body, dueDate, localizedMoney(amountCents, currency))
private fun InboxNotification.time() = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    .withLocale(AppStrings.locale()).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(createdAt))

@Composable internal fun NotificationsScreen(model: InboxViewModel, bills: List<Bill>, openBill: (Bill) -> Unit) {
    val notifications by model.notifications.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    var clearConfirmation by rememberSaveable { mutableStateOf(false) }
    var inspectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val entries = notifications.orEmpty()
    val permission = notificationEnabled()
    LazyColumn(Modifier.fillMaxSize().testTag("inbox_list"), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Header(t(R.string.inbox_title), t(R.string.inbox_subtitle)) {
                TextButton(onClick = { clearConfirmation = true }, enabled = entries.isNotEmpty(), modifier = Modifier.testTag("inbox_clear_all")) {
                    Text(t(R.string.inbox_clear_all))
                }
            }
        }
        if (!permission) item { Note(t(R.string.inbox_permission_note)) }
        if (error != null) item { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error) }
        if (notifications == null) item { Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        else if (entries.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 52.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(shape = RoundedCornerShape(30.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(Icons.Outlined.NotificationsNone, null, Modifier.padding(28.dp).size(48.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Text(t(R.string.inbox_empty_title), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("inbox_empty"))
                Text(t(R.string.inbox_empty_body), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            item { Text(q(R.plurals.inbox_count, entries.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("inbox_count")) }
            items(entries, key = { it.id }) { entry ->
                Surface(onClick = { model.read(entry.id); inspectedId = entry.id }, shape = Shape,
                    color = if (entry.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().testTag("inbox_row_${entry.id}")) {
                    Row(Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.NotificationsNone, null, Modifier.padding(top = 2.dp).size(23.dp), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            if (!entry.isRead) Text(t(R.string.inbox_unread), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                            Text(entry.title(), fontWeight = if (entry.isRead) FontWeight.Medium else FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(entry.body(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(entry.time(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { model.delete(entry.id) }, modifier = Modifier.testTag("inbox_delete_${entry.id}")) {
                            Icon(Icons.Outlined.DeleteOutline, t(R.string.inbox_delete_named, entry.billName), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
    if (clearConfirmation) AlertDialog(onDismissRequest = { clearConfirmation = false },
        title = { Text(t(R.string.inbox_clear_title)) }, text = { Text(t(R.string.inbox_clear_body)) },
        confirmButton = { TextButton(onClick = { model.clear(); clearConfirmation = false }, modifier = Modifier.testTag("inbox_confirm_clear")) { Text(t(R.string.inbox_clear_all), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { clearConfirmation = false }) { Text(t(R.string.cancel)) } })
    entries.find { it.id == inspectedId }?.let { entry ->
        val project = bills.find { it.id == entry.billId }
        AlertDialog(onDismissRequest = { inspectedId = null }, title = { Text(entry.title()) }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(entry.body())
                Text(entry.time(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (project == null) Text(t(R.string.inbox_project_deleted), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }, confirmButton = {
            if (project != null) TextButton(onClick = { inspectedId = null; openBill(project) }, modifier = Modifier.testTag("inbox_open_project")) { Text(t(R.string.inbox_open_project)) }
            else TextButton(onClick = { inspectedId = null }) { Text(t(R.string.inbox_close)) }
        }, dismissButton = { if (project != null) TextButton(onClick = { inspectedId = null }) { Text(t(R.string.inbox_close)) } })
    }
}
