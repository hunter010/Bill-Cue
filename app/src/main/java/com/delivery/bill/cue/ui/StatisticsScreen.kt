@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.delivery.bill.cue.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delivery.bill.cue.*
import com.delivery.bill.cue.R
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.domain.*
import java.time.LocalDate

private fun StatisticsCategory.title() = t(when (this) {
    StatisticsCategory.ALL -> R.string.nav_all
    StatisticsCategory.BILLS -> R.string.stats_bills
    StatisticsCategory.SUBSCRIPTIONS -> R.string.stats_subscriptions
})
private fun StatisticsPeriod.title() = t(when (this) {
    StatisticsPeriod.THREE_WEEKS -> R.string.stats_three_weeks
    StatisticsPeriod.THREE_MONTHS -> R.string.stats_three_months
    StatisticsPeriod.ONE_YEAR -> R.string.stats_one_year
    StatisticsPeriod.THREE_YEARS -> R.string.stats_three_years
    StatisticsPeriod.CUSTOM -> R.string.stats_custom
})
private fun StatisticsFilter.rangeLabel() = "$start — $end"

@Composable internal fun StatisticsScreen(bills: List<Bill>, model: StatisticsViewModel, openBill: (Bill) -> Unit) {
    val draft by model.draft.collectAsStateWithLifecycle()
    val applied by model.applied.collectAsStateWithLifecycle()
    val matched = remember(bills, applied) { bills.filter { applied.matches(it.id, it.name, it.kind) } }
    var projectPicker by rememberSaveable { mutableStateOf(false) }
    var customRange by rememberSaveable { mutableStateOf(false) }
    var inspectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val filterScroll = rememberScrollState()
    val resultScroll = androidx.compose.foundation.lazy.rememberLazyListState()
    val phoneScroll = androidx.compose.foundation.lazy.rememberLazyListState()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 760.dp) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.width(340.dp).fillMaxHeight().verticalScroll(filterScroll).padding(22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    StatisticsHeading(model::reset)
                    StatisticsFilters(draft, draft != applied, model::update, model::quickRange,
                        { customRange = true }, { projectPicker = true }, model::apply)
                }
                VerticalDivider(Modifier.fillMaxHeight().padding(vertical = 24.dp))
                LazyColumn(Modifier.weight(1f).fillMaxHeight().testTag("stats_list"), state = resultScroll, contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    item { Box(Modifier.testTag("stats_summary")) { StatisticsSummary(applied, matched) } }
                    item { StatisticsResultHeading(matched.size) }
                    if (matched.isEmpty()) item { StatisticsEmpty(bills.isEmpty()) }
                    items(matched, key = { it.id }) { bill -> StatisticsProjectRow(bill) { inspectedId = bill.id } }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().testTag("stats_list"), state = phoneScroll, contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                item { StatisticsHeading(model::reset) }
                item { StatisticsFilters(draft, draft != applied, model::update, model::quickRange,
                    { customRange = true }, { projectPicker = true }, model::apply) }
                item { Box(Modifier.testTag("stats_summary")) { StatisticsSummary(applied, matched) } }
                item { StatisticsResultHeading(matched.size) }
                if (matched.isEmpty()) item { StatisticsEmpty(bills.isEmpty()) }
                items(matched, key = { it.id }) { bill -> StatisticsProjectRow(bill) { inspectedId = bill.id } }
            }
        }
    }
    if (customRange) StatisticsRangeDialog(draft.start, draft.end,
        dismiss = { customRange = false }, confirm = { start, end ->
            model.update(draft.copy(period = StatisticsPeriod.CUSTOM, start = start, end = end))
            customRange = false
        })
    if (projectPicker) StatisticsProjectPicker(bills, draft.name, dismiss = { projectPicker = false }) { id, name ->
        model.project(id, name); projectPicker = false
    }
    inspectedId?.let { id ->
        val bill = bills.find { it.id == id }
        if (bill != null) StatisticsItemSheet(bill, applied, dismiss = { inspectedId = null }) {
            inspectedId = null; openBill(bill)
        } else LaunchedEffect(id) { inspectedId = null }
    }
}

@Composable private fun StatisticsHeading(reset: () -> Unit) {
    Header(t(R.string.stats_title), t(R.string.stats_subtitle)) {
        TextButton(onClick = reset, modifier = Modifier.testTag("stats_reset")) { Text(t(R.string.stats_reset)) }
    }
}

