package com.agentsdeck.soascanner.ui.outbound

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentsdeck.soascanner.SoaApp
import com.agentsdeck.soascanner.data.InputMode
import com.agentsdeck.soascanner.data.OutboundLogEntity
import com.agentsdeck.soascanner.data.OutboundSessionEntity
import com.agentsdeck.soascanner.lookup.LookupResult
import com.agentsdeck.soascanner.util.SkuNormalizer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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

data class OutboundScanUiState(
    val session: OutboundSessionEntity? = null,
    val logs: List<OutboundLogEntity> = emptyList(),
    val totalQty: Int = 0,
    val uniqueSku: Int = 0,
    val missingNames: Int = 0,
    val lookupDegraded: Boolean = false,
    val lookupReason: String? = null,
    val pendingLookups: Int = 0
) {
    val lastLog: OutboundLogEntity? get() = logs.firstOrNull()
}

sealed interface OutboundScanEvent {
    data class Feedback(val newSku: Boolean) : OutboundScanEvent
    data class Message(val text: String) : OutboundScanEvent
    data class Announce(val text: String) : OutboundScanEvent
    data object InvalidBarcode : OutboundScanEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class OutboundScanViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as SoaApp).container
    private val repo = container.outboundRepository
    private val lookup = container.productLookup
    private val sessionId = MutableStateFlow<Long?>(null)
    private val mutex = Mutex()

    private val sessionFlow = sessionId.filterNotNull().flatMapLatest { repo.observeSession(it) }
    private val logsFlow = sessionId.filterNotNull().flatMapLatest { repo.observeLogs(it) }
    private val degradedFlow = MutableStateFlow(false)
    private val reasonFlow = MutableStateFlow<String?>(null)
    private val pendingCount = MutableStateFlow(0)

    val uiState: StateFlow<OutboundScanUiState> =
        combine(sessionFlow, logsFlow, degradedFlow, reasonFlow, pendingCount) { session, logs, degraded, reason, pending ->
            val skus = logs.map { it.skuId }.distinct()
            val missing = skus.count { sku ->
                logs.none { it.skuId == sku && !it.namaProduk.isNullOrBlank() && it.namaProduk != "-" }
            }
            OutboundScanUiState(
                session = session,
                logs = logs,
                totalQty = logs.sumOf { it.qty },
                uniqueSku = skus.size,
                missingNames = missing,
                lookupDegraded = degraded,
                lookupReason = reason,
                pendingLookups = pending
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OutboundScanUiState())

    private val _events = MutableSharedFlow<OutboundScanEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<OutboundScanEvent> = _events.asSharedFlow()

    private val lookupChannel = Channel<String>(Channel.UNLIMITED)
    private val queued = mutableSetOf<String>()
    private val notFound = mutableSetOf<String>()
    private var pausedUntil = 0L

    init {
        viewModelScope.launch {
            for (sku in lookupChannel) {
                try {
                    processLookup(sku)
                } finally {
                    queued.remove(sku)
                    pendingCount.value = queued.size
                }
            }
        }
    }

    fun bind(id: Long) {
        if (sessionId.value == id) return
        sessionId.value = id
        queued.clear()
        notFound.clear()
        pendingCount.value = 0
        pausedUntil = 0L
        degradedFlow.value = false
        reasonFlow.value = null
    }

    /** Dipanggil sekali saat layar Scan dibuka: lanjutkan lookup SKU yang belum punya nama. */
    fun resumeLookups() {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            val session = repo.getSession(id) ?: return@launch
            if (!session.autoLookupEnabled) return@launch
            if (System.currentTimeMillis() < pausedUntil) return@launch
            repo.fallbackSkus(id).forEach { enqueue(it) }
        }
    }

    fun onBarcode(raw: String) {
        val id = sessionId.value ?: return
        if (!SkuNormalizer.isPlausibleScan(raw)) {
            _events.tryEmit(OutboundScanEvent.InvalidBarcode)
            return
        }
        viewModelScope.launch {
            mutex.withLock {
                val rec = repo.recordScan(id, raw) ?: return@withLock
                _events.emit(OutboundScanEvent.Feedback(rec.isNewSku))
                val total = repo.totalQtyForSku(id, rec.log.skuId)
                _events.emit(OutboundScanEvent.Announce("Total $total pcs"))
                if (rec.needsLookup) enqueue(rec.log.skuId)
            }
        }
    }

    fun addManual(sku: String, delta: Int, mode: InputMode, detail: String?) {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            mutex.withLock {
                val rec = repo.addManualQty(id, sku, delta, mode, detail)
                if (rec == null) {
                    _events.emit(OutboundScanEvent.Message("Gagal menambah qty — periksa SKU."))
                } else {
                    _events.emit(OutboundScanEvent.Feedback(rec.isNewSku))
                    if (rec.needsLookup) enqueue(rec.log.skuId)
                }
            }
        }
    }

    fun undo() {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            mutex.withLock {
                val deleted = repo.undoLatest(id)
                if (deleted == null) {
                    _events.emit(OutboundScanEvent.Message("Belum ada scan untuk dibatalkan."))
                } else {
                    _events.emit(OutboundScanEvent.Message("Dibatalkan: ${deleted.skuId} (-${deleted.qty})"))
                }
            }
        }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch {
            mutex.withLock {
                val deleted = repo.deleteLog(logId)
                if (deleted != null) {
                    _events.emit(OutboundScanEvent.Message("Dihapus: ${deleted.skuId} (-${deleted.qty})"))
                }
            }
        }
    }

    fun setAutoLookup(enabled: Boolean) {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            repo.setAutoLookup(id, enabled)
            if (enabled) {
                pausedUntil = 0L
                degradedFlow.value = false
                reasonFlow.value = null
                repo.fallbackSkus(id).forEach { enqueue(it) }
            }
        }
    }

    fun retryLookups() {
        val id = sessionId.value ?: return
        viewModelScope.launch {
            pausedUntil = 0L
            degradedFlow.value = false
            reasonFlow.value = null
            repo.fallbackSkus(id).forEach { enqueue(it) }
        }
    }

    private fun enqueue(sku: String) {
        if (sku.isBlank() || sku in queued || sku in notFound) return
        if (System.currentTimeMillis() < pausedUntil) return
        queued.add(sku)
        pendingCount.value = queued.size
        lookupChannel.trySend(sku)
    }

    private suspend fun processLookup(sku: String) {
        val id = sessionId.value ?: return
        val session = repo.getSession(id) ?: return
        if (!session.autoLookupEnabled) return
        if (System.currentTimeMillis() < pausedUntil) return
        delay(QUEUE_DELAY_MS)
        if (System.currentTimeMillis() < pausedUntil) return
        when (val result = lookup.lookup(sku)) {
            is LookupResult.Found -> {
                repo.applyLookup(id, sku, result.name)
                if (sessionId.value == id) {
                    degradedFlow.value = false
                    reasonFlow.value = null
                }
            }
            is LookupResult.NotFound -> {
                notFound.add(sku)
                if (sessionId.value == id) {
                    degradedFlow.value = false
                    reasonFlow.value = null
                }
            }
            is LookupResult.AuthError -> {
                pausedUntil = System.currentTimeMillis() + AUTH_COOLDOWN_MS
                if (sessionId.value == id) {
                    degradedFlow.value = true
                    reasonFlow.value = "API menolak permintaan (${result.code})."
                }
            }
            is LookupResult.Failed -> {
                pausedUntil = System.currentTimeMillis() + ERROR_COOLDOWN_MS
                if (sessionId.value == id) {
                    degradedFlow.value = true
                    reasonFlow.value = result.message
                }
            }
        }
    }

    companion object {
        private const val QUEUE_DELAY_MS = 250L
        private const val AUTH_COOLDOWN_MS = 60_000L
        private const val ERROR_COOLDOWN_MS = 20_000L
    }
}
