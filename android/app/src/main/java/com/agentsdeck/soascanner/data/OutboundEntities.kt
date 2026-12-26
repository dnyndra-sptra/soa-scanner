package com.agentsdeck.soascanner.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "outbound_sessions")
data class OutboundSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val judul: String,
    @ColumnInfo(name = "auto_lookup_enabled") val autoLookupEnabled: Boolean = true,
    @ColumnInfo(name = "tanggal_buat") val tanggalBuat: Long,
    val status: String
) {
    companion object {
        const val AKTIF = "AKTIF"
        const val SELESAI = "SELESAI"
    }
}

@Entity(
    tableName = "outbound_logs",
    foreignKeys = [
        ForeignKey(
            entity = OutboundSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("session_id"), Index("sku_id")]
)
data class OutboundLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "sku_id") val skuId: String,
    @ColumnInfo(name = "nama_produk") val namaProduk: String? = null,
    @ColumnInfo(name = "lookup_status") val lookupStatus: String,
    val qty: Int,
    @ColumnInfo(name = "input_mode") val inputMode: String,
    @ColumnInfo(name = "multiplier_detail") val multiplierDetail: String? = null,
    val timestamp: Long
) {
    companion object {
        const val MODE_SCAN = "SCAN"
        const val MODE_MANUAL = "MANUAL"
        const val MODE_MULTIPLIER = "MULTIPLIER"

        const val LOOKUP_CACHED = "CACHED"
        const val LOOKUP_API_OK = "API_OK"
        const val LOOKUP_FALLBACK = "FALLBACK"
        const val LOOKUP_OFF = "OFF"
    }
}

@Entity(tableName = "product_cache")
data class ProductCacheEntity(
    @PrimaryKey @ColumnInfo(name = "sku_id") val skuId: String,
    @ColumnInfo(name = "nama_produk") val namaProduk: String,
    val source: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
) {
    companion object {
        const val SOURCE_API = "API"
        const val SOURCE_IMPORT = "IMPORT"
        const val SOURCE_TRANSFER = "TRANSFER"
    }
}

/** Ringkasan sesi Pendataan Kirim EDP untuk daftar di layar awal modul. */
data class OutboundSummary(
    @Embedded val session: OutboundSessionEntity,
    val totalQty: Int,
    val uniqueItems: Int,
    val logCount: Int,
    val missingName: Int
)

/** Hasil auto-pivot: SUM(qty) per sku_id. */
data class OutboundPivotRow(
    @ColumnInfo(name = "sku_id") val skuId: String,
    @ColumnInfo(name = "nama_produk") val namaProduk: String,
    @ColumnInfo(name = "total_qty") val totalQty: Int,
    @ColumnInfo(name = "jumlah_transaksi") val jumlahTransaksi: Int
)
