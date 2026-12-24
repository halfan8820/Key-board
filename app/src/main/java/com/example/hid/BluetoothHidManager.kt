package com.example.hid

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

enum class HidConnectionState {
    UNSUPPORTED_API,
    NO_BLUETOOTH_RADIO,
    PERMISSION_NEEDED,
    BLUETOOTH_OFF,
    IDLE,
    REGISTERING,
    WAITING_FOR_HOST,
    CONNECTING,
    CONNECTED
}

data class PairedDeviceInfo(
    val name: String,
    val address: String,
    val isConnected: Boolean
)

data class BluetoothUiState(
    val connectionState: HidConnectionState = HidConnectionState.IDLE,
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val pairedDevices: List<PairedDeviceInfo> = emptyList(),
    val isAppRegistered: Boolean = false,
    val lastReportHex: String = "IDLE · 0x00 · 0x00",
    val lastEventMessage: String? = null,
    val isKeyHeld: Boolean = false
)

/**
 * Manages the Android BluetoothHidDevice profile (API 28+) so the device
 * presents itself as a standard wireless HID keyboard with zero host software.
 */
class BluetoothHidManager(private val appContext: Context) {

    companion object {
        private const val TAG = "BluetoothHidManager"
        private const val REPORT_ID_KEYBOARD: Int = 1

        // Standard USB/Bluetooth HID Boot Keyboard Report Descriptor (Report ID = 1)
        val KEYBOARD_REPORT_DESCRIPTOR: ByteArray = byteArrayOf(
            0x05, 0x01,       // Usage Page (Generic Desktop)
            0x09, 0x06,       // Usage (Keyboard)
            0xA1.toByte(), 0x01, // Collection (Application)
            0x85.toByte(), REPORT_ID_KEYBOARD.toByte(), // Report ID (1)
            0x05, 0x07,       //   Usage Page (Key Codes)
            0x19, 0xE0.toByte(), // Usage Minimum (224 - Left Control)
            0x29, 0xE7.toByte(), // Usage Maximum (231 - Right GUI)
            0x15, 0x00,       //   Logical Minimum (0)
            0x25, 0x01,       //   Logical Maximum (1)
            0x75, 0x01,       //   Report Size (1)
            0x95.toByte(), 0x08, // Report Count (8)
            0x81.toByte(), 0x02, // Input (Data, Variable, Absolute) - Modifier byte
            0x95.toByte(), 0x01, // Report Count (1)
            0x75, 0x08,       //   Report Size (8)
            0x81.toByte(), 0x01, // Input (Constant) - Reserved byte
            0x95.toByte(), 0x05, // Report Count (5)
            0x75, 0x01,       //   Report Size (1)
            0x05, 0x08,       //   Usage Page (LEDs)
            0x19, 0x01,       //   Usage Minimum (Num Lock)
            0x29, 0x05,       //   Usage Maximum (Kana)
            0x91.toByte(), 0x02, // Output (Data, Variable, Absolute) - LED report
            0x95.toByte(), 0x01, // Report Count (1)
            0x75, 0x03,       //   Report Size (3)
            0x91.toByte(), 0x01, // Output (Constant) - LED padding
            0x95.toByte(), 0x06, // Report Count (6)
            0x75, 0x08,       //   Report Size (8)
            0x15, 0x00,       //   Logical Minimum (0)
            0x25, 0x65,       //   Logical Maximum (101)
            0x05, 0x07,       //   Usage Page (Key Codes)
            0x19, 0x00,       //   Usage Minimum (0)
            0x29, 0x65,       //   Usage Maximum (101)
            0x81.toByte(), 0x00, // Input (Data, Array) - Key arrays (6 bytes)
            0xC0.toByte()     // End Collection
        )

        fun requiredRuntimePermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_ADVERTISE
                )
            } else {
                emptyArray()
            }
        }
    }

    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val callbackExecutor = Executors.newSingleThreadExecutor()

    private var hidDevice: BluetoothHidDevice? = null
    private var connectedHost: BluetoothDevice? = null
    private var isReceiverRegistered = false
    private var isProfileRequested = false

    private val _state = MutableStateFlow(BluetoothUiState())
    val state: StateFlow<BluetoothUiState> = _state.asStateFlow()

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (btState == BluetoothAdapter.STATE_ON) {
                        refreshStatus()
                        ensureHidServiceStarted()
                    } else if (btState == BluetoothAdapter.STATE_OFF) {
                        connectedHost = null
                        _state.update {
                            it.copy(
                                connectionState = HidConnectionState.BLUETOOTH_OFF,
                                connectedDeviceName = null,
                                connectedDeviceAddress = null,
                                isAppRegistered = false,
                                isKeyHeld = false
                            )
                        }
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    refreshPairedDevices()
                }
            }
        }
    }

    init {
        registerReceiverIfNeeded()
        refreshStatus()
    }

    private fun registerReceiverIfNeeded() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        try {
            ContextCompat.registerReceiver(
                appContext,
                bluetoothReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isReceiverRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register Bluetooth state receiver", e)
        }
    }

    fun hasRequiredPermissions(): Boolean {
        return requiredRuntimePermissions().all { permission ->
            ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun refreshStatus() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            _state.update { it.copy(connectionState = HidConnectionState.UNSUPPORTED_API) }
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _state.update { it.copy(connectionState = HidConnectionState.NO_BLUETOOTH_RADIO) }
            return
        }
        if (!hasRequiredPermissions()) {
            _state.update { it.copy(connectionState = HidConnectionState.PERMISSION_NEEDED) }
            return
        }
        if (!isBluetoothEnabledSafe(adapter)) {
            _state.update {
                it.copy(
                    connectionState = HidConnectionState.BLUETOOTH_OFF,
                    isAppRegistered = false,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null
                )
            }
            return
        }

        refreshPairedDevices()

        val currentState = _state.value.connectionState
        if (currentState == HidConnectionState.PERMISSION_NEEDED ||
            currentState == HidConnectionState.BLUETOOTH_OFF ||
            currentState == HidConnectionState.NO_BLUETOOTH_RADIO ||
            currentState == HidConnectionState.UNSUPPORTED_API
        ) {
            _state.update { it.copy(connectionState = HidConnectionState.IDLE) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun isBluetoothEnabledSafe(adapter: BluetoothAdapter): Boolean {
        return try {
            adapter.isEnabled
        } catch (e: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val adapter = bluetoothAdapter ?: return
        if (!hasRequiredPermissions()) return
        try {
            val activeAddr = connectedHost?.address
            val bonded = adapter.bondedDevices.orEmpty()
                .map { device ->
                    PairedDeviceInfo(
                        name = runCatching { device.name }.getOrNull().takeUnless { it.isNullOrBlank() }
                            ?: "Bluetooth Device",
                        address = device.address,
                        isConnected = activeAddr != null && device.address == activeAddr
                    )
                }
                .sortedWith(compareByDescending<PairedDeviceInfo> { it.isConnected }.thenBy { it.name })
            _state.update { it.copy(pairedDevices = bonded) }
        } catch (e: SecurityException) {
            Log.w(TAG, "Missing permission while reading paired devices", e)
            _state.update { it.copy(connectionState = HidConnectionState.PERMISSION_NEEDED) }
        }
    }

    fun ensureHidServiceStarted() {
        refreshStatus()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val adapter = bluetoothAdapter ?: return
        if (!hasRequiredPermissions() || !isBluetoothEnabledSafe(adapter)) return

        if (hidDevice != null) {
            if (!_state.value.isAppRegistered) {
                registerHidApp(hidDevice!!)
            }
            return
        }
        if (isProfileRequested) return

        isProfileRequested = true
        _state.update { it.copy(connectionState = HidConnectionState.REGISTERING) }
        val started = try {
            adapter.getProfileProxy(appContext, hidProfileListener, BluetoothProfile.HID_DEVICE)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to request HID_DEVICE profile proxy", e)
            false
        }
        if (!started) {
            isProfileRequested = false
            _state.update {
                it.copy(
                    connectionState = HidConnectionState.IDLE,
                    lastEventMessage = "HID profile unavailable on this device"
                )
            }
        }
    }

    fun stopHidService() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        sendKeyUp()
        try {
            hidDevice?.let { proxy ->
                connectedHost?.let { host ->
                    runCatching { proxy.disconnect(host) }
                }
                runCatching { proxy.unregisterApp() }
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException stopping HID service", e)
        } finally {
            hidDevice = null
            connectedHost = null
            isProfileRequested = false
            _state.update {
                it.copy(
                    connectionState = if (bluetoothAdapter == null) {
                        HidConnectionState.NO_BLUETOOTH_RADIO
                    } else if (!hasRequiredPermissions()) {
                        HidConnectionState.PERMISSION_NEEDED
                    } else if (!isBluetoothEnabledSafe(bluetoothAdapter)) {
                        HidConnectionState.BLUETOOTH_OFF
                    } else {
                        HidConnectionState.IDLE
                    },
                    isAppRegistered = false,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null,
                    isKeyHeld = false,
                    lastEventMessage = "Keyboard mode stopped"
                )
            }
            refreshPairedDevices()
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private val hidProfileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            val deviceProxy = proxy as BluetoothHidDevice
            hidDevice = deviceProxy
            registerHidApp(deviceProxy)
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hidDevice = null
            connectedHost = null
            isProfileRequested = false
            _state.update {
                it.copy(
                    connectionState = HidConnectionState.IDLE,
                    isAppRegistered = false,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null,
                    isKeyHeld = false
                )
            }
            refreshPairedDevices()
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private fun registerHidApp(proxy: BluetoothHidDevice) {
        if (!hasRequiredPermissions()) {
            _state.update { it.copy(connectionState = HidConnectionState.PERMISSION_NEEDED) }
            return
        }
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "KeyDeck Keyboard",
            "Custom Bluetooth HID Macro Key",
            "KeyDeck",
            BluetoothHidDevice.SUBCLASS1_KEYBOARD,
            KEYBOARD_REPORT_DESCRIPTOR
        )
        val qos = BluetoothHidDeviceAppQosSettings(
            BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
            800,
            9,
            0,
            11250,
            BluetoothHidDeviceAppQosSettings.MAX
        )
        try {
            val ok = proxy.registerApp(sdp, null, qos, callbackExecutor, hidCallback)
            if (!ok) {
                _state.update {
                    it.copy(
                        connectionState = HidConnectionState.IDLE,
                        isAppRegistered = false,
                        lastEventMessage = "Could not register HID keyboard service"
                    )
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Missing permission for registerApp", e)
            _state.update { it.copy(connectionState = HidConnectionState.PERMISSION_NEEDED) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private val hidCallback = object : BluetoothHidDevice.Callback() {
        @SuppressLint("MissingPermission")
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            Log.d(TAG, "HID app registered=$registered plugged=${pluggedDevice?.address}")
            _state.update { state ->
                state.copy(
                    isAppRegistered = registered,
                    connectionState = when {
                        !registered -> HidConnectionState.IDLE
                        connectedHost != null -> HidConnectionState.CONNECTED
                        else -> HidConnectionState.WAITING_FOR_HOST
                    },
                    lastEventMessage = if (registered) {
                        "Keyboard mode active — ready to pair"
                    } else {
                        "Keyboard mode unregistered"
                    }
                )
            }
            if (registered && pluggedDevice != null && connectedHost == null) {
                connectToAddress(pluggedDevice.address)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            val devName = runCatching { device.name }.getOrNull().takeUnless { it.isNullOrBlank() }
                ?: "Bluetooth Host"
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectedHost = device
                    _state.update {
                        it.copy(
                            connectionState = HidConnectionState.CONNECTED,
                            connectedDeviceName = devName,
                            connectedDeviceAddress = device.address,
                            lastEventMessage = "Connected to $devName"
                        )
                    }
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    _state.update {
                        it.copy(
                            connectionState = HidConnectionState.CONNECTING,
                            lastEventMessage = "Connecting to $devName…"
                        )
                    }
                }
                BluetoothProfile.STATE_DISCONNECTED, BluetoothProfile.STATE_DISCONNECTING -> {
                    if (connectedHost?.address == device.address) {
                        connectedHost = null
                    }
                    _state.update {
                        it.copy(
                            connectionState = if (it.isAppRegistered) {
                                HidConnectionState.WAITING_FOR_HOST
                            } else {
                                HidConnectionState.IDLE
                            },
                            connectedDeviceName = null,
                            connectedDeviceAddress = null,
                            isKeyHeld = false,
                            lastEventMessage = "Disconnected from $devName"
                        )
                    }
                }
            }
            refreshPairedDevices()
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice, type: Byte, id: Byte, bufferSize: Int) {
            val proxy = hidDevice ?: return
            try {
                if (type == BluetoothHidDevice.REPORT_TYPE_INPUT) {
                    val empty = ByteArray(8)
                    proxy.replyReport(device, type, id, empty)
                } else {
                    proxy.reportError(device, BluetoothHidDevice.ERROR_RSP_UNSUPPORTED_REQ)
                }
            } catch (e: SecurityException) {
                Log.w(TAG, "SecurityException in onGetReport", e)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToAddress(address: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val adapter = bluetoothAdapter ?: return
        if (!hasRequiredPermissions()) {
            _state.update { it.copy(connectionState = HidConnectionState.PERMISSION_NEEDED) }
            return
        }
        val proxy = hidDevice
        if (proxy == null || !_state.value.isAppRegistered) {
            ensureHidServiceStarted()
            _state.update { it.copy(lastEventMessage = "Starting Keyboard Mode first…") }
            return
        }
        try {
            val device = adapter.getRemoteDevice(address)
            _state.update { it.copy(connectionState = HidConnectionState.CONNECTING) }
            proxy.connect(device)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to $address", e)
            _state.update { it.copy(lastEventMessage = "Connection failed. Re-pair if needed.") }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnectHost() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val proxy = hidDevice ?: return
        val host = connectedHost ?: return
        sendKeyUp()
        try {
            proxy.disconnect(host)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException disconnecting host", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun sendKeyDown(modifiers: Int, keyCode: Int): Boolean {
        val reportHex = "${HidKeyCatalog.formatHex(modifiers, keyCode)} · DOWN"
        _state.update { it.copy(lastReportHex = reportHex, isKeyHeld = true) }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val proxy = hidDevice ?: return false
        val host = connectedHost ?: return false
        if (!hasRequiredPermissions()) return false

        val report = byteArrayOf(
            (modifiers and 0xFF).toByte(),
            0x00,
            (keyCode and 0xFF).toByte(),
            0x00,
            0x00,
            0x00,
            0x00,
            0x00
        )
        return try {
            proxy.sendReport(host, REPORT_ID_KEYBOARD, report)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException sending key down", e)
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun sendKeyUp(): Boolean {
        _state.update { it.copy(lastReportHex = "IDLE · 0x00 · 0x00", isKeyHeld = false) }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val proxy = hidDevice ?: return false
        val host = connectedHost ?: return false
        if (!hasRequiredPermissions()) return false

        val release = byteArrayOf(0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)
        return try {
            proxy.sendReport(host, REPORT_ID_KEYBOARD, release)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException sending key up", e)
            false
        }
    }

    fun release() {
        stopHidService()
        if (isReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(bluetoothReceiver) }
            isReceiverRegistered = false
        }
        callbackExecutor.shutdownNow()
    }
}
