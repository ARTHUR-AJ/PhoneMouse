package com.phonemouse.app

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color

enum class MouseStyle { MOUSE, BUTTONS_ONLY }

/**
 * Holds the state that must be shared across screens: the chosen theme
 * color (applies to background + buttons app-wide), the appearance style
 * (styled mouse vs. plain buttons-only layout), and cursor sensitivity.
 * A single instance is created in MainActivity and passed down, so every
 * screen reads and writes the same state.
 */
class AppUiState {
    val themeColor: MutableState<Color> = mutableStateOf(MouseColors.Blue)
    val mouseStyle: MutableState<MouseStyle> = mutableStateOf(MouseStyle.MOUSE)
    val sensitivity = mutableFloatStateOf(5f) // 1-10 scale, FR8
    val selectedAddress: MutableState<String?> = mutableStateOf(null)
    val hidRegistered: MutableState<Boolean> = mutableStateOf(false)
    val status: MutableState<String> = mutableStateOf("")

    // When on, a ONE-finger drag on the touchpad scrolls instead of moving
    // the cursor (two-finger scroll keeps working either way). Lives here
    // rather than inside the screen so the choice survives leaving and
    // re-entering touchpad mode.
    val oneFingerScroll: MutableState<Boolean> = mutableStateOf(false)

    // Extra pointer settings shown on the Settings page.
    val scrollSpeed = mutableFloatStateOf(1f)                       // 0.5x - 3x multiplier on scroll
    val tapToClick: MutableState<Boolean> = mutableStateOf(true)    // tap the surface = left click
}

object MouseColors {
    val Black = Color(0xFF2C2C2A)
    val Blue = Color(0xFF185FA5)
    val Coral = Color(0xFF993C1D)
    val Teal = Color(0xFF0F6E56)
    val Purple = Color(0xFF534AB7)

    val swatches = listOf(Black, Blue, Coral, Teal, Purple)
}