@Composable private fun StatisticsFilters(
    value: StatisticsFilter, changed: Boolean, update: (StatisticsFilter) -> Unit,
    quick: (StatisticsPeriod) -> Unit, custom: () -> Unit, projects: () -> Unit, apply: () -> Unit
) {
    Surface(shape = Shape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FieldLabel(t(R.string.stats_category))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatisticsCategory.entries.forEach { category ->
                    FilterChip(value.category == category, onClick = { update(value.copy(category = category)) },
                        label = { Text(category.title()) }, modifier = Modifier.testTag("stats_category_${category.name}"))
                }
            }
            FieldLabel(t(R.string.stats_period))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatisticsPeriod.entries.filter { it != StatisticsPeriod.CUSTOM }.forEach { period ->
                    FilterChip(value.period == period, onClick = { quick(period) }, label = { Text(period.title()) },
                        modifier = Modifier.testTag("stats_period_${period.name}"))
                }
                FilterChip(value.period == StatisticsPeriod.CUSTOM, onClick = custom,
                    label = { Text(t(R.string.stats_custom)) }, modifier = Modifier.testTag("stats_custom"))
            }
            Text(value.rangeLabel(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("stats_draft_range"))
            FieldLabel(t(R.string.stats_project))
            OutlinedButton(onClick = projects, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("stats_project_picker")) {
                Icon(Icons.Outlined.Search, null, Modifier.size(20.dp))
                Text(value.name.ifBlank { t(R.string.stats_all_projects) }, Modifier.weight(1f).padding(horizontal = 10.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Outlined.ExpandMore, null)
            }
            if (value.name.isNotBlank()) Text(t(if (value.projectId == null) R.string.stats_name_match else R.string.stats_exact_project),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!value.valid) Text(t(R.string.stats_invalid_range), color = MaterialTheme.colorScheme.error)
            Button(onClick = apply, enabled = value.valid && changed, shape = RoundedCornerShape(15.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("stats_apply")) {
                Icon(Icons.Outlined.Tune, null, Modifier.size(18.dp))
                Text(t(R.string.stats_apply), Modifier.padding(start = 8.dp))
            }
            Text(t(if (changed) R.string.stats_unapplied else R.string.stats_applied), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable private fun StatisticsSummary(filter: StatisticsFilter, bills: List<Bill>) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(shape = RoundedCornerShape(26.dp), color = Ink, contentColor = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.BarChart, null, Modifier.size(20.dp), tint = Color(0xFFC6DFD2))
                    Text(t(R.string.stats_total), fontSize = 14.sp, color = Color(0xFFC6DFD2))
                }
                Text("—", fontSize = 42.sp, fontWeight = FontWeight.Bold)
                Text(filter.rangeLabel(), fontSize = 12.sp, color = Color(0xFFD5E7DC), modifier = Modifier.testTag("stats_applied_range"))
                Text("${filter.category.title()} · ${filter.name.ifBlank { t(R.string.stats_all_projects) }}",
                    fontSize = 12.sp, color = Color(0xFFD5E7DC), modifier = Modifier.testTag("stats_applied_scope"))
            }
        }
        Note(t(R.string.stats_preview_note))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatisticsCount(t(R.string.stats_bills), bills.count { it.kind == BillKind.BILL }, Modifier.weight(1f))
            StatisticsCount(t(R.string.stats_subscriptions), bills.count { it.kind == BillKind.SUBSCRIPTION }, Modifier.weight(1f))
        }
    }
}

