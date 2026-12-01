@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delivery.bill.cue.*
import com.delivery.bill.cue.R
import com.delivery.bill.cue.data.*
import com.delivery.bill.cue.domain.*
import java.time.LocalDate
import java.time.YearMonth

private fun StatisticsCategory.title()=t(when(this){StatisticsCategory.ALL->R.string.nav_all;StatisticsCategory.BILLS->R.string.stats_bills;StatisticsCategory.SUBSCRIPTIONS->R.string.stats_subscriptions;StatisticsCategory.INACTIVE->R.string.inactive})
private fun StatisticsPeriod.title()=t(when(this){StatisticsPeriod.THREE_WEEKS->R.string.stats_three_weeks;StatisticsPeriod.THREE_MONTHS->R.string.stats_three_months;StatisticsPeriod.SIX_MONTHS->R.string.stats_six_months;StatisticsPeriod.ONE_YEAR->R.string.stats_one_year;StatisticsPeriod.THREE_YEARS->R.string.stats_three_years;StatisticsPeriod.CUSTOM->R.string.stats_custom})
private fun StatisticsFilter.rangeLabel()="$start — $end"
private fun List<ExpenseRecord>.totals()=filter{it.amountCents!=null}.groupBy{it.currency}.mapValues{(_,rows)->rows.sumOf{it.amountCents!!}}

