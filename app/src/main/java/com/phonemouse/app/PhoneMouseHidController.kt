package com.phonemouse.app

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log
import kotlin.math.max
import kotlin.math.min

/**
 * Wraps Android's BluetoothHidDevice API so this phone registers itself as a
 * standard Bluetooth HID mouse. The paired PC sees a real mouse at the
 * operating-system level — no custom driver or companion app required.
 *
 * Call [start] once (e.g. from MainActivity.onCreate). [sendMove] and
 * [sendClick] are safe to call at any time; they are no-ops until a host
 * PC is actually connected.
 */
class PhoneMouseHidController(private val context: Context) {

    private var hidDevice: BluetoothHidDevice? = null
    private var hostDevice: BluetoothDevice? = null
    private var appRegistered = false

    // Small on-disk key/value store (survives the app being closed and
    // reopened) used only to remember the address of the last PC we
    // successfully connected to — the same idea as how wireless earbuds
    // remember the last phone they paired with.
    private val prefs by lazy {
        context.getSharedPreferences("phone_mouse_prefs", Context.MODE_PRIVATE)
    }

    /** Observed from the UI layer to show connection status (FR7). */
    var onConnectionStateChanged: ((connected: Boolean) -> Unit)? = null
    var onRegisteredChanged: ((registered: Boolean) -> Unit)? = null
    var onStatus: ((String) -> Unit)? = null

    fun isRegistered(): Boolean = appRegistered

