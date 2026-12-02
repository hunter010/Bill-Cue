@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.q
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.localizedLabel

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.*
import com.delivery.bill.cue.MainActivity
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.domain.*
import java.time.LocalDate
import kotlinx.coroutines.flow.filterNotNull

internal val Shape = RoundedCornerShape(20.dp)
private data class NavigationTab(val route: String, val title: String, val outline: ImageVector, val filled: ImageVector)
private fun tabs() = listOf(
    NavigationTab("home", t(R.string.nav_home), Icons.Outlined.Home, Icons.Filled.Home),
    NavigationTab("list", t(R.string.nav_all), Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Filled.ReceiptLong),
    NavigationTab("statistics", t(R.string.nav_stats), Icons.Outlined.Assessment, Icons.Filled.Assessment),
    NavigationTab("settings", t(R.string.nav_settings), Icons.Outlined.Settings, Icons.Filled.Settings)
)

@Composable
fun BillScreen(page: String, model: BillViewModel, activity: MainActivity) {
    val bills by model.bills.collectAsStateWithLifecycle()
    val expenses by model.expenses.collectAsStateWithLifecycle()
    val selectedId by model.selectedId.collectAsStateWithLifecycle()
    val unreadNotifications by activity.inboxModel.unreadCount.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val overviewScroll = androidx.compose.foundation.lazy.rememberLazyListState()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(model::export)
    }
    LaunchedEffect(model) {
        model.message.filterNotNull().collect { message ->
            model.message.value = null // Consume before suspension so navigation cannot replay a toast over the next screen.
            snackbar.showSnackbar(message)
        }
    }
    val windowInfo by produceState<WindowLayoutInfo?>(null, activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { value = it }
    }
    val fold = windowInfo?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull { it.isSeparating }
    PurchaseDialog(activity)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val rail = maxWidth >= 600.dp
        val primary = page in listOf("home", "list", "statistics", "settings")
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = { if (!rail && primary) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs().forEach { (route, title, outline, filled) -> NavigationBarItem(colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent, selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary), selected = page == route, onClick = { if (page != route) activity.primary(route) }, icon = { Icon(if (page == route) filled else outline, null) }, label = { Text(title) }) }
            } },
            floatingActionButton = { if (!wide && (page == "home" || page == "list")) ExtendedFloatingActionButton(
                modifier = Modifier.semantics { contentDescription = t(R.string.add_item) },
                onClick = { activity.edit() }, icon = { Icon(Icons.Outlined.Add, null) }, text = { Text(t(R.string.add_item), fontWeight = FontWeight.Bold) },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary
            ) }
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding).imePadding()) {
                if (rail && primary) NavigationRail(containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxHeight(), header = {
                    if (wide && (page == "home" || page == "list")) {
                        SmallFloatingActionButton(onClick = { activity.edit() }, modifier = Modifier.padding(vertical = 12.dp), containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                            Icon(Icons.Outlined.Add, t(R.string.add_item))
                        }
                    } else Icon(Icons.AutoMirrored.Outlined.ReceiptLong, t(R.string.app_name), Modifier.padding(20.dp), tint = MaterialTheme.colorScheme.primary)
                }) {
                    tabs().forEach { (route, title, outline, filled) -> NavigationRailItem(selected = page == route, onClick = { if (page != route) activity.primary(route) }, icon = { Icon(if (page == route) filled else outline, null) }, label = { Text(title) }, modifier = Modifier.padding(vertical = 2.dp)) }
                }
                val selected = bills?.find { it.id == selectedId }
                val open: (Bill) -> Unit = { model.select(it.id); if (!wide) activity.showDetail() }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (bills == null) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    else when (page) {
                        "home", "list" -> {
                            @Composable fun overview(modifier: Modifier) {
                                Overview(page, bills.orEmpty(), model, open, { activity.edit() }, { activity.primary("list") }, modifier, overviewScroll, unreadNotifications, activity::showNotifications)
                            }
                            if (wide) {
                                val density = LocalDensity.current
                                var originX by remember { mutableFloatStateOf(0f) }
                                var originY by remember { mutableFloatStateOf(0f) }
                                BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { originX = it.positionInWindow().x; originY = it.positionInWindow().y }) {
                                    val availableWidth = maxWidth
                                    val vertical = fold?.takeIf { it.orientation == FoldingFeature.Orientation.VERTICAL }
                                    val horizontal = fold?.takeIf { it.orientation == FoldingFeature.Orientation.HORIZONTAL }
                                    val hingeLeft = vertical?.let { with(density) { (it.bounds.left - originX).toDp() } }
                                    val hingeTop = horizontal?.let { with(density) { (it.bounds.top - originY).toDp() } }
                                    if (hingeTop != null && hingeTop > 160.dp && hingeTop < maxHeight - 160.dp) {
                                        Column {
                                            overview(Modifier.fillMaxWidth().height(hingeTop))
                                            Spacer(Modifier.height(with(density) { horizontal!!.bounds.height().toDp() }.coerceAtLeast(16.dp)))
                                            DetailPane(selected, model, activity, Modifier.weight(1f))
                                        }
                                    } else Row(Modifier.fillMaxSize()) {
                                        overview(if (hingeLeft != null && hingeLeft > 250.dp && hingeLeft < availableWidth - 250.dp) Modifier.width(hingeLeft).fillMaxHeight() else Modifier.weight(1f).fillMaxHeight())
                                        if (hingeLeft != null) Spacer(Modifier.width(with(density) { vertical!!.bounds.width().toDp() }.coerceAtLeast(16.dp)))
                                        else VerticalDivider(Modifier.fillMaxHeight().padding(vertical = 24.dp))
                                        DetailPane(selected, model, activity, Modifier.weight(1f).fillMaxHeight())
                                    }
                                }
                            } else overview(Modifier.fillMaxSize())
                        }
                        "editor" -> Editor(model, { activity.onBackPressedDispatcher.onBackPressed() }, { _, notify -> activity.saved(notify) })
                        "detail" -> Column {
                            BackButton { activity.onBackPressedDispatcher.onBackPressed() }
                            DetailPane(selected, model, activity, Modifier.weight(1f), missing = true)
                        }
                        "statistics" -> StatisticsScreen(bills.orEmpty(), expenses, activity.statisticsModel) { bill -> model.select(bill.id); activity.showDetail() }
                        "notifications" -> Column {
                            BackButton { activity.onBackPressedDispatcher.onBackPressed() }
                            NotificationsScreen(activity.inboxModel, bills.orEmpty()) { bill -> model.select(bill.id); activity.showDetail() }
                        }
                        "settings" -> SettingsScreen(model, { export.launch(t(R.string.file_name, LocalDate.now().toString())) })
                    }
                }
            }
        }
    }
}

