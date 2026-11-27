package com.phonemouse.app

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Makes sure Bluetooth is on before the HID mouse is started, and keeps
 * watching it afterwards.
 *
 * Why this exists: if the app starts the HID mouse while Bluetooth is off,
 * Android never gives it the HID profile, so the app stays "not ready" even
 * after the user turns Bluetooth on later. This class
 *   1. asks the user to turn Bluetooth on (the standard system dialog), and
 *   2. calls [onBluetoothOn] every time Bluetooth switches on (including when
 *      the user turns it on from the quick settings panel), and
 *      [onBluetoothOff] when it switches off.
 *
 * [onBluetoothOn] is called once per off-to-on change, never twice in a row,
 * and only after the Bluetooth permission has been granted.
 *
 * Create it in onCreate (it must exist before the activity is started), then
 * register it with lifecycle.addObserver(...).
 */
class BluetoothEnabler(
    private val activity: ComponentActivity,
    private val onBluetoothOn: () -> Unit,
    private val onBluetoothOff: () -> Unit = {},
    private val onDeclined: () -> Unit = {},
) : DefaultLifecycleObserver {

    private val adapter: BluetoothAdapter? =
        (activity.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter

    /** Current Bluetooth state as the app knows it. Compose screens can read this to show a banner. */
    var isOn by mutableStateOf(false)
        private set

    private var askedThisSession = false

    private val enableLauncher =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                // The state-change broadcast normally arrives too; this just makes sure we don't miss it.
                syncState()
            } else {
                onDeclined()
            }
        }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_ON -> markOn()
                BluetoothAdapter.STATE_OFF -> markOff()
            }
        }
    }

    /**
     * Call this once the Bluetooth permission is granted (and again at app start if it
     * was already granted). If Bluetooth is on it starts things; if it is off it shows
     * the system "turn on Bluetooth?" dialog, once per app launch.
     */
    fun ensureEnabled() {
        val bt = adapter ?: return
        if (!hasPermission()) return
        if (bt.isEnabled) {
            markOn()
        } else if (!askedThisSession) {
            askedThisSession = true
            enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        ContextCompat.registerReceiver(
            activity,
            stateReceiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // Bluetooth may have been switched while the app was in the background.
        syncState()
    }

    override fun onStop(owner: LifecycleOwner) {
        try {
            activity.unregisterReceiver(stateReceiver)
        } catch (_: IllegalArgumentException) {
            // Already unregistered.
        }
    }

    private fun syncState() {
        if (!hasPermission()) return
        if (adapter?.isEnabled == true) markOn() else markOff()
    }

    private fun markOn() {
        if (!hasPermission() || isOn) return
        isOn = true
        onBluetoothOn()
    }

    private fun markOff() {
        if (!isOn) return
        isOn = false
        onBluetoothOff()
    }

    private fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
}
