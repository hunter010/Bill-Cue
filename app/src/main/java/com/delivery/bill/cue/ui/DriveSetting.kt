@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delivery.bill.cue.*
import com.delivery.bill.cue.R
import com.delivery.bill.cue.PurchaseConfig
import com.delivery.bill.cue.data.SyncSelection
import java.text.DateFormat
import java.util.Date

@Composable internal fun DriveSetting(model:DriveViewModel,authorize:(DriveAction)->Unit){
    val state by model.state.collectAsStateWithLifecycle();val context=LocalContext.current;val activity=androidx.activity.compose.LocalActivity.current as? MainActivity
    var selection by remember { mutableStateOf(SyncSelection.read(context)) };var choose by rememberSaveable{mutableStateOf(false)}
    var manage by rememberSaveable{mutableStateOf(false)};var disconnect by rememberSaveable{mutableStateOf(false)}
    LaunchedEffect(model){model.refreshLocalStatus();model.restored.collect{manage=false;activity?.recreate()}}
    val status=t(when{state.busy->R.string.drive_syncing;!state.connected->R.string.drive_not_connected;state.dirty&&state.lastSync>0->R.string.drive_local_changes;state.lastSync>0->R.string.drive_up_to_date;else->R.string.drive_not_synced})
    val unlocked = if(PurchaseConfig.ENABLED) (activity?.purchase?.unlocked ?: return).collectAsStateWithLifecycle().value else true
    SettingCard(t(R.string.drive_title),t(R.string.drive_subtitle),Icons.Outlined.CloudSync){
        if(!unlocked)Text(t(R.string.purchase_locked),color=MaterialTheme.colorScheme.error)
        Text(status,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
        state.email?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
        if(state.lastSync>0)Text(t(R.string.drive_last_sync,DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT,AppStrings.locale()).format(Date(state.lastSync))),style=MaterialTheme.typography.bodySmall)
        if(state.busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let{Text(it,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall,modifier=Modifier.testTag("drive_error"))}
        Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){
            TextButton(onClick={if(unlocked)authorize(if(state.connected)DriveAction.SYNC else DriveAction.CONNECT) else activity?.showUnlock()},enabled=!state.busy,modifier=Modifier.testTag("drive_connect_sync")){Text(t(if(state.connected)R.string.drive_sync_now else R.string.drive_connect))}
            if(state.connected)TextButton(onClick={manage=true},enabled=!state.busy){Text(t(R.string.drive_manage))}
        }
        TextButton(onClick={choose=true},modifier=Modifier.testTag("drive_select_data")){Text(t(R.string.drive_choose_content))}
        Text(t(R.string.drive_real_scope),style=MaterialTheme.typography.bodySmall)
    }
    if(choose)AlertDialog(onDismissRequest={choose=false},title={Text(t(R.string.drive_choose_content))},text={Column {
        listOf(
            Triple(R.string.drive_sync_bills,selection.bills,{v:Boolean->selection=selection.copy(bills=v)}),
            Triple(R.string.drive_sync_templates,selection.templates,{v:Boolean->selection=selection.copy(templates=v)}),
            Triple(R.string.drive_sync_icons,selection.icons,{v:Boolean->selection=selection.copy(icons=v)}),
            Triple(R.string.drive_sync_preferences,selection.preferences,{v:Boolean->selection=selection.copy(preferences=v)}),
            Triple(R.string.drive_sync_notifications,selection.notifications,{v:Boolean->selection=selection.copy(notifications=v)})
        ).forEach{(label,checked,update)->Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Checkbox(checked,onCheckedChange={update(it)});Text(t(label))}}
    }},confirmButton={TextButton(onClick={selection.save(activity ?: return@TextButton);model.refreshLocalStatus();choose=false}){Text(t(R.string.save_changes))}},dismissButton={TextButton(onClick={selection=SyncSelection.read(activity ?: return@TextButton);choose=false}){Text(t(R.string.cancel))}})
    if(manage)AlertDialog(onDismissRequest={manage=false},title={Text(t(R.string.drive_title))},text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        state.email?.let{Text(it)};Text(status);Note(t(R.string.drive_sync_scope))
        OutlinedButton(onClick={manage=false;authorize(DriveAction.RESTORE)},enabled=!state.busy,modifier=Modifier.fillMaxWidth()){Text(t(R.string.drive_restore))}
        TextButton(onClick={manage=false;disconnect=true},enabled=!state.busy){Text(t(R.string.drive_disconnect),color=MaterialTheme.colorScheme.error)}
    }},confirmButton={TextButton(onClick={manage=false}){Text(t(R.string.inbox_close))}})
    if(disconnect)AlertDialog(onDismissRequest={disconnect=false},title={Text(t(R.string.drive_disconnect_title))},text={Text(t(R.string.drive_disconnect_note))},confirmButton={TextButton(onClick={disconnect=false;activity?.disconnectDrive()}){Text(t(R.string.drive_disconnect))}},dismissButton={TextButton(onClick={disconnect=false}){Text(t(R.string.cancel))}})
    state.conflict?.let{remote->AlertDialog(onDismissRequest=model::dismissPending,title={Text(t(R.string.drive_conflict_title))},text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text(t(R.string.drive_conflict_body));Text(t(R.string.drive_cloud_summary,remote.snapshot.data.bills.size,remote.snapshot.data.templates.size,remote.snapshot.data.expenses.size));TextButton(onClick=model::reviewCloud){Text(t(R.string.drive_use_cloud))}}},confirmButton={TextButton(onClick=model::keepDevice){Text(t(R.string.drive_keep_device))}},dismissButton={TextButton(onClick=model::dismissPending){Text(t(R.string.cancel))}})}
    state.restore?.let{remote->AlertDialog(onDismissRequest=model::dismissPending,title={Text(t(R.string.drive_restore))},text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text(t(R.string.drive_cloud_summary,remote.snapshot.data.bills.size,remote.snapshot.data.templates.size,remote.snapshot.data.expenses.size));Note(t(R.string.drive_restore_warning))}},confirmButton={TextButton(onClick=model::confirmRestore){Text(t(R.string.drive_restore_confirm))}},dismissButton={TextButton(onClick=model::dismissPending){Text(t(R.string.cancel))}})}
    if(state.copies.isNotEmpty())AlertDialog(onDismissRequest=model::dismissPending,title={Text(t(R.string.drive_conflict_title))},text={androidx.compose.foundation.lazy.LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){
        item{Text(t(R.string.drive_multiple_backups))}
        items(state.copies.size){index->val copy=state.copies[index];TextButton(onClick={model.chooseCloudCopy(copy.id)}){Text(t(R.string.drive_review_copy,copy.modifiedAt.ifBlank{copy.id.takeLast(8)}))}}
    }},confirmButton={TextButton(onClick=model::dismissPending){Text(t(R.string.cancel))}})
}
