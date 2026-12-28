package com.agentsdeck.soascanner.data

import androidx.room.withTransaction
import com.agentsdeck.soascanner.model.ItemStatus
import kotlinx.coroutines.flow.Flow

enum class InputMode(val raw: String) {
    SCAN(ScanLogEntity.MODE_SCAN),
    MANUAL(ScanLogEntity.MODE_MANUAL),
    MULTIPLIER(ScanLogEntity.MODE_MULTIPLIER)
}

data class ScanResult(
    val itemId: Long?,
    val productName: String,
    val sku: String,
    val deltaQty: Int,
    val mode: String,
    val multiplierDetail: String?,
    val status: ItemStatus,
    val scannedAfter: Int?,
    val targetQty: Int?
)

data class DeletedLog(val log: ScanLogEntity, val productName: String, val sku: String)

/** Hitungan pcs per status untuk voice-over di layar scan Recek EDP. */
data class ScanAnnouncement(val kurangPcs: Int, val pasPcs: Int, val lebihPcs: Int) {
    fun text(): String = "Kurang $kurangPcs pcs, pas $pasPcs pcs, lebih $lebihPcs pcs"
}

data class NewItem(
    val noUrut: Int,
    val skuId: String,
    val namaProduk: String,
    val targetQty: Int
)

class TransferRepository(private val db: AppDatabase) {
    private val sessionDao = db.sessionDao()
    private val itemDao = db.itemDao()
    private val logDao = db.logDao()

    fun observeSummaries(): Flow<List<SessionSummary>> = sessionDao.observeSummaries()
    fun observeSession(id: Long): Flow<SessionEntity?> = sessionDao.observeById(id)
    fun observeItems(sessionId: Long): Flow<List<TransferItemEntity>> = itemDao.observeBySession(sessionId)
    fun observeLogs(sessionId: Long): Flow<List<ScanLogEntity>> = logDao.observeBySession(sessionId)

    suspend fun getSession(id: Long): SessionEntity? = sessionDao.getById(id)

    suspend fun createSession(name: String, fileName: String, items: List<NewItem>): Long =
        db.withTransaction {
            val sessionId = sessionDao.insert(
                SessionEntity(
                    nama = name,
                    namaFile = fileName,
                    tanggalImport = System.currentTimeMillis(),
                    status = SessionEntity.AKTIF
                )
            )
            itemDao.insertAll(items.map {
                TransferItemEntity(
                    sessionId = sessionId,
                    noUrut = it.noUrut,
                    skuId = it.skuId,
                    namaProduk = it.namaProduk,
                    targetQty = it.targetQty
                )
            })
            sessionId
        }

    /** Nama default diambil dari angka pada nama file (mis. TO_0247_EDP.xlsx -> "Transfer Order 0247"). */
    suspend fun suggestOrderName(fileName: String): String {
        val withoutExt = fileName.substringBeforeLast('.')
        val digits = Regex("(?<!\\d)\\d{3,5}(?!\\d)").find(withoutExt)?.value
        if (digits != null) return "Transfer Order $digits"
        val next = sessionDao.count() + 1
        return "Transfer Order " + next.toString().padStart(4, '0')
    }

    suspend fun renameSession(id: Long, newName: String) {
        val clean = newName.trim().take(40)
        if (clean.isNotEmpty()) sessionDao.rename(id, clean)
    }

    suspend fun setStatus(id: Long, status: String) = sessionDao.setStatus(id, status)

    /** Quick +1 dari kamera. Unknown barcode tetap dicatat di scan_logs (TIDAK_DI_LIST). */
    suspend fun recordScan(
        sessionId: Long,
        rawCode: String,
        now: Long = System.currentTimeMillis()
    ): ScanResult = db.withTransaction {
        val code = rawCode.trim()
        val matches = itemDao.findBySku(sessionId, code)
        // Duplikat sku_id: arahkan ke baris pertama yang masih BELUM/KURANG, lalu baris pertama.
        val match = matches.firstOrNull { it.scannedQty < it.targetQty } ?: matches.firstOrNull()
        if (match == null) {
            logDao.insert(
                ScanLogEntity(
                    sessionId = sessionId,
                    transferItemId = null,
                    rawBarcode = code,
                    namaProdukSnapshot = ScanLogEntity.UNKNOWN_SNAPSHOT,
                    deltaQty = 1,
                    inputMode = ScanLogEntity.MODE_SCAN,
                    multiplierDetail = null,
                    timestamp = now
                )
            )
            ScanResult(
                itemId = null,
                productName = ScanLogEntity.UNKNOWN_SNAPSHOT,
                sku = code,
                deltaQty = 1,
                mode = ScanLogEntity.MODE_SCAN,
                multiplierDetail = null,
                status = ItemStatus.TIDAK_DI_LIST,
                scannedAfter = null,
                targetQty = null
            )
        } else {
            itemDao.addQty(match.id, 1)
            val after = match.scannedQty + 1
            logDao.insert(
                ScanLogEntity(
                    sessionId = sessionId,
                    transferItemId = match.id,
                    rawBarcode = code,
                    namaProdukSnapshot = match.namaProduk,
                    deltaQty = 1,
                    inputMode = ScanLogEntity.MODE_SCAN,
                    multiplierDetail = null,
                    timestamp = now
                )
            )
            ScanResult(
                itemId = match.id,
                productName = match.namaProduk,
                sku = match.skuId,
                deltaQty = 1,
                mode = ScanLogEntity.MODE_SCAN,
                multiplierDetail = null,
                status = ItemStatus.of(after, match.targetQty),
                scannedAfter = after,
                targetQty = match.targetQty
            )
        }
    }

