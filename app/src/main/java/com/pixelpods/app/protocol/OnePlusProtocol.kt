package com.pixelpods.app.protocol

import java.nio.charset.StandardCharsets

/**
 * Verified OnePlus Buds 4 ("enco link") protocol codec.
 *
 * Source of truth: captured Bluetooth HCI snoop log `logs/bluetooth/btsnoop_hci.log.last`
 * (OnePlus Buds 4 FW 138.138.105, RFCOMM channel 15, UUID `0000079a-d102-11e1-9b23-00025b00a5a5`).
 *
 * Wire format (NO CRC checksum; verified on 386/386 decoded frames):
 *   [0xAA] [remainingLen: LEB128 varint] [0x00, 0x00] [category: u8] [cmdType: u8] [seq: u8] [payloadLen: u16 LE] [payload]
 * where `remainingLen = 7 + payloadLen`.
 *
 * Unverified opcodes explicitly remain marked with TODO("Verify opcode via HCI snoop log") and return `null`.
 */
data class EncoFrame(
    val category: Int,
    val cmdType: Int,
    val seq: Int,
    val payload: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EncoFrame) return false
        return category == other.category &&
            cmdType == other.cmdType &&
            seq == other.seq &&
            payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = category
        result = 31 * result + cmdType
        result = 31 * result + seq
        result = 31 * result + payload.contentHashCode()
        return result
    }
}

sealed interface OnePlusEvent {
    data class BatteryUpdate(
        val leftLevel: Int? = null,
        val rightLevel: Int? = null,
        val caseLevel: Int? = null,
        val leftCharging: Boolean? = null,
        val rightCharging: Boolean? = null,
        val caseCharging: Boolean? = null
    ) : OnePlusEvent

    data class EarDetectionUpdate(
        val leftPlacement: PodPlacement,
        val rightPlacement: PodPlacement
    ) : OnePlusEvent

    data class NoiseModeUpdate(
        val mode: NoiseControlMode
    ) : OnePlusEvent

    data class ConnectedDevicesUpdate(
        val devices: List<String>
    ) : OnePlusEvent

    data class GameModeUpdate(
        val enabled: Boolean
    ) : OnePlusEvent

    data class HiResUpdate(
        val enabled: Boolean
    ) : OnePlusEvent

    data class SpatialAudioUpdate(
        val enabled: Boolean,
        val mode: SpatialAudioMode
    ) : OnePlusEvent

    data class EqUpdate(
        val preset: EqPreset,
        val customBands: List<Int>? = null
    ) : OnePlusEvent

    data class GoldenSoundUpdate(
        val enabled: Boolean
    ) : OnePlusEvent

    data class DualConnectionUpdate(
        val enabled: Boolean,
        val connectedDevices: List<String> = emptyList()
    ) : OnePlusEvent

    data class GestureUpdate(
        val isLeft: Boolean,
        val slot: GestureSlot,
        val action: GestureAction
    ) : OnePlusEvent

    data class TouchHoldModesUpdate(
        val modes: Set<NoiseControlMode>
    ) : OnePlusEvent

    data class FirmwareUpdate(
        val version: String
    ) : OnePlusEvent

    data class HeartbeatPing(
        val seq: Int
    ) : OnePlusEvent

    data class UnknownPacket(
        val hex: String
    ) : OnePlusEvent
}

object OnePlusProtocol {
    const val SYNC_BYTE: Byte = 0xAA.toByte()

    // Protocol categories (verified in btsnoop_hci.log.last)
    const val CAT_SYSTEM = 0x00
    const val CAT_GESTURE_SET = 0x01
    const val CAT_FEATURE_SET = 0x03
    const val CAT_STATUS_AND_NOISE = 0x04
    const val CAT_INFO = 0x05
    const val CAT_GESTURE_GET = 0x08
    const val CAT_NOISE_GET = 0x0C
    const val CAT_CONNECTED_DEVICES = 0x12
    const val CAT_BULK_QUERY = 0x2F

