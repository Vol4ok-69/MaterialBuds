package com.pixelpods.app.service

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.pixelpods.app.data.AirPodsRepository

class BluetoothEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AirPodsRepository.init(context)
        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                if (device != null && AirPodsRepository.isAirPodsDevice(device)) {
                    AirPodsService.start(context)
                    AirPodsRepository.onBluetoothDeviceConnected(device)
                }
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                if (device != null && AirPodsRepository.isAirPodsDevice(device)) {
                    AirPodsRepository.onBluetoothDeviceDisconnected(device)
                }
            }

            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                val state = intent.getIntExtra(
                    BluetoothProfile.EXTRA_STATE,
                    BluetoothProfile.STATE_DISCONNECTED
                )
                if (device != null && AirPodsRepository.isAirPodsDevice(device)) {
                    if (state == BluetoothProfile.STATE_CONNECTED) {
                        AirPodsService.start(context)
                        AirPodsRepository.onBluetoothDeviceConnected(device)
                    } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                        AirPodsRepository.onBluetoothDeviceDisconnected(device)
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                AirPodsService.start(context)
            }
        }
    }
}
