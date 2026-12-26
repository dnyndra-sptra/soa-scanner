package com.agentsdeck.soascanner.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentsdeck.soascanner.SoaApp
import com.agentsdeck.soascanner.data.SessionSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SoaApp).container.repository

    val summaries: StateFlow<List<SessionSummary>> = repo.observeSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun rename(sessionId: Long, newName: String) {
        viewModelScope.launch { repo.renameSession(sessionId, newName) }
    }

    fun delete(sessionId: Long) {
        viewModelScope.launch { repo.deleteSession(sessionId) }
    }

    fun deleteAll() {
        viewModelScope.launch { repo.deleteAllSessions() }
    }
}