@Composable internal fun StatisticsScreen(bills:List<Bill>,records:List<ExpenseRecord>,model:StatisticsViewModel,openBill:(Bill)->Unit){
    val draft by model.draft.collectAsStateWithLifecycle();val applied by model.applied.collectAsStateWithLifecycle()
    var custom by rememberSaveable{mutableStateOf(false)};var inspected by rememberSaveable{mutableStateOf<String?>(null)}
    val current=bills.associateBy{it.id}
    val historical=records.distinctBy{it.billId}.filter{it.billId !in current}.map{Bill(it.billId,it.name,it.kind,null,it.currency,it.periodDate,Cycle.ONCE,active=false,reminderEnabled=false,anchorDay=1,anchorMonth=1)}
    val projects=(bills+historical).sortedBy{it.name.lowercase()}
    val matched=projects.filter{applied.matches(it.id,it.name,it.kind,it.active)}
    val selectedRecords=records.filter { r ->
        val date=LocalDate.parse(r.periodDate)
        !date.isBefore(applied.start)&&!date.isAfter(applied.end)&&applied.matches(r.billId,current[r.billId]?.name?:r.name,r.kind,current[r.billId]?.active?:false)
    }
    val controls:@Composable ()->Unit={StatisticsControls(draft,projects,draft!=applied,model::update,model::quickRange,{custom=true},model::project,model::apply)}
    val heading:@Composable ()->Unit={Header(t(R.string.stats_title),t(R.string.stats_subtitle)){TextButton(onClick=model::reset){Text(t(R.string.stats_reset))}}}
    BoxWithConstraints(Modifier.fillMaxSize()){
        if(maxWidth>=840.dp)Row(Modifier.fillMaxSize()){
            Column(Modifier.width(340.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){heading();controls()}
            VerticalDivider(Modifier.fillMaxHeight())
            StatsResults(Modifier.weight(1f),applied,matched,selectedRecords,{inspected=it})
        }else LazyColumn(Modifier.fillMaxSize().testTag("stats_list"),contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
            item{heading()};item{controls()};item{StatsSummary(applied,selectedRecords)};item{MonthlyBreakdown(selectedRecords)}
            item{Text(t(R.string.stats_project_breakdown),style=MaterialTheme.typography.titleMedium)}
            if(matched.isEmpty())item{Note(t(R.string.stats_no_matches_note))}
            items(matched,key={it.id}){bill->StatsProject(bill,selectedRecords.filter{it.billId==bill.id}){inspected=bill.id}}
        }
    }
    if(custom)StatisticsRangeDialog(draft.start,draft.end,{custom=false}){start,end->model.update(draft.copy(period=StatisticsPeriod.CUSTOM,start=start,end=end));custom=false}
    inspected?.let{id->projects.find{it.id==id}?.let{bill->val rows=selectedRecords.filter{it.billId==id};ModalBottomSheet(onDismissRequest={inspected=null}){
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Header(bill.name,t(R.string.stats_history_title));Text(applied.rangeLabel(),style=MaterialTheme.typography.bodySmall)
            CurrencyTotals(rows.totals());if(rows.isEmpty())Note(t(R.string.stats_no_records))
            rows.sortedByDescending{it.periodDate}.forEach{r->Surface(shape=Shape,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){Column(Modifier.fillMaxWidth().padding(16.dp)){InfoRow(r.periodDate,localizedMoney(r.amountCents,r.currency));Text(t(R.string.stats_recorded_on,java.time.Instant.ofEpochMilli(r.recordedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()),style=MaterialTheme.typography.bodySmall)}}}
            if(id in current)OutlinedButton(onClick={inspected=null;openBill(current.getValue(id))},modifier=Modifier.fillMaxWidth()){Text(t(R.string.stats_open_bill))}
        }
    }}}
}
@Composable private fun StatisticsControls(value:StatisticsFilter,projects:List<Bill>,changed:Boolean,update:(StatisticsFilter)->Unit,quick:(StatisticsPeriod)->Unit,custom:()->Unit,project:(String?,String)->Unit,apply:()->Unit){
    Surface(shape=Shape,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){
        Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
            StatsDropdown(t(R.string.stats_category),value.category.title(),"stats_category",StatisticsCategory.entries.map{it.name to it.title()}){key->update(value.copy(category=StatisticsCategory.valueOf(key)))}
            StatsDropdown(t(R.string.stats_period),value.period.title(),"stats_period",StatisticsPeriod.entries.map{it.name to it.title()}){key->val p=StatisticsPeriod.valueOf(key);if(p==StatisticsPeriod.CUSTOM)custom()else quick(p)}
            StatsDropdown(t(R.string.stats_project),value.name.ifBlank{t(R.string.stats_all_projects)},"stats_project",listOf("" to t(R.string.stats_all_projects))+projects.map{it.id to "${it.name}${if(!it.active) " · ${t(R.string.inactive)}" else ""}"}){id->val item=projects.find{it.id==id};project(item?.id,item?.name?:"")}
            TextButton(onClick=custom,modifier=Modifier.testTag("stats_custom")){Text(value.rangeLabel())}
            Button(onClick=apply,enabled=value.valid,modifier=Modifier.fillMaxWidth().testTag("stats_apply")){Text(t(R.string.stats_apply))}
            Text(t(if(changed)R.string.stats_unapplied else R.string.stats_applied),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable private fun StatsDropdown(label:String,value:String,tag:String,options:List<Pair<String,String>>,select:(String)->Unit){
    var expanded by remember{mutableStateOf(false)}
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        Text(label,Modifier.width(70.dp),fontSize=12.sp,fontWeight=FontWeight.SemiBold)
        Box(Modifier.weight(1f)){
            OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth().heightIn(min=50.dp).testTag(tag),shape=RoundedCornerShape(14.dp),contentPadding=PaddingValues(horizontal=12.dp)){
                Text(value,Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=13.sp);Icon(Icons.Outlined.ExpandMore,null,Modifier.size(18.dp))
            }
            DropdownMenu(expanded,onDismissRequest={expanded=false},modifier=Modifier.heightIn(max=390.dp)){options.forEach{(id,title)->DropdownMenuItem(text={Text(title)},onClick={expanded=false;select(id)},modifier=Modifier.testTag("${tag}_$id"))}}
        }
    }
}
@Composable private fun StatsResults(modifier:Modifier,filter:StatisticsFilter,projects:List<Bill>,records:List<ExpenseRecord>,select:(String)->Unit){
    LazyColumn(modifier.fillMaxHeight(),contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
        item{StatsSummary(filter,records)};item{MonthlyBreakdown(records)};item{Text(t(R.string.stats_project_breakdown),style=MaterialTheme.typography.titleMedium)}
        if(projects.isEmpty())item{Note(t(R.string.stats_no_matches_note))}
        items(projects,key={it.id}){bill->StatsProject(bill,records.filter{it.billId==bill.id}){select(bill.id)}}
    }
}
@Composable private fun StatsSummary(filter:StatisticsFilter,records:List<ExpenseRecord>){Column(verticalArrangement=Arrangement.spacedBy(14.dp)){
    Surface(shape=RoundedCornerShape(26.dp),color=Ink,contentColor=Color.White){Column(Modifier.fillMaxWidth().padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text(t(R.string.stats_recorded_total),fontSize=14.sp);CurrencyTotals(records.totals());Text(filter.rangeLabel(),fontSize=12.sp)
        Text("${filter.category.title()} · ${filter.name.ifBlank{t(R.string.stats_all_projects)}}",fontSize=12.sp)
    }}
    Note(t(R.string.stats_records_note));if(records.isEmpty())Text(t(R.string.stats_no_records),style=MaterialTheme.typography.bodySmall)
    val unknown=records.count{it.amountCents==null};if(unknown>0)Note(t(R.string.stats_unknown_amounts,unknown))
}}
@Composable private fun CurrencyTotals(totals:Map<String,Long>){if(totals.isEmpty())Text("—",style=MaterialTheme.typography.headlineLarge)else totals.toSortedMap().forEach{(currency,value)->Text("$currency  ${localizedMoney(value,currency)}",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)}}
@Composable private fun StatsProject(bill:Bill,rows:List<ExpenseRecord>,click:()->Unit){Surface(onClick=click,shape=Shape,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.fillMaxWidth().testTag("stats_item_${bill.id}")){
    Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        BillIcon(bill);Column(Modifier.weight(1f)){Text(bill.name,fontWeight=FontWeight.SemiBold);Text(t(R.string.stats_current_amount,localizedMoney(bill.amountCents,bill.currency)),style=MaterialTheme.typography.bodySmall);rows.totals().toSortedMap().forEach{(currency,value)->Text("$currency  ${localizedMoney(value,currency)}",fontWeight=FontWeight.Bold)};if(rows.isEmpty())Text("—")}
    }
}}
@Composable private fun MonthlyBreakdown(rows:List<ExpenseRecord>){
    val groups=rows.filter{it.amountCents!=null}.groupBy{it.currency}
    if(groups.isNotEmpty())Surface(shape=Shape,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text(t(R.string.stats_monthly_breakdown),fontWeight=FontWeight.Bold)
        groups.toSortedMap().forEach{(currency,records)->val monthly=records.groupBy{YearMonth.from(LocalDate.parse(it.periodDate))}.mapValues{(_,values)->values.sumOf{it.amountCents!!}}.toSortedMap();val max=monthly.values.maxOrNull()?.coerceAtLeast(1)?:1
            monthly.forEach{(month,total)->Column{InfoRow("$month · $currency",localizedMoney(total,currency));LinearProgressIndicator(progress={total.toFloat()/max},modifier=Modifier.fillMaxWidth())}}
        }
    }}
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
