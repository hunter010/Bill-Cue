@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.q
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.localizedLabel

import com.delivery.bill.cue.MainActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.*
import androidx.window.layout.*
import com.delivery.bill.cue.domain.*
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri

@Composable internal fun SettingsScreen(model: BillViewModel, export: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val enabled = notificationEnabled()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Header(t(R.string.nav_settings), t(R.string.settings_subtitle))
        (context as? MainActivity)?.let { PurchaseCard(it) }
        FieldLabel(t(R.string.reminders))
        Surface(shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.fillMaxWidth()) {
            Column {
                if(!enabled) {
                    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.NotificationsNone,null,tint=MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text(t(R.string.notifications),style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.SemiBold)
                            Text(t(R.string.notifications_off),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick={(context as? MainActivity)?.let{it::requestNotificationPermission}},modifier=Modifier.testTag("enable_notifications")){Text(t(R.string.enable_notifications))}
                    }
                    HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                }
                ReminderTimeSetting()
            }
        }
        FieldLabel(t(R.string.general))
        Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
            Column {
                LanguageSetting()
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CurrencySetting()
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                AppearanceSetting()
            }
        }
        Surface(onClick={
            val packageName=context.packageName.removeSuffix(".qa")
            val market=Intent(Intent.ACTION_VIEW,Uri.parse("market://details?id=$packageName&showAllReviews=true")).setPackage("com.android.vending")
            try{context.startActivity(market)}catch(_:ActivityNotFoundException){
                context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id=$packageName&showAllReviews=true")))
            }
        },shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.fillMaxWidth().testTag("rate_us")){
            Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Icon(Icons.Outlined.StarOutline,null,tint=MaterialTheme.colorScheme.primary)
                Text(t(R.string.rate_us),Modifier.weight(1f),fontWeight=FontWeight.Medium)
                Icon(Icons.Outlined.KeyboardArrowRight,null,tint=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        FieldLabel(t(R.string.library_settings_group))
        SettingCard(t(R.string.library_title),t(R.string.library_settings_note),Icons.Outlined.GridView) {
            TextButton(onClick={(context as? MainActivity)?.showLibrary()},modifier=Modifier.testTag("manage_library")){Text(t(R.string.library_manage))}
        }
        FieldLabel(t(R.string.data_group))
        (context as? MainActivity)?.let { DriveSetting(it.driveModel,it::requestDrive) }
        Surface(shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.fillMaxWidth()) {
            Column {
                DataSettingRow(t(R.string.export_data),t(R.string.export_note),Icons.Outlined.FileDownload) {
                    SettingsActionButton(onClick=export,modifier=Modifier.testTag("export_csv")){Text(t(R.string.export_csv))}
                }
                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                RestoreDataSetting(model,grouped=true)
                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                DataSettingRow(t(R.string.delete_local),t(R.string.delete_local_note),Icons.Outlined.DeleteOutline) {
                    SettingsActionButton(onClick={confirmDelete=true}){Text(t(R.string.delete_all),color=MaterialTheme.colorScheme.error)}
                }
                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                DataSettingRow(t(R.string.no_bank),t(R.string.local_data_note),Icons.Outlined.Lock)
            }
        }
        FieldLabel(t(R.string.privacy_group))
        Surface(shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.fillMaxWidth()){
            Column{
                SettingsNavigationRow(t(R.string.privacy_policy),t(R.string.privacy_policy_note),Icons.Outlined.PrivacyTip,Modifier.testTag("privacy_policy")){
                    uriHandler.openUri("https://docs.google.com/document/d/e/2PACX-1vRbrEQ657oiTFtjiCGP57voNvHzKq_dkXKq7Unbfbu3FYSdHj8MmUY4NLC1zN8b6NlFws6npXyBQ5VM/pub")
                }
                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                SettingsNavigationRow(t(R.string.about_bill_cue),t(R.string.about_bill_cue_note),Icons.Outlined.Info,Modifier.testTag("about_bill_cue")){showAbout=true}
            }
        }
    }
    if(showAbout)AlertDialog(onDismissRequest={showAbout=false},title={Text(t(R.string.about_bill_cue))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(t(R.string.home_subtitle));Text(t(R.string.version_label));Text(t(R.string.about_developer))}},confirmButton={TextButton(onClick={showAbout=false}){Text(t(R.string.inbox_close))}})
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text(t(R.string.delete_all_title)) }, text = { Text(t(R.string.delete_all_body)) }, confirmButton = { TextButton(onClick = { confirmDelete = false; model.deleteAll() }) { Text(t(R.string.confirm_delete), color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(t(R.string.cancel)) } })
}
@Composable internal fun SettingsActionButton(onClick:()->Unit,modifier:Modifier=Modifier,content:@Composable RowScope.()->Unit){
    FilledTonalButton(onClick=onClick,modifier=modifier,shape=RoundedCornerShape(50),contentPadding=PaddingValues(horizontal=12.dp,vertical=4.dp),content=content)
}
@Composable private fun SettingsNavigationRow(title:String,subtitle:String,icon:ImageVector,modifier:Modifier=Modifier,onClick:()->Unit){
    Surface(onClick=onClick,modifier=modifier.fillMaxWidth()){
        Row(Modifier.padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Icon(icon,null,tint=MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(title,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.SemiBold)
                Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.KeyboardArrowRight,null,tint=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable internal fun DataSettingRow(title:String,subtitle:String,icon:ImageVector,action:(@Composable ()->Unit)?=null){
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Icon(icon,null,tint=MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Text(title,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.SemiBold)
            Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action?.invoke()
    }
}
@Composable internal fun SettingCard(title: String, subtitle: String, icon: ImageVector, action: (@Composable () -> Unit)? = null) {
    Surface(shape = Shape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(17.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 2.dp))
            Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                action?.invoke()
            }
        }
    }
}

@Composable private fun LanguageSetting() {
    val context = LocalContext.current
    val chosenLanguage = com.delivery.bill.cue.AppLanguage.preference(context)
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    val options = listOf("system" to t(R.string.language_automatic), "en" to "English", "zh" to "简体中文")
    val effectiveLanguage = if (chosenLanguage == "system")
        android.content.res.Resources.getSystem().configuration.locales[0].language else chosenLanguage
    val currentLabel = if (effectiveLanguage == "zh") "简体中文" else "English"
    val currentFlag = if (effectiveLanguage == "zh") "🇨🇳" else "🇺🇸"
    Surface(
        onClick = { showLanguages = true },
        modifier = Modifier.fillMaxWidth().testTag("language_setting")
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(currentFlag, fontSize = 24.sp)
            Text(t(R.string.app_language), Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Text(currentLabel, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            Icon(Icons.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showLanguages) ModalBottomSheet(
        onDismissRequest = { showLanguages = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).selectableGroup()) {
            Text(t(R.string.app_language), fontSize = 22.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp))
            options.forEach { (code, label) ->
                val selected = code == chosenLanguage
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("language_option_$code")
                            .selectable(selected = selected, role = Role.RadioButton, onClick = {
                                showLanguages = false
                                if (code != chosenLanguage) {
                                    com.delivery.bill.cue.AppLanguage.set(context, code)
                                    (context as? MainActivity)?.recreate()
                                }
                            }).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (code == "system") Icon(Icons.Outlined.Language, null, Modifier.size(26.dp))
                        else Text(if (code == "en") "🇺🇸" else "🇨🇳", fontSize = 24.sp)
                        Text(label, Modifier.weight(1f), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        if (selected) RadioButton(selected = true, onClick = null)
                        else Spacer(Modifier.size(48.dp))
                    }
                }
            }
        }
    }
}
