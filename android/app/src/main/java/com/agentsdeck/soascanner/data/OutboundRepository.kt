package com.agentsdeck.soascanner.data

import androidx.room.withTransaction
import com.agentsdeck.soascanner.util.SkuNormalizer
import kotlinx.coroutines.flow.Flow

data class OutboundRecorded(
    val log: OutboundLogEntity,
    val isNewSku: Boolean,
    val needsLookup: Boolean
)

class OutboundRepository(private val db: AppDatabase) {
    private val sessionDao = db.outboundSessionDao()
    private val logDao = db.outboundLogDao()
    private val cacheDao = db.productCacheDao()
    private val itemDao = db.itemDao()

    fun observeSummaries(): Flow<List<OutboundSummary>> = sessionDao.observeSummaries()
    fun observeSession(id: Long): Flow<OutboundSessionEntity?> = sessionDao.observeById(id)
    fun observeLogs(sessionId: Long): Flow<List<OutboundLogEntity>> = logDao.observeBySession(sessionId)
    fun observePivot(sessionId: Long): Flow<List<OutboundPivotRow>> = logDao.observePivot(sessionId)

    suspend fun getSession(id: Long): OutboundSessionEntity? = sessionDao.getById(id)
    suspend fun getLogs(sessionId: Long): List<OutboundLogEntity> = logDao.getAllBySession(sessionId)
    suspend fun getPivot(sessionId: Long): List<OutboundPivotRow> = logDao.getPivot(sessionId)
    suspend fun countSessions(): Int = sessionDao.count()

    suspend fun createSession(judul: String, autoLookupEnabled: Boolean, now: Long = System.currentTimeMillis()): Long =
        sessionDao.insert(
            OutboundSessionEntity(
                judul = judul.trim().take(60).ifEmpty { "Transfer Order" },
                autoLookupEnabled = autoLookupEnabled,
                tanggalBuat = now,
                status = OutboundSessionEntity.AKTIF
            )
        )

    suspend fun renameSession(id: Long, judul: String) {
        val clean = judul.trim().take(60)
        if (clean.isNotEmpty()) sessionDao.rename(id, clean)
    }

    suspend fun setStatus(id: Long, status: String) = sessionDao.setStatus(id, status)

    suspend fun setAutoLookup(id: Long, enabled: Boolean) = sessionDao.setAutoLookup(id, enabled)

    /** Quick +1 dari kamera. Status lookup ditentukan dari product_cache -> riwayat -> FALLBACK. */
    suspend fun recordScan(sessionId: Long, rawCode: String, now: Long = System.currentTimeMillis()): OutboundRecorded? =
        db.withTransaction {
            val session = sessionDao.getById(sessionId) ?: return@withTransaction null
            if (session.status != OutboundSessionEntity.AKTIF) return@withTransaction null
            val sku = SkuNormalizer.normalize(rawCode)
            if (sku.isEmpty()) return@withTransaction null
            val isNew = logDao.countBySku(sessionId, sku) == 0
            val resolved = resolve(session, sku)
            val log = OutboundLogEntity(
                sessionId = sessionId,
                skuId = sku,
                namaProduk = resolved.first,
                lookupStatus = resolved.second,
                qty = 1,
                inputMode = OutboundLogEntity.MODE_SCAN,
                multiplierDetail = null,
                timestamp = now
            )
            val id = logDao.insert(log)
            OutboundRecorded(
                log = log.copy(id = id),
                isNewSku = isNew,
                needsLookup = session.autoLookupEnabled && resolved.second == OutboundLogEntity.LOOKUP_FALLBACK
            )
        }

