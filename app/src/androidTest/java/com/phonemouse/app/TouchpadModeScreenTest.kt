package com.phonemouse.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.up
import androidx.compose.ui.test.longClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented UI tests for touchpad mode. The phone is NOT connected to a PC
 * in these tests (PhoneMouseHidController ignores all input while
 * disconnected), so the "while not connected" test cases can be checked
 * automatically: the screen must stay up and not crash.
 *
 * Run: right-click this file > Run 'TouchpadModeScreenTest'
 */
class TouchpadModeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var state: AppUiState
    private var exited = false
    private var openedCamera = false

    private fun show(color: Color = MouseColors.Blue) {
        state = AppUiState()
        state.themeColor.value = color
        exited = false
        openedCamera = false
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val controller = PhoneMouseHidController(context)
        composeRule.setContent {
            MaterialTheme {
                TouchpadModeScreen(
                    appState = state,
                    hidController = controller,
                    connected = false,
                    onExit = { exited = true },
                    onOpenAppearance = {},
                    onOpenSettings = {},
                    onOpenCamera = { openedCamera = true }
                )
            }
        }
    }

    private fun assertStillOnTouchpad() {
        composeRule.onNodeWithText("TOUCHPAD SURFACE").assertIsDisplayed()
    }

    // The touchpad screen shows its pad label, buttons and status.
    @Test
    fun touchpad_showsControls() {
        show()
        assertStillOnTouchpad()
        composeRule.onNodeWithText("Left").assertIsDisplayed()
        composeRule.onNodeWithText("Right").assertIsDisplayed()
        composeRule.onNodeWithText("Exit").assertIsDisplayed()
        composeRule.onNodeWithText("SCROLL").assertIsDisplayed()
        composeRule.onNodeWithText("Not connected").assertIsDisplayed()
    }

    // TP_MOVE_002: dragging one finger while not connected does not crash.
    @Test
    fun dragWhileNotConnected_doesNotCrash() {
        show()
        composeRule.onNodeWithText("TOUCHPAD SURFACE").performTouchInput { swipeRight() }
        assertStillOnTouchpad()
    }

    // TP_TAP_001 / TP_TAP_002 (no-crash side): single and double taps while not connected.
    @Test
    fun tapsWhileNotConnected_doNotCrash() {
        show()
        composeRule.onNodeWithText("TOUCHPAD SURFACE").performTouchInput { click() }
        composeRule.onNodeWithText("TOUCHPAD SURFACE").performTouchInput { click() }
        assertStillOnTouchpad()
    }

    // TP_SCRL_001 (no-crash side): two-finger drag upward does not crash.
    @Test
    fun twoFingerScroll_doesNotCrash() {
        show()
        composeRule.onNodeWithText("TOUCHPAD SURFACE").performTouchInput {
            down(0, Offset(100f, 400f))
            down(1, Offset(200f, 400f))
            moveTo(0, Offset(100f, 300f))
            moveTo(1, Offset(200f, 300f))
            up(0)
            up(1)
        }
        assertStillOnTouchpad()
    }

    // TP_SCRL_002: one-finger drag scrolling is off by default; the SCROLL button turns it on and off.
    @Test
    fun scrollButton_togglesOneFingerScroll() {
        show()
        assertFalse(state.oneFingerScroll.value)
        composeRule.onNodeWithText("SCROLL").performClick()
        composeRule.waitForIdle()
        assertTrue(state.oneFingerScroll.value)
        composeRule.onNodeWithText("SCROLL").performClick()
        composeRule.waitForIdle()
        assertFalse(state.oneFingerScroll.value)
    }

    // TP_SCRL_001 with the one-finger scroll mode on: upward swipe does not crash.
    @Test
    fun oneFingerScrollMode_dragDoesNotCrash() {
        show()
        state.oneFingerScroll.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("TOUCHPAD SURFACE").performTouchInput { swipeUp() }
        assertStillOnTouchpad()
    }

    // TP_BTN_001 / TP_BTN_002 / TP_BTN_003: pressing Left and Right while not connected does not crash.
    @Test
    fun leftAndRightButtons_whileNotConnected_doNotCrash() {
        show()
        composeRule.onNodeWithText("Left").performTouchInput { down(center); up() }
        composeRule.onNodeWithText("Right").performTouchInput { down(center); up() }
        composeRule.onNodeWithText("Left").performTouchInput { longClick() }
        assertStillOnTouchpad()
    }

    // TP_EXIT_001: the Exit button leaves touchpad mode.
    @Test
    fun exitButton_leavesTouchpad() {
        show()
        composeRule.onNodeWithText("Exit").performClick()
        assertTrue(exited)
    }

    // Camera | Touchpad switch: tapping "Camera" asks to switch to camera mode.
    @Test
    fun modeSwitch_cameraHalf_switchesToCamera() {
        show()
        composeRule.onNodeWithText("Touchpad").assertIsDisplayed()
        composeRule.onNodeWithText("Camera").performClick()
        assertTrue(openedCamera)
    }

    // AP_COLR_001 / AP_COLR_002: the screen shows its content on blue, white and black themes.
    @Test
    fun differentThemeColours_keepContentVisible() {
        for (color in listOf(MouseColors.Blue, Color.White, MouseColors.Black)) {
            show(color)
            assertStillOnTouchpad()
            composeRule.onNodeWithText("Exit").assertIsDisplayed()
            assertEquals(color, state.themeColor.value)
        }
    }
}
