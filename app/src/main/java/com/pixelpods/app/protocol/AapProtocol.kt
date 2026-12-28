package com.pixelpods.app.protocol

import java.nio.charset.StandardCharsets

sealed interface AapEvent {
    data class BatteryUpdate(
        val leftLevel: Int? = null,
        val rightLevel: Int? = null,
        val caseLevel: Int? = null,
        val leftCharging: Boolean? = null,
        val rightCharging: Boolean? = null,
        val caseCharging: Boolean? = null,
        val leftDisconnected: Boolean = false,
        val rightDisconnected: Boolean = false,
        val caseDisconnected: Boolean = false
    ) : AapEvent

    data class EarDetectionUpdate(
        val primary: PodPlacement,
        val secondary: PodPlacement
    ) : AapEvent

    data class PrimaryPodUpdate(
        val primaryIsLeft: Boolean
    ) : AapEvent

    data class MicModeUpdate(
        val mode: MicMode
    ) : AapEvent

    data class EarDetectionSettingUpdate(
        val enabled: Boolean
    ) : AapEvent

    data class ListeningModeUpdate(
        val mode: ListeningMode
    ) : AapEvent

    data class ConversationAwarenessUpdate(
        val enabled: Boolean
    ) : AapEvent

    data class AdaptiveVolumeUpdate(
        val enabled: Boolean
    ) : AapEvent

    data class AllowOffModeUpdate(
        val allowed: Boolean
    ) : AapEvent

    data class DeviceMetadataUpdate(
        val modelNumber: String?,
        val detectedModel: AirPodsModel?,
        val firmwareVersion: String?,
        val serialNumber: String?,
        val serialLeft: String? = null,
        val serialRight: String? = null,
        val advertisedName: String?
    ) : AapEvent

    data class HeadOrientationUpdate(
        val qx: Double,
        val qy: Double,
        val qz: Double,
        val qw: Double,
        val serviceId: Int,
        val packetSize: Int
    ) : AapEvent

    data class UnknownPacket(
        val hex: String
    ) : AapEvent
}

object AapProtocol {
    const val L2CAP_PSM: Int = 0x1001
    const val AAP_SERVICE_UUID: String = "74ec2172-0bad-4d01-8f77-997b2be0722a"

    val HANDSHAKE: ByteArray = byteArrayOf(
        0x00, 0x00, 0x04, 0x00,
        0x01, 0x00, 0x02, 0x00,
        0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00
    )

