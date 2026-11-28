@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.q
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.localizedLabel

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.*
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.domain.*

@Composable internal fun Overview(page: String, bills: List<Bill>, model: BillViewModel, open: (Bill) -> Unit, add: () -> Unit, all: () -> Unit, modifier: Modifier, listState: androidx.compose.foundation.lazy.LazyListState, unreadNotifications: Int, openNotifications: () -> Unit) {
    val query by model.search.collectAsStateWithLifecycle()
    val filter by model.filter.collectAsStateWithLifecycle()
    val selected by model.selectedId.collectAsStateWithLifecycle()
    val active = bills.filter { it.active }
    val shown = if (page == "home") active.sortedBy { it.dueDate }.take(5) else bills.filter {
        (when (filter) { "inactive" -> !it.active; "subscription" -> it.active && it.kind == BillKind.SUBSCRIPTION; "bill" -> it.active && it.kind == BillKind.BILL; else -> it.active }) &&
            (query.isBlank() || it.name.contains(query.trim(), true) || it.kind.localizedLabel.contains(query.trim()))
    }
    LazyColumn(modifier, state = listState, contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Header(if (page == "home") t(R.string.app_name) else t(R.string.all_items), if (page == "home") t(R.string.home_subtitle) else t(R.string.list_subtitle)) {
                if (page == "home") Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    IconButton(onClick = openNotifications, modifier = Modifier.testTag("home_notifications")) {
                        BadgedBox(badge = { if (unreadNotifications > 0) Badge(modifier = Modifier.testTag("home_unread_badge")) { Text(if (unreadNotifications > 99) "99+" else unreadNotifications.toString()) } }) {
                            Icon(Icons.Outlined.NotificationsNone, t(R.string.inbox_open), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        if (page == "home") {
            item {
                Surface(color = Ink, contentColor = Color.White, shape = RoundedCornerShape(27.dp), modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(t(R.string.monthly_estimate), color = Color(0xFFC6DFD2), fontSize = 13.sp)
                        val totals = active.groupBy { it.currency }.mapValues { (_, entries) ->
                            entries.sumOf { monthlyCents(it.amountCents ?: 0, it.cycle) }
                        }.ifEmpty { mapOf(com.delivery.bill.cue.AppCurrency.code(LocalContext.current) to 0L) }
                        totals.toSortedMap().forEach { (currency, total) ->
                            Text(localizedMoney(total, currency), fontSize = if (totals.size > 1) 30.sp else 40.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = Color(0xFF305A4C), shape = RoundedCornerShape(50)) { Text(q(R.plurals.expense_count, active.size), Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Color(0xFFD9EFDA), fontSize = 11.sp) }
                            Text(t(R.string.estimate_note), color = Color(0xFFD5E7DC), fontSize = 11.sp)
                        }
                    }
                }
            }
            item { Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t(R.string.upcoming), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = all) { Text(t(R.string.view_all)); Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(16.dp)) }
            } }
        } else {
            item { OutlinedTextField(value = query, onValueChange = model::search, placeholder = { Text(t(R.string.search_hint)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) }, trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { model.search("") }) { Icon(Icons.Outlined.Close, t(R.string.clear_search)) } }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) }
            item { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to t(R.string.nav_all), "subscription" to t(R.string.kind_subscription), "bill" to t(R.string.kind_bill), "inactive" to t(R.string.inactive)).forEach { (key, title) -> FilterChip(selected = key == filter, onClick = { model.filter(key) }, label = { Text(title) }) }
            } }
            item { Text(q(R.plurals.item_count, shown.size), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
        }
        if (shown.isEmpty()) item { EmptyState(if (bills.isEmpty()) t(R.string.empty_title) else t(R.string.empty_filter_title), if (bills.isEmpty()) t(R.string.empty_body) else t(R.string.empty_filter_body), if (bills.isEmpty()) t(R.string.add_first) else t(R.string.add_item), add) }
        items(shown, key = { it.id }) { bill ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (page == "home") Text(dateLabel(bill.dueDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BillCard(bill, selected == bill.id) { open(bill) }
            }
        }
        if (page == "home" && shown.isNotEmpty()) item { Note(t(R.string.record_note)) }
    }
}