    /**
     * Asks the phone to connect OUT to a paired PC. Many PCs never initiate the
     * HID connection themselves, so without this the status stays "Disconnected".
     */
    @android.annotation.SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice): Boolean {
        val hid = hidDevice ?: run {
            onStatus?.invoke("Bluetooth HID service not ready yet"); return false
        }
        if (!appRegistered) {
            onStatus?.invoke("PhoneMouse is not registered as a Bluetooth mouse on this phone"); return false
        }
        val ok = hid.connect(device)
        onStatus?.invoke(if (ok) "Connecting..." else "connect() was rejected by Android")
        return ok
    }

    /**
     * Looks up the last PC we connected to (saved in [prefs]) and, if it's
     * still a bonded device on this phone, connects to it with no user
     * action needed — mirrors how Bluetooth earbuds reconnect to the last
     * phone they were used with as soon as they wake up near it.
     */
    @android.annotation.SuppressLint("MissingPermission")
    private fun tryAutoConnect() {
        val lastAddress = prefs.getString(KEY_LAST_DEVICE, null) ?: return
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val device = manager?.adapter?.bondedDevices?.firstOrNull { it.address == lastAddress }
        if (device != null) {
            onStatus?.invoke("Reconnecting to the last computer you used...")
            connect(device)
        }
    }

    private val sdpSettings = BluetoothHidDeviceAppSdpSettings(
        "PhoneMouse",
        "Camera and touchscreen mouse",
        "PhoneMouse project",
        BluetoothHidDevice.SUBCLASS1_MOUSE,
        MOUSE_REPORT_DESCRIPTOR
    )

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            appRegistered = registered
            Log.d(TAG, "HID app registered=$registered")
            onRegisteredChanged?.invoke(registered)
            // The moment the phone is ready to act as a mouse is the same
            // moment earbuds would try reconnecting to the last phone they
            // saw — so this is where we try the last PC, with no need for
            // the user to open Settings and tap Connect themselves.
            if (registered) tryAutoConnect()
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            val connected = state == BluetoothProfile.STATE_CONNECTED
            hostDevice = if (connected) device else null
            Log.d(TAG, "Connection state changed: connected=$connected device=${device?.address}")
            onStatus?.invoke(
                when (state) {
                    BluetoothProfile.STATE_CONNECTING -> "Connecting to ${device?.address}..."
                    BluetoothProfile.STATE_CONNECTED -> "Connected to ${device?.address}"
                    BluetoothProfile.STATE_DISCONNECTING -> "Disconnecting..."
                    else -> "Disconnected (the PC refused or dropped the connection)"
                }
            )
            // Remember whichever PC we just successfully connected to —
            // whether the user picked it by hand in Settings or this was
            // itself an auto-reconnect — so next launch can try it again
            // automatically.
            if (connected && device != null) {
                prefs.edit().putString(KEY_LAST_DEVICE, device.address).apply()
            }
            onConnectionStateChanged?.invoke(connected)
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hidDevice = proxy as BluetoothHidDevice
            hidDevice?.registerApp(
                sdpSettings,
                null,
                null,
                { command -> command.run() },
                hidCallback
            )
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hidDevice = null
                appRegistered = false
            }
        }
    }

    /** Begins HID app registration. Requires BLUETOOTH_CONNECT at runtime on Android 12+. */
    fun start() {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = manager.adapter ?: run {
            Log.w(TAG, "No Bluetooth adapter on this device")
            return
        }
        adapter.getProfileProxy(context, profileListener, BluetoothProfile.HID_DEVICE)
    }

    fun isConnected(): Boolean = hostDevice != null

    /**
     * Sends a relative cursor move (FR5). [dx]/[dy] are in the device's own
     * motion units and are clamped to a signed byte, matching the report
     * descriptor below.
     */
    fun sendMove(dx: Float, dy: Float) {
        val device = hostDevice ?: return
        if (!appRegistered) return
        // Split big moves into several reports so fast motion isn't cut off at +/-127.
        var rx = dx; var ry = dy
        while (rx != 0f || ry != 0f) {
            val sx = max(-127f, min(127f, rx)); val sy = max(-127f, min(127f, ry))
            hidDevice?.sendReport(device, REPORT_ID_MOUSE,
                byteArrayOf(0x00, sx.toInt().toByte(), sy.toInt().toByte(), 0x00))
            rx -= sx; ry -= sy
            if (kotlin.math.abs(rx) < 1f && kotlin.math.abs(ry) < 1f) break
        }
    }

    /**
     * Sends a click state change (FR6). [button] is 1 for left, 2 for right.
     * Call with [pressed] = true on press and false on release, same as a
     * real mouse button's down/up events.
     */
    fun sendClick(button: Int, pressed: Boolean) {
        val device = hostDevice ?: return
        if (!appRegistered) return
        val buttonByte: Byte = if (pressed) button.toByte() else 0x00
        val report = byteArrayOf(buttonByte, 0x00, 0x00, 0x00)
        hidDevice?.sendReport(device, REPORT_ID_MOUSE, report)
    }

    /**
     * Sends a scroll-wheel tick. Positive [amount] scrolls up (matching how a
     * real mouse wheel reports rotation); the touchpad's two-finger gesture
     * negates the raw drag delta before calling this, so dragging two
     * fingers down scrolls the page down, the same as a laptop touchpad.
     */
    fun sendScroll(amount: Float) {
        val device = hostDevice ?: return
        if (!appRegistered) return
        val wheel = clampToByte(amount)
        if (wheel.toInt() == 0) return
        hidDevice?.sendReport(device, REPORT_ID_MOUSE, byteArrayOf(0x00, 0x00, 0x00, wheel))
    }

    private fun clampToByte(value: Float): Byte = max(-127f, min(127f, value)).toInt().toByte()

    companion object {
        private const val TAG = "PhoneMouseHid"
        private const val REPORT_ID_MOUSE = 1
        private const val KEY_LAST_DEVICE = "last_device_address"

        // HID mouse report descriptor: one report ID, three buttons, and
        // three relative axes (X, Y, wheel) as signed bytes — a 4-byte
        // report: [buttons, x, y, wheel]. Adding the wheel usage is what
        // makes two-finger scroll possible; without it there is no field
        // in the report for a scroll amount to go in.
        private val MOUSE_REPORT_DESCRIPTOR = byteArrayOf(
            0x05, 0x01,             // Usage Page (Generic Desktop)
            0x09, 0x02,             // Usage (Mouse)
            0xA1.toByte(), 0x01,    // Collection (Application)
            0x85.toByte(), REPORT_ID_MOUSE.toByte(), //   Report ID
            0x09, 0x01,             //   Usage (Pointer)
            0xA1.toByte(), 0x00,    //   Collection (Physical)
            0x05, 0x09,             //     Usage Page (Buttons)
            0x19, 0x01,             //     Usage Minimum (1)
            0x29, 0x03,             //     Usage Maximum (3)
            0x15, 0x00,             //     Logical Minimum (0)
            0x25, 0x01,             //     Logical Maximum (1)
            0x95.toByte(), 0x03,    //     Report Count (3)
            0x75, 0x01,             //     Report Size (1)
            0x81.toByte(), 0x02,    //     Input (Data, Variable, Absolute)
            0x95.toByte(), 0x01,    //     Report Count (1) — padding
            0x75, 0x05,             //     Report Size (5)
            0x81.toByte(), 0x03,    //     Input (Constant)
            0x05, 0x01,             //     Usage Page (Generic Desktop)
            0x09, 0x30,             //     Usage (X)
            0x09, 0x31,             //     Usage (Y)
            0x09, 0x38,             //     Usage (Wheel)
            0x15, 0x81.toByte(),    //     Logical Minimum (-127)
            0x25, 0x7F,             //     Logical Maximum (127)
            0x75, 0x08,             //     Report Size (8)
            0x95.toByte(), 0x03,    //     Report Count (3) — X, Y, Wheel
            0x81.toByte(), 0x06,    //     Input (Data, Variable, Relative)
            0xC0.toByte(),          //   End Collection
            0xC0.toByte()           // End Collection
        )
    }
}
