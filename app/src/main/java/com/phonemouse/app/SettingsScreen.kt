package com.phonemouse.app

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Sensitivity adjustment (FR8) and Bluetooth device pairing (part of
 * FR4/NFR \u2014 usability of connecting). Paired devices are read from the
 * system's already-bonded list; selecting one here is where a future
 * iteration would route PhoneMouseHidController's reports specifically
 * to that device rather than whichever host connects first.
 */
@SuppressLint("MissingPermission") // BLUETOOTH_CONNECT is requested at app start
@Composable
fun SettingsScreen(appState: AppUiState, hidController: PhoneMouseHidController, connected: Boolean, onBack: () -> Unit) {
    var sensitivity by appState.sensitivity
    var scrollSpeed by appState.scrollSpeed
    var tapToClick by appState.tapToClick
    var selectedAddress by appState.selectedAddress
    val registered by appState.hidRegistered
    val status by appState.status
    val context = LocalContext.current

    val bondedDevices = remember {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        manager?.adapter?.bondedDevices?.toList() ?: emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text("Settings", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Pointer, pairing and connection",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "POINTER",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            SliderSetting(
                title = "Sensitivity",
                subtitle = "How far the cursor travels for each finger movement",
                valueText = "${sensitivity.toInt()} / 10",
                value = sensitivity,
                onValueChange = { sensitivity = it },
                valueRange = 1f..10f,
                steps = 8
            )
            SettingDivider()
            SliderSetting(
                title = "Scroll speed",
                subtitle = "Wheel steps sent for each scroll movement",
                valueText = "${"%.1f".format(scrollSpeed)}\u00D7",
                value = scrollSpeed,
                onValueChange = { scrollSpeed = it },
                valueRange = 0.5f..3f,
                steps = 4
            )
            SettingDivider()
            SwitchSetting(
                title = "Tap to click",
                subtitle = "Tap the touchpad surface for a left click",
                checked = tapToClick,
                onCheckedChange = { tapToClick = it }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            if (connected) Color(0xFF4CD37A) else Color(0xFFE2574C),
                            shape = RoundedCornerShape(50)
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (connected) "Connected" else "Not connected",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Mouse service: " + if (registered) "ready" else "not ready — check the Nearby devices permission",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (status.isNotEmpty()) {
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val i = android.content.Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                        .putExtra(android.bluetooth.BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                    context.startActivity(i)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Make phone discoverable (5 min)") }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Then on your PC: Bluetooth settings > Add device > pick this phone. After pairing, tap your PC below to connect.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "PAIRED DEVICES",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (bondedDevices.isEmpty()) {
            SettingsCard {
                Text(
                    "No paired devices found. Pair your PC in Android's Bluetooth settings first.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            SettingsCard {
                bondedDevices.forEachIndexed { index, device: BluetoothDevice ->
                    DeviceRow(
                        name = device.name ?: device.address,
                        selected = device.address == selectedAddress,
                        onClick = {
                            selectedAddress = device.address
                            hidController.connect(device)
                        }
                    )
                    if (index != bondedDevices.lastIndex) {
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

/** Shared rounded, slightly-elevated surface so related settings read as one group. */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun DeviceRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Bluetooth, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(name)
        }
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = "Selected")
        } else {
            TextButton(onClick = onClick) { Text("Select") }
        }
    }
}

@Composable
private fun SettingDivider() {
    Divider(
        modifier = Modifier.padding(vertical = 10.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    )
}

/** A titled slider with its current value shown on the right. */
@Composable
private fun SliderSetting(
    title: String,
    subtitle: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(valueText, style = MaterialTheme.typography.bodyMedium)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

/** A titled on/off switch with a one-line explanation. */
@Composable
private fun SwitchSetting(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
