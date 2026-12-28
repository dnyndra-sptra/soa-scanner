package com.agentsdeck.soascanner.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.agentsdeck.soascanner.model.ItemStatus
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
class TransferRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: TransferRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TransferRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun scan_quick_plus_one_updates_counts_and_unknown_log() = runBlocking {
        val sid = repo.createSession(
            "Transfer Order 0247", "TO_0247_EDP.xlsx", listOf(
                NewItem(1, "0012345", "PAPER ONE FC 75 GR A4", 2),
                NewItem(2, "0045210", "BUKU TULIS SIDU 38 LBR", 1)
            )
        )
        val r1 = repo.recordScan(sid, "0012345")
        assertEquals(ItemStatus.KURANG, r1.status)
        assertEquals(1, r1.scannedAfter)
        val r2 = repo.recordScan(sid, " 0012345 ")
        assertEquals(ItemStatus.PAS, r2.status)
        val r3 = repo.recordScan(sid, "0012345")
        assertEquals(ItemStatus.LEBIH, r3.status)
        val r4 = repo.recordScan(sid, "0099112")
        assertEquals(ItemStatus.TIDAK_DI_LIST, r4.status)
        assertNull(r4.itemId)

        val sum = repo.observeSummaries().first().single()
        assertEquals(2, sum.total)
        assertEquals(0, sum.pas)
        assertEquals(1, sum.lebih)
        assertEquals(0, sum.kurang)
        assertEquals(1, sum.belum)

        val logs = repo.observeLogs(sid).first()
        assertEquals(4, logs.size)
        assertEquals("0099112", logs.first().rawBarcode)
        assertEquals("Tidak ada di list EDP", logs.first().namaProdukSnapshot)
        assertEquals(3, repo.observeItems(sid).first().first { it.skuId == "0012345" }.scannedQty)
    }

    @Test
    fun duplicate_sku_routes_to_first_row_not_complete() = runBlocking {
        val sid = repo.createSession(
            "DUP", "dup.xlsx", listOf(
                NewItem(1, "DUP-1", "Pertama", 1),
                NewItem(2, "DUP-1", "Kedua", 1)
            )
        )
        val a = repo.recordScan(sid, "dup-1")
        assertEquals("Pertama", a.productName)
        val b = repo.recordScan(sid, "DUP-1")
        assertEquals("Kedua", b.productName)
        val c = repo.recordScan(sid, "DUP-1")
        assertEquals("Pertama", c.productName)
        assertEquals(ItemStatus.LEBIH, c.status)
    }

    @Test
    fun manual_mode_dus_undo_and_delete_log() = runBlocking {
        val sid = repo.createSession("TO", "f.xlsx", listOf(NewItem(1, "0012345", "PAPER", 20)))
        val item = repo.observeItems(sid).first().first()
        val res = repo.addManualQty(sid, item.id, 20, InputMode.MULTIPLIER, "4x5")!!
        assertEquals(ItemStatus.PAS, res.status)
        assertEquals(20, res.scannedAfter)
        assertEquals(20, repo.observeItems(sid).first().first().scannedQty)

        val deleted = repo.undoLatest(sid)
        assertNotNull(deleted)
        assertEquals("4x5", deleted!!.log.multiplierDetail)
        assertEquals(0, repo.observeItems(sid).first().first().scannedQty)
        assertNull(repo.undoLatest(sid))

        repo.addManualQty(sid, item.id, 5, InputMode.MANUAL, null)!!
        assertEquals(5, repo.observeItems(sid).first().first().scannedQty)
        val logId = repo.observeLogs(sid).first().first().id
        repo.deleteLog(logId)
        assertEquals(0, repo.observeItems(sid).first().first().scannedQty)
        assertTrue(repo.observeLogs(sid).first().isEmpty())
    }

    @Test
    fun notes_checklist_rename_finish_reset_and_delete_all() = runBlocking {
        val sid = repo.createSession(
            "Transfer Order 0247", "TO_0247_EDP.xlsx",
            listOf(NewItem(1, "0012345", "PAPER", 2))
        )
        val item = repo.observeItems(sid).first().first()
        repo.setNote(item.id, "  dus penyok  ")
        repo.setChecked(item.id, true)
        val updated = repo.observeItems(sid).first().first()
        assertEquals("dus penyok", updated.note)
        assertTrue(updated.checkedOnPaper)
        repo.renameSession(sid, "  TO 0247 — Depok  ")
        assertEquals("TO 0247 — Depok", repo.getSession(sid)!!.nama)

        repo.recordScan(sid, "0012345")
        assertTrue(repo.resetLatestActive())
        assertEquals(0, repo.observeItems(sid).first().first().scannedQty)
        assertTrue(repo.observeLogs(sid).first().isEmpty())

        repo.setStatus(sid, SessionEntity.SELESAI)
        assertFalse(repo.resetLatestActive())
        repo.deleteAllSessions()
        assertTrue(repo.observeSummaries().first().isEmpty())
    }

    @Test
    fun suggest_order_name_from_file() = runBlocking {
        assertEquals("Transfer Order 0247", repo.suggestOrderName("TO_0247_EDP.xlsx"))
        assertEquals("Transfer Order 0001", repo.suggestOrderName("edp.xlsx"))
    }

    @Test
    fun delete_session_removes_items_and_logs_only_for_that_order() = runBlocking {
        val a = repo.createSession("A", "a.xlsx", listOf(NewItem(1, "111", "P1", 2)))
        val b = repo.createSession("B", "b.xlsx", listOf(NewItem(1, "222", "P2", 1)))
        repo.recordScan(a, "111")
        repo.recordScan(a, "999")
        repo.recordScan(b, "222")

        repo.deleteSession(a)
        assertNull(repo.getSession(a))
        assertTrue(repo.observeItems(a).first().isEmpty())
        assertTrue(repo.observeLogs(a).first().isEmpty())
        assertNotNull(repo.getSession(b))
        assertEquals(1, repo.observeItems(b).first().size)
        assertEquals(1, repo.observeLogs(b).first().size)

        repo.deleteSession(b)
        assertTrue(repo.observeSummaries().first().isEmpty())
        assertTrue(db.itemDao().observeBySession(b).first().isEmpty())
    }

    @Test
    fun scan_announcement_counts_kurang_pas_lebih_in_pcs() = runBlocking {
        val sid = repo.createSession(
            "TO", "to.xlsx",
            listOf(
                NewItem(1, "111", "P1", 3),
                NewItem(2, "222", "P2", 2),
                NewItem(3, "333", "P3", 1)
            )
        )
        repo.recordScan(sid, "111")
        var a = repo.scanAnnouncement(sid)
        assertEquals(2, a.kurangPcs) // 111 sisa 2
        assertEquals(0, a.pasPcs)
        assertEquals(0, a.lebihPcs)
        repo.recordScan(sid, "111")
        repo.recordScan(sid, "111") // 111 pas 3
        repo.recordScan(sid, "111") // 111 lebih 1
        repo.recordScan(sid, "222") // 222 baru 1 dari 2
        repo.recordScan(sid, "333") // 333 pas 1
        a = repo.scanAnnouncement(sid)
        assertEquals(1, a.kurangPcs) // 222 sisa 1
        assertEquals(1, a.pasPcs)    // 333 pas 1 pcs (111 sudah lebih, tidak dihitung pas)
        assertEquals(1, a.lebihPcs)  // 111 kelebihan 1
        assertEquals("Kurang 1 pcs, pas 1 pcs, lebih 1 pcs", a.text())
    }
}
