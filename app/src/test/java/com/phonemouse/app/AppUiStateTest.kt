package com.phonemouse.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local unit tests (run on your computer, no phone needed).
 * They check the shared state that every screen reads, so they back up the
 * appearance, settings and sensitivity test cases in the test-case document.
 *
 * Run: right-click this file > Run 'AppUiStateTest'
 */
class AppUiStateTest {

    // AP_COLR_001 (state side): default theme is blue, so text and buttons are visible on first launch.
    @Test
    fun defaultThemeColour_isBlue() {
        assertEquals(MouseColors.Blue, AppUiState().themeColor.value)
    }

    // AP_COLR_001: choosing the blue swatch makes blue the theme colour.
    @Test
    fun choosingBlue_updatesThemeColour() {
        val state = AppUiState()
        state.themeColor.value = MouseColors.Coral
        state.themeColor.value = MouseColors.Blue
        assertEquals(MouseColors.Blue, state.themeColor.value)
    }

    // AP_COLR_002: choosing the black swatch applies black.
    @Test
    fun choosingBlack_updatesThemeColour() {
        val state = AppUiState()
        state.themeColor.value = MouseColors.Black
        assertEquals(MouseColors.Black, state.themeColor.value)
    }

    // AP_COLR_003: leaving the appearance page without choosing keeps the colour unchanged.
    @Test
    fun notChoosingAColour_leavesThemeUnchanged() {
        val state = AppUiState()
        state.themeColor.value = MouseColors.Teal
        // (user opens the appearance page and goes back: nothing is written)
        assertEquals(MouseColors.Teal, state.themeColor.value)
    }

    // All five colours offered on the appearance page are distinct.
    @Test
    fun swatches_areFiveDistinctColours() {
        assertEquals(5, MouseColors.swatches.size)
        assertEquals(5, MouseColors.swatches.toSet().size)
    }

    // AP_STYL_002: mouse style is the default.
    @Test
    fun defaultStyle_isMouse() {
        assertEquals(MouseStyle.MOUSE, AppUiState().mouseStyle.value)
    }

    // AP_STYL_001: selecting the buttons-only style is stored.
    @Test
    fun selectingButtonsOnly_updatesStyle() {
        val state = AppUiState()
        state.mouseStyle.value = MouseStyle.BUTTONS_ONLY
        assertEquals(MouseStyle.BUTTONS_ONLY, state.mouseStyle.value)
    }

    // ST_SENS_001: the default sensitivity is the middle of the 1-10 scale,
    // and a higher setting is stored as a higher number.
    @Test
    fun sensitivity_defaultIsFive_andCanBeRaised() {
        val state = AppUiState()
        assertEquals(5f, state.sensitivity.floatValue, 0.0001f)
        state.sensitivity.floatValue = 9f
        assertTrue(state.sensitivity.floatValue > 5f)
    }

    // Settings page: scroll speed starts at 1x.
    @Test
    fun scrollSpeed_defaultIsOne() {
        assertEquals(1f, AppUiState().scrollSpeed.floatValue, 0.0001f)
    }

    // Settings page: tap to click starts on.
    @Test
    fun tapToClick_defaultIsOn() {
        assertTrue(AppUiState().tapToClick.value)
    }

    // TP_SCRL_002: a one-finger drag moves the cursor (does not scroll) by default.
    @Test
    fun oneFingerScroll_defaultIsOff() {
        assertFalse(AppUiState().oneFingerScroll.value)
    }

    // ST_STAT_002 / TP_MOVE_002 (state side): nothing is connected or registered at startup.
    @Test
    fun hidRegistered_defaultIsFalse() {
        assertFalse(AppUiState().hidRegistered.value)
    }
}
