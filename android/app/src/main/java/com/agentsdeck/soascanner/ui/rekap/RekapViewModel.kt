package com.agentsdeck.soascanner.ui.rekap

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentsdeck.soascanner.SoaApp
import com.agentsdeck.soascanner.data.InputMode
import com.agentsdeck.soascanner.data.ScanLogEntity
import com.agentsdeck.soascanner.data.SessionEntity
import com.agentsdeck.soascanner.data.TransferItemEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RekapFilter(val label: String) {
    SEMUA("Semua"),
    BELUM("Belum"),
    KURANG("Kurang"),
    LEBIH("Lebih"),
    PAS("Pas"),
    TDK("Tidak di List")
}

data class RekapUiState(
    val session: SessionEntity? = null,
    val items: List<TransferItemEntity> = emptyList(),
    val filtered: List<TransferItemEntity> = emptyList(),
    val logs: List<ScanLogEntity> = emptyList(),
    val unknownLogs: List<ScanLogEntity> = emptyList(),
    val filter: RekapFilter = RekapFilter.SEMUA,
    val total: Int = 0,
    val pas: Int = 0,
    val kurang: Int = 0,
    val lebih: Int = 0,
    val belum: Int = 0,
    val unknownCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class RekapViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SoaApp).container.repository
    private val sessionId = MutableStateFlow<Long?>(null)
    private val filter = MutableStateFlow(RekapFilter.SEMUA)

    private val sessionFlow = sessionId.filterNotNull().flatMapLatest { repo.observeSession(it) }
    private val itemsFlow = sessionId.filterNotNull().flatMapLatest { repo.observeItems(it) }
    private val logsFlow = sessionId.filterNotNull().flatMapLatest { repo.observeLogs(it) }

    val uiState: StateFlow<RekapUiState> = combine(sessionFlow, itemsFlow, logsFlow, filter) { session, items, logs, activeFilter ->
        val sorted = items.sortedWith(compareBy<TransferItemEntity> { it.noUrut }.thenBy { it.id })
        val pas = sorted.count { it.targetQty > 0 && it.scannedQty == it.targetQty }
        val kurang = sorted.count { it.scannedQty > 0 && it.scannedQty < it.targetQty }
        val lebih = sorted.count { it.scannedQty > it.targetQty }
        val belum = sorted.count { it.scannedQty == 0 }
        val unknown = logs.filter { it.transferItemId == null }
        val filtered = when (activeFilter) {
            RekapFilter.SEMUA -> sorted
            RekapFilter.BELUM -> sorted.filter { it.scannedQty == 0 }
            RekapFilter.KURANG -> sorted.filter { it.scannedQty > 0 && it.scannedQty < it.targetQty }
            RekapFilter.LEBIH -> sorted.filter { it.scannedQty > it.targetQty }
            RekapFilter.PAS -> sorted.filter { it.targetQty > 0 && it.scannedQty == it.targetQty }
            RekapFilter.TDK -> emptyList()
        }
        RekapUiState(
            session = session,
            items = sorted,
            filtered = filtered,
            logs = logs,
            unknownLogs = unknown,
            filter = activeFilter,
            total = sorted.size,
            pas = pas,
            kurang = kurang,
            lebih = lebih,
            belum = belum,
            unknownCount = unknown.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RekapUiState())

    fun bind(id: Long) {
        if (sessionId.value != id) sessionId.value = id
    }

    fun setFilter(f: RekapFilter) {
        filter.value = f
    }

    fun updateItem(itemId: Long, note: String, checked: Boolean) {
        viewModelScope.launch {
            repo.setNote(itemId, note)
            repo.setChecked(itemId, checked)
        }
    }

    fun setChecked(itemId: Long, checked: Boolean) {
        viewModelScope.launch { repo.setChecked(itemId, checked) }
    }

    fun addManual(itemId: Long, delta: Int, mode: InputMode, detail: String?) {
        val id = sessionId.value ?: return
        viewModelScope.launch { repo.addManualQty(id, itemId, delta, mode, detail) }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch { repo.deleteLog(logId) }
    }

    fun finish(onDone: () -> Unit) {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            repo.setStatus(id, SessionEntity.SELESAI)
            onDone()
        }
    }

    fun reopen(onDone: (Long) -> Unit) {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            repo.setStatus(id, SessionEntity.AKTIF)
            onDone(id)
        }
    }
}
