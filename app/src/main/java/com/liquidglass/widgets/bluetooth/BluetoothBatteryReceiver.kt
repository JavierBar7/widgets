package com.liquidglass.widgets.bluetooth

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.liquidglass.widgets.widgets.HeadphonesBatteryWidgetProvider
import com.liquidglass.widgets.widgets.WidgetBroadcasts

class BluetoothBatteryReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        when (intent.action) {
            "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                val level = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                val name = if (BluetoothBatteryMonitor.hasBluetoothPermission(context)) {
                    device?.name
                } else null
                BluetoothBatteryMonitor.recordBatteryUpdate(
                    context = context,
                    deviceName = name,
                    address = device?.address,
                    batteryLevel = level.takeIf { it in 0..100 }
                )
                refreshHeadphonesWidget(context)
            }

            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                val name = if (BluetoothBatteryMonitor.hasBluetoothPermission(context)) {
                    device?.name
                } else null
                BluetoothBatteryMonitor.recordBatteryUpdate(
                    context = context,
                    deviceName = name,
                    address = device?.address,
                    batteryLevel = null
                )
                refreshHeadphonesWidget(context)
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                BluetoothBatteryMonitor.markDisconnected(context, device?.address)
                refreshHeadphonesWidget(context)
            }

            "android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED",
            "android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED" -> {
                val state = intent.getIntExtra(
                    BluetoothProfile.EXTRA_STATE,
                    BluetoothAdapter.ERROR
                )
                if (state == BluetoothProfile.STATE_DISCONNECTED) {
                    BluetoothBatteryMonitor.markDisconnected(context, device?.address)
                } else if (state == BluetoothProfile.STATE_CONNECTED) {
                    val name = if (BluetoothBatteryMonitor.hasBluetoothPermission(context)) {
                        device?.name
                    } else null
                    BluetoothBatteryMonitor.recordBatteryUpdate(context, name, device?.address, null)
                }
                refreshHeadphonesWidget(context)
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                WidgetBroadcasts.refreshAllWidgets(context)
            }
        }
    }

    private fun refreshHeadphonesWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        listOf(
            HeadphonesBatteryWidgetProvider::class.java,
            com.liquidglass.widgets.widgets.DashboardWidgetProvider::class.java
        ).forEach { clazz ->
            val ids = manager.getAppWidgetIds(ComponentName(context, clazz))
            if (ids.isNotEmpty()) {
                val update = Intent(context, clazz).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(update)
            }
        }
    }
}
