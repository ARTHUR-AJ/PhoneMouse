package com.phonemouse.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max

/**
 * Touchpad-mode screen: a light, "paper-like" pad that takes whatever colour
 * the user picked (white, blue, ...). All text/icons switch between dark and
 * light automatically ([inkFor]) so they stay readable on any colour.
 *
 *  - One-finger drag moves the cursor (or scrolls if SCROLL is switched on).
 *  - Two-finger drag scrolls.
 *  - A clean tap sends a left click, if "Tap to click" is on in Settings.
 *
 * [onOpenCamera] is optional so existing callers keep compiling; when given,
 * the "Camera" half of the Camera | Touchpad pill switches modes.
 */
@Composable
fun TouchpadModeScreen(
    appState: AppUiState,
    hidController: PhoneMouseHidController,
    connected: Boolean,
    onExit: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCamera: (() -> Unit)? = null
) {
    val themeColor by appState.themeColor
    val sensitivity by appState.sensitivity
    val scrollSpeed by appState.scrollSpeed
    val tapToClick by appState.tapToClick
    var oneFingerScroll by appState.oneFingerScroll

    val ink = inkFor(themeColor)          // text / icon colour that contrasts with the pad
    val soft = ink.copy(alpha = 0.08f)    // faint fill for chips and buttons
    val line = ink.copy(alpha = 0.18f)    // grid + borders

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColor)
            .drawBehind {
                // Faint grid so the pad looks like a surface, not a blank screen.
                val step = 48.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(line.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(line.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
                // Dashed rounded border inset from the screen edge.
                val inset = 12.dp.toPx()
                drawRoundRect(
                    color = line,
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(28.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))
                    )
                )
            }
            .pointerInput(sensitivity, scrollSpeed, tapToClick, oneFingerScroll) {
                touchpadGestures(
                    sensitivity, scrollSpeed, tapToClick, oneFingerScroll, hidController
                )
            }
    ) {
        // ---- top row: appearance button (left) and connection badge (right)
        IconButton(
            onClick = onOpenAppearance,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(24.dp)
                .background(soft, shape = CircleShape)
        ) {
            Icon(Icons.Default.Palette, contentDescription = "Appearance", tint = ink)
        }

        StatusBadge(
            connected = connected,
            ink = ink,
            soft = soft,
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(24.dp)
        )

        // ---- centre: label + hint
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "TOUCHPAD SURFACE",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = ink.copy(alpha = 0.55f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Drag to move · two fingers to scroll" +
                    if (tapToClick) " · tap to click" else "",
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.45f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 48.dp)
            )
        }

        // ---- right edge: SCROLL toggle (one-finger scroll on/off)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
                .size(64.dp)
                .clip(CircleShape)
                .background(if (oneFingerScroll) ink else soft)
                .border(1.dp, line, CircleShape)
                .clickable { oneFingerScroll = !oneFingerScroll },
            contentAlignment = Alignment.Center
        ) {
            Text(
                "SCROLL",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (oneFingerScroll) themeColor else ink
            )
        }

        // ---- bottom: Left / Right buttons, then Exit pill + mode pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RoundMouseButton(
                    label = "Left", ink = ink, soft = soft, line = line,
                    onPress = { hidController.sendClick(1, true) },
                    onRelease = { hidController.sendClick(1, false) }
                )
                RoundMouseButton(
                    label = "Right", ink = ink, soft = soft, line = line,
                    onPress = { hidController.sendClick(2, true) },
                    onRelease = { hidController.sendClick(2, false) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Exit pill with chevron
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(soft)
                        .border(1.dp, line, RoundedCornerShape(50))
                        .clickable(onClick = onExit)
                        .padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = null, tint = ink)
                    Text("Exit", color = ink, style = MaterialTheme.typography.labelLarge)
                }

                // Camera | Touchpad segmented pill (Touchpad is the active half)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(soft)
                        .border(1.dp, line, RoundedCornerShape(50))
                        .padding(4.dp)
                ) {
                    Text(
                        "Camera",
                        color = ink,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = onOpenCamera != null) { onOpenCamera?.invoke() }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Text(
                        "Touchpad",
                        color = themeColor,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ink)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/** Dark ink on light colours, white ink on dark colours. */
private fun inkFor(background: Color): Color =
    if (background.luminance() > 0.5f) Color(0xFF1B1B1F) else Color.White

/** Compact connection indicator: coloured dot + short word. */
@Composable
private fun StatusBadge(
    connected: Boolean,
    ink: Color,
    soft: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(soft)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(
                    if (connected) Color(0xFF2FAE5F) else Color(0xFFE2574C),
                    shape = CircleShape
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            if (connected) "Connected" else "Not connected",
            color = ink,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

/**
 * One-finger drag -> cursor move, two-finger drag -> scroll, clean tap ->
 * click. Uses the three Settings toggles:
 *  - [scrollSpeed]  multiplies every scroll amount,
 *  - [tapToClick]   enables/disables the tap-to-click gesture.
 */
private suspend fun PointerInputScope.touchpadGestures(
    sensitivity: Float,
    scrollSpeed: Float,
    tapToClick: Boolean,
    oneFingerScroll: Boolean,
    hidController: PhoneMouseHidController
) {
    val scale = sensitivity / 5f

    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var totalMovement = 0f
        var maxPointers = 1

        while (true) {
            val event = awaitPointerEvent()
            val changes = event.changes
            val activePointers = changes.count { it.pressed }
            maxPointers = max(maxPointers, activePointers)

            if (activePointers >= 2) {
                var dySum = 0f
                var n = 0
                for (c in changes) {
                    if (c.pressed) {
                        dySum += c.position.y - c.previousPosition.y
                        n++
                    }
                    c.consume()
                }
                if (n > 0) {
                    val avgDy = dySum / n
                    if (abs(avgDy) > TOUCH_NOISE_THRESHOLD) {
                        hidController.sendScroll(-avgDy * scale * scrollSpeed)
                    }
                }
            } else if (activePointers == 1) {
                val c = changes.first { it.pressed }
                val dx = c.position.x - c.previousPosition.x
                val dy = c.position.y - c.previousPosition.y
                totalMovement += abs(dx) + abs(dy)
                if (maxPointers == 1) {
                    if (oneFingerScroll) {
                        if (abs(dy) > TOUCH_NOISE_THRESHOLD) {
                            hidController.sendScroll(-dy * scale * scrollSpeed)
                        }
                    } else {
                        hidController.sendMove(dx * scale, dy * scale)
                    }
                }
                c.consume()
            }

            if (changes.none { it.pressed }) break
        }

        if (tapToClick && maxPointers == 1 && totalMovement < TAP_SLOP) {
            hidController.sendClick(1, true)
            hidController.sendClick(1, false)
        }
    }
}

private const val TAP_SLOP = 18f
private const val TOUCH_NOISE_THRESHOLD = 0.4f

@Composable
private fun RoundMouseButton(
    label: String,
    ink: Color,
    soft: Color,
    line: Color,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .background(soft, shape = CircleShape)
            .border(1.dp, line, shape = CircleShape)
            // Own pointerInput: a press here is a click and never reaches the
            // pad's drag-to-move handler.
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = ink, style = MaterialTheme.typography.labelMedium)
    }
}
