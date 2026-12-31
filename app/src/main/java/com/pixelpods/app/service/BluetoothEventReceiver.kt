package com.pixelpods.app.service

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.pixelpods.app.data.BudsRepository

class BluetoothEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        BudsRepository.init(context)
        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                if (device != null && BudsRepository.isOnePlusBudsDevice(device)) {
                    BudsService.start(context)
                    BudsRepository.onBluetoothDeviceConnected(device)
                }
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                if (device != null && BudsRepository.isOnePlusBudsDevice(device)) {
                    BudsRepository.onBluetoothDeviceDisconnected(device)
                }
            }

            ACTION_BATTERY_LEVEL_CHANGED -> {
                val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                if (device != null && level in 0..100 && BudsRepository.isOnePlusBudsDevice(device)) {
                    BudsRepository.onBatteryLevelChanged(device, level)
                }
            }

            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                val state = intent.getIntExtra(
                    BluetoothProfile.EXTRA_STATE,
                    BluetoothProfile.STATE_DISCONNECTED
                )
                if (device != null && BudsRepository.isOnePlusBudsDevice(device)) {
                    if (state == BluetoothProfile.STATE_CONNECTED) {
                        BudsService.start(context)
                        BudsRepository.onBluetoothDeviceConnected(device)
                    } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                        BudsRepository.onBluetoothDeviceDisconnected(device)
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                BudsService.start(context)
            }
        }
    }

    companion object {
        private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
    }
}
