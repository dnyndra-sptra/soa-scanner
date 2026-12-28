package com.agentsdeck.soascanner.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OutboundRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: OutboundRepository
    private lateinit var transferRepo: TransferRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = OutboundRepository(db)
        transferRepo = TransferRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun auto_pivot_aggregates_qty_per_sku_ordered_by_sku() = runBlocking {
        val sid = repo.createSession("Kirim 1", true, now = 1000)
        repo.recordScan(sid, "200", now = 1001)
        repo.recordScan(sid, "100", now = 1002)
        repo.recordScan(sid, " 200 ", now = 1003)
        repo.addManualQty(sid, "200", 5, InputMode.MULTIPLIER, "1x5", now = 1004)!!

        val rows = repo.observePivot(sid).first()
        assertEquals(listOf("100", "200"), rows.map { it.skuId })
        assertEquals(1, rows[0].totalQty)
        assertEquals(1, rows[0].jumlahTransaksi)
        assertEquals("-", rows[0].namaProduk)
        assertEquals(7, rows[1].totalQty)
        assertEquals(3, rows[1].jumlahTransaksi)

        val sum = repo.observeSummaries().first().single()
        assertEquals(8, sum.totalQty)
        assertEquals(2, sum.uniqueItems)
        assertEquals(4, sum.logCount)
        assertEquals("Kirim 1", sum.session.judul)
        assertTrue(sum.session.autoLookupEnabled)
    }

    @Test
    fun cache_hit_marks_cached_and_skips_lookup() = runBlocking {
        val sid = repo.createSession("S", true)
        db.productCacheDao().upsert(ProductCacheEntity("123", "PRODUK CACHE", ProductCacheEntity.SOURCE_API, 500))
        val rec = repo.recordScan(sid, "123")!!
        assertEquals("PRODUK CACHE", rec.log.namaProduk)
        assertEquals(OutboundLogEntity.LOOKUP_CACHED, rec.log.lookupStatus)
        assertFalse(rec.needsLookup)
        assertTrue(rec.isNewSku)
        val rec2 = repo.recordScan(sid, "123")!!
        assertFalse(rec2.isNewSku)
        assertFalse(rec2.needsLookup)
    }

    @Test
    fun fallback_uses_transfer_history_then_api_lookup_updates_logs_and_cache() = runBlocking {
        transferRepo.createSession("TO", "to.xlsx", listOf(NewItem(1, "555", "PAPER ONE FC", 3)))
        val sid = repo.createSession("S", true)
        val rec = repo.recordScan(sid, "555")!!
        assertEquals("PAPER ONE FC", rec.log.namaProduk)
        assertEquals(OutboundLogEntity.LOOKUP_FALLBACK, rec.log.lookupStatus)
        assertTrue(rec.needsLookup)

        repo.applyLookup(sid, "555", "PAPER ONE FC 75 GR A4", now = 2000)
        val logs = repo.observeLogs(sid).first()
        assertTrue(logs.all { it.lookupStatus == OutboundLogEntity.LOOKUP_API_OK && it.namaProduk == "PAPER ONE FC 75 GR A4" })
        val cache = db.productCacheDao().get("555")!!
        assertEquals(ProductCacheEntity.SOURCE_API, cache.source)
        assertEquals("PAPER ONE FC 75 GR A4", cache.namaProduk)

        val rec2 = repo.recordScan(sid, "555")!!
        assertEquals(OutboundLogEntity.LOOKUP_CACHED, rec2.log.lookupStatus)
        assertEquals("PAPER ONE FC 75 GR A4", rec2.log.namaProduk)
        assertFalse(rec2.needsLookup)
        val pivotRow = repo.observePivot(sid).first().single()
        assertEquals("555", pivotRow.skuId)
        assertEquals(2, pivotRow.totalQty)
        assertEquals(2, pivotRow.jumlahTransaksi)
    }

    @Test
    fun lookup_off_status_and_retry_after_enable() = runBlocking {
        val sid = repo.createSession("S", false)
        val rec = repo.recordScan(sid, "777")!!
        assertEquals(OutboundLogEntity.LOOKUP_OFF, rec.log.lookupStatus)
        assertFalse(rec.needsLookup)
        assertEquals(listOf("777"), repo.fallbackSkus(sid))
        repo.setAutoLookup(sid, true)
        assertEquals(listOf("777"), repo.fallbackSkus(sid))
        repo.applyLookup(sid, "777", "NAMA API")
        assertEquals(OutboundLogEntity.LOOKUP_API_OK, repo.observeLogs(sid).first().first().lookupStatus)
        assertEquals("NAMA API", repo.observePivot(sid).first().single().namaProduk)
        assertTrue(repo.fallbackSkus(sid).isEmpty())
    }

    @Test
    fun manual_qty_mode_dus_undo_and_delete_log() = runBlocking {
        val sid = repo.createSession("S", true)
        val rec = repo.addManualQty(sid, "0012345.0 ", 20, InputMode.MULTIPLIER, "4x5", now = 10)!!
        assertEquals("0012345", rec.log.skuId)
        assertEquals(20, rec.log.qty)
        assertEquals("4x5", rec.log.multiplierDetail)
        assertNull(repo.addManualQty(sid, "123", 0, InputMode.MANUAL, null))
        assertNull(repo.addManualQty(sid, "123", -3, InputMode.MANUAL, null))
        assertNull(repo.addManualQty(sid, "  ", 5, InputMode.MANUAL, null))
        assertEquals(20, repo.observePivot(sid).first().single().totalQty)

        val undone = repo.undoLatest(sid)!!
        assertEquals("4x5", undone.multiplierDetail)
        assertTrue(repo.observePivot(sid).first().isEmpty())
        assertNull(repo.undoLatest(sid))

        repo.recordScan(sid, "999")
        repo.recordScan(sid, "999")
        val logId = repo.observeLogs(sid).first().first().id
        repo.deleteLog(logId)
        assertEquals(1, repo.observePivot(sid).first().single().totalQty)
    }

    @Test
    fun update_sku_name_rename_finish_and_delete_all() = runBlocking {
        val sid = repo.createSession("  Kirim 1  ", true, now = 100)
        repo.recordScan(sid, "100")
        repo.recordScan(sid, "100")
        repo.updateSkuName(sid, "100", "  NAMA MANUAL  ")
        assertEquals("NAMA MANUAL", repo.observePivot(sid).first().single().namaProduk)
        repo.renameSession(sid, "  Transfer Order Baru ")
        assertEquals("Transfer Order Baru", repo.getSession(sid)!!.judul)

        repo.setStatus(sid, OutboundSessionEntity.SELESAI)
        assertNull(repo.recordScan(sid, "200"))
        assertNull(repo.addManualQty(sid, "200", 1, InputMode.MANUAL, null))
        assertNotNull(repo.getSession(sid))
        repo.setStatus(sid, OutboundSessionEntity.AKTIF)
        assertNotNull(repo.recordScan(sid, "200"))

        db.productCacheDao().upsert(ProductCacheEntity("200", "X", ProductCacheEntity.SOURCE_API, 1))
        repo.deleteAll()
        assertTrue(repo.observeSummaries().first().isEmpty())
        assertNull(db.productCacheDao().get("200"))
    }

    @Test
    fun scan_and_manual_create_new_sku_flags() = runBlocking {
        val sid = repo.createSession("S", true)
        val a = repo.recordScan(sid, "100")!!
        assertTrue(a.isNewSku)
        val b = repo.addManualQty(sid, "100", 2, InputMode.MANUAL, null)!!
        assertFalse(b.isNewSku)
        val c = repo.addManualQty(sid, "101", 3, InputMode.MANUAL, null)!!
        assertTrue(c.isNewSku)
    }

    @Test
    fun delete_session_removes_only_that_session_and_clear_keeps_cache() = runBlocking {
        val a = repo.createSession("Sesi A", true, now = 1)
        val b = repo.createSession("Sesi B", true, now = 2)
        repo.recordScan(a, "100", now = 10)
        repo.recordScan(b, "200", now = 11)
        db.productCacheDao().upsert(ProductCacheEntity("100", "NAMA", ProductCacheEntity.SOURCE_API, 1))

        repo.deleteSession(a)
        assertNull(repo.getSession(a))
        assertTrue(repo.getLogs(a).isEmpty())
        assertTrue(repo.getPivot(a).isEmpty())
        assertNotNull(repo.getSession(b))
        assertEquals(1, repo.getPivot(b).size)

        repo.clearSessions()
        assertTrue(repo.observeSummaries().first().isEmpty())
        assertEquals("NAMA", db.productCacheDao().get("100")?.namaProduk)
    }

    @Test
    fun total_qty_for_sku_sums_logs_of_that_sku_only() = runBlocking {
        val sid = repo.createSession("S", true)
        repo.recordScan(sid, "100")
        repo.recordScan(sid, "100")
        repo.addManualQty(sid, "100", 5, InputMode.MANUAL, null)
        repo.recordScan(sid, "200")
        assertEquals(7, repo.totalQtyForSku(sid, "100"))
        assertEquals(1, repo.totalQtyForSku(sid, "200"))
        assertEquals(0, repo.totalQtyForSku(sid, "999"))
    }
}
