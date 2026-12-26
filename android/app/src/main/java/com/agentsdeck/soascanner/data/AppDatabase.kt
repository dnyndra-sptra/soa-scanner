package com.agentsdeck.soascanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SessionEntity::class,
        TransferItemEntity::class,
        ScanLogEntity::class,
        OutboundSessionEntity::class,
        OutboundLogEntity::class,
        ProductCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun itemDao(): ItemDao
    abstract fun logDao(): LogDao
    abstract fun outboundSessionDao(): OutboundSessionDao
    abstract fun outboundLogDao(): OutboundLogDao
    abstract fun productCacheDao(): ProductCacheDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /** v1 -> v2: tambah tabel modul Pendataan Kirim EDP (tabel fitur lama tidak disentuh). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `outbound_sessions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`judul` TEXT NOT NULL, " +
                        "`auto_lookup_enabled` INTEGER NOT NULL, " +
                        "`tanggal_buat` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `outbound_logs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`session_id` INTEGER NOT NULL, " +
                        "`sku_id` TEXT NOT NULL, " +
                        "`nama_produk` TEXT, " +
                        "`lookup_status` TEXT NOT NULL, " +
                        "`qty` INTEGER NOT NULL, " +
                        "`input_mode` TEXT NOT NULL, " +
                        "`multiplier_detail` TEXT, " +
                        "`timestamp` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`session_id`) REFERENCES `outbound_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_outbound_logs_session_id` ON `outbound_logs` (`session_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_outbound_logs_sku_id` ON `outbound_logs` (`sku_id`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `product_cache` (" +
                        "`sku_id` TEXT NOT NULL, " +
                        "`nama_produk` TEXT NOT NULL, " +
                        "`source` TEXT NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`sku_id`))"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "soa_scanner.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
