package com.agentsdeck.soascanner.ui.outbound

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentsdeck.soascanner.SoaApp
import com.agentsdeck.soascanner.data.OutboundLogEntity
import com.agentsdeck.soascanner.data.OutboundPivotRow
import com.agentsdeck.soascanner.data.OutboundSessionEntity
import com.agentsdeck.soascanner.export.OutboundExportData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OutboundRekapUiState(
    val session: OutboundSessionEntity? = null,
    val rows: List<OutboundPivotRow> = emptyList(),
    val logs: List<OutboundLogEntity> = emptyList(),
    val totalQty: Int = 0,
    val missingNames: Int = 0,
    val logCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class OutboundRekapViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SoaApp).container.outboundRepository
    private val sessionId = MutableStateFlow<Long?>(null)

    private val sessionFlow = sessionId.filterNotNull().flatMapLatest { repo.observeSession(it) }
    private val pivotFlow = sessionId.filterNotNull().flatMapLatest { repo.observePivot(it) }
    private val logsFlow = sessionId.filterNotNull().flatMapLatest { repo.observeLogs(it) }

    val uiState: StateFlow<OutboundRekapUiState> =
        combine(sessionFlow, pivotFlow, logsFlow) { session, rows, logs ->
            OutboundRekapUiState(
                session = session,
                rows = rows,
                logs = logs,
                totalQty = rows.sumOf { it.totalQty },
                missingNames = rows.count { it.namaProduk.isBlank() || it.namaProduk == "-" },
                logCount = logs.size
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OutboundRekapUiState())

    fun bind(id: Long) {
        if (sessionId.value != id) sessionId.value = id
    }

    fun setAutoLookup(enabled: Boolean) {
        val id = sessionId.value ?: return
        viewModelScope.launch { repo.setAutoLookup(id, enabled) }
    }

    fun updateSkuName(sku: String, name: String) {
        val id = sessionId.value ?: return
        viewModelScope.launch { repo.updateSkuName(id, sku, name) }
    }

    fun finish(onDone: () -> Unit) {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            repo.setStatus(id, OutboundSessionEntity.SELESAI)
            onDone()
        }
    }

    fun reopen(onDone: (Long) -> Unit) {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            repo.setStatus(id, OutboundSessionEntity.AKTIF)
            onDone(id)
        }
    }

    suspend fun buildExportData(): OutboundExportData? {
        val id = sessionId.value ?: return null
        val session = repo.getSession(id) ?: return null
        val rows = repo.getPivot(id)
        val logs = repo.getLogs(id)
        return OutboundExportData(
            judul = session.judul,
            tanggal = session.tanggalBuat,
            rows = rows,
            logs = logs
        )
    }
}
