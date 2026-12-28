package com.pixelpods.app.protocol

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.util.Log

data class BleAirPodsReading(
    val model: AirPodsModel,
    val modelName: String,
    val modelId: Int,
    val leftBattery: Int?,
    val rightBattery: Int?,
    val caseBattery: Int?,
    val leftCharging: Boolean,
    val rightCharging: Boolean,
    val caseCharging: Boolean,
    val leftInEar: Boolean,
    val rightInEar: Boolean,
    val lidOpen: Boolean,
    val lidOpenCounter: Int,
    val rssi: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

class BleAirPodsScanner(
    private val adapter: BluetoothAdapter?,
    private val onReading: (BleAirPodsReading) -> Unit,
    private val onLog: (String) -> Unit
) {
    private var isScanning = false

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val record = result.scanRecord ?: return
            val data = record.getManufacturerSpecificData(APPLE_COMPANY_ID) ?: return
            parseProximityPairing(data, result.rssi)?.let(onReading)
        }

        override fun onScanFailed(errorCode: Int) {
            isScanning = false
            onLog("BLE скан ошибка: $errorCode")
        }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (isScanning) return
        val scanner = adapter?.bluetoothLeScanner ?: return
        val filter = ScanFilter.Builder()
            .setManufacturerData(
                APPLE_COMPANY_ID,
                byteArrayOf(0x07),
                byteArrayOf(0xFF.toByte())
            )
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_BALANCED)
            .build()
        runCatching {
            scanner.startScan(listOf(filter), settings, callback)
            isScanning = true
            onLog("BLE сканирование AirPods запущено")
        }.onFailure {
            Log.w(TAG, "BLE start failed: ${it.message}")
            onLog("BLE старт не удался: ${it.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        if (!isScanning) return
        runCatching {
            adapter?.bluetoothLeScanner?.stopScan(callback)
        }
        isScanning = false
    }

    private fun parseProximityPairing(data: ByteArray, rssi: Int): BleAirPodsReading? {
        // Apple Proximity Pairing packet: type 0x07, length >= 27
        if (data.size < 27) return null
        if ((data[0].toInt() and 0xFF) != 0x07) return null
        if (rssi < -85) return null

        val modelHi = data[3].toInt() and 0xFF
        val modelLo = data[4].toInt() and 0xFF
        val modelId = (modelHi shl 8) or modelLo
        val model = AirPodsModel.fromBleModelId(modelId) ?: return null
        val modelName = model.displayName

        val statusByte = data[5].toInt() and 0xFF
        val isFlipped = (statusByte and 0x20) == 0

        val podsByte = data[6].toInt() and 0xFF
        val caseAndChargeByte = data[7].toInt() and 0xFF

        val rawPodA = (podsByte shr 4) and 0x0F
        val rawPodB = podsByte and 0x0F
        val rawCase = caseAndChargeByte and 0x0F
        val chargeFlags = (caseAndChargeByte shr 4) and 0x0F

        val rawLeft = if (isFlipped) rawPodB else rawPodA
        val rawRight = if (isFlipped) rawPodA else rawPodB

        val leftBattery = decodeNibbleBattery(rawLeft)
        val rightBattery = decodeNibbleBattery(rawRight)
        val caseBattery = decodeNibbleBattery(rawCase)

        val chargePodA = (chargeFlags and 0x01) != 0
        val chargePodB = (chargeFlags and 0x02) != 0
        val leftCharging = if (isFlipped) chargePodB else chargePodA
        val rightCharging = if (isFlipped) chargePodA else chargePodB
        val caseCharging = (chargeFlags and 0x04) != 0

        val inEarA = (statusByte and 0x02) != 0
        val inEarB = (statusByte and 0x08) != 0
        val leftInEar = if (isFlipped) inEarB else inEarA
        val rightInEar = if (isFlipped) inEarA else inEarB

        val lidByte = data[8].toInt() and 0xFF
        val lidOpen = (lidByte and 0x08) == 0
        val lidOpenCounter = lidByte and 0x07

        return BleAirPodsReading(
            model = model,
            modelName = modelName,
            modelId = modelId,
            leftBattery = leftBattery,
            rightBattery = rightBattery,
            caseBattery = caseBattery,
            leftCharging = leftCharging,
            rightCharging = rightCharging,
            caseCharging = caseCharging,
            leftInEar = leftInEar,
            rightInEar = rightInEar,
            lidOpen = lidOpen,
            lidOpenCounter = lidOpenCounter,
            rssi = rssi
        )
    }

    private fun decodeNibbleBattery(nibble: Int): Int? =
        if (nibble in 0..10) (nibble * 10).coerceIn(0, 100) else null

    companion object {
        private const val TAG = "BleAirPodsScanner"
        private const val APPLE_COMPANY_ID = 0x004C
    }
}
