package com.liquidglass.widgets.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.liquidglass.widgets.theme.GlassPreferences

data class HeadphonesStatus(
    val permissionMissing: Boolean,
    val isConnected: Boolean,
    val deviceName: String,
    val batteryPercent: Int?,
    val connectionTypeLabel: String,
    val isDemo: Boolean = false
)

object BluetoothBatteryMonitor {
    private const val PREFS = "bt_battery_cache"
    private const val KEY_LAST_NAME = "last_device_name"
    private const val KEY_LAST_ADDR = "last_device_addr"
    private const val KEY_LAST_LEVEL = "last_battery_level"
    private const val KEY_LAST_CONNECTED = "last_connected"

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun recordBatteryUpdate(
        context: Context,
        deviceName: String?,
        address: String?,
        batteryLevel: Int?
    ) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            if (!deviceName.isNullOrBlank()) putString(KEY_LAST_NAME, deviceName)
            if (!address.isNullOrBlank()) putString(KEY_LAST_ADDR, address)
            if (batteryLevel != null && batteryLevel in 0..100) {
                putInt(KEY_LAST_LEVEL, batteryLevel)
            }
            putBoolean(KEY_LAST_CONNECTED, true)
        }
    }

    fun markDisconnected(context: Context, address: String?) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedAddr = prefs.getString(KEY_LAST_ADDR, null)
        if (address == null || savedAddr == null || savedAddr == address) {
            prefs.edit {
                putBoolean(KEY_LAST_CONNECTED, false)
                putInt(KEY_LAST_LEVEL, -1)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun getHeadphonesStatus(context: Context): HeadphonesStatus {
        val config = GlassPreferences.getConfig(context)
        if (config.demoHeadphonesEnabled) {
            return HeadphonesStatus(
                permissionMissing = false,
                isConnected = true,
                deviceName = "Audífonos Pro (Demo)",
                batteryPercent = 84,
                connectionTypeLabel = "Bluetooth • Modo vista previa",
                isDemo = true
            )
        }

        if (!hasBluetoothPermission(context)) {
            return HeadphonesStatus(
                permissionMissing = true,
                isConnected = false,
                deviceName = "Permiso Bluetooth",
                batteryPercent = null,
                connectionTypeLabel = "Toca para permitir acceso"
            )
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val outputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        val activeBtOutput = outputDevices.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
        }

        val activeWiredOutput = outputDevices.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                dev.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = btManager?.adapter

        if (adapter != null && adapter.isEnabled) {
            val bonded = try {
                adapter.bondedDevices.orEmpty()
            } catch (_: SecurityException) {
                emptySet()
            }

            // Look for connected audio device via reflection isConnected() or name match with AudioDeviceInfo
            val connectedDevices = bonded.filter { isDeviceConnected(it) }
            val matchedBt: BluetoothDevice? = connectedDevices.firstOrNull { dev ->
                val name = dev.name
                activeBtOutput != null && !name.isNullOrBlank() &&
                    activeBtOutput.productName?.toString()?.contains(name, ignoreCase = true) == true
            } ?: connectedDevices.firstOrNull()

            if (matchedBt != null || activeBtOutput != null) {
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val reflectedLevel = matchedBt?.let { queryBatteryLevelReflect(it) }
                val cachedLevel = prefs.getInt(KEY_LAST_LEVEL, -1).takeIf { it in 0..100 }
                val level = reflectedLevel ?: cachedLevel

                val name = matchedBt?.name
                    ?: activeBtOutput?.productName?.toString()?.takeIf { it.isNotBlank() }
                    ?: prefs.getString(KEY_LAST_NAME, null)
                    ?: "Audífonos Bluetooth"

                if (matchedBt != null) {
                    recordBatteryUpdate(context, name, matchedBt.address, level)
                }

                val connLabel = if (level != null) {
                    when {
                        level <= 15 -> "Batería baja • Conectar cargador"
                        level <= 35 -> "Conectado • Carga media"
                        else -> "Bluetooth conectado"
                    }
                } else {
                    "Conectado (nivel no reportado)"
                }

                return HeadphonesStatus(
                    permissionMissing = false,
                    isConnected = true,
                    deviceName = name,
                    batteryPercent = level,
                    connectionTypeLabel = connLabel
                )
            }

            // Check profile connection state as secondary signal
            val a2dpConnected =
                adapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED
            val hfpConnected =
                adapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED
            if (a2dpConnected || hfpConnected) {
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val cachedLevel = prefs.getInt(KEY_LAST_LEVEL, -1).takeIf { it in 0..100 }
                val cachedName = prefs.getString(KEY_LAST_NAME, "Audífonos Bluetooth")
                    ?: "Audífonos Bluetooth"
                return HeadphonesStatus(
                    permissionMissing = false,
                    isConnected = true,
                    deviceName = cachedName,
                    batteryPercent = cachedLevel,
                    connectionTypeLabel = if (cachedLevel != null) "Bluetooth conectado" else "Conectado"
                )
            }
        }

        if (activeWiredOutput != null) {
            val wiredName = activeWiredOutput.productName?.toString()?.takeIf { it.isNotBlank() }
                ?: "Audífonos por cable"
            return HeadphonesStatus(
                permissionMissing = false,
                isConnected = true,
                deviceName = wiredName,
                batteryPercent = null,
                connectionTypeLabel = "Audio por cable / USB-C"
            )
        }

        return HeadphonesStatus(
            permissionMissing = false,
            isConnected = false,
            deviceName = "Sin audífonos",
            batteryPercent = null,
            connectionTypeLabel = "Conecta tus audífonos Bluetooth"
        )
    }

    private fun isDeviceConnected(device: BluetoothDevice): Boolean {
        return try {
            val method = device.javaClass.getMethod("isConnected")
            (method.invoke(device) as? Boolean) == true
        } catch (_: Exception) {
            false
        }
    }

    private fun queryBatteryLevelReflect(device: BluetoothDevice): Int? {
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val result = method.invoke(device) as? Int
            result?.takeIf { it in 0..100 }
        } catch (_: Exception) {
            null
        }
    }
}
