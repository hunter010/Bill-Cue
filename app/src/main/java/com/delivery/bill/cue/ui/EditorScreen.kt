@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.delivery.bill.cue.ui

import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.q
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.localizedLabel

import android.app.DatePickerDialog
import com.delivery.bill.cue.MainActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.*
import com.delivery.bill.cue.domain.*
import java.time.LocalDate

@Composable internal fun Editor(model: BillViewModel, back: () -> Unit, saved: (String, Boolean) -> Unit) {
    val draft by model.draft.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val saving by model.saving.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scroll = rememberScrollState()
    LaunchedEffect(error) { if (error != null) scroll.animateScrollTo(scroll.maxValue) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(Modifier.widthIn(max = 640.dp).fillMaxHeight().verticalScroll(scroll).padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BackButton(modifier = Modifier, contentPadding = PaddingValues(start = 0.dp, end = 12.dp), onBack = back)
        Header(if (draft.id == null) t(R.string.add_title) else t(R.string.edit_title), t(R.string.editor_subtitle))
        FieldLabel(t(R.string.type_label))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            BillKind.entries.forEachIndexed { index, kind -> SegmentedButton(selected = draft.kind == kind, onClick = { model.updateDraft(draft.copy(kind = kind)) }, shape = SegmentedButtonDefaults.itemShape(index, BillKind.entries.size)) { Text(kind.localizedLabel) } }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            IconEditor(draft.name,draft.kind,draft.iconKey,draft.iconData){key,data->model.updateDraft(model.draft.value.copy(iconKey=key,iconData=data))}
            OutlinedTextField(value = draft.name, onValueChange = { model.updateDraft(draft.copy(name = it)) }, label = { Text(t(R.string.name_label)) }, placeholder = { Text(t(R.string.name_hint)) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).testTag("editor_name"))
        }
        TextButton(onClick={(context as? MainActivity)?.showLibrary(true)}){Icon(Icons.Outlined.GridView,null);Text(t(R.string.library_choose_button),Modifier.padding(start=8.dp))}

        OutlinedTextField(value = draft.amount, onValueChange = { model.updateDraft(draft.copy(amount = it)) }, label = { Text(t(R.string.amount_label, draft.currency)) }, placeholder = { Text("0.00") }, prefix = { Text(java.util.Currency.getInstance(draft.currency).getSymbol(com.delivery.bill.cue.AppStrings.locale())) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = {
            val date = LocalDate.parse(draft.date)
            DatePickerDialog(context, { _, year, month, day -> model.updateDraft(draft.copy(date = LocalDate.of(year, month + 1, day).toString())) }, date.year, date.monthValue - 1, date.dayOfMonth).show()
        }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Icon(Icons.Outlined.CalendarMonth, null); Text(t(R.string.date_label), Modifier.padding(horizontal = 8.dp).weight(1f)); Text(draft.date)
        }
        FieldLabel(t(R.string.cycle_label))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cycle.entries.forEach { cycle -> FilterChip(selected = draft.cycle == cycle, onClick = { model.updateDraft(draft.copy(cycle = cycle)) }, label = { Text(cycle.localizedLabel) }) }
        }
        Text(t(R.string.month_end_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FieldLabel(t(R.string.reminder_label))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 1, 3, 7).forEach { days -> FilterChip(selected = draft.remindDays == days, onClick = { model.updateDraft(draft.copy(remindDays = days)) }, label = { Text(if (days == 0) t(R.string.same_day) else q(R.plurals.days_before, days)) }) }
        }
        Surface(shape = Shape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t(R.string.notify_on_save), Modifier.weight(1f), fontSize = 13.sp)
                Switch(checked = draft.reminderEnabled, onCheckedChange = { model.updateDraft(draft.copy(reminderEnabled = it)) })
            }
        }
        Text(t(R.string.item_reminder_time,draft.reminderTime),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth())
        Button(onClick = { if(draft.id==null && (model.bills.value?.size ?: 0)>=5 && (context as? MainActivity)?.let{!(it.application as com.delivery.bill.cue.BillApplication).canUseProFeatures}==true)(context as? MainActivity)?.showUnlock() else model.save(saved) }, enabled = !saving, shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 53.dp)) {
            if (saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(if (draft.id != null) t(R.string.save_changes) else if (draft.reminderEnabled) t(R.string.save_remind) else t(R.string.save_item))
        }
        Text(t(R.string.manual_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(24.dp))
    }
}
}
