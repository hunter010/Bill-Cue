@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.delivery.bill.cue.ui

import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delivery.bill.cue.AppStrings
import com.delivery.bill.cue.R
import com.delivery.bill.cue.ReminderPreferences
import com.delivery.bill.cue.data.csvRecordKey
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.t
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun reminderTimeLabel(value: String) = LocalTime.parse(value)
    .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(AppStrings.locale()))

@Composable
internal fun ReminderTimeSetting() {
    val context = LocalContext.current
    var value by remember { mutableStateOf(ReminderPreferences.get(context)) };
    var show by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { show = true }
            .testTag("default_reminder_time")
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Outlined.Schedule, null, tint = MaterialTheme.colorScheme.primary)
        Text(t(R.string.default_reminder_time), modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
        Text(reminderTimeLabel(value), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (show) {
        var reset by remember { mutableIntStateOf(0) };
        val time = if (reset > 0) LocalTime.of(9, 0) else LocalTime.parse(value)
        val state = key(reset) {
            rememberTimePickerState(
                time.hour,
                time.minute,
                DateFormat.is24HourFormat(context)
            )
        }
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text(t(R.string.default_reminder_time)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    TimeInput(state, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text(
                        t(R.string.reminder_default_scope),
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { reset++ }) { Text(t(R.string.reminder_reset_time)) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        value = "%02d:%02d".format(
                            java.util.Locale.ROOT,
                            state.hour,
                            state.minute
                        ); ReminderPreferences.set(context, value); show = false
                    },
                    modifier = Modifier.testTag("save_reminder_time")
                ) { Text(t(R.string.reminder_save_time)) }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text(t(R.string.cancel)) } })
    }
}

@Composable
internal fun RestoreDataSetting(model: BillViewModel, grouped: Boolean = false) {
    var show by rememberSaveable { mutableStateOf(false) }
    val preview by model.csvPreview.collectAsStateWithLifecycle();
    val error by model.csvError.collectAsStateWithLifecycle();
    val busy by model.csvBusy.collectAsStateWithLifecycle();
    val bills by model.bills.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            show = true; model.readCsv(uri)
        }
    }

    fun choose() {
        picker.launch(arrayOf("text/*", "application/csv", "application/octet-stream"))
    }

    val open = { show = true; model.csvPreview.value = null; model.csvError.value = null }
    if (grouped) DataSettingRow(
        t(R.string.restore_data),
        t(R.string.restore_subtitle),
        Icons.Outlined.FileUpload
    ) {
        TextButton(
            onClick = open,
            modifier = Modifier.testTag("restore_csv"),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp)
        ) { Text(t(R.string.restore_choose_csv)) }
    }
    else SettingCard(
        t(R.string.restore_data),
        t(R.string.restore_subtitle),
        Icons.Outlined.FileUpload
    ) {
        TextButton(
            onClick = open,
            modifier = Modifier.testTag("restore_csv")
        ) { Text(t(R.string.restore_choose_csv)) }
    }
    if (show) ModalBottomSheet(onDismissRequest = { if (!busy) show = false }) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(t(R.string.restore_data), style = MaterialTheme.typography.headlineSmall)
            Text(t(R.string.restore_description), style = MaterialTheme.typography.bodySmall)
            TextButton(
                onClick = { choose() },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(t(R.string.restore_choose_csv)) }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("csv_error")
                )
            }
            preview?.let { rows ->
                val seen = bills.orEmpty().map(::csvRecordKey).toMutableSet();
                val fresh = rows.filter { seen.add(csvRecordKey(it)) }
                Note(
                    t(
                        R.string.restore_preview_count,
                        fresh.size
                    ) + "\n" + t(R.string.restore_duplicates, rows.size - fresh.size)
                )
                fresh.take(4)
                    .forEach { InfoRow(it.name, localizedMoney(it.amountCents, it.currency)) }
                if (fresh.size > 4) Text(
                    t(R.string.restore_more, fresh.size - 4),
                    style = MaterialTheme.typography.bodySmall
                )
                Note(t(R.string.restore_merge_note)); Note(t(R.string.restore_reminder_note))
                Button(
                    onClick = { model.importCsv { show = false } },
                    enabled = !busy && fresh.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_csv_import")
                ) { Text(t(R.string.restore_confirm, fresh.size)) }
            } ?: Note(t(R.string.restore_csv_hint))
            TextButton(onClick = { show = false }, enabled = !busy) { Text(t(R.string.cancel)) }
        }
    }
}
