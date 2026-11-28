package com.delivery.bill.cue.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.delivery.bill.cue.BillApplication
import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class InboxViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as BillApplication).inboxRepository
    val notifications = repository.notifications.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val unreadCount = notifications.map { entries -> entries.orEmpty().count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val error = MutableStateFlow<String?>(null)
    private fun action(block: suspend () -> Unit) { viewModelScope.launch {
        try { block(); error.value = null }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { error.value = t(R.string.action_failed) }
    } }
    fun read(id: String) = action { repository.markRead(id) }
    fun delete(id: String) = action { repository.delete(id) }
    fun clear() = action { repository.clear() }
}
