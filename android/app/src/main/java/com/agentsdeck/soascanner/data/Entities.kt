package com.agentsdeck.soascanner.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    @ColumnInfo(name = "nama_file") val namaFile: String,
    @ColumnInfo(name = "tanggal_import") val tanggalImport: Long,
    val status: String
) {
    companion object {
        const val AKTIF = "AKTIF"
        const val SELESAI = "SELESAI"
    }
}

@Entity(
    tableName = "transfer_items",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("session_id"), Index("session_id", "sku_id")]
)
data class TransferItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "no_urut") val noUrut: Int,
    @ColumnInfo(name = "sku_id") val skuId: String,
    @ColumnInfo(name = "nama_produk") val namaProduk: String,
    @ColumnInfo(name = "target_qty") val targetQty: Int,
    @ColumnInfo(name = "scanned_qty") val scannedQty: Int = 0,
    val note: String? = null,
    @ColumnInfo(name = "checked_on_paper") val checkedOnPaper: Boolean = false
)

@Entity(
    tableName = "scan_logs",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TransferItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["transfer_item_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("session_id"), Index("transfer_item_id")]
)
data class ScanLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "transfer_item_id") val transferItemId: Long?,
    @ColumnInfo(name = "raw_barcode") val rawBarcode: String,
    @ColumnInfo(name = "nama_produk_snapshot") val namaProdukSnapshot: String,
    @ColumnInfo(name = "delta_qty") val deltaQty: Int,
    @ColumnInfo(name = "input_mode") val inputMode: String,
    @ColumnInfo(name = "multiplier_detail") val multiplierDetail: String?,
    val timestamp: Long
) {
    companion object {
        const val MODE_SCAN = "SCAN"
        const val MODE_MANUAL = "MANUAL"
        const val MODE_MULTIPLIER = "MULTIPLIER"
        const val UNKNOWN_SNAPSHOT = "Tidak ada di list EDP"
    }
}

data class SessionSummary(
    @androidx.room.Embedded val session: SessionEntity,
    val total: Int,
    val pas: Int,
    val lebih: Int,
    val kurang: Int,
    val belum: Int
)
