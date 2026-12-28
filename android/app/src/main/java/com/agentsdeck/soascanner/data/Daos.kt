package com.agentsdeck.soascanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query(
        """
        SELECT s.*,
          (SELECT COUNT(*) FROM transfer_items i WHERE i.session_id = s.id) AS total,
          (SELECT COUNT(*) FROM transfer_items i WHERE i.session_id = s.id AND i.target_qty > 0 AND i.scanned_qty = i.target_qty) AS pas,
          (SELECT COUNT(*) FROM transfer_items i WHERE i.session_id = s.id AND i.scanned_qty > i.target_qty) AS lebih,
          (SELECT COUNT(*) FROM transfer_items i WHERE i.session_id = s.id AND i.scanned_qty > 0 AND i.scanned_qty < i.target_qty) AS kurang,
          (SELECT COUNT(*) FROM transfer_items i WHERE i.session_id = s.id AND i.scanned_qty = 0) AS belum
        FROM sessions s
        ORDER BY CASE s.status WHEN 'AKTIF' THEN 0 ELSE 1 END, s.tanggal_import DESC, s.id DESC
        """
    )
    fun observeSummaries(): Flow<List<SessionSummary>>

    @Query("SELECT * FROM sessions WHERE id = :id")
    fun observeById(id: Long): Flow<SessionEntity?>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getById(id: Long): SessionEntity?

    @Insert
    suspend fun insert(session: SessionEntity): Long

    @Query("UPDATE sessions SET nama = :nama WHERE id = :id")
    suspend fun rename(id: Long, nama: String)

    @Query("UPDATE sessions SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)

    @Query("SELECT * FROM sessions WHERE status = 'AKTIF' ORDER BY tanggal_import DESC, id DESC LIMIT 1")
    suspend fun latestActive(): SessionEntity?

    @Query("SELECT COUNT(*) FROM sessions")
    suspend fun count(): Int

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM transfer_items WHERE session_id = :sessionId ORDER BY no_urut ASC, id ASC")
    fun observeBySession(sessionId: Long): Flow<List<TransferItemEntity>>

    @Query("SELECT * FROM transfer_items WHERE session_id = :sessionId ORDER BY no_urut ASC, id ASC")
    suspend fun getAllBySession(sessionId: Long): List<TransferItemEntity>

    @Query("SELECT * FROM transfer_items WHERE session_id = :sessionId AND sku_id = :code COLLATE NOCASE ORDER BY no_urut ASC, id ASC")
    suspend fun findBySku(sessionId: Long, code: String): List<TransferItemEntity>

    @Query("SELECT * FROM transfer_items WHERE id = :id")
    suspend fun getById(id: Long): TransferItemEntity?

    @Insert
    suspend fun insertAll(items: List<TransferItemEntity>)

    @Query("UPDATE transfer_items SET scanned_qty = scanned_qty + :delta WHERE id = :id")
    suspend fun addQty(id: Long, delta: Int)

    @Query("UPDATE transfer_items SET scanned_qty = MAX(scanned_qty - :delta, 0) WHERE id = :id")
    suspend fun subtractQty(id: Long, delta: Int)

    @Query("UPDATE transfer_items SET note = :note WHERE id = :id")
    suspend fun setNote(id: Long, note: String?)

    @Query("UPDATE transfer_items SET checked_on_paper = :checked WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean)

    @Query("UPDATE transfer_items SET scanned_qty = 0 WHERE session_id = :sessionId")
    suspend fun resetScanned(sessionId: Long)

    @Query("SELECT nama_produk FROM transfer_items WHERE sku_id = :sku COLLATE NOCASE AND TRIM(nama_produk) != '' ORDER BY id DESC LIMIT 1")
    suspend fun findNameBySku(sku: String): String?

    @Query("DELETE FROM transfer_items WHERE session_id = :sessionId")
    suspend fun deleteBySession(sessionId: Long)
}

@Dao
interface LogDao {
    @Insert
    suspend fun insert(log: ScanLogEntity): Long

    @Query("SELECT * FROM scan_logs WHERE session_id = :sessionId ORDER BY timestamp DESC, id DESC")
    fun observeBySession(sessionId: Long): Flow<List<ScanLogEntity>>

    @Query("SELECT * FROM scan_logs WHERE id = :id")
    suspend fun getById(id: Long): ScanLogEntity?

    @Query("SELECT * FROM scan_logs WHERE session_id = :sessionId ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun latest(sessionId: Long): ScanLogEntity?

    @Query("DELETE FROM scan_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_logs WHERE session_id = :sessionId")
    suspend fun clear(sessionId: Long)
}
