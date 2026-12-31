package com.pixelpods.app.protocol

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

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
 * Bluetooth RFCOMM / SPP transport layer for OnePlus Buds 4 (`enco link`).
 *
 * Verified service UUID from `logs/bluetooth/btsnoop_hci.log.last`:
 *   - `enco link`: `0000079a-d102-11e1-9b23-00025b00a5a5` (RFCOMM channel 15)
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
    private val seqCounter = AtomicInteger(0)
    private val frameDecoder = OnePlusProtocol.FrameDecoder()

    val isConnected: Boolean
        get() = socket?.isConnected == true

    /** Returns the next sequence number in 0x00..0xFE (`0xFF` is reserved for unsolicited pushes). */
    fun nextSeq(): Int = seqCounter.getAndUpdate { (it + 1) % 0xFF }

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice, force: Boolean = false) {
        if (!force && isConnected && connectedAddress == device.address) {
            return
        }
        disconnect(notify = false)
        connectedAddress = device.address
        frameDecoder.reset()
        seqCounter.set(0)

        connectJob = scope.launch(Dispatchers.IO) {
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
                    if (uuid == ENCO_LINK_UUID) {
                        performHandshake()
                    }
                    return@launch
                }
            }

            onDisconnected("Не удалось открыть RFCOMM/enco link канал")
        }
    }

    /**
     * Verified 4-step `enco link` handshake captured identically 3/3 times in `btsnoop_hci.log.last`:
     *   1. `TX 0x00/0x01` (init / session info)
     *   2. `TX 0x00/0x02` (query event subscriptions)
     *   3. `TX 0x05/0x02` (subscribe to 9 event IDs)
     *   4. `TX 0x2F/0x01` (24-entry bulk config query)
     */
    private suspend fun performHandshake() {
        onLog("Отправка enco link handshake...")
        sendPacket(OnePlusProtocol.encodeHandshakeStep1(nextSeq()), "handshake_step1(00/01)")
        delay(50)
        sendPacket(OnePlusProtocol.encodeHandshakeStep2(nextSeq()), "handshake_step2(00/02)")
        delay(50)
        sendPacket(OnePlusProtocol.encodeSubscribeEvents(nextSeq()), "subscribe_events(05/02)")
        delay(50)
        sendPacket(OnePlusProtocol.encodeBulkQuery(nextSeq()), "bulk_query(2F/01)")
        delay(80)
        sendPacket(OnePlusProtocol.encodeQueryConnectedDevices(nextSeq()), "query_devices(12/01)")
        delay(40)
        sendPacket(OnePlusProtocol.encodeQueryBassWaveLevel(nextSeq()), "query_basswave(24/01)")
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
        frameDecoder.reset()

        runCatching { oldSocket?.close() }
        if (notify) {
            onDisconnected("Отключено")
        }
    }

    @SuppressLint("MissingPermission")
    private fun collectCandidateUuids(device: BluetoothDevice): List<UUID> =
        runCatching { device.uuids }.getOrNull()
            .orEmpty()
            .mapNotNull { it?.uuid }
            .distinct()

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
        // Verified OnePlus Buds 4 "enco link" control service ALWAYS first
        ordered.add(ENCO_LINK_UUID)
        // Other known vendor / SPP UUIDs
        discovered.filter { it in KNOWN_SERVICE_UUIDS }.forEach(ordered::add)
        // Any remaining custom SDP UUIDs as fallback
        discovered.filterNot { it.toString().lowercase() in skippedBaseAudio }.forEach(ordered::add)
        ordered.add(SPP_UUID)
        return ordered.toList()
    }

    @SuppressLint("MissingPermission")
    private fun tryOpenRfcommSocket(device: BluetoothDevice, uuid: UUID): Pair<BluetoothSocket, String>? {
        runCatching {
            val s = device.createRfcommSocketToServiceRecord(uuid)
            s.connect()
            return s to "RFCOMM"
        }.onFailure { err ->
            onLog("RFCOMM secure fail ($uuid): ${err.message}")
        }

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
            val buffer = ByteArray(2048)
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

                    val frames = frameDecoder.feed(packet)
                    for (frame in frames) {
                        val events = OnePlusProtocol.parseFrame(frame)
                        for (event in events) {
                            if (event is OnePlusEvent.HeartbeatPing) {
                                sendPacket(
                                    OnePlusProtocol.encodeHeartbeatAck(event.seq),
                                    "heartbeat_ack(00/85)"
                                )
                            } else {
                                withContext(Dispatchers.Main.immediate) {
                                    onEvent(event)
                                }
                            }
                        }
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
        /** Verified `enco link` RFCOMM service UUID (channel 15) from `btsnoop_hci.log.last`. */
        val ENCO_LINK_UUID: UUID = UUID.fromString("0000079a-d102-11e1-9b23-00025b00a5a5")

        /** Official Bluetooth SIG Serial Port Profile (SPP) UUID (fallback probe). */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        val KNOWN_SERVICE_UUIDS: Set<UUID> = linkedSetOf(
            ENCO_LINK_UUID,
            SPP_UUID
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
            return uuids.any { it?.uuid == ENCO_LINK_UUID }
        }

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

            return StandardBatteryReading(
                leftBattery = parsePercent(getMetadataBytes("METADATA_UNTETHERED_LEFT_BATTERY")),
                rightBattery = parsePercent(getMetadataBytes("METADATA_UNTETHERED_RIGHT_BATTERY")),
                caseBattery = parsePercent(getMetadataBytes("METADATA_UNTETHERED_CASE_BATTERY")),
                overallBattery = overall,
                leftCharging = parseBool(getMetadataBytes("METADATA_UNTETHERED_LEFT_CHARGING")),
                rightCharging = parseBool(getMetadataBytes("METADATA_UNTETHERED_RIGHT_CHARGING")),
                caseCharging = parseBool(getMetadataBytes("METADATA_UNTETHERED_CASE_CHARGING"))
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
