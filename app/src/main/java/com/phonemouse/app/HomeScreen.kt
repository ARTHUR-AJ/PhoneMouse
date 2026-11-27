package com.phonemouse.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The app's front door. Rather than dropping straight into a mode (the
 * original design), this is a hub: pick Camera or Touchpad mode, jump to
 * Settings/Appearance, or re-pick the app's accent color — all in one
 * glance, with the real Bluetooth connection state up top.
 */
@Composable
fun HomeScreen(
    appState: AppUiState,
    connected: Boolean,
    pairedDeviceCount: Int,
    onOpenCamera: () -> Unit,
    onOpenTouchpad: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppearance: () -> Unit
) {
    val accent by appState.themeColor

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Header: tiny brand mark. The colour is changed from the Appearance
        // page only (the quick swatches that used to sit here were removed).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(accent, shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "PhoneMouse",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "BLUETOOTH HID MOUSE",
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
        Text(
            "PhoneMouse",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "Camera as the sensor · screen as the touchpad",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Connection status — the thing a user checks first before trying
        // to use either mode, so it sits above both mode cards.
        HomeCard(onClick = onOpenSettings) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconBadge(
                    icon = if (connected) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                    accent = accent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (connected) "Connected" else "No computer connected",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (pairedDeviceCount == 0) {
                            "No paired devices yet"
                        } else {
                            "$pairedDeviceCount paired device" + if (pairedDeviceCount == 1) "" else "s"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Pill(text = if (connected) "Manage" else "Pair", accent = accent, onClick = onOpenSettings)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        ModeCard(
            icon = Icons.Default.PhotoCamera,
            title = "Camera mode",
            description = "Point the phone at any surface — frame-to-frame shift drives the cursor",
            controls = "controls: Left · Right",
            accent = accent,
            onClick = onOpenCamera
        )

        Spacer(modifier = Modifier.height(12.dp))

        ModeCard(
            icon = Icons.Default.TouchApp,
            title = "Touchpad mode",
            description = "Drag anywhere on the screen to move the pointer, tap to click",
            controls = "controls: round L · R · scroll",
            accent = accent,
            onClick = onOpenTouchpad
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            SmallCard(
                icon = Icons.Default.Settings,
                title = "Settings",
                subtitle = "Sensitivity · Bluetooth",
                modifier = Modifier.weight(1f),
                onClick = onOpenSettings
            )
            SmallCard(
                icon = Icons.Default.Palette,
                title = "Appearance",
                subtitle = "Style · app colour",
                modifier = Modifier.weight(1f),
                onClick = onOpenAppearance
            )
        }
    }
}

@Composable
private fun HomeCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun ModeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    controls: String,
    accent: Color,
    onClick: () -> Unit
) {
    HomeCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            IconBadge(icon = icon, accent = accent)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    controls,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SmallCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun IconBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(accent.copy(alpha = 0.18f), shape = RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent)
    }
}

@Composable
private fun Pill(text: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}
