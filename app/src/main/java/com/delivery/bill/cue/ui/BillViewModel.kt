package com.delivery.bill.cue.ui

import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.q
import com.delivery.bill.cue.localizedMoney
import com.delivery.bill.cue.localizedLabel

import android.app.Application
import androidx.lifecycle.*
import com.delivery.bill.cue.BillApplication
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

data class Draft(
    val id: String? = null, val name: String = "", val amount: String = "",
    val date: String = LocalDate.now().toString(), val kind: BillKind = BillKind.SUBSCRIPTION,
    val cycle: Cycle = Cycle.MONTHLY, val remindDays: Int = 3, val reminderEnabled: Boolean = true,
    val currency: String = "USD", val reminderTime: String = "09:00",
    val iconKey: String? = null, val iconData: String? = null, val templateId: String? = null
)
class BillViewModel(application: Application, private val state: SavedStateHandle) : AndroidViewModel(application) {
    private val repository = (application as BillApplication).repository
    private val db = (application as BillApplication).database
    val templates = db.templates().observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val expenses = db.expenses().observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val csvPreview = MutableStateFlow<List<com.delivery.bill.cue.data.Bill>?>(null)
    val csvError = MutableStateFlow<String?>(null)
    val csvBusy = MutableStateFlow(false)
    val bills = repository.bills.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val search = state.getStateFlow("search", "")
    val filter = state.getStateFlow("filter", "all")
    val selectedId = state.getStateFlow<String?>("selected", null)
    val error = MutableStateFlow<String?>(null)
    val message = MutableStateFlow<String?>(null)
    val saving = MutableStateFlow(false)
    private fun restoredDraft() = Draft(
        id = state["draftId"], name = state["draftName"] ?: "", amount = state["draftAmount"] ?: "",
        date = state["draftDate"] ?: LocalDate.now().toString(),
        kind = BillKind.valueOf(state["draftKind"] ?: BillKind.SUBSCRIPTION.name),
        cycle = Cycle.valueOf(state["draftCycle"] ?: Cycle.MONTHLY.name),
        remindDays = state["draftRemind"] ?: 3, reminderEnabled = state["draftNotify"] ?: true,
        currency = state["draftCurrency"] ?: com.delivery.bill.cue.AppCurrency.code(getApplication()),
        reminderTime = state["draftTime"] ?: com.delivery.bill.cue.ReminderPreferences.get(getApplication()),
        iconKey = state["draftIconKey"], iconData = state["draftIconData"], templateId = state["draftTemplate"]
    )
    val draft = MutableStateFlow(restoredDraft())
    fun select(id: String?) { state["selected"] = id }
    fun search(value: String) { state["search"] = value }
    fun filter(value: String) { state["filter"] = value }
    fun updateDraft(value: Draft) {
        draft.value = value
        state["draftTime"] = value.reminderTime; state["draftIconKey"] = value.iconKey; state["draftIconData"] = value.iconData; state["draftTemplate"] = value.templateId
        state["draftId"] = value.id; state["draftName"] = value.name; state["draftAmount"] = value.amount
        state["draftDate"] = value.date; state["draftKind"] = value.kind.name; state["draftCycle"] = value.cycle.name
        state["draftCurrency"] = value.currency
        state["draftRemind"] = value.remindDays; state["draftNotify"] = value.reminderEnabled
        error.value = null
    }
    fun beginEdit(bill: Bill?) {
        updateDraft(bill?.let { Draft(it.id, it.name, it.amountCents?.let { cents -> java.math.BigDecimal.valueOf(cents, 2).toPlainString() } ?: "",
            it.dueDate, it.kind, it.cycle, it.remindDays, it.reminderEnabled, it.currency, it.reminderTime, it.iconKey, it.iconData, it.templateId) } ?: Draft(currency = com.delivery.bill.cue.AppCurrency.code(getApplication()), reminderTime = com.delivery.bill.cue.ReminderPreferences.get(getApplication())))
    }
    fun save(onSaved: (String, Boolean) -> Unit) {
        if (saving.value) return
        if(draft.value.id==null && (bills.value?.size ?: 0)>=5 && !getApplication<BillApplication>().purchase.unlocked.value){error.value=t(R.string.purchase_limit);return}
        val value = draft.value
        val date: LocalDate
        val cents: Long?
        try {
            require(value.name.isNotBlank()) { t(R.string.error_name) }
            require(value.name.trim().length <= 80) { t(R.string.error_name_length) }
            date = runCatching { LocalDate.parse(value.date) }.getOrElse { throw IllegalArgumentException(t(R.string.error_date)) }
            cents = if (value.amount.isBlank()) null else runCatching { parseAmount(value.amount.trim()) }.getOrElse { throw IllegalArgumentException(t(R.string.error_amount)) }
        } catch (e: IllegalArgumentException) { error.value = e.message; return }
        saving.value = true
        viewModelScope.launch {
            try {
                val old = bills.value?.find { it.id == value.id }
                val dateChanged = old?.dueDate != date.toString() || old?.cycle != value.cycle
                val bill = Bill(
                    id = old?.id ?: UUID.randomUUID().toString(), name = value.name.trim(), kind = value.kind,
                    amountCents = cents, currency = old?.currency ?: value.currency, dueDate = date.toString(), cycle = value.cycle,
                    remindDays = value.remindDays, reminderEnabled = value.reminderEnabled, active = old?.active ?: true,
                    anchorDay = if (dateChanged) date.dayOfMonth else old!!.anchorDay,
                    anchorMonth = if (dateChanged) date.monthValue else old!!.anchorMonth,
                    handledDate = old?.handledDate, notifiedDate = if (dateChanged) null else old?.notifiedDate,
                    reminderTime = value.reminderTime, iconKey = value.iconKey, iconData = value.iconData, templateId = value.templateId
                )
                repository.save(bill); select(bill.id)
                message.value = t(R.string.saved)
                onSaved(bill.id, bill.reminderEnabled && bill.active)
            } catch (_: Exception) { error.value = t(R.string.save_failed) }
            finally { saving.value = false }
        }
    }
    private fun action(block: suspend () -> Unit) { viewModelScope.launch {
        try { block() } catch (_: Exception) { message.value = t(R.string.action_failed) }
    } }
    fun toggle(bill: Bill) = action { repository.toggle(bill.id); message.value = if (bill.active) t(R.string.disabled_message) else t(R.string.enabled_message) }
    fun handle(bill: Bill) = action {
        repository.handle(bill.id, bill.dueDate)
        message.value = if (bill.cycle == Cycle.ONCE) t(R.string.handled_once_message) else t(R.string.handled_message)
    }
    fun delete(bill: Bill, onDone: () -> Unit) = action { repository.delete(bill.id); select(null); onDone(); message.value = t(R.string.deleted) }
    fun deleteAll() = action { repository.deleteAll(); getApplication<BillApplication>().inboxRepository.clear(); select(null); message.value = t(R.string.all_deleted) }
    fun export(uri: android.net.Uri) = action {
        withContext(Dispatchers.IO) {
            val resolver = getApplication<BillApplication>().contentResolver
            resolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { repository.export(it) }
                ?: error(t(R.string.open_file_error))
        }
        message.value = t(R.string.exported)
    }
    fun saveTemplate(item: com.delivery.bill.cue.data.ItemTemplate, onDone: () -> Unit) = action {
        require(!item.builtin && !item.id.startsWith("builtin-") && item.name.isNotBlank() && item.name.length <= 80)
        if(!getApplication<BillApplication>().purchase.unlocked.value)throw IllegalStateException("Purchase required")
        db.templates().save(item); onDone()
    }
    fun deleteTemplate(id: String) = action { db.templates().delete(id) }
    fun useTemplate(item: com.delivery.bill.cue.data.ItemTemplate) {
        if(!item.builtin && !getApplication<BillApplication>().purchase.unlocked.value)return
        updateDraft(draft.value.copy(name=if(com.delivery.bill.cue.AppStrings.locale().language=="zh") item.nameZh else item.name,
            kind=item.kind,iconKey=item.iconKey,iconData=item.iconData,templateId=item.id))
    }
    fun readCsv(uri: android.net.Uri) {
        csvBusy.value=true;csvError.value=null;csvPreview.value=null
        viewModelScope.launch {
            try {
                csvPreview.value=withContext(Dispatchers.IO) {
                    val app=getApplication<BillApplication>()
                    val bytes=app.contentResolver.openInputStream(uri)?.use{com.delivery.bill.cue.data.readLimited(it,5*1024*1024)}?:error("file")
                    com.delivery.bill.cue.data.parseBillCsv(bytes.toString(Charsets.UTF_8),com.delivery.bill.cue.ReminderPreferences.get(app))
                }
            } catch(e:com.delivery.bill.cue.data.CsvImportException) {csvError.value=if(e.row>0)t(R.string.restore_invalid_row,e.row)else t(R.string.restore_invalid)}
            catch(_:Exception){csvError.value=t(R.string.restore_invalid)}
            finally{csvBusy.value=false}
        }
    }
    fun importCsv(onDone:()->Unit) {
        val rows=csvPreview.value?:return
        if(csvBusy.value)return
        csvBusy.value=true
        viewModelScope.launch {
            try{if(!getApplication<BillApplication>().purchase.unlocked.value && (bills.value?.size ?: 0)+rows.size>5){csvError.value=t(R.string.purchase_limit);return@launch};val (added,skipped)=repository.importCsv(rows);csvPreview.value=null;message.value=t(R.string.restore_imported,added,skipped);onDone()}
            catch(_:Exception){csvError.value=t(R.string.action_failed)}
            finally{csvBusy.value=false}
        }
    }
    fun refreshReminders() = action { repository.reschedule() }
}
