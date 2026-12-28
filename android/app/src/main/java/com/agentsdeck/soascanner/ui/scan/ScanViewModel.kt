package com.agentsdeck.soascanner.ui.scan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentsdeck.soascanner.SoaApp
import com.agentsdeck.soascanner.data.InputMode
import com.agentsdeck.soascanner.data.ScanLogEntity
import com.agentsdeck.soascanner.data.ScanResult
import com.agentsdeck.soascanner.data.SessionEntity
import com.agentsdeck.soascanner.data.TransferItemEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ScanUiState(
    val session: SessionEntity? = null,
    val items: List<TransferItemEntity> = emptyList(),
    val logs: List<ScanLogEntity> = emptyList(),
    val pas: Int = 0,
    val kurang: Int = 0,
    val lebih: Int = 0,
    val belum: Int = 0,
    val total: Int = 0,
    val unknownLogs: Int = 0
) {
    val lastLog: ScanLogEntity? get() = logs.firstOrNull()
    val lastItem: TransferItemEntity?
        get() = lastLog?.transferItemId?.let { id -> items.firstOrNull { it.id == id } }
    val percent: Int get() = if (total > 0) ((pas * 100f) / total + 0.5f).toInt() else 0
}

sealed interface ScanEvent {
    data class Feedback(val result: ScanResult) : ScanEvent
    data class Message(val text: String) : ScanEvent
    data class Announce(val text: String) : ScanEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScanViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SoaApp).container.repository
    private val sessionId = MutableStateFlow<Long?>(null)
    private val mutex = Mutex()

    private val sessionFlow = sessionId.filterNotNull().flatMapLatest { repo.observeSession(it) }
    private val itemsFlow = sessionId.filterNotNull().flatMapLatest { repo.observeItems(it) }
    private val logsFlow = sessionId.filterNotNull().flatMapLatest { repo.observeLogs(it) }

    val uiState: StateFlow<ScanUiState> = combine(sessionFlow, itemsFlow, logsFlow) { session, items, logs ->
        ScanUiState(
            session = session,
            items = items,
            logs = logs,
            pas = items.count { it.targetQty > 0 && it.scannedQty == it.targetQty },
            kurang = items.count { it.scannedQty > 0 && it.scannedQty < it.targetQty },
            lebih = items.count { it.scannedQty > it.targetQty },
            belum = items.count { it.scannedQty == 0 },
            total = items.size,
            unknownLogs = logs.count { it.transferItemId == null }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScanUiState())

    private val _events = MutableSharedFlow<ScanEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<ScanEvent> = _events.asSharedFlow()

    fun bind(id: Long) {
        if (sessionId.value != id) sessionId.value = id
    }

    fun onBarcode(raw: String) {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            mutex.withLock {
                val session = repo.getSession(id) ?: return@withLock
                if (session.status != SessionEntity.AKTIF) return@withLock
                val result = repo.recordScan(id, raw)
                _events.emit(ScanEvent.Feedback(result))
                val summary = repo.scanAnnouncement(id)
                _events.emit(ScanEvent.Announce(summary.text()))
            }
        }
    }

    fun addManual(itemId: Long, delta: Int, mode: InputMode, detail: String?) {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            mutex.withLock {
                val result = repo.addManualQty(id, itemId, delta, mode, detail)
                if (result != null) _events.emit(ScanEvent.Feedback(result))
            }
        }
    }

    fun undo() {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            mutex.withLock {
                val deleted = repo.undoLatest(id)
                if (deleted == null) {
                    _events.emit(ScanEvent.Message("Belum ada scan untuk dibatalkan."))
                } else {
                    _events.emit(ScanEvent.Message("Dibatalkan: ${deleted.productName} (-${deleted.log.deltaQty})"))
                }
            }
        }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch {
            mutex.withLock {
                val deleted = repo.deleteLog(logId)
                if (deleted != null) {
                    _events.emit(ScanEvent.Message("Dihapus: ${deleted.productName} (-${deleted.log.deltaQty})"))
                }
            }
        }
    }
}