    // Command types (verified in btsnoop_hci.log.last)
    const val TYPE_GET = 0x01
    const val TYPE_GET_RESP = 0x81
    const val TYPE_EVENT = 0x02
    const val TYPE_EVENT_RESP = 0x82
    const val TYPE_SET = 0x04
    const val TYPE_SET_RESP = 0x84
    const val TYPE_PING = 0x05
    const val TYPE_PING_RESP = 0x85

    // Subscription list returned by RX 0x00/0x82 and echoed in TX 0x05/0x02
    private val DEFAULT_EVENT_SUBSCRIPTION = byteArrayOf(
        0x09, 0xF1.toByte(), 0xF2.toByte(), 0xF3.toByte(),
        0x01, 0x02, 0x03, 0x04, 0x08, 0x0B
    )

    // Exact 24-entry bulk query sent by HeyMelody immediately after handshake (TX 0x2f/0x01)
    private val BULK_CONFIG_QUERY_PAYLOAD = byteArrayOf(
        0x18,
        0x02, 0x01, 0x02, 0x00, 0xFF.toByte(), 0xFF.toByte(),
        0x06, 0x01, 0x00, 0x00,
        0x0B, 0x01, 0x00, 0x00,
        0x03, 0x01, 0x00, 0x00,
        0x01, 0x01, 0x02, 0x00, 0x00, 0x02,
        0x14, 0x01, 0x00, 0x00,
        0x05, 0x01, 0x00, 0x00,
        0x07, 0x01, 0x00, 0x00,
        0x08, 0x01, 0x03, 0x00, 0x02, 0x03, 0x01,
        0x0C, 0x01, 0x02, 0x00, 0x02, 0x01,
        0x0C, 0x01, 0x02, 0x00, 0x01, 0x01,
        0x0C, 0x01, 0x02, 0x00, 0x03, 0x01,
        0x0C, 0x01, 0x02, 0x00, 0x04, 0x01,
        0x0F, 0x01, 0x00, 0x00,
        0x05, 0x01, 0x00, 0x00,
        0x0D, 0x01, 0x0A, 0x00, 0x09, 0x05, 0x04, 0x0B, 0x11, 0x18, 0x06, 0x1B, 0x1D, 0x1C,
        0x21, 0x01, 0x00, 0x00,
        0x23, 0x01, 0x00, 0x00,
        0x18, 0x01, 0x02, 0x00, 0x01, 0x01,
        0x1C, 0x01, 0x00, 0x00,
        0x15, 0x01, 0x00, 0x00,
        0x1E, 0x01, 0x00, 0x00,
        0x22, 0x01, 0x00, 0x00,
        0x09, 0x01, 0x00, 0x00
    )

    // --- Framing ---

    fun encodeFrame(
        category: Int,
        cmdType: Int,
        seq: Int,
        payload: ByteArray = ByteArray(0)
    ): ByteArray {
        val remainingLen = 7 + payload.size
        val lenBytes = encodeVarint(remainingLen)
        val out = ByteArray(1 + lenBytes.size + remainingLen)
        var p = 0
        out[p++] = SYNC_BYTE
        lenBytes.copyInto(out, p)
        p += lenBytes.size
        out[p++] = 0x00
        out[p++] = 0x00
        out[p++] = (category and 0xFF).toByte()
        out[p++] = (cmdType and 0xFF).toByte()
        out[p++] = (seq and 0xFF).toByte()
        out[p++] = (payload.size and 0xFF).toByte()
        out[p++] = ((payload.size ushr 8) and 0xFF).toByte()
        payload.copyInto(out, p)
        return out
    }

    private fun encodeVarint(value: Int): ByteArray {
        var v = value
        val tmp = ByteArray(5)
        var count = 0
        do {
            var b = v and 0x7F
            v = v ushr 7
            if (v != 0) b = b or 0x80
            tmp[count++] = b.toByte()
        } while (v != 0)
        return tmp.copyOf(count)
    }

    /**
     * Streaming reassembler for concatenated or fragmented `0xAA`-framed `enco link` messages.
     */
    class FrameDecoder {
        private var buffer = ByteArray(0)