    suspend fun addManualQty(
        sessionId: Long,
        rawSku: String,
        delta: Int,
        mode: InputMode,
        multiplierDetail: String?,
        now: Long = System.currentTimeMillis()
    ): OutboundRecorded? =
        db.withTransaction {
            if (delta <= 0) return@withTransaction null
            val session = sessionDao.getById(sessionId) ?: return@withTransaction null
            if (session.status != OutboundSessionEntity.AKTIF) return@withTransaction null
            val sku = SkuNormalizer.normalize(rawSku)
            if (sku.isEmpty()) return@withTransaction null
            val isNew = logDao.countBySku(sessionId, sku) == 0
            val resolved = resolve(session, sku)
            val log = OutboundLogEntity(
                sessionId = sessionId,
                skuId = sku,
                namaProduk = resolved.first,
                lookupStatus = resolved.second,
                qty = delta,
                inputMode = mode.raw,
                multiplierDetail = multiplierDetail,
                timestamp = now
            )
            val id = logDao.insert(log)
            OutboundRecorded(
                log = log.copy(id = id),
                isNewSku = isNew,
                needsLookup = session.autoLookupEnabled && resolved.second == OutboundLogEntity.LOOKUP_FALLBACK
            )
        }

    suspend fun undoLatest(sessionId: Long): OutboundLogEntity? = db.withTransaction {
        val last = logDao.latest(sessionId) ?: return@withTransaction null
        logDao.deleteById(last.id)
        last
    }

    suspend fun deleteLog(logId: Long): OutboundLogEntity? = db.withTransaction {
        val log = logDao.getById(logId) ?: return@withTransaction null
        logDao.deleteById(logId)
        log
    }

    /** Hasil lookup API: simpan ke product_cache dan isi log yang masih FALLBACK/OFF. */
    suspend fun applyLookup(
        sessionId: Long,
        sku: String,
        name: String,
        now: Long = System.currentTimeMillis()
    ) = db.withTransaction {
        cacheDao.upsert(
            ProductCacheEntity(
                skuId = sku,
                namaProduk = name,
                source = ProductCacheEntity.SOURCE_API,
                updatedAt = now
            )
        )
        logDao.fillFallbackName(sessionId, sku, name, OutboundLogEntity.LOOKUP_API_OK)
    }

    /** Edit/isi nama produk manual dari layar Rekap (berlaku untuk semua baris SKU di sesi). */
    suspend fun updateSkuName(sessionId: Long, sku: String, name: String) {
        val clean = name.trim().take(120)
        if (clean.isEmpty()) return
        logDao.updateNameEverywhere(sessionId, sku, clean)
    }

    /** SKU yang masih perlu lookup ulang (FALLBACK, atau OFF tanpa nama). */
    suspend fun fallbackSkus(sessionId: Long): List<String> = logDao.fallbackLogs(sessionId).map { it.skuId }.distinct()

    /** Total qty terkumpul untuk satu SKU dalam sesi (untuk voice-over setelah scan). */
    suspend fun totalQtyForSku(sessionId: Long, sku: String): Int = logDao.totalQtyForSku(sessionId, sku)

    private suspend fun resolve(session: OutboundSessionEntity, sku: String): Pair<String?, String> {
        val cached = cacheDao.get(sku)?.namaProduk?.takeIf { it.isNotBlank() }
        val fallback = cached ?: logDao.findNameAnywhere(sku) ?: itemDao.findNameBySku(sku)
        return when {
            !session.autoLookupEnabled -> fallback to OutboundLogEntity.LOOKUP_OFF
            cached != null -> cached to OutboundLogEntity.LOOKUP_CACHED
            else -> fallback to OutboundLogEntity.LOOKUP_FALLBACK
        }
    }

    suspend fun deleteSession(id: Long) = db.withTransaction {
        logDao.clear(id)
        sessionDao.deleteById(id)
    }

    /** Kosongkan semua sesi Transfer Order (cache nama produk tetap). */
    suspend fun clearSessions() = db.withTransaction {
        sessionDao.deleteAll()
    }

    suspend fun deleteAll(clearCache: Boolean = true) = db.withTransaction {
        sessionDao.deleteAll()
        if (clearCache) cacheDao.clear()
    }
}
