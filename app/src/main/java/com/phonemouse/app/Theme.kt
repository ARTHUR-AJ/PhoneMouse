package com.phonemouse.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * One dark scheme for the whole app. Camera/Touchpad mode already paint
 * their own full-screen background (the user's chosen mouse color), but
 * Settings and Appearance were falling back to Material3's default LIGHT
 * scheme — that's why they looked like a different, unfinished app next
 * to the two main screens. Wrapping everything in this theme keeps every
 * screen in the same dark, "device" register.
 */
private val AppDarkColors = darkColorScheme(
    primary = Color(0xFFBFC4CC),
    onPrimary = Color(0xFF15161A),
    background = Color(0xFF15161A),
    onBackground = Color(0xFFEAE9EC),
    surface = Color(0xFF1C1E24),
    onSurface = Color(0xFFEAE9EC),
    surfaceVariant = Color(0xFF262932),
    onSurfaceVariant = Color(0xFFB7BAC2),
    outline = Color(0xFF3A3D47)
)

@Composable
fun PhoneMouseTheme(content: @Composable () -> Unit) {
    // Always dark, on purpose: this is a device-control app, not a
    // document you read for a while, so it doesn't need to track the
    // system's light/dark switch the way a reading app would.
    MaterialTheme(colorScheme = AppDarkColors, content = content)
}
