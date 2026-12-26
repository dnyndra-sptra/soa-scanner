package com.agentsdeck.soascanner.ui.outbound

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentsdeck.soascanner.SoaApp
import com.agentsdeck.soascanner.data.OutboundSummary
import com.agentsdeck.soascanner.util.Formats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OutboundHomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SoaApp).container.outboundRepository

    val summaries: StateFlow<List<OutboundSummary>> = repo.observeSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun suggestTitle(now: Long = System.currentTimeMillis()): String = "Transfer Order " + Formats.dateTime(now)

    fun create(title: String, autoLookup: Boolean, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val judul = title.trim().ifEmpty { suggestTitle() }
            val id = repo.createSession(judul, autoLookup)
            onCreated(id)
        }
    }

    fun rename(id: Long, newName: String) {
        viewModelScope.launch { repo.renameSession(id, newName) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repo.deleteSession(id) }
    }

    fun deleteAll() {
        viewModelScope.launch { repo.clearSessions() }
    }
}
