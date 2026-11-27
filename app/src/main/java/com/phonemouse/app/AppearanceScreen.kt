package com.phonemouse.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Lets the user choose between a styled, colorable "mouse" appearance and
 * a plain two-button layout, and pick the theme color applied app-wide
 * to backgrounds and buttons on both main screens (FR \u2014 appearance).
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppearanceScreen(appState: AppUiState, onBack: () -> Unit) {
    var style by appState.mouseStyle
    var color by appState.themeColor

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text("Appearance", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Control style and app colour",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "CONTROL STYLE",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = style == MouseStyle.MOUSE,
                onClick = { style = MouseStyle.MOUSE },
                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
            ) { Text("Mouse") }
            SegmentedButton(
                selected = style == MouseStyle.BUTTONS_ONLY,
                onClick = { style = MouseStyle.BUTTONS_ONLY },
                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
            ) { Text("Buttons only") }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "PREVIEW",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (style == MouseStyle.MOUSE) {
                MousePreview(color = color)
            } else {
                ButtonsOnlyPreview(color = color)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            "APP COLOUR",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MouseColors.swatches.forEach { swatch ->
                val selected = swatch == color
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            BorderStroke(if (selected) 2.dp else 0.dp, Color.White),
                            shape = CircleShape
                        )
                        .clickable { color = swatch },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MousePreview(color: Color) {
    // A flat, stylized mouse shape — not a true 3D render. See project
    // notes: true 3D would need a rendering engine (e.g. Filament) and is
    // scoped as a later stretch goal, not part of this build.
    Box(
        modifier = Modifier
            .size(width = 110.dp, height = 160.dp)
            .background(color, shape = RoundedCornerShape(50.dp, 50.dp, 32.dp, 32.dp))
    )
}

@Composable
private fun ButtonsOnlyPreview(color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(color, shape = RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { Text("Left button", color = Color.White) }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(color, shape = RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { Text("Right button", color = Color.White) }
    }
}
