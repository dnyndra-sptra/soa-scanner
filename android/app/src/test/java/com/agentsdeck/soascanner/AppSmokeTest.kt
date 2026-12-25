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
    fun splash_reaches_home_and_import_screen_opens() {
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("Import File EDP").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("SOA Scanner").assertExists()
        rule.onNodeWithText("Import File EDP").performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("Pilih File EDP").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Pilih File EDP").assertExists()
    }
}
