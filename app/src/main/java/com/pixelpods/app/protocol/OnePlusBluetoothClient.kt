package com.pixelpods.app.protocol

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/**
 * Standard Android Bluetooth battery metadata fallback snapshot.
 */
data class StandardBatteryReading(
    val leftBattery: Int? = null,
    val rightBattery: Int? = null,
    val caseBattery: Int? = null,
    val overallBattery: Int? = null,
    val leftCharging: Boolean? = null,
    val rightCharging: Boolean? = null,
    val caseCharging: Boolean? = null
) {
    val hasAnyValue: Boolean
        get() = leftBattery != null || rightBattery != null || caseBattery != null || overallBattery != null
}

/**
 * Bluetooth RFCOMM / SPP transport layer for OnePlus Buds 4.
 *
 * Responsibilities:
 * - Identify OnePlus Buds devices by name and/or known SDP UUIDs
 * - Enumerate and log all discovered SDP UUIDs for protocol reverse-engineering
 * - Connect over RFCOMM by iterating discovered SDP UUIDs (secure, then insecure fallback)
 * - Log all RX/TX bytes in hex to the developer console
 * - Read fallback battery levels from standard Android Bluetooth APIs / metadata
 */
class OnePlusBluetoothClient(
    private val scope: CoroutineScope,
    private val onConnected: (uuid: String, method: String) -> Unit,
    private val onDisconnected: (reason: String) -> Unit,
    private val onSdpUuidsDiscovered: (uuids: List<String>) -> Unit,
    private val onEvent: (OnePlusEvent) -> Unit,
    private val onLog: (String) -> Unit
) {
    @Volatile
    private var socket: BluetoothSocket? = null
    @Volatile
    private var inputStream: InputStream? = null
    @Volatile
    private var outputStream: OutputStream? = null
    @Volatile
    private var activeUuid: String? = null
    @Volatile
    private var connectedAddress: String? = null

    private var connectJob: Job? = null
    private var readJob: Job? = null

    val isConnected: Boolean
        get() = socket?.isConnected == true

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice, force: Boolean = false) {
        if (!force && isConnected && connectedAddress == device.address) {
            return
        }
        disconnect(notify = false)
        connectedAddress = device.address

        connectJob = scope.launch(Dispatchers.IO) {
            // Trigger fresh SDP discovery in background (non-blocking best-effort)
            runCatching { device.fetchUuidsWithSdp() }

            val discovered = collectCandidateUuids(device)
            val discoveredStrings = discovered.map { it.toString() }
            onSdpUuidsDiscovered(discoveredStrings)

            if (discoveredStrings.isEmpty()) {
                onLog("SDP UUID не найдены на устройстве ${device.name ?: device.address}")
            } else {
                onLog("Найдено SDP UUID (${discoveredStrings.size}):")
                discoveredStrings.forEach { uuidStr ->
                    onLog("  UUID: $uuidStr")
                }
            }

            // Build ordered attempt list: SPP first, then all remaining non-audio SDP UUIDs
            val attempts = orderUuidsForRfcomm(discovered)
            for (uuid in attempts) {
                if (!isActive) return@launch
                val opened = tryOpenRfcommSocket(device, uuid)
                if (opened != null) {
                    val (btSocket, method) = opened
                    socket = btSocket
                    inputStream = btSocket.inputStream
                    outputStream = btSocket.outputStream
                    activeUuid = uuid.toString()
                    onLog("RFCOMM подключён ($method): $uuid")
                    onConnected(uuid.toString(), method)
                    startReadLoop(btSocket)
                    return@launch
                }
            }

            onDisconnected("Не удалось открыть RFCOMM/SPP канал (ожидание проверки UUID)")
        }
    }

    fun sendPacket(bytes: ByteArray?, label: String): Boolean {
        if (bytes == null) {
            onLog("TODO(Verify opcode via HCI snoop log): $label — команда не отправлена")
            return false
        }
        val out = outputStream
        if (out == null || !isConnected) {
            onLog("TX пропущен ($label): нет активного RFCOMM соединения")
            return false
        }
        return runCatching {
            synchronized(this) {
                out.write(bytes)
                out.flush()
            }
            val hex = with(OnePlusProtocol) { bytes.toHexString() }
            onLog("TX [${bytes.size}] ($label): $hex")
            true
        }.onFailure { err ->
            onLog("TX ошибка ($label): ${err.message}")
        }.getOrDefault(false)
    }

    fun disconnect(notify: Boolean = true) {
        connectJob?.cancel()
        connectJob = null
        readJob?.cancel()
        readJob = null

        val oldSocket = socket
        socket = null
        inputStream = null
        outputStream = null
        activeUuid = null
        connectedAddress = null

        runCatching { oldSocket?.close() }
        if (notify) {
            onDisconnected("Отключено")
        }
    }

    @SuppressLint("MissingPermission")
    private fun collectCandidateUuids(device: BluetoothDevice): List<UUID> {
        val raw = runCatching { device.uuids }.getOrNull().orEmpty().mapNotNull { it?.uuid }
        return raw.distinct()
    }

    private fun orderUuidsForRfcomm(discovered: List<UUID>): List<UUID> {
        val skippedBaseAudio = setOf(
            "0000110a-0000-1000-8000-00805f9b34fb", // A2DP Source
            "0000110b-0000-1000-8000-00805f9b34fb", // A2DP Sink
            "0000110c-0000-1000-8000-00805f9b34fb", // AVRCP Target
            "0000110e-0000-1000-8000-00805f9b34fb", // AVRCP Controller
            "0000110f-0000-1000-8000-00805f9b34fb", // AVRCP
            "0000111e-0000-1000-8000-00805f9b34fb", // HFP
            "0000111f-0000-1000-8000-00805f9b34fb", // HFP AG
            "00001108-0000-1000-8000-00805f9b34fb", // HSP
            "00001200-0000-1000-8000-00805f9b34fb", // PnP Info
            "00001800-0000-1000-8000-00805f9b34fb", // Generic Access
            "00001801-0000-1000-8000-00805f9b34fb"  // Generic Attribute
        )
        val ordered = linkedSetOf<UUID>()
        // Standard SPP first if advertised or as fallback probe
        if (discovered.any { it == SPP_UUID }) {
            ordered.add(SPP_UUID)
        }
        // Known vendor candidate UUIDs if advertised
        discovered.filter { it in KNOWN_SERVICE_UUIDS }.forEach(ordered::add)
        // Any remaining custom/vendor UUIDs reported by SDP
        discovered.filterNot { it.toString().lowercase() in skippedBaseAudio }.forEach(ordered::add)
        // Always include standard SPP as a final fallback probe
        ordered.add(SPP_UUID)
        return ordered.toList()
    }

    @SuppressLint("MissingPermission")
    private fun tryOpenRfcommSocket(device: BluetoothDevice, uuid: UUID): Pair<BluetoothSocket, String>? {
        // 1. Secure RFCOMM
        runCatching {
            val s = device.createRfcommSocketToServiceRecord(uuid)
            s.connect()
            return s to "RFCOMM"
        }.onFailure { err ->
            onLog("RFCOMM secure fail ($uuid): ${err.message}")
        }

        // 2. Insecure RFCOMM fallback
        runCatching {
            val s = device.createInsecureRfcommSocketToServiceRecord(uuid)
            s.connect()
            return s to "RFCOMM-Insecure"
        }.onFailure { err ->
            onLog("RFCOMM insecure fail ($uuid): ${err.message}")
        }

        return null
    }

    private fun startReadLoop(btSocket: BluetoothSocket) {
        readJob = scope.launch(Dispatchers.IO) {
            val buffer = ByteArray(1024)
            try {
                while (isActive && btSocket.isConnected) {
                    val stream = inputStream ?: break
                    val read = stream.read(buffer)
                    if (read <= 0) {
                        if (read == -1) break
                        continue
                    }
                    val packet = buffer.copyOf(read)
                    val hex = with(OnePlusProtocol) { packet.toHexString() }
                    onLog("RX [$read]: $hex")
                    val event = OnePlusProtocol.parsePacket(packet)
                    withContext(Dispatchers.Main.immediate) {
                        onEvent(event)
                    }
                }
            } catch (e: IOException) {
                onLog("RFCOMM чтение прервано: ${e.message}")
            } finally {
                if (socket === btSocket) {
                    disconnect(notify = false)
                    withContext(Dispatchers.Main.immediate) {
                        onDisconnected("RFCOMM соединение закрыто")
                    }
                }
            }
        }
    }

    companion object {
        /** Official Bluetooth SIG Serial Port Profile (SPP) UUID. */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        /**
         * Candidate UUIDs used for device recognition and connection priority.
         * Populate vendor-specific UUIDs here after confirming via SDP dump / HCI snoop log.
         */
        val KNOWN_SERVICE_UUIDS: Set<UUID> = setOf(
            SPP_UUID
            // TODO("Verify OnePlus Buds 4 vendor SDP UUID via Developer Console SDP list / HCI snoop log")
        )

        private val NAME_KEYWORDS = listOf(
            "OnePlus Buds",
            "Buds 4"
        )

        @SuppressLint("MissingPermission")
        fun isOnePlusBudsDevice(device: BluetoothDevice): Boolean {
            val name = runCatching { device.name }.getOrNull().orEmpty()
            if (NAME_KEYWORDS.any { keyword -> name.contains(keyword, ignoreCase = true) }) {
                return true
            }
            val uuids = runCatching { device.uuids }.getOrNull().orEmpty()
            // Do not match generic SPP devices by SPP alone; only match non-SPP vendor UUIDs when added.
            val vendorUuids = KNOWN_SERVICE_UUIDS - SPP_UUID
            return vendorUuids.isNotEmpty() && uuids.any { it?.uuid in vendorUuids }
        }

        /**
         * Reads standard Android Bluetooth battery level and untethered metadata as a fallback
         * while proprietary OnePlus Buds 4 protocol packets are being verified.
         */
        @SuppressLint("MissingPermission")
        fun readStandardBattery(device: BluetoothDevice): StandardBatteryReading {
            val overall = runCatching {
                val method = BluetoothDevice::class.java.getMethod("getBatteryLevel")
                (method.invoke(device) as? Int)?.takeIf { it in 0..100 }
            }.getOrNull()

            fun getMetadataBytes(keyFieldName: String): ByteArray? = runCatching {
                val field = BluetoothDevice::class.java.getField(keyFieldName)
                val key = field.getInt(null)
                val method = BluetoothDevice::class.java.getMethod("getMetadata", Int::class.javaPrimitiveType)
                method.invoke(device, key) as? ByteArray
            }.getOrNull()

            fun parsePercent(bytes: ByteArray?): Int? =
                bytes?.toString(Charsets.UTF_8)?.trim()?.toIntOrNull()?.takeIf { it in 0..100 }

            fun parseBool(bytes: ByteArray?): Boolean? =
                bytes?.toString(Charsets.UTF_8)?.trim()?.lowercase()?.let {
                    when (it) {
                        "true", "1" -> true
                        "false", "0" -> false
                        else -> null
                    }
                }

            val left = parsePercent(getMetadataBytes("METADATA_UNTETHERED_LEFT_BATTERY"))
            val right = parsePercent(getMetadataBytes("METADATA_UNTETHERED_RIGHT_BATTERY"))
            val caseLvl = parsePercent(getMetadataBytes("METADATA_UNTETHERED_CASE_BATTERY"))
            val leftChg = parseBool(getMetadataBytes("METADATA_UNTETHERED_LEFT_CHARGING"))
            val rightChg = parseBool(getMetadataBytes("METADATA_UNTETHERED_RIGHT_CHARGING"))
            val caseChg = parseBool(getMetadataBytes("METADATA_UNTETHERED_CASE_CHARGING"))

            return StandardBatteryReading(
                leftBattery = left,
                rightBattery = right,
                caseBattery = caseLvl,
                overallBattery = overall,
                leftCharging = leftChg,
                rightCharging = rightChg,
                caseCharging = caseChg
            )
        }

        @SuppressLint("MissingPermission")
        fun listDeviceUuids(device: BluetoothDevice): List<String> =
            runCatching { device.uuids }.getOrNull()
                .orEmpty()
                .mapNotNull { it?.uuid?.toString() }
                .distinct()
    }
}
