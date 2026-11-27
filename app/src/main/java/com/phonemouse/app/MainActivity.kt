package com.phonemouse.app

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

private enum class Screen { HOME, CAMERA, TOUCHPAD, APPEARANCE, SETTINGS }

@SuppressLint("MissingPermission") // BLUETOOTH_CONNECT is requested at app start
private fun pairedDeviceCount(context: Context): Int {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    return manager?.adapter?.bondedDevices?.size ?: 0
}

class MainActivity : ComponentActivity() {

    private lateinit var hidController: PhoneMouseHidController
    private lateinit var bluetoothEnabler: BluetoothEnabler
    private val appState = AppUiState()

    private val requestPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        // Once we hold the permission, make sure Bluetooth is on. If it is off this shows
        // the system "turn on Bluetooth?" dialog; if it is on, the mouse starts right away.
        if (hasBluetoothPermission()) bluetoothEnabler.ensureEnabled()
    }

    private var hidStarted = false

    private fun hasBluetoothPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun startHid() {
        if (hidStarted) return
        hidStarted = true
        hidController.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hidController = PhoneMouseHidController(applicationContext)
        hidController.onRegisteredChanged = { appState.hidRegistered.value = it }
        hidController.onStatus = { appState.status.value = it }

        // Watches Bluetooth. Starts the HID mouse each time Bluetooth switches on, and lets
        // startHid() run again after Bluetooth was off (the old code could only ever start once).
        bluetoothEnabler = BluetoothEnabler(
            activity = this,
            onBluetoothOn = { startHid() },
            onBluetoothOff = {
                hidStarted = false
                appState.status.value = "Bluetooth is off. Turn it on to connect."
            },
            onDeclined = {
                appState.status.value = "Bluetooth is off. Turn it on to connect."
            },
        )
        lifecycle.addObserver(bluetoothEnabler)

        val permissionsNeeded = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionsNeeded += Manifest.permission.BLUETOOTH_CONNECT
            permissionsNeeded += Manifest.permission.BLUETOOTH_SCAN
        }
        // No direct startHid() here any more: the permission result below calls
        // bluetoothEnabler.ensureEnabled(), which also fires when everything is already granted.
        requestPermissions.launch(permissionsNeeded.toTypedArray())

        setContent {
            var screen by remember { mutableStateOf(Screen.HOME) }
            var connected by remember { mutableStateOf(hidController.isConnected()) }
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                hidController.onConnectionStateChanged = { isConnected -> connected = isConnected }
            }

            PhoneMouseTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when (screen) {
                        Screen.HOME -> HomeScreen(
                            appState = appState,
                            connected = connected,
                            pairedDeviceCount = pairedDeviceCount(context),
                            onOpenCamera = { screen = Screen.CAMERA },
                            onOpenTouchpad = { screen = Screen.TOUCHPAD },
                            onOpenSettings = { screen = Screen.SETTINGS },
                            onOpenAppearance = { screen = Screen.APPEARANCE }
                        )
                        Screen.CAMERA -> CameraModeScreen(
                            appState = appState,
                            hidController = hidController,
                            connected = connected,
                            onExit = { screen = Screen.HOME },
                            onOpenAppearance = { screen = Screen.APPEARANCE },
                            onOpenSettings = { screen = Screen.SETTINGS },
                            onOpenTouchpad = { screen = Screen.TOUCHPAD }
                        )
                        Screen.TOUCHPAD -> TouchpadModeScreen(
                            appState = appState,
                            hidController = hidController,
                            connected = connected,
                            onExit = { screen = Screen.HOME },
                            onOpenAppearance = { screen = Screen.APPEARANCE },
                            onOpenSettings = { screen = Screen.SETTINGS },
                            onOpenCamera = { screen = Screen.CAMERA }
                        )
                        Screen.APPEARANCE -> AppearanceScreen(
                            appState = appState,
                            onBack = { screen = Screen.HOME }
                        )
                        Screen.SETTINGS -> SettingsScreen(
                            appState = appState,
                            hidController = hidController,
                            connected = connected,
                            onBack = { screen = Screen.HOME }
                        )
                    }
                }
            }
        }
    }
}
