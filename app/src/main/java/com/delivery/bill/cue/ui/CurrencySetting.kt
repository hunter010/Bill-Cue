@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.delivery.bill.cue.AppCurrency
import com.delivery.bill.cue.AppStrings
import com.delivery.bill.cue.R
import com.delivery.bill.cue.currencyCountries
import com.delivery.bill.cue.t

@Composable internal fun CurrencySetting() {
    val context = LocalContext.current
    val locale = AppStrings.locale()
    var chosenCountry by remember { mutableStateOf(AppCurrency.country(context)) }
    var showCurrencies by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val current = currencyCountries.first { it.country == chosenCountry }
    Surface(onClick = { query = ""; showCurrencies = true }, modifier = Modifier.fillMaxWidth().testTag("currency_setting")) {
        Row(Modifier.padding(start=8.dp,end=8.dp,top=10.dp,bottom=10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(current.flag, fontSize = 24.sp)
            Text(t(R.string.preferred_currency), Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Text(current.code, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showCurrencies) ModalBottomSheet(
        onDismissRequest = { showCurrencies = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        val filtered = remember(query, locale) { currencyCountries.filter { it.matches(query, locale) } }
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f).imePadding().padding(horizontal = 20.dp)) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text(t(R.string.currency_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, t(R.string.clear_search)) } },
                singleLine = true, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("currency_search")
            )
            Spacer(Modifier.height(12.dp))
            if (filtered.isEmpty()) Text(t(R.string.currency_no_results), Modifier.padding(16.dp))
            LazyColumn(Modifier.weight(1f).selectableGroup(), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(filtered, key = { it.country }) { item ->
                    val selected = item.country == chosenCountry
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().testTag("currency_option_${item.country}")
                                .selectable(selected = selected, role = Role.RadioButton, onClick = {
                                    AppCurrency.setCountry(context, item.country)
                                    chosenCountry = item.country
                                    showCurrencies = false
                                }).padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(item.flag, fontSize = 26.sp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${item.country} · ${item.code}", fontWeight = FontWeight.SemiBold)
                                Text(item.name(locale), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(item.symbol(locale), fontWeight = FontWeight.Medium)
                            if (selected) RadioButton(selected = true, onClick = null)
                        }
                    }
                }
            }
        }
    }
}
