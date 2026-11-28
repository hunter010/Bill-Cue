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
    val currency: String = "USD"
)
class BillViewModel(application: Application, private val state: SavedStateHandle) : AndroidViewModel(application) {
    private val repository = (application as BillApplication).repository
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
        currency = state["draftCurrency"] ?: com.delivery.bill.cue.AppCurrency.code(getApplication())
    )
    val draft = MutableStateFlow(restoredDraft())
    fun select(id: String?) { state["selected"] = id }
    fun search(value: String) { state["search"] = value }
    fun filter(value: String) { state["filter"] = value }
    fun updateDraft(value: Draft) {
        draft.value = value
        state["draftId"] = value.id; state["draftName"] = value.name; state["draftAmount"] = value.amount
        state["draftDate"] = value.date; state["draftKind"] = value.kind.name; state["draftCycle"] = value.cycle.name
        state["draftCurrency"] = value.currency
        state["draftRemind"] = value.remindDays; state["draftNotify"] = value.reminderEnabled
        error.value = null
    }
    fun beginEdit(bill: Bill?) {
        updateDraft(bill?.let { Draft(it.id, it.name, it.amountCents?.let { cents -> java.math.BigDecimal.valueOf(cents, 2).toPlainString() } ?: "",
            it.dueDate, it.kind, it.cycle, it.remindDays, it.reminderEnabled, it.currency) } ?: Draft(currency = com.delivery.bill.cue.AppCurrency.code(getApplication())))
    }
    fun save(onSaved: (String, Boolean) -> Unit) {
        if (saving.value) return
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
                    handledDate = old?.handledDate, notifiedDate = if (dateChanged) null else old?.notifiedDate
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
        repository.handle(bill.id)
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
    fun refreshReminders() = action { repository.reschedule() }
}