    /** Tambah qty manual atau mode dus untuk item tertentu. */
    suspend fun addManualQty(
        sessionId: Long,
        itemId: Long,
        delta: Int,
        mode: InputMode,
        multiplierDetail: String?,
        now: Long = System.currentTimeMillis()
    ): ScanResult? = db.withTransaction {
        if (delta <= 0) return@withTransaction null
        val item = itemDao.getById(itemId) ?: return@withTransaction null
        if (item.sessionId != sessionId) return@withTransaction null
        itemDao.addQty(itemId, delta)
        val after = item.scannedQty + delta
        logDao.insert(
            ScanLogEntity(
                sessionId = sessionId,
                transferItemId = itemId,
                rawBarcode = item.skuId,
                namaProdukSnapshot = item.namaProduk,
                deltaQty = delta,
                inputMode = mode.raw,
                multiplierDetail = multiplierDetail,
                timestamp = now
            )
        )
        ScanResult(
            itemId = itemId,
            productName = item.namaProduk,
            sku = item.skuId,
            deltaQty = delta,
            mode = mode.raw,
            multiplierDetail = multiplierDetail,
            status = ItemStatus.of(after, item.targetQty),
            scannedAfter = after,
            targetQty = item.targetQty
        )
    }

    suspend fun undoLatest(sessionId: Long): DeletedLog? = db.withTransaction {
        val log = logDao.latest(sessionId) ?: return@withTransaction null
        logDao.deleteById(log.id)
        log.transferItemId?.let { itemDao.subtractQty(it, log.deltaQty) }
        DeletedLog(log, log.namaProdukSnapshot, log.rawBarcode)
    }

    suspend fun deleteLog(logId: Long): DeletedLog? = db.withTransaction {
        val log = logDao.getById(logId) ?: return@withTransaction null
        logDao.deleteById(log.id)
        log.transferItemId?.let { itemDao.subtractQty(it, log.deltaQty) }
        DeletedLog(log, log.namaProdukSnapshot, log.rawBarcode)
    }

    suspend fun setNote(itemId: Long, note: String?) {
        itemDao.setNote(itemId, note?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun setChecked(itemId: Long, checked: Boolean) = itemDao.setChecked(itemId, checked)

    /** Reset order AKTIF terakhir: semua scanned_qty jadi 0 dan log dihapus. */
    suspend fun resetLatestActive(): Boolean = db.withTransaction {
        val session = sessionDao.latestActive() ?: return@withTransaction false
        itemDao.resetScanned(session.id)
        logDao.clear(session.id)
        true
    }

    /** Hapus satu order beserta item & riwayat scan-nya. */
    suspend fun deleteSession(id: Long) = db.withTransaction {
        logDao.clear(id)
        itemDao.deleteBySession(id)
        sessionDao.deleteById(id)
    }

    suspend fun deleteAllSessions() = sessionDao.deleteAll()

    /**
     * Ringkasan pcs setelah scan (mengikuti status item):
     * kurang = sisa pcs pada item yang sudah mulai di-scan tapi belum pas (target - scan),
     * pas = pcs pada item yang sudah tepat target, lebih = pcs kelebihan scan.
     */
    suspend fun scanAnnouncement(sessionId: Long): ScanAnnouncement {
        val items = itemDao.getAllBySession(sessionId)
        val kurang = items.filter { it.scannedQty > 0 && it.scannedQty < it.targetQty }
            .sumOf { it.targetQty - it.scannedQty }
        val pas = items.filter { it.targetQty > 0 && it.scannedQty == it.targetQty }.sumOf { it.targetQty }
        val lebih = items.sumOf { maxOf(it.scannedQty - it.targetQty, 0) }
        return ScanAnnouncement(kurang, pas, lebih)
    }
}