@Composable private fun StatisticsCount(title: String, count: Int, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(q(R.plurals.item_count, count), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun StatisticsResultHeading(count: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(t(R.string.stats_project_breakdown), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(t(R.string.stats_match_count, count), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("stats_match_count"))
    }
}

@Composable private fun StatisticsEmpty(noData: Boolean) {
    EmptyState(t(if (noData) R.string.empty_title else R.string.stats_no_matches),
        t(if (noData) R.string.stats_add_first_note else R.string.stats_no_matches_note))
}

@Composable private fun StatisticsProjectRow(bill: Bill, click: () -> Unit) {
    Surface(onClick = click, shape = Shape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("stats_row_${bill.id}")) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BillIcon(bill)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(bill.name, fontWeight = FontWeight.Bold)
                Text("${bill.kind.localizedLabel} · ${bill.cycle.localizedLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(t(R.string.stats_current_amount, localizedMoney(bill.amountCents, bill.currency)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!bill.active) Text(t(R.string.inactive), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, t(R.string.stats_item_detail), Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable private fun StatisticsRangeDialog(initialStart: LocalDate, initialEnd: LocalDate, dismiss: () -> Unit, confirm: (LocalDate, LocalDate) -> Unit) {
    var start by rememberSaveable { mutableStateOf(initialStart.toString()) }
    var end by rememberSaveable { mutableStateOf(initialEnd.toString()) }
    val context = LocalContext.current
    fun pick(value: String, change: (String) -> Unit) {
        val date = LocalDate.parse(value)
        DatePickerDialog(context, { _, year, month, day -> change(LocalDate.of(year, month + 1, day).toString()) }, date.year, date.monthValue - 1, date.dayOfMonth).show()
    }
    val valid = !LocalDate.parse(start).isAfter(LocalDate.parse(end))
    AlertDialog(onDismissRequest = dismiss, title = { Text(t(R.string.stats_custom_title)) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(t(R.string.stats_inclusive_dates), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { pick(start) { start = it } }, modifier = Modifier.fillMaxWidth().testTag("stats_start_date")) { Text("${t(R.string.stats_start)} · $start") }
            OutlinedButton(onClick = { pick(end) { end = it } }, modifier = Modifier.fillMaxWidth().testTag("stats_end_date")) { Text("${t(R.string.stats_end)} · $end") }
            if (!valid) Text(t(R.string.stats_invalid_range), color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { TextButton(onClick = { confirm(LocalDate.parse(start), LocalDate.parse(end)) }, enabled = valid, modifier = Modifier.testTag("stats_confirm_range")) { Text(t(R.string.stats_use_range)) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(t(R.string.cancel)) } })
}

@Composable private fun StatisticsProjectPicker(bills: List<Bill>, initial: String, dismiss: () -> Unit, select: (String?, String) -> Unit) {
    var query by rememberSaveable { mutableStateOf(initial) }
    val suggestions = remember(bills, query) { bills.filter { query.isBlank() || it.name.contains(query.trim(), true) }.sortedBy { it.name.lowercase() } }
    ModalBottomSheet(onDismissRequest = dismiss) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.9f).imePadding().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(t(R.string.stats_choose_project), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text(t(R.string.stats_name_hint)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, t(R.string.clear_search)) } },
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("stats_name_input"))
            OutlinedButton(onClick = { select(null, "") }, modifier = Modifier.fillMaxWidth().testTag("stats_choose_all")) { Text(t(R.string.stats_all_projects)) }
            if (query.isNotBlank()) Button(onClick = { select(null, query) }, modifier = Modifier.fillMaxWidth().testTag("stats_use_typed_name")) {
                Text(t(R.string.stats_use_name, query.trim()), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(t(R.string.stats_saved_projects), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (suggestions.isEmpty()) item { Text(t(R.string.stats_no_suggestions), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(suggestions, key = { it.id }) { bill ->
                    Surface(onClick = { select(bill.id, bill.name) }, shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().testTag("stats_suggestion_${bill.id}")) {
                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            BillIcon(bill)
                            Column(Modifier.weight(1f)) {
                                Text(bill.name, fontWeight = FontWeight.SemiBold)
                                Text("${bill.kind.localizedLabel} · ${bill.cycle.localizedLabel}${if (!bill.active) " · ${t(R.string.inactive)}" else ""}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun StatisticsItemSheet(bill: Bill, filter: StatisticsFilter, dismiss: () -> Unit, openBill: () -> Unit) {
    ModalBottomSheet(onDismissRequest = dismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(t(R.string.stats_item_detail), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(bill.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(filter.rangeLabel(), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("stats_item_range"))
            Surface(shape = Shape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(R.string.stats_item_total), style = MaterialTheme.typography.labelLarge)
                    Text("—", fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    Text(t(R.string.stats_no_period_cost), style = MaterialTheme.typography.bodySmall)
                }
            }
            InfoRow(t(R.string.type_label), bill.kind.localizedLabel)
            InfoRow(t(R.string.cycle_label), bill.cycle.localizedLabel)
            InfoRow(t(R.string.stats_current_amount_label), localizedMoney(bill.amountCents, bill.currency))
            Note(t(R.string.stats_item_note))
            OutlinedButton(onClick = openBill, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("stats_open_bill")) { Text(t(R.string.stats_open_bill)) }
        }
    }
}
