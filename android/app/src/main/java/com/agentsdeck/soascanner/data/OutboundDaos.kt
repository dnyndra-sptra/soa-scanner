package com.agentsdeck.soascanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OutboundSessionDao {
    @Query(
        """
        SELECT s.*,
          (SELECT COALESCE(SUM(l.qty), 0) FROM outbound_logs l WHERE l.session_id = s.id) AS totalQty,
          (SELECT COUNT(DISTINCT l.sku_id) FROM outbound_logs l WHERE l.session_id = s.id) AS uniqueItems,
          (SELECT COUNT(*) FROM outbound_logs l WHERE l.session_id = s.id) AS logCount,
          (SELECT COUNT(DISTINCT l.sku_id) FROM outbound_logs l WHERE l.session_id = s.id
             AND (l.nama_produk IS NULL OR TRIM(l.nama_produk) = '' OR TRIM(l.nama_produk) = '-')) AS missingName
        FROM outbound_sessions s
        ORDER BY CASE s.status WHEN 'AKTIF' THEN 0 ELSE 1 END, s.tanggal_buat DESC, s.id DESC
        """
    )
    fun observeSummaries(): Flow<List<OutboundSummary>>

    @Query("SELECT * FROM outbound_sessions WHERE id = :id")
    fun observeById(id: Long): Flow<OutboundSessionEntity?>

    @Query("SELECT * FROM outbound_sessions WHERE id = :id")
    suspend fun getById(id: Long): OutboundSessionEntity?

    @Insert
    suspend fun insert(session: OutboundSessionEntity): Long

    @Query("UPDATE outbound_sessions SET judul = :judul WHERE id = :id")
    suspend fun rename(id: Long, judul: String)

    @Query("UPDATE outbound_sessions SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)

    @Query("UPDATE outbound_sessions SET auto_lookup_enabled = :enabled WHERE id = :id")
    suspend fun setAutoLookup(id: Long, enabled: Boolean)

    @Query("SELECT COUNT(*) FROM outbound_sessions")
    suspend fun count(): Int

    @Query("DELETE FROM outbound_sessions")
    suspend fun deleteAll()

    @Query("DELETE FROM outbound_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface OutboundLogDao {
    @Insert
    suspend fun insert(log: OutboundLogEntity): Long

    @Query("SELECT * FROM outbound_logs WHERE session_id = :sessionId ORDER BY timestamp DESC, id DESC")
    fun observeBySession(sessionId: Long): Flow<List<OutboundLogEntity>>

    @Query("SELECT * FROM outbound_logs WHERE id = :id")
    suspend fun getById(id: Long): OutboundLogEntity?

    @Query("SELECT * FROM outbound_logs WHERE session_id = :sessionId ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun latest(sessionId: Long): OutboundLogEntity?

    @Query("DELETE FROM outbound_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM outbound_logs WHERE session_id = :sessionId")
    suspend fun clear(sessionId: Long)

    @Query("SELECT COUNT(*) FROM outbound_logs WHERE session_id = :sessionId AND sku_id = :sku")
    suspend fun countBySku(sessionId: Long, sku: String): Int

    @Query("SELECT COALESCE(SUM(qty), 0) FROM outbound_logs WHERE session_id = :sessionId AND sku_id = :sku")
    suspend fun totalQtyForSku(sessionId: Long, sku: String): Int

    @Query(
        """
        SELECT
          sku_id,
          COALESCE(MAX(NULLIF(TRIM(nama_produk), '')), '-') AS nama_produk,
          SUM(qty) AS total_qty,
          COUNT(*) AS jumlah_transaksi
        FROM outbound_logs
        WHERE session_id = :sessionId
        GROUP BY sku_id
        ORDER BY sku_id ASC
        """
    )
    fun observePivot(sessionId: Long): Flow<List<OutboundPivotRow>>

    @Query(
        """
        SELECT
          sku_id,
          COALESCE(MAX(NULLIF(TRIM(nama_produk), '')), '-') AS nama_produk,
          SUM(qty) AS total_qty,
          COUNT(*) AS jumlah_transaksi
        FROM outbound_logs
        WHERE session_id = :sessionId
        GROUP BY sku_id
        ORDER BY sku_id ASC
        """
    )
    suspend fun getPivot(sessionId: Long): List<OutboundPivotRow>

    @Query(
        """
        SELECT nama_produk FROM outbound_logs
        WHERE sku_id = :sku AND nama_produk IS NOT NULL
          AND TRIM(nama_produk) != '' AND TRIM(nama_produk) != '-'
        ORDER BY id DESC LIMIT 1
        """
    )
    suspend fun findNameAnywhere(sku: String): String?

    /** Lookup API sukses: isi nama untuk baris yang masih FALLBACK pada SKU ini. */
    @Query(
        """
        UPDATE outbound_logs SET nama_produk = :name, lookup_status = :status
        WHERE session_id = :sessionId AND sku_id = :sku AND lookup_status IN ('FALLBACK', 'OFF')
        """
    )
    suspend fun fillFallbackName(sessionId: Long, sku: String, name: String, status: String)

    /** Edit nama manual dari layar Rekap: berlaku untuk semua baris SKU di sesi ini. */
    @Query("UPDATE outbound_logs SET nama_produk = :name WHERE session_id = :sessionId AND sku_id = :sku")
    suspend fun updateNameEverywhere(sessionId: Long, sku: String, name: String)

    @Query(
        """
        SELECT * FROM outbound_logs WHERE session_id = :sessionId
          AND (lookup_status = 'FALLBACK' OR (lookup_status = 'OFF' AND (nama_produk IS NULL OR TRIM(nama_produk) = '' OR TRIM(nama_produk) = '-')))
        ORDER BY id ASC
        """
    )
    suspend fun fallbackLogs(sessionId: Long): List<OutboundLogEntity>

    @Query("SELECT * FROM outbound_logs WHERE session_id = :sessionId ORDER BY timestamp ASC, id ASC")
    suspend fun getAllBySession(sessionId: Long): List<OutboundLogEntity>
}

@Dao
interface ProductCacheDao {
    @Query("SELECT * FROM product_cache WHERE sku_id = :sku")
    suspend fun get(sku: String): ProductCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ProductCacheEntity)

    @Query("SELECT * FROM product_cache ORDER BY updated_at DESC")
    suspend fun getAll(): List<ProductCacheEntity>

    @Query("DELETE FROM product_cache")
    suspend fun clear()
}
