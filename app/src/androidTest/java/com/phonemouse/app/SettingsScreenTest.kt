package com.phonemouse.app

import android.Manifest
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for the Settings screen.
 * Run: right-click this file > Run 'SettingsScreenTest'
 */
class SettingsScreenTest {

    // The Settings page reads the paired-device list, which needs the
    // Bluetooth permission on Android 12+.
    @get:Rule(order = 0)
    val permissionRule: GrantPermissionRule =
        if (Build.VERSION.SDK_INT >= 31) GrantPermissionRule.grant(Manifest.permission.BLUETOOTH_CONNECT)
        else GrantPermissionRule.grant()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private lateinit var state: AppUiState

    private fun show(connected: Boolean) {
        state = AppUiState()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val controller = PhoneMouseHidController(context)
        composeRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    appState = state,
                    hidController = controller,
                    connected = connected,
                    onBack = {}
                )
            }
        }
    }

    private fun sliders() = composeRule.onAllNodes(
        SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
    )

    // ST_STAT_001: connected status is shown when the phone is connected.
    @Test
    fun connected_showsConnected() {
        show(connected = true)
        composeRule.onNodeWithText("Connected").assertIsDisplayed()
    }

    // ST_STAT_002: not-connected status is shown (and "Connected" alone is not).
    @Test
    fun notConnected_showsNotConnected() {
        show(connected = false)
        composeRule.onNodeWithText("Not connected").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(androidx.compose.ui.test.hasText("Connected")).fetchSemanticsNodes().size)
    }

    // The pointer settings are all on the page.
    @Test
    fun pointerSettings_areShown() {
        show(connected = false)
        composeRule.onNodeWithText("Sensitivity").assertIsDisplayed()
        composeRule.onNodeWithText("Scroll speed").assertIsDisplayed()
        composeRule.onNodeWithText("Tap to click").assertIsDisplayed()
    }

    // ST_SENS_001: dragging the sensitivity slider to the top gives the maximum value.
    @Test
    fun sensitivitySlider_toMaximum() {
        show(connected = false)
        sliders()[0].performSemanticsAction(SemanticsActions.SetProgress) { it(10f) }
        composeRule.waitForIdle()
        assertEquals(10f, state.sensitivity.floatValue, 0.01f)
    }

    // ST_SENS_002: the slider stops at its minimum and cannot go lower.
    @Test
    fun sensitivitySlider_stopsAtMinimum() {
        show(connected = false)
        sliders()[0].performSemanticsAction(SemanticsActions.SetProgress) { it(-50f) }
        composeRule.waitForIdle()
        assertEquals(1f, state.sensitivity.floatValue, 0.01f)
    }

    // Scroll speed slider changes the shared scroll speed, within 0.5x-3x.
    @Test
    fun scrollSpeedSlider_staysInRange() {
        show(connected = false)
        sliders()[1].performSemanticsAction(SemanticsActions.SetProgress) { it(100f) }
        composeRule.waitForIdle()
        assertTrue(state.scrollSpeed.floatValue <= 3.001f)
        sliders()[1].performSemanticsAction(SemanticsActions.SetProgress) { it(-100f) }
        composeRule.waitForIdle()
        assertTrue(state.scrollSpeed.floatValue >= 0.499f)
    }

    // Tap to click can be switched off and on again.
    @Test
    fun tapToClickSwitch_togglesState() {
        show(connected = false)
        assertTrue(state.tapToClick.value)
        composeRule.onNode(isToggleable()).performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFalse(state.tapToClick.value)
        composeRule.onNode(isToggleable()).performClick()
        composeRule.waitForIdle()
        assertTrue(state.tapToClick.value)
    }
}
