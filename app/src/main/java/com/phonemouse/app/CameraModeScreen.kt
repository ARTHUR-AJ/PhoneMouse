package com.phonemouse.app

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.concurrent.Executors

/**
 * Camera-mode screen. The back camera runs only for motion tracking (no
 * preview is drawn). The screen uses the user's chosen colour as a light,
 * paper-like surface; text and icons switch between dark/white automatically.
 *
 *  - Top-left chip: live tracking delta. Its dot is green when a computer is
 *    connected, red when not.
 *  - Right panel: drag up/down on SCROLL to send mouse-wheel scrolling.
 *  - LEFT / RIGHT: mouse buttons.
 *  - Bottom: Exit pill, and the Camera | Touchpad switch ([onOpenTouchpad]).
 *
 * [onOpenTouchpad] is optional so older callers still compile.
 */
@Composable
fun CameraModeScreen(
    appState: AppUiState,
    hidController: PhoneMouseHidController,
    connected: Boolean,
    onExit: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTouchpad: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeColor by appState.themeColor
    val sensitivity by appState.sensitivity
    val scrollSpeed by appState.scrollSpeed
    val currentSensitivity by rememberUpdatedState(sensitivity)
    val currentScrollSpeed by rememberUpdatedState(scrollSpeed)

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    // Last movement sent to the PC, shown in the "Tracking Δ" chip.
    var lastDelta by remember { mutableStateOf(Pair(0, 0)) }

    val ink = inkFor(themeColor)
    val soft = ink.copy(alpha = 0.08f)
    val line = ink.copy(alpha = 0.18f)

    // Bind the camera purely for analysis. Nothing is drawn from it.
    DisposableEffect(Unit) {
        val motionTracker = MotionTracker()
        val cameraProvider = ProcessCameraProvider.getInstance(context).get()
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        val analyzerExecutor = Executors.newSingleThreadExecutor()
        // Fractional movement the HID report couldn't carry yet (reports are whole numbers).
        var accX = 0f
        var accY = 0f

        analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
            val plane = imageProxy.planes.getOrNull(0)
            if (plane != null) {
                val buffer = plane.buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                val delta = motionTracker.onFrame(
                    bytes,
                    imageProxy.width,
                    imageProxy.height,
                    plane.rowStride,
                    plane.pixelStride
                )
                val scale = currentSensitivity / 5f * MOVE_GAIN
                accX += delta.dx * scale
                accY += delta.dy * scale
                val mx = accX.toInt()
                val my = accY.toInt()
                if (mx != 0 || my != 0) {
                    hidController.sendMove(mx.toFloat(), my.toFloat())
                    accX -= mx
                    accY -= my
                    lastDelta = Pair(mx, my)
                } else if (lastDelta != Pair(0, 0)) {
                    lastDelta = Pair(0, 0)
                }
            }
            imageProxy.close()
        }

        cameraProvider.unbindAll()
        camera = cameraProvider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            analysis
        )

        onDispose {
            analysis.clearAnalyzer()
            cameraProvider.unbindAll()
            analyzerExecutor.shutdown()
        }
    }

    // Flashlight acts like the LED in a real mouse: steady light on the surface.
    LaunchedEffect(torchOn, camera) {
        val cam = camera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) cam.cameraControl.enableTorch(torchOn)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColor)
            .drawBehind {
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
            }
    ) {
        // ---- top-left: tracking chip (dot = connection status)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 20.dp, top = 24.dp)
                .clip(RoundedCornerShape(50))
                .background(soft)
                .border(1.dp, line, RoundedCornerShape(50))
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                "Tracking Δ " + signed(lastDelta.first) + "," + signed(lastDelta.second),
                color = ink,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }

        // ---- top-right: "no preview" chip (camera is analysis-only)
        Text(
            "no preview",
            color = ink,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 20.dp, top = 24.dp)
                .clip(RoundedCornerShape(50))
                .background(soft)
                .border(1.dp, line, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )

        // ---- light + appearance, small round buttons under the left chip
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 20.dp, top = 84.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = { torchOn = !torchOn },
                modifier = Modifier
                    .background(if (torchOn) ink else soft, shape = CircleShape)
                    .border(1.dp, line, CircleShape)
            ) {
                Icon(
                    if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = if (torchOn) "Light on" else "Light off",
                    tint = if (torchOn) themeColor else ink
                )
            }
            IconButton(
                onClick = onOpenAppearance,
                modifier = Modifier
                    .background(soft, shape = CircleShape)
                    .border(1.dp, line, CircleShape)
            ) {
                Icon(Icons.Default.Palette, contentDescription = "Appearance", tint = ink)
            }
        }

        // ---- right: vertical SCROLL panel. Drag up/down to scroll.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 20.dp, top = 84.dp)
                .width(76.dp)
                .height(260.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(soft)
                .border(1.dp, line, RoundedCornerShape(28.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        hidController.sendScroll(
                            -dragAmount.y * (currentSensitivity / 5f) * currentScrollSpeed
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "SCROLL",
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text("⇅", color = ink.copy(alpha = 0.6f), style = MaterialTheme.typography.titleMedium)
            }
        }

        // ---- bottom: LEFT / RIGHT, then Exit + mode pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BigMouseButton(
                    label = "LEFT", ink = ink, soft = soft, line = line,
                    modifier = Modifier.weight(1f),
                    onPress = { hidController.sendClick(1, true) },
                    onRelease = { hidController.sendClick(1, false) }
                )
                BigMouseButton(
                    label = "RIGHT", ink = ink, soft = soft, line = line,
                    modifier = Modifier.weight(1f),
                    onPress = { hidController.sendClick(2, true) },
                    onRelease = { hidController.sendClick(2, false) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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

                // Camera | Touchpad (Camera is the active half here)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(soft)
                        .border(1.dp, line, RoundedCornerShape(50))
                        .padding(4.dp)
                ) {
                    Text(
                        "Camera",
                        color = themeColor,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ink)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Text(
                        "Touchpad",
                        color = ink,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = onOpenTouchpad != null) { onOpenTouchpad?.invoke() }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

private fun signed(n: Int): String = if (n >= 0) "+$n" else "$n"

/** Dark ink on light colours, white ink on dark colours. */
private fun inkFor(background: Color): Color =
    if (background.luminance() > 0.5f) Color(0xFF1B1B1F) else Color.White

@Composable
private fun BigMouseButton(
    label: String,
    ink: Color,
    soft: Color,
    line: Color,
    modifier: Modifier = Modifier,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    Box(
        modifier = modifier
            .height(140.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(soft)
            .border(1.dp, line, RoundedCornerShape(28.dp))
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
        Text(
            label,
            color = ink,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/** Mouse units sent per grid cell of image motion (at sensitivity 5). Raise for a faster cursor. */
private const val MOVE_GAIN = 1.5f