        fun feed(chunk: ByteArray): List<EncoFrame> {
            if (chunk.isEmpty()) return emptyList()
            buffer = buffer + chunk
            val decoded = mutableListOf<EncoFrame>()

            var offset = 0
            while (offset < buffer.size) {
                if (buffer[offset] != SYNC_BYTE) {
                    offset++
                    continue
                }
                val lenStart = offset + 1
                if (lenStart >= buffer.size) break

                var remainingLen = 0
                var shift = 0
                var p = lenStart
                var completeVarint = false
                while (p < buffer.size && shift <= 28) {
                    val b = buffer[p].toInt() and 0xFF
                    p++
                    remainingLen = remainingLen or ((b and 0x7F) shl shift)
                    if ((b and 0x80) == 0) {
                        completeVarint = true
                        break
                    }
                    shift += 7
                }
                if (!completeVarint) break
                if (remainingLen < 7) {
                    offset++
                    continue
                }
                val frameEnd = p + remainingLen
                if (frameEnd > buffer.size) break

                val cat = buffer[p + 2].toInt() and 0xFF
                val cmdType = buffer[p + 3].toInt() and 0xFF
                val seq = buffer[p + 4].toInt() and 0xFF
                val payloadLen = (buffer[p + 5].toInt() and 0xFF) or ((buffer[p + 6].toInt() and 0xFF) shl 8)

                if (7 + payloadLen == remainingLen) {
                    val payload = buffer.copyOfRange(p + 7, p + 7 + payloadLen)
                    decoded.add(EncoFrame(cat, cmdType, seq, payload))
                    offset = frameEnd
                } else {
                    // Resync if malformed header
                    offset++
                }
            }

            buffer = if (offset > 0) buffer.copyOfRange(offset, buffer.size) else buffer
            return decoded
        }

        fun reset() {
            buffer = ByteArray(0)
        }
    }

    // --- Handshake & Keepalive (verified 3/3 connections in btsnoop_hci.log.last) ---

    fun encodeHandshakeStep1(seq: Int): ByteArray =
        encodeFrame(CAT_SYSTEM, TYPE_GET, seq)

    fun encodeHandshakeStep2(seq: Int): ByteArray =
        encodeFrame(CAT_SYSTEM, TYPE_EVENT, seq)

    fun encodeSubscribeEvents(seq: Int): ByteArray =
        encodeFrame(CAT_INFO, TYPE_EVENT, seq, DEFAULT_EVENT_SUBSCRIPTION)

    fun encodeBulkQuery(seq: Int): ByteArray =
        encodeFrame(CAT_BULK_QUERY, TYPE_GET, seq, BULK_CONFIG_QUERY_PAYLOAD)

    fun encodeHeartbeatAck(seq: Int, unixSeconds: Long = System.currentTimeMillis() / 1000L): ByteArray {
        val ts = unixSeconds.toInt()
        val payload = byteArrayOf(
            0x00,
            (ts and 0xFF).toByte(),
            ((ts ushr 8) and 0xFF).toByte(),
            ((ts ushr 16) and 0xFF).toByte(),
            ((ts ushr 24) and 0xFF).toByte()
        )
        return encodeFrame(CAT_SYSTEM, TYPE_PING_RESP, seq, payload)
    }

    fun encodeQueryFirmware(seq: Int): ByteArray =
        encodeFrame(CAT_INFO, TYPE_GET, seq)

    fun encodeQueryConnectedDevices(seq: Int): ByteArray =
        encodeFrame(CAT_CONNECTED_DEVICES, TYPE_GET, seq)

    // --- Verified Feature Encoders ---

