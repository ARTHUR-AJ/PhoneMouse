package com.phonemouse.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the Home screen (run on a phone or emulator).
 * Run: right-click this file > Run 'HomeScreenTest'
 */
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var opened = ""

    private fun show(connected: Boolean, paired: Int = 0) {
        opened = ""
        composeRule.setContent {
            MaterialTheme {
                HomeScreen(
                    appState = AppUiState(),
                    connected = connected,
                    pairedDeviceCount = paired,
                    onOpenCamera = { opened = "camera" },
                    onOpenTouchpad = { opened = "touchpad" },
                    onOpenSettings = { opened = "settings" },
                    onOpenAppearance = { opened = "appearance" }
                )
            }
        }
    }

    // Home shows both modes and the two shortcut cards.
    @Test
    fun home_showsModesAndShortcuts() {
        show(connected = false)
        assertTrue(composeRule.onAllNodesWithText("PhoneMouse").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("Camera mode").assertIsDisplayed()
        composeRule.onNodeWithText("Touchpad mode").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
    }

    // ST_STAT_002 (home side): not connected is shown, never "Connected".
    @Test
    fun home_notConnected_showsNoComputerConnected() {
        show(connected = false)
        composeRule.onNodeWithText("No computer connected").assertIsDisplayed()
        composeRule.onAllNodesWithText("Connected").assertCountEqualsZero()
    }

    // ST_STAT_001 (home side): connected is shown.
    @Test
    fun home_connected_showsConnected() {
        show(connected = true, paired = 1)
        composeRule.onNodeWithText("Connected").assertIsDisplayed()
    }

    // The old colour swatches at the top right were removed; the Pair button is the only pill.
    @Test
    fun home_notConnected_showsPairButton() {
        show(connected = false)
        composeRule.onNodeWithText("Pair").assertIsDisplayed()
    }

    // CM_OPEN_001 (navigation side): Camera mode card opens camera mode.
    @Test
    fun tappingCameraMode_opensCamera() {
        show(connected = false)
        composeRule.onNodeWithText("Camera mode").performClick()
        assertEquals("camera", opened)
    }

    // Touchpad mode card opens touchpad mode.
    @Test
    fun tappingTouchpadMode_opensTouchpad() {
        show(connected = false)
        composeRule.onNodeWithText("Touchpad mode").performClick()
        assertEquals("touchpad", opened)
    }

    @Test
    fun tappingSettings_opensSettings() {
        show(connected = false)
        composeRule.onNodeWithText("Settings").performClick()
        assertEquals("settings", opened)
    }

    @Test
    fun tappingAppearance_opensAppearance() {
        show(connected = false)
        composeRule.onNodeWithText("Appearance").performClick()
        assertEquals("appearance", opened)
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountEqualsZero() {
    assertEquals(0, fetchSemanticsNodes().size)
}
