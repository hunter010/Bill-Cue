@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.delivery.bill.cue.AppAppearance
import com.delivery.bill.cue.MainActivity
import com.delivery.bill.cue.R
import com.delivery.bill.cue.t

@Composable internal fun AppearanceSetting() {
    val context = LocalContext.current
    val selectedMode = AppAppearance.preference(context)
    var showModes by rememberSaveable { mutableStateOf(false) }
    val dark = isSystemInDarkTheme()
    val currentIcon = if (dark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode
    val currentLabel = t(if (dark) R.string.display_dark else R.string.display_light)
    Surface(onClick = { showModes = true }, modifier = Modifier.fillMaxWidth().testTag("display_mode_setting")) {
        Row(Modifier.padding(start=10.dp,end=8.dp,top=10.dp,bottom=10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(currentIcon, null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
//            Spacer(Modifier.width(1.dp))
            Text(t(R.string.display_mode), Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Text(currentLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showModes) ModalBottomSheet(
        onDismissRequest = { showModes = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).selectableGroup()) {
            Text(t(R.string.display_mode), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
            listOf("system", "light", "dark").forEach { mode ->
                val selected = mode == selectedMode
                val label = t(when (mode) {
                    "light" -> R.string.display_light
                    "dark" -> R.string.display_dark
                    else -> R.string.language_automatic
                })
                val icon = when (mode) {
                    "light" -> Icons.Outlined.LightMode
                    "dark" -> Icons.Outlined.DarkMode
                    else -> Icons.Outlined.BrightnessAuto
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("display_mode_$mode")
                            .selectable(selected = selected, role = Role.RadioButton, onClick = {
                                showModes = false
                                if (mode != selectedMode) {
                                    AppAppearance.set(context, mode)
                                    (context as? MainActivity)?.recreate()
                                }
                            }).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(icon, null, Modifier.size(26.dp))
                        Text(label, Modifier.weight(1f), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        if (selected) RadioButton(selected = true, onClick = null)
                    }
                }
            }
        }
    }
}
