package com.agentsdeck.soascanner

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppSmokeTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun splash_start_recek_reaches_import_screen() {
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("Recek Transfer Order").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Transfer Order").assertExists()
        rule.onNodeWithText("Recek Transfer Order").performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("Import File EDP").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Recek Transfer Order").assertExists()
        rule.onNodeWithText("Import File EDP").performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("Pilih File EDP").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Pilih File EDP").assertExists()
    }

    @Test
    fun start_outbound_creates_session_and_opens_empty_rekap() {
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("Transfer Order").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Transfer Order").performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("Buat Sesi Baru").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Belum ada sesi Transfer Order").assertExists()

        rule.onNodeWithText("Buat Sesi Baru").performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("Mulai Scan").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Tambahkan Nama Produk Otomatis").assertExists()
        rule.onNodeWithText("Mulai Scan").performClick()

        // Layar scan: tanpa izin kamera, UI tetap tampil (fallback manual)
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("Input SKU").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Riwayat").assertExists()
        rule.onNodeWithText("Tambahkan Nama Produk Otomatis").assertExists()

        rule.onNodeWithText("Rekap").performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("Rekap Transfer Order").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Belum ada data scan").assertExists()
        rule.onNodeWithText("Kembali ke Scan").assertExists()
    }
}