    val REQUEST_NOTIFICATIONS: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x0F, 0x00,
        0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte()
    )

    val REQUEST_FEATURES: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x4D, 0x00,
        0xFF.toByte(), 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
    )

    // Claim active AAP ownership so AirPods route sensor reports to this host
    val OWNS_CONNECTION: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x09, 0x00,
        0x06, 0x01, 0x00, 0x00, 0x00
    )

    // RTBuddy SensorDataWX DEVMOTION6 (service = 16 / 0x10, 50 Hz = 20,000 us) — AirPods 4 / Pro 2
    val START_HEAD_TRACKING_DEVMOTION6: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x17, 0x00, 0x00, 0x00,
        0x10, 0x00, 0x10, 0x00,
        0x08, 0x93.toByte(), 0x01, 0x42, 0x0B,
        0x08, 0x10, 0x10, 0x02,
        0x1A, 0x05, 0x01, 0x20, 0x4E, 0x00, 0x00
    )

    val STOP_HEAD_TRACKING_DEVMOTION6: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x17, 0x00, 0x00, 0x00,
        0x10, 0x00, 0x10, 0x00,
        0x08, 0x95.toByte(), 0x01, 0x42, 0x0B,
        0x08, 0x10, 0x10, 0x02,
        0x1A, 0x05, 0x01, 0x00, 0x00, 0x00, 0x00
    )

    // Alternate DEVMOTION6 at 25 Hz (40,000 us, short seq varint)
    val START_HEAD_TRACKING_DEVMOTION6_25HZ: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x17, 0x00, 0x00, 0x00,
        0x10, 0x00, 0x0F, 0x00,
        0x08, 0x73, 0x42, 0x0B,
        0x08, 0x10, 0x10, 0x02,
        0x1A, 0x05, 0x01, 0x40, 0x9C.toByte(), 0x00, 0x00
    )

    // Legacy ACTIVITY (service = 14 / 0x0E) fallback
    val START_HEAD_TRACKING_H2: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x17, 0x00, 0x00, 0x00,
        0x10, 0x00, 0x10, 0x00,
        0x08, 0xA1.toByte(), 0x02, 0x42, 0x0B,
        0x08, 0x0E, 0x10, 0x02,
        0x1A, 0x05, 0x01, 0x40, 0x9C.toByte(), 0x00, 0x00
    )

    val STOP_HEAD_TRACKING_H2: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x17, 0x00, 0x00, 0x00,
        0x10, 0x00, 0x10, 0x00,
        0x08, 0xA3.toByte(), 0x02, 0x42, 0x0B,
        0x08, 0x0E, 0x10, 0x02,
        0x1A, 0x05, 0x01, 0x00, 0x00, 0x00, 0x00
    )

    // Service 0x06 fallback (AirPods Max 2 / some H2 firmwares)
    val START_HEAD_TRACKING_ALT: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x17, 0x00, 0x00, 0x00,
        0x10, 0x00, 0x10, 0x00,
        0x08, 0x98.toByte(), 0x01, 0x42, 0x0B,
        0x08, 0x06, 0x10, 0x02,
        0x1A, 0x05, 0x01, 0x20, 0x4E, 0x00, 0x00
    )

    val STOP_HEAD_TRACKING_ALT: ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x17, 0x00, 0x00, 0x00,
        0x10, 0x00, 0x10, 0x00,
        0x08, 0x9A.toByte(), 0x01, 0x42, 0x0B,
        0x08, 0x06, 0x10, 0x02,
        0x1A, 0x05, 0x01, 0x00, 0x00, 0x00, 0x00
    )

    fun setMicModePacket(mode: MicMode): ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x09, 0x00,
        0x01, mode.aapValue, 0x00, 0x00, 0x00
    )

    fun setEarDetectionPacket(enabled: Boolean): ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x09, 0x00,
        0x0A, if (enabled) 0x01 else 0x02, 0x00, 0x00, 0x00
    )

    fun setListeningModePacket(mode: ListeningMode): ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x09, 0x00,
        0x0D, mode.aapValue, 0x00, 0x00, 0x00
    )

    fun setAllowOffListeningModePacket(allowed: Boolean): ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x09, 0x00,
        0x34, if (allowed) 0x01 else 0x02, 0x00, 0x00, 0x00
    )

    fun setConversationAwarenessPacket(enabled: Boolean): ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x09, 0x00,
        0x28, if (enabled) 0x01 else 0x02, 0x00, 0x00, 0x00
    )

    fun setAdaptiveVolumePacket(enabled: Boolean): ByteArray = byteArrayOf(
        0x04, 0x00, 0x04, 0x00,
        0x09, 0x00,
        0x26, if (enabled) 0x01 else 0x02, 0x00, 0x00, 0x00
    )

    const val MAX_DEVICE_NAME_LENGTH: Int = 20

    fun setRenamePacket(name: String): ByteArray {
        val nameBytes = name.trim().take(MAX_DEVICE_NAME_LENGTH).toByteArray(StandardCharsets.UTF_8)
        val header = byteArrayOf(
            0x04, 0x00, 0x04, 0x00,
            0x1A, 0x00,
            0x01,
            (nameBytes.size and 0xFF).toByte(),
            ((nameBytes.size shr 8) and 0xFF).toByte()
        )
        return header + nameBytes
    }

    fun parsePacket(bytes: ByteArray): AapEvent? {
        if (bytes.size < 6) return null
        val isAapHeader =
            bytes[0] == 0x04.toByte() &&
                bytes[1] == 0x00.toByte() &&
                bytes[2] == 0x04.toByte() &&
                bytes[3] == 0x00.toByte()
        if (!isAapHeader) {
            return AapEvent.UnknownPacket(bytes.toHex())
        }

        val opcodeLo = bytes[4].toInt() and 0xFF
        val opcodeHi = bytes[5].toInt() and 0xFF
        val opcode = opcodeLo or (opcodeHi shl 8)

        return when (opcode) {
            0x0004 -> parseBattery(bytes)
            0x0006 -> parseEarDetection(bytes)
            0x0008 -> parsePrimaryPod(bytes)
            0x0009 -> parseControlEcho(bytes)
            0x0017 -> parseHeadTracking(bytes)
            0x001D -> parseDeviceMetadata(bytes)
            else -> AapEvent.UnknownPacket(bytes.toHex())
        }
    }

    private fun parseBattery(bytes: ByteArray): AapEvent.BatteryUpdate? {
        if (bytes.size < 7) return null
        val count = bytes[6].toInt() and 0xFF
        if (count <= 0 || count > 6) return null

        var leftLevel: Int? = null
        var rightLevel: Int? = null
        var caseLevel: Int? = null
        var leftCharging: Boolean? = null
        var rightCharging: Boolean? = null
        var caseCharging: Boolean? = null
        var leftDisconnected = false
        var rightDisconnected = false
        var caseDisconnected = false

        var offset = 7
        repeat(count) {
            if (offset + 4 >= bytes.size) return@repeat
            val component = bytes[offset].toInt() and 0xFF
            // bytes[offset + 1] is typically 0x01
            val rawLevel = bytes[offset + 2].toInt() and 0xFF
            val status = bytes[offset + 3].toInt() and 0xFF
            // bytes[offset + 4] is typically 0x01
            offset += 5

            val isDisconnected = status == 0x04 || rawLevel > 100
            val validLevel = if (!isDisconnected && rawLevel in 0..100) rawLevel else null
            val isCharging = status == 0x01

            when (component) {
                0x04 -> { // Left AirPod
                    if (isDisconnected) leftDisconnected = true else leftLevel = validLevel
                    leftCharging = isCharging
                }
                0x02 -> { // Right AirPod
                    if (isDisconnected) rightDisconnected = true else rightLevel = validLevel
                    rightCharging = isCharging
                }
                0x08 -> { // Charging Case
                    if (isDisconnected) caseDisconnected = true else caseLevel = validLevel
                    caseCharging = isCharging
                }
                0x01 -> { // Single / combined fallback
                    if (leftLevel == null && !isDisconnected) leftLevel = validLevel
                    if (rightLevel == null && !isDisconnected) rightLevel = validLevel
                }
            }
        }

        return AapEvent.BatteryUpdate(
            leftLevel = leftLevel,
            rightLevel = rightLevel,
            caseLevel = caseLevel,
            leftCharging = leftCharging,
            rightCharging = rightCharging,
            caseCharging = caseCharging,
            leftDisconnected = leftDisconnected,
            rightDisconnected = rightDisconnected,
            caseDisconnected = caseDisconnected
        )
    }

    private fun parseEarDetection(bytes: ByteArray): AapEvent.EarDetectionUpdate? {
        if (bytes.size < 8) return null
        return AapEvent.EarDetectionUpdate(
            primary = decodePlacement(bytes[6].toInt() and 0xFF),
            secondary = decodePlacement(bytes[7].toInt() and 0xFF)
        )
    }

    private fun decodePlacement(value: Int): PodPlacement = when (value) {
        0x00 -> PodPlacement.IN_EAR
        0x01 -> PodPlacement.OUT_OF_EAR
        0x02 -> PodPlacement.IN_CASE
        else -> PodPlacement.UNKNOWN
    }

    private fun parsePrimaryPod(bytes: ByteArray): AapEvent.PrimaryPodUpdate? {
        if (bytes.size < 7) return null
        val flag = bytes[6].toInt() and 0xFF
        // 0x01 typically indicates Left is primary, 0x02 Right is primary
        return AapEvent.PrimaryPodUpdate(primaryIsLeft = flag == 0x01)
    }

    private fun parseControlEcho(bytes: ByteArray): AapEvent? {
        if (bytes.size < 8) return null
        val settingId = bytes[6].toInt() and 0xFF
        val value = bytes[7].toInt() and 0xFF
        return when (settingId) {
            0x01 -> {
                val mode = MicMode.entries.firstOrNull { (it.aapValue.toInt() and 0xFF) == value }
                    ?: MicMode.AUTO
                AapEvent.MicModeUpdate(mode)
            }
            0x0A -> AapEvent.EarDetectionSettingUpdate(enabled = value == 0x01)
            0x0D -> {
                val mode = ListeningMode.entries.firstOrNull { (it.aapValue.toInt() and 0xFF) == value }
                    ?: return AapEvent.UnknownPacket(bytes.toHex())
                AapEvent.ListeningModeUpdate(mode)
            }
            0x26 -> AapEvent.AdaptiveVolumeUpdate(enabled = value == 0x01)
            0x28 -> AapEvent.ConversationAwarenessUpdate(enabled = value == 0x01)
            0x34 -> AapEvent.AllowOffModeUpdate(allowed = value == 0x01)
            else -> AapEvent.UnknownPacket(bytes.toHex())
        }
    }

    private fun parseDeviceMetadata(bytes: ByteArray): AapEvent? {
        if (bytes.size <= 8) return null
        val tokens = mutableListOf<String>()
        var start = 6
        for (i in 6..bytes.size) {
            val atEnd = i == bytes.size
            if (atEnd || bytes[i] == 0x00.toByte()) {
                if (i - start >= 2) {
                    val token = runCatching {
                        String(bytes, start, i - start, StandardCharsets.UTF_8).trim()
                    }.getOrNull()
                    if (!token.isNullOrEmpty() && token.all { it.code >= 0x20 && it.code != 0x7F }) {
                        tokens.add(token)
                    }
                }
                start = i + 1
            }
        }
        if (tokens.isEmpty()) return null

        val modelRegex = Regex("^A\\d{4}$")
        val modelIndex = tokens.indexOfFirst { modelRegex.matches(it) }
        val modelNumber = if (modelIndex >= 0) tokens[modelIndex] else null
        val detectedModel = AirPodsModel.fromModelNumber(modelNumber)
        val advertisedName = if (modelIndex > 0) tokens[modelIndex - 1] else null

        val appleIndex = tokens.indexOfFirst { it.contains("Apple", ignoreCase = true) }
        val serialNumber = if (appleIndex >= 0) {
            tokens.getOrNull(appleIndex + 1)?.takeIf { it.length in 6..20 }
        } else {
            null
        }
        val firmwareVersion = if (appleIndex >= 0) {
            tokens.getOrNull(appleIndex + 2)?.takeIf { it.length in 3..32 }
        } else {
            null
        }

        // Individual earbud serial numbers (e.g. 10-24 chars) always contain BOTH letters and digits,
        // skipping pure-numeric fields like build numbers or timestamps.
        val serialRegex = Regex("^[A-Z0-9]{10,24}$")
        val extraSerials = if (appleIndex >= 0) {
            tokens.drop(appleIndex + 2).filter { token ->
                token != serialNumber &&
                    serialRegex.matches(token) &&
                    token.any { it.isLetter() } &&
                    token.any { it.isDigit() }
            }.distinct()
        } else {
            emptyList()
        }
        val serialLeft = extraSerials.getOrNull(0)
        val serialRight = extraSerials.getOrNull(1)
        android.util.Log.i(
            "AapMetadata",
            "tokens=$tokens | model=$modelNumber name=$advertisedName main=$serialNumber fw=$firmwareVersion L=$serialLeft R=$serialRight"
        )

        if (modelNumber == null && firmwareVersion == null) return null
        return AapEvent.DeviceMetadataUpdate(
            modelNumber = modelNumber,
            detectedModel = detectedModel,
            firmwareVersion = firmwareVersion,
            serialNumber = serialNumber,
            serialLeft = serialLeft,
            serialRight = serialRight,
            advertisedName = advertisedName
        )
    }

    private fun parseHeadTracking(bytes: ByteArray): AapEvent? {
        // RTBuddy SensorDataWX frames: descriptor 0x00100000 at [6..9] (00 00 10 00),
        // uint16 LE declared protobuf length at [10..11], protobuf starts at [12].
        if (bytes.size < 20) return null
        val isSensorDataWx =
            bytes[6] == 0x00.toByte() &&
                bytes[7] == 0x00.toByte() &&
                bytes[8] == 0x10.toByte() &&
                bytes[9] == 0x00.toByte()
        if (!isSensorDataWx) return null

        val declaredLen = (bytes[10].toInt() and 0xFF) or ((bytes[11].toInt() and 0xFF) shl 8)
        val end = (12 + declaredLen).coerceAtMost(bytes.size)

        // Parse outer protobuf to find field 7 (CommandMessage: field 1 = service, field 3 = payload)
        var pos = 12
        var serviceId = -1
        var payloadStart = -1
        var payloadLen = 0

        while (pos < end) {
            val (key, nextPos) = readVarint(bytes, pos, end) ?: break
            pos = nextPos
            val fieldNum = (key ushr 3).toInt()
            val wireType = (key and 0x07L).toInt()
            when (wireType) {
                0 -> {
                    val (_, np) = readVarint(bytes, pos, end) ?: break
                    pos = np
                }
                1 -> pos += 8
                2 -> {
                    val (lenLong, np) = readVarint(bytes, pos, end) ?: break
                    val len = lenLong.toInt()
                    pos = np
                    if (len < 0 || pos + len > end) break
                    if (fieldNum == 7) {
                        var ip = pos
                        val iEnd = pos + len
                        while (ip < iEnd) {
                            val (ikey, inp) = readVarint(bytes, ip, iEnd) ?: break
                            ip = inp
                            val ifield = (ikey ushr 3).toInt()
                            val iwire = (ikey and 0x07L).toInt()
                            when (iwire) {
                                0 -> {
                                    val (ival, in2) = readVarint(bytes, ip, iEnd) ?: break
                                    ip = in2
                                    if (ifield == 1) serviceId = ival.toInt()
                                }
                                1 -> ip += 8
                                2 -> {
                                    val (ilenLong, in2) = readVarint(bytes, ip, iEnd) ?: break
                                    val ilen = ilenLong.toInt()
                                    ip = in2
                                    if (ilen < 0 || ip + ilen > iEnd) break
                                    if (ifield == 3) {
                                        payloadStart = ip
                                        payloadLen = ilen
                                    }
                                    ip += ilen
                                }
                                5 -> ip += 4
                                else -> break
                            }
                        }
                    }
                    pos += len
                }
                5 -> pos += 4
                else -> break
            }
        }

        // Standard RTBuddy DEVMOTION6 58-byte fused motion report:
        // payload[0] == 1, payload[9] == 3, Q15 quaternion x/y/z at offsets 20, 22, 24
        if (payloadStart >= 0 && payloadLen >= 58 &&
            bytes[payloadStart] == 0x01.toByte() &&
            bytes[payloadStart + 9] == 0x03.toByte()
        ) {
            val o1 = readInt16LE(bytes, payloadStart + 20)
            val o2 = readInt16LE(bytes, payloadStart + 22)
            val o3 = readInt16LE(bytes, payloadStart + 24)
            val scale = 32768.0
            val x = o1 / scale
            val y = o2 / scale
            val z = o3 / scale
            val lenSq = x * x + y * y + z * z
            if (lenSq in 0.01..1.02) {
                val w = kotlin.math.sqrt((1.0 - lenSq).coerceAtLeast(0.0))
                val norm = kotlin.math.sqrt(x * x + y * y + z * z + w * w)
                return AapEvent.HeadOrientationUpdate(
                    qx = x / norm,
                    qy = y / norm,
                    qz = z / norm,
                    qw = w / norm,
                    serviceId = serviceId,
                    packetSize = bytes.size
                )
            }
        }
        return null
    }

    private fun readVarint(bytes: ByteArray, start: Int, limit: Int): Pair<Long, Int>? {
        var result = 0L
        var shift = 0
        var idx = start
        while (idx < limit && shift < 64) {
            val b = bytes[idx++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result to idx
            shift += 7
        }
        return null
    }

    private fun readInt16LE(bytes: ByteArray, offset: Int): Int {
        val lo = bytes[offset].toInt() and 0xFF
        val hi = bytes[offset + 1].toInt() // signed byte preserves sign
        return (hi shl 8) or lo
    }

    fun ByteArray.toHex(): String = joinToString(" ") { "%02X".format(it) }
}
