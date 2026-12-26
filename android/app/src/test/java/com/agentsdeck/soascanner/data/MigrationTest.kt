package com.agentsdeck.soascanner.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    @Test
    fun migrate_1_to_2_keeps_recek_data_and_adds_outbound_tables() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test.db"
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val raw = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(file, null)
        raw.execSQL("CREATE TABLE `sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nama` TEXT NOT NULL, `nama_file` TEXT NOT NULL, `tanggal_import` INTEGER NOT NULL, `status` TEXT NOT NULL)")
        raw.execSQL("CREATE TABLE `transfer_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `session_id` INTEGER NOT NULL, `no_urut` INTEGER NOT NULL, `sku_id` TEXT NOT NULL, `nama_produk` TEXT NOT NULL, `target_qty` INTEGER NOT NULL, `scanned_qty` INTEGER NOT NULL, `note` TEXT, `checked_on_paper` INTEGER NOT NULL, FOREIGN KEY(`session_id`) REFERENCES `sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        raw.execSQL("CREATE INDEX `index_transfer_items_session_id` ON `transfer_items` (`session_id`)")
        raw.execSQL("CREATE INDEX `index_transfer_items_session_id_sku_id` ON `transfer_items` (`session_id`, `sku_id`)")
        raw.execSQL("CREATE TABLE `scan_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `session_id` INTEGER NOT NULL, `transfer_item_id` INTEGER, `raw_barcode` TEXT NOT NULL, `nama_produk_snapshot` TEXT NOT NULL, `delta_qty` INTEGER NOT NULL, `input_mode` TEXT NOT NULL, `multiplier_detail` TEXT, `timestamp` INTEGER NOT NULL, FOREIGN KEY(`session_id`) REFERENCES `sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`transfer_item_id`) REFERENCES `transfer_items`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )")
        raw.execSQL("CREATE INDEX `index_scan_logs_session_id` ON `scan_logs` (`session_id`)")
        raw.execSQL("CREATE INDEX `index_scan_logs_transfer_item_id` ON `scan_logs` (`transfer_item_id`)")
        raw.execSQL("INSERT INTO sessions (id, nama, nama_file, tanggal_import, status) VALUES (1, 'TO 0247', 'TO_0247.xlsx', 1700000000000, 'AKTIF')")
        raw.execSQL("INSERT INTO transfer_items (id, session_id, no_urut, sku_id, nama_produk, target_qty, scanned_qty, note, checked_on_paper) VALUES (1, 1, 1, '0012345', 'PAPER ONE', 2, 1, NULL, 0)")
        raw.execSQL("INSERT INTO scan_logs (id, session_id, transfer_item_id, raw_barcode, nama_produk_snapshot, delta_qty, input_mode, multiplier_detail, timestamp) VALUES (1, 1, 1, '0012345', 'PAPER ONE', 1, 'SCAN', NULL, 1700000001000)")
        raw.version = 1
        raw.close()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            // data lama utuh
            val transfer = TransferRepository(db)
            val summary = transfer.observeSummaries().first().single()
            assertEquals("TO 0247", summary.session.nama)
            assertEquals(1, summary.total)
            val item = transfer.observeItems(1).first().single()
            assertEquals("PAPER ONE", item.namaProduk)
            assertEquals(1, item.scannedQty)

            // tabel baru bisa dipakai
            val outbound = OutboundRepository(db)
            val sid = outbound.createSession("Transfer Order", true)
            val rec = outbound.recordScan(sid, "208405222")!!
            assertEquals("208405222", rec.log.skuId)
            db.productCacheDao().upsert(ProductCacheEntity("208405222", "SEULGI FLOWER POT", ProductCacheEntity.SOURCE_API, 5))
            assertEquals("SEULGI FLOWER POT", db.productCacheDao().get("208405222")!!.namaProduk)
            outbound.applyLookup(sid, "208405222", "SEULGI FLOWER POT 13H")
            assertEquals("SEULGI FLOWER POT 13H", outbound.observePivot(sid).first().single().namaProduk)
            assertTrue(db.openHelper.readableDatabase.version == 2)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