    /**
     * Verified in `btsnoop_hci.log.last` (`TX 0x04/0x04`):
     *   - ANC (default / mild): `01 01 02` (RX notify: `03 01 01 10 00`; depths `0x20`, `0x40`, `0x80` also seen)
     *   - Transparency:         `01 01 04` (RX notify: `03 01 01 00 01`)
     *   - Adaptive:             `01 01 00 08` (RX notify: `03 01 01 00 08`)
     *   - Off:                  NOT sent in TX during this capture (`TODO`).
     */
    fun encodeSetNoiseMode(mode: NoiseControlMode, seq: Int = 0x00): ByteArray? = when (mode) {
        NoiseControlMode.ANC -> encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, byteArrayOf(0x01, 0x01, 0x02))
        NoiseControlMode.TRANSPARENCY -> encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, byteArrayOf(0x01, 0x01, 0x04))
        NoiseControlMode.ADAPTIVE -> encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, byteArrayOf(0x01, 0x01, 0x00, 0x08))
        NoiseControlMode.OFF -> {
            // TODO("Verify opcode via HCI snoop log") — TX OFF was not captured in btsnoop_hci.log.last
            null
        }
    }

    /**
     * Verified in `btsnoop_hci.log.last` (`TX 0x04/0x04` sub `0x02 0x01`, `RX 0x0C/0x81` sub `0x02 0x01`):
     *   - Bitmask bytes:
     *     - byte 0 `0x01` = OFF
     *     - byte 0 `0x02` = ANC
     *     - byte 0 `0x04` = TRANSPARENCY
     *     - byte 1 `0x08` = ADAPTIVE
     *   - Captured examples:
     *     - ANC + Transparency:            `02 01 06`    (RX: `00 02 01 06 00`)
     *     - ANC + Adaptive + Transp + Off: `02 01 07 08` (RX: `00 02 01 07 08`)
     *
     * Note: The wire packet has no per-ear field; HeyMelody sends this global cycle mask twice back-to-back.
     */
    fun encodeSetTouchHoldModes(
        isLeft: Boolean,
        modes: Set<NoiseControlMode>,
        seq: Int = 0x00
    ): ByteArray? {
        if (modes.size < 2) return null
        var b0 = 0
        var b1 = 0
        if (NoiseControlMode.OFF in modes) b0 = b0 or 0x01
        if (NoiseControlMode.ANC in modes) b0 = b0 or 0x02
        if (NoiseControlMode.TRANSPARENCY in modes) b0 = b0 or 0x04
        if (NoiseControlMode.ADAPTIVE in modes) b1 = b1 or 0x08
        val payload = if (b1 == 0) {
            byteArrayOf(0x02, 0x01, b0.toByte())
        } else {
            byteArrayOf(0x02, 0x01, b0.toByte(), b1.toByte())
        }
        return encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, payload)
    }

    /**
     * Verified gesture framing in `btsnoop_hci.log.last` (`TX 0x01/0x04`):
     *   payload = `[0x01, ear, ctx, slotByte, actionByte]`
     *   - ear: `0x01` = Left, `0x02` = Right, `0x04` = Both (call context)
     *   - ctx: `0x01` = Before/after call, `0x06` = During call
     *
     * Confirmed action codes (verified against HeyMelody left-earbud screenshot at capture time):
     *   - `NONE`                = `0x00`
     *   - `PLAY_PAUSE`          = `0x01` (SINGLE_TAP toggle `0x00` <-> `0x01`)
     *   - `PREV_TRACK`          = `0x05` (initial L DOUBLE_TAP in RX `0x08/0x81`)
     *   - `NEXT_TRACK`          = `0x06` (initial L TRIPLE_TAP in RX `0x08/0x81`)
     *   - `CYCLE_NOISE_CONTROL` = `0x07` (initial L TOUCH_AND_HOLD in RX `0x08/0x81`)
     *   - `VOLUME_CONTROL`      = `0x08` (initial L VOLUME_SLIDER in RX `0x08/0x81`)
     *   - `ANSWER_END_CALL`     = `0x1D` (CALL_DOUBLE_TAP toggle `0x00` <-> `0x1D`)
     *   - `REJECT_CALL`         = `0x1C` (CALL_LONG_PRESS toggle `0x00` <-> `0x1C`)
     *
     * Unconfirmed multi-option codes observed in `TX 0x01/0x04`:
     *   - `0x03`, `0x11` (on DOUBLE_TAP / TRIPLE_TAP — VOICE_ASSISTANT vs GAME_MODE not unambiguously labeled)
     *   - `0x0A` (on TOUCH_AND_HOLD)
     */
    fun encodeSetGesture(
        isLeft: Boolean,
        slot: GestureSlot,
        action: GestureAction,
        seq: Int = 0x00
    ): ByteArray? {
        val isCallSlot = slot == GestureSlot.CALL_DOUBLE_TAP || slot == GestureSlot.CALL_LONG_PRESS
        val ear = when {
            isCallSlot -> 0x04
            isLeft -> 0x01
            else -> 0x02
        }
        val ctx = if (isCallSlot) 0x06 else 0x01
        val slotByte = when (slot) {
            GestureSlot.SINGLE_TAP -> 0x01
            GestureSlot.DOUBLE_TAP -> 0x02
            GestureSlot.TRIPLE_TAP -> 0x03
            GestureSlot.VOLUME_SLIDER -> 0x04
            GestureSlot.TOUCH_AND_HOLD -> 0x05
            GestureSlot.CALL_DOUBLE_TAP -> 0x02
            GestureSlot.CALL_LONG_PRESS -> 0x06
        }
        val actionByte = when (action) {
            GestureAction.NONE -> 0x00
            GestureAction.PLAY_PAUSE -> 0x01
            GestureAction.PREV_TRACK -> 0x05
            GestureAction.NEXT_TRACK -> 0x06
            GestureAction.CYCLE_NOISE_CONTROL -> 0x07
            GestureAction.VOLUME_CONTROL -> 0x08
            GestureAction.ANSWER_END_CALL -> 0x1D
            GestureAction.REJECT_CALL -> 0x1C
            GestureAction.SWITCH_TRACK -> {
                // TODO("Verify opcode via HCI snoop log") — slot 0x04 was not toggled to SWITCH_TRACK in btsnoop_hci.log.last
                return null
            }
            GestureAction.VOICE_ASSISTANT,
            GestureAction.GAME_MODE -> {
                // TODO("Verify opcode via HCI snoop log") — confirm exact mapping between 0x03 and 0x11
                return null
            }
        }
        return encodeFrame(
            CAT_GESTURE_SET,
            TYPE_SET,
            seq,
            byteArrayOf(0x01, ear.toByte(), ctx.toByte(), slotByte.toByte(), actionByte.toByte())
        )
    }

    // --- Unverified Feature Encoders (not unambiguously identified in this capture) ---

    fun encodeSetGameMode(enabled: Boolean, seq: Int = 0x00): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — candidate switch in TX 0x03/0x04 (IDs seen: 0x04, 0x06, 0x18, 0x1B, 0x1D)
        return null
    }

    fun encodeSetHiRes(enabled: Boolean, seq: Int = 0x00): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — candidate switch in TX 0x03/0x04 (IDs seen: 0x04, 0x06, 0x18, 0x1B, 0x1D)
        return null
    }

    fun encodeSet3dAudio(enabled: Boolean, mode: SpatialAudioMode, seq: Int = 0x00): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — candidate switch in TX 0x03/0x04 (IDs seen: 0x04, 0x06, 0x18, 0x1B, 0x1D)
        return null
    }

    fun encodeSetEq(preset: EqPreset, customBands: List<Int>, seq: Int = 0x00): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — candidate EQ preset TX 0x27/0x04 (0x07/0x08) & BassWave TX 0x1B/0x04 (fb 05 <signed>); custom 6-band packet not captured
        return null
    }

    fun encodeSetGoldenSound(enabled: Boolean, seq: Int = 0x00): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — candidate switch in TX 0x03/0x04 (IDs seen: 0x04, 0x06, 0x18, 0x1B, 0x1D)
        return null
    }

    fun encodeSetDualConnection(enabled: Boolean, seq: Int = 0x00): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — candidate switch in TX 0x03/0x04 (IDs seen: 0x04, 0x06, 0x18, 0x1B, 0x1D)
        return null
    }

    // --- Parsing ---

    fun parsePacket(bytes: ByteArray): OnePlusEvent {
        val frames = FrameDecoder().feed(bytes)
        val first = frames.firstOrNull() ?: return OnePlusEvent.UnknownPacket(bytes.toHexString())
        return parseFrame(first).firstOrNull() ?: OnePlusEvent.UnknownPacket(bytes.toHexString())
    }

    fun parseFrame(frame: EncoFrame): List<OnePlusEvent> {
        val p = frame.payload
        return when {
            frame.category == CAT_SYSTEM && frame.cmdType == TYPE_PING -> {
                listOf(OnePlusEvent.HeartbeatPing(frame.seq))
            }

            frame.category == CAT_BULK_QUERY && frame.cmdType == TYPE_GET_RESP && p.size > 30 -> {
                parseBulkConfigResponse(p)
            }

            frame.category == CAT_STATUS_AND_NOISE && frame.cmdType == TYPE_EVENT -> {
                parseStatusEvent(p)
            }

            frame.category == CAT_INFO && frame.cmdType == TYPE_GET_RESP -> {
                parseFirmwarePayload(p)?.let { listOf(it) }.orEmpty()
            }

            frame.category == CAT_CONNECTED_DEVICES && frame.cmdType == TYPE_GET_RESP -> {
                parseConnectedDevicesPayload(p, offset = 1)?.let { listOf(it) }.orEmpty()
            }

            frame.category == CAT_NOISE_GET && frame.cmdType == TYPE_GET_RESP -> {
                parseNoiseQueryPayload(p)
            }

            frame.category == CAT_GESTURE_GET && frame.cmdType == TYPE_GET_RESP -> {
                parseGestureTable(p)
            }

            else -> emptyList()
        }
    }

    private fun parseBulkConfigResponse(p: ByteArray): List<OnePlusEvent> {
        if (p.size < 2 || p[0] != 0x00.toByte()) return emptyList()
        val events = mutableListOf<OnePlusEvent>()
        var pos = 2
        while (pos + 4 <= p.size) {
            val mod = p[pos].toInt() and 0xFF
            val cmd = p[pos + 1].toInt() and 0xFF
            val len = (p[pos + 2].toInt() and 0xFF) or ((p[pos + 3].toInt() and 0xFF) shl 8)
            if (pos + 4 + len > p.size) break
            val sub = p.copyOfRange(pos + 4, pos + 4 + len)
            pos += 4 + len

            if (cmd != 0x01) continue
            when (mod) {
                0x06 -> parseBatteryPairs(sub, startIndex = 1)?.let(events::add)
                0x05 -> parseFirmwarePayload(sub)?.let(events::add)
                0x09 -> parseEarPlacementPairs(sub, startIndex = 1)?.let(events::add)
                0x0C -> events.addAll(parseNoiseQueryPayload(sub))
                0x08 -> events.addAll(parseGestureTable(sub))
            }
        }
        return events
    }

    private fun parseStatusEvent(p: ByteArray): List<OnePlusEvent> {
        if (p.isEmpty()) return emptyList()
        return when (p[0].toInt() and 0xFF) {
            0x01 -> parseBatteryPairs(p, startIndex = 1)?.let(::listOf).orEmpty()
            0x02 -> parseEarPlacementPairs(p, startIndex = 1)?.let(::listOf).orEmpty()
            0x03 -> {
                // Noise mode push: 03 01 01 <lo> <hi>
                // Touch & Hold cycle mask push: 03 02 01 <b0> <b1>
                if (p.size >= 5 && p[2] == 0x01.toByte()) {
                    val b0 = p[3].toInt() and 0xFF
                    val b1 = p[4].toInt() and 0xFF
                    when (p[1].toInt() and 0xFF) {
                        0x01 -> mapNoiseMask(b0 or (b1 shl 8))?.let { listOf(OnePlusEvent.NoiseModeUpdate(it)) }.orEmpty()
                        0x02 -> parseTouchHoldMask(b0, b1)?.let { listOf(OnePlusEvent.TouchHoldModesUpdate(it)) }.orEmpty()
                        else -> emptyList()
                    }
                } else {
                    emptyList()
                }
            }
            0x06 -> parseConnectedDevicesPayload(p, offset = 1)?.let(::listOf).orEmpty()
            else -> emptyList()
        }
    }

    private fun parseBatteryPairs(p: ByteArray, startIndex: Int): OnePlusEvent.BatteryUpdate? {
        if (startIndex >= p.size) return null
        val count = p[startIndex].toInt() and 0xFF
        var pos = startIndex + 1
        var left: Int? = null
        var right: Int? = null
        var caseLvl: Int? = null
        repeat(count) {
            if (pos + 2 > p.size) return@repeat
            val id = p[pos].toInt() and 0xFF
            val value = p[pos + 1].toInt() and 0xFF
            pos += 2
            // Charging bit was not observed in btsnoop_hci.log.last; only accept exact 0..100 percentages
            if (value in 0..100) {
                when (id) {
                    0x01 -> left = value
                    0x02 -> right = value
                    0x03 -> caseLvl = value
                }
            }
        }
        return if (left != null || right != null || caseLvl != null) {
            OnePlusEvent.BatteryUpdate(leftLevel = left, rightLevel = right, caseLevel = caseLvl)
        } else {
            null
        }
    }

    private fun parseEarPlacementPairs(p: ByteArray, startIndex: Int): OnePlusEvent.EarDetectionUpdate? {
        if (startIndex >= p.size) return null
        val count = p[startIndex].toInt() and 0xFF
        var pos = startIndex + 1
        var left = PodPlacement.UNKNOWN
        var right = PodPlacement.UNKNOWN
        repeat(count) {
            if (pos + 2 > p.size) return@repeat
            val id = p[pos].toInt() and 0xFF
            val raw = p[pos + 1].toInt() and 0xFF
            pos += 2
            val placement = when (raw) {
                0x04 -> PodPlacement.IN_CASE
                0x05 -> PodPlacement.OUT_OF_EAR
                0x07 -> PodPlacement.IN_EAR
                else -> PodPlacement.UNKNOWN
            }
            when (id) {
                0x01 -> left = placement
                0x02 -> right = placement
            }
        }
        return if (left != PodPlacement.UNKNOWN || right != PodPlacement.UNKNOWN) {
            OnePlusEvent.EarDetectionUpdate(leftPlacement = left, rightPlacement = right)
        } else {
            null
        }
    }

    private fun parseNoiseQueryPayload(p: ByteArray): List<OnePlusEvent> {
        // Current mode:      00 01 01 <lo> <hi>
        // Touch & Hold mask: 00 02 01 <b0> <b1>
        if (p.size < 5 || p[0] != 0x00.toByte() || p[2] != 0x01.toByte()) {
            return emptyList()
        }
        val b0 = p[3].toInt() and 0xFF
        val b1 = p[4].toInt() and 0xFF
        return when (p[1].toInt() and 0xFF) {
            0x01 -> mapNoiseMask(b0 or (b1 shl 8))?.let { listOf(OnePlusEvent.NoiseModeUpdate(it)) }.orEmpty()
            0x02 -> parseTouchHoldMask(b0, b1)?.let { listOf(OnePlusEvent.TouchHoldModesUpdate(it)) }.orEmpty()
            else -> emptyList()
        }
    }

    private fun parseTouchHoldMask(b0: Int, b1: Int): Set<NoiseControlMode>? {
        val modes = linkedSetOf<NoiseControlMode>()
        if ((b0 and 0x02) != 0) modes.add(NoiseControlMode.ANC)
        if ((b1 and 0x08) != 0) modes.add(NoiseControlMode.ADAPTIVE)
        if ((b0 and 0x04) != 0) modes.add(NoiseControlMode.TRANSPARENCY)
        if ((b0 and 0x01) != 0) modes.add(NoiseControlMode.OFF)
        return if (modes.isNotEmpty()) modes else null
    }

    private fun mapNoiseMask(maskLe16: Int): NoiseControlMode? = when (maskLe16) {
        0x0008 -> NoiseControlMode.OFF
        0x0100 -> NoiseControlMode.TRANSPARENCY
        0x0800 -> NoiseControlMode.ADAPTIVE
        0x0010, 0x0020, 0x0040, 0x0080 -> NoiseControlMode.ANC
        else -> null
    }

    private fun parseFirmwarePayload(p: ByteArray): OnePlusEvent.FirmwareUpdate? {
        // Format: 00 04 "1,2,138,2,2,138,3,1,01,3,2,105"
        if (p.size < 4 || p[0] != 0x00.toByte() || p[1] != 0x04.toByte()) return null
        val raw = String(p, 2, p.size - 2, StandardCharsets.UTF_8).trim()
        val parts = raw.split(',')
        val version = if (parts.size >= 12) {
            "${parts[2]}.${parts[5]}.${parts[11]}"
        } else {
            raw
        }
        return if (version.isNotEmpty()) OnePlusEvent.FirmwareUpdate(version) else null
    }

    private fun parseConnectedDevicesPayload(p: ByteArray, offset: Int): OnePlusEvent.ConnectedDevicesUpdate? {
        if (offset >= p.size) return null
        val count = p[offset].toInt() and 0xFF
        var pos = offset + 1
        val names = mutableListOf<String>()
        repeat(count) {
            // [mac: 6B] [flags: 3B] [nameLen: 1B] [name: UTF-8]
            if (pos + 10 > p.size) return@repeat
            val nameLen = p[pos + 9].toInt() and 0xFF
            if (pos + 10 + nameLen > p.size) return@repeat
            val name = String(p, pos + 10, nameLen, StandardCharsets.UTF_8).trim()
            if (name.isNotEmpty()) names.add(name)
            pos += 10 + nameLen
        }
        return if (names.isNotEmpty()) OnePlusEvent.ConnectedDevicesUpdate(names) else null
    }

    private fun parseGestureTable(p: ByteArray): List<OnePlusEvent.GestureUpdate> {
        if (p.size < 2 || p[0] != 0x00.toByte()) return emptyList()
        val count = p[1].toInt() and 0xFF
        val events = mutableListOf<OnePlusEvent.GestureUpdate>()
        var pos = 2
        repeat(count) {
            if (pos + 4 > p.size) return@repeat
            val ear = p[pos].toInt() and 0xFF
            val ctx = p[pos + 1].toInt() and 0xFF
            val slotByte = p[pos + 2].toInt() and 0xFF
            val actByte = p[pos + 3].toInt() and 0xFF
            pos += 4

            val slot = when {
                ctx == 0x01 && slotByte == 0x01 -> GestureSlot.SINGLE_TAP
                ctx == 0x01 && slotByte == 0x02 -> GestureSlot.DOUBLE_TAP
                ctx == 0x01 && slotByte == 0x03 -> GestureSlot.TRIPLE_TAP
                ctx == 0x01 && slotByte == 0x04 -> GestureSlot.VOLUME_SLIDER
                ctx == 0x01 && slotByte == 0x05 -> GestureSlot.TOUCH_AND_HOLD
                ctx == 0x06 && slotByte == 0x02 -> GestureSlot.CALL_DOUBLE_TAP
                ctx == 0x06 && slotByte == 0x06 -> GestureSlot.CALL_LONG_PRESS
                else -> null
            } ?: return@repeat

            val action = when (actByte) {
                0x00 -> GestureAction.NONE
                0x01 -> GestureAction.PLAY_PAUSE
                0x05 -> GestureAction.PREV_TRACK
                0x06 -> GestureAction.NEXT_TRACK
                0x07 -> GestureAction.CYCLE_NOISE_CONTROL
                0x08 -> GestureAction.VOLUME_CONTROL
                0x1D -> GestureAction.ANSWER_END_CALL
                0x1C -> GestureAction.REJECT_CALL
                else -> null
            } ?: return@repeat

            when (ear) {
                0x01 -> events.add(OnePlusEvent.GestureUpdate(isLeft = true, slot = slot, action = action))
                0x02 -> events.add(OnePlusEvent.GestureUpdate(isLeft = false, slot = slot, action = action))
                0x04 -> {
                    events.add(OnePlusEvent.GestureUpdate(isLeft = true, slot = slot, action = action))
                    events.add(OnePlusEvent.GestureUpdate(isLeft = false, slot = slot, action = action))
                }
            }
        }
        return events
    }

    fun ByteArray.toHexString(): String =
        joinToString(" ") { byte -> "%02X".format(byte.toInt() and 0xFF) }
}
