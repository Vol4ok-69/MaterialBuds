package com.pixelpods.app.protocol

import java.nio.charset.StandardCharsets

/**
 * Verified OnePlus Buds 4 ("enco link") protocol codec.
 *
 * Source of truth: timestamp-correlated Bluetooth HCI snoop logs captured directly from HeyMelody
 * on Pixel 10 Pro XL (`logs/bluetooth/btsnoop_hci.log` and `logs/bluetooth/btsnoop_hci.log.last`,
 * OnePlus Buds 4 FW 138.138.105, RFCOMM channel 15, UUID `0000079a-d102-11e1-9b23-00025b00a5a5`).
 *
 * Wire format (NO CRC checksum; verified on 979/979 decoded frames):
 *   [0xAA] [remainingLen: LEB128 varint] [0x00, 0x00] [category: u8] [cmdType: u8] [seq: u8] [payloadLen: u16 LE] [payload]
 * where `remainingLen = 7 + payloadLen`.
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
        val mode: NoiseControlMode,
        val ancDepth: AncDepth? = null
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

    data class BassWaveEnableUpdate(
        val enabled: Boolean
    ) : OnePlusEvent

    data class BassWaveLevelUpdate(
        val level: Int
    ) : OnePlusEvent

    data class GoldenSoundUpdate(
        val enabled: Boolean
    ) : OnePlusEvent

    data class DualConnectionUpdate(
        val enabled: Boolean,
        val connectedDevices: List<String> = emptyList()
    ) : OnePlusEvent

    data class AutoPauseUpdate(
        val enabled: Boolean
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

    // Protocol categories (verified in btsnoop_hci.log)
    const val CAT_SYSTEM = 0x00
    const val CAT_GESTURE_SET = 0x01
    const val CAT_FEATURE_SET = 0x03
    const val CAT_STATUS_AND_NOISE = 0x04
    const val CAT_INFO = 0x05
    const val CAT_EQ_PRESET_SET = 0x06
    const val CAT_GESTURE_GET = 0x08
    const val CAT_NOISE_GET = 0x0C
    const val CAT_FEATURES_GET = 0x0D
    const val CAT_EQ_PRESET_GET = 0x0F
    const val CAT_CONNECTED_DEVICES = 0x12
    const val CAT_CUSTOM_EQ_SET = 0x18
    const val CAT_BASSWAVE_LEVEL_SET = 0x1B
    const val CAT_CUSTOM_EQ_GET = 0x22
    const val CAT_BASSWAVE_LEVEL_GET = 0x24
    const val CAT_BULK_QUERY = 0x2F

    // Command types
    const val TYPE_GET = 0x01
    const val TYPE_GET_RESP = 0x81
    const val TYPE_EVENT = 0x02
    const val TYPE_EVENT_RESP = 0x82
    const val TYPE_SET = 0x04
    const val TYPE_SET_RESP = 0x84
    const val TYPE_PING = 0x05
    const val TYPE_PING_RESP = 0x85

    // Feature switch IDs inside TX 0x03/0x04 and RX 0x0D/0x81 (100% verified via timestamp correlation)
    const val FEATURE_AUTO_PAUSE = 0x04
    const val FEATURE_GAME_MODE = 0x06
    const val FEATURE_GOLDEN_SOUND = 0x0B
    const val FEATURE_DUAL_CONNECTION = 0x11
    const val FEATURE_HI_RES = 0x18
    const val FEATURE_3D_AUDIO = 0x1B
    const val FEATURE_BASSWAVE = 0x1D

    private val DEFAULT_EVENT_SUBSCRIPTION = byteArrayOf(
        0x09, 0xF1.toByte(), 0xF2.toByte(), 0xF3.toByte(),
        0x01, 0x02, 0x03, 0x04, 0x08, 0x0B
    )

    private val DEFAULT_FEATURE_IDS = byteArrayOf(
        0x09, 0x05, 0x04, 0x0B, 0x11, 0x18, 0x06, 0x1B, 0x1D, 0x1C
    )

    // Exact 24-entry bulk query sent by HeyMelody immediately after handshake (TX 0x2F/0x01)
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

    private const val DEFAULT_CUSTOM_EQ_NAME = "Custom1"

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

    // --- Handshake, Sync Queries & Keepalive ---

    fun encodeHandshakeStep1(seq: Int): ByteArray = encodeFrame(CAT_SYSTEM, TYPE_GET, seq)
    fun encodeHandshakeStep2(seq: Int): ByteArray = encodeFrame(CAT_SYSTEM, TYPE_EVENT, seq)
    fun encodeSubscribeEvents(seq: Int): ByteArray = encodeFrame(CAT_INFO, TYPE_EVENT, seq, DEFAULT_EVENT_SUBSCRIPTION)
    fun encodeBulkQuery(seq: Int): ByteArray = encodeFrame(CAT_BULK_QUERY, TYPE_GET, seq, BULK_CONFIG_QUERY_PAYLOAD)
    fun encodeQueryFeatures(seq: Int): ByteArray = encodeFrame(CAT_FEATURES_GET, TYPE_GET, seq, DEFAULT_FEATURE_IDS)
    fun encodeQueryFirmware(seq: Int): ByteArray = encodeFrame(CAT_INFO, TYPE_GET, seq)
    fun encodeQueryConnectedDevices(seq: Int): ByteArray = encodeFrame(CAT_CONNECTED_DEVICES, TYPE_GET, seq)
    fun encodeQueryBassWaveLevel(seq: Int): ByteArray = encodeFrame(CAT_BASSWAVE_LEVEL_GET, TYPE_GET, seq)
    fun encodeQueryEqPreset(seq: Int): ByteArray = encodeFrame(CAT_EQ_PRESET_GET, TYPE_GET, seq)
    fun encodeQueryCustomEq(seq: Int): ByteArray = encodeFrame(CAT_CUSTOM_EQ_GET, TYPE_GET, seq)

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

    // --- Verified Feature Encoders ---

    /**
     * Verified in `btsnoop_hci.log` (`TX 0x04/0x04`):
     *   - OFF:          `01 01 01`    (RX: `03 01 01 08 00`)
     *   - ANC:          `01 01 02`    (switches back to last ANC depth)
     *   - TRANSPARENCY: `01 01 04`    (RX: `03 01 01 00 01`)
     *   - ADAPTIVE:     `01 01 00 08` (RX: `03 01 01 00 08`)
     */
    fun encodeSetNoiseMode(mode: NoiseControlMode, seq: Int = 0x00): ByteArray = when (mode) {
        NoiseControlMode.OFF -> encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, byteArrayOf(0x01, 0x01, 0x01))
        NoiseControlMode.ANC -> encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, byteArrayOf(0x01, 0x01, 0x02))
        NoiseControlMode.TRANSPARENCY -> encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, byteArrayOf(0x01, 0x01, 0x04))
        NoiseControlMode.ADAPTIVE -> encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, byteArrayOf(0x01, 0x01, 0x00, 0x08))
    }

    /**
     * Verified ANC depth levels in `btsnoop_hci.log` (`TX 0x04/0x04`):
     *   - HIGH: `01 01 10` (RX: `03 01 01 10 00`)
     *   - MID:  `01 01 20` (RX: `03 01 01 20 00`)
     *   - LOW:  `01 01 40` (RX: `03 01 01 40 00`)
     *   - AUTO: `01 01 80` (RX: `03 01 01 80 00`)
     */
    fun encodeSetAncDepth(depth: AncDepth, seq: Int = 0x00): ByteArray {
        val code = when (depth) {
            AncDepth.HIGH -> 0x10
            AncDepth.MID -> 0x20
            AncDepth.LOW -> 0x40
            AncDepth.AUTO -> 0x80
        }
        return encodeFrame(CAT_STATUS_AND_NOISE, TYPE_SET, seq, byteArrayOf(0x01, 0x01, code.toByte()))
    }

    /**
     * Verified global Touch & Hold noise control cycle mask (`TX 0x04/0x04` sub `0x02 0x01`):
     *   - b0: `0x01`=OFF, `0x02`=ANC, `0x04`=TRANSPARENCY
     *   - b1: `0x08`=ADAPTIVE
     * Note: HeyMelody sends this identical global payload twice back-to-back.
     */
    fun encodeSetTouchHoldModes(
        @Suppress("UNUSED_PARAMETER") isLeft: Boolean,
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

    private fun encodeFeatureSwitch(featureId: Int, enabled: Boolean, seq: Int): ByteArray =
        encodeFrame(CAT_FEATURE_SET, TYPE_SET, seq, byteArrayOf(featureId.toByte(), if (enabled) 0x01 else 0x00))

    fun encodeSetAutoPause(enabled: Boolean, seq: Int = 0x00): ByteArray =
        encodeFeatureSwitch(FEATURE_AUTO_PAUSE, enabled, seq)

    fun encodeSetGameMode(enabled: Boolean, seq: Int = 0x00): ByteArray =
        encodeFeatureSwitch(FEATURE_GAME_MODE, enabled, seq)

    fun encodeSetHiRes(enabled: Boolean, seq: Int = 0x00): ByteArray =
        encodeFeatureSwitch(FEATURE_HI_RES, enabled, seq)

    fun encodeSet3dAudio(enabled: Boolean, @Suppress("UNUSED_PARAMETER") mode: SpatialAudioMode, seq: Int = 0x00): ByteArray =
        encodeFeatureSwitch(FEATURE_3D_AUDIO, enabled, seq)

    /**
     * Note: When enabling Golden Sound in HeyMelody, it first replays stored calibration blobs
     * (`0x0E/0x04` and `0x15/0x04`) before toggling feature `0x0B`.
     */
    fun encodeSetGoldenSound(enabled: Boolean, seq: Int = 0x00): ByteArray =
        encodeFeatureSwitch(FEATURE_GOLDEN_SOUND, enabled, seq)

    fun encodeSetDualConnection(enabled: Boolean, seq: Int = 0x00): ByteArray =
        encodeFeatureSwitch(FEATURE_DUAL_CONNECTION, enabled, seq)

    fun encodeSetBassWaveEnabled(enabled: Boolean, seq: Int = 0x00): ByteArray =
        encodeFeatureSwitch(FEATURE_BASSWAVE, enabled, seq)

    fun encodeSetBassWaveLevel(level: Int, seq: Int = 0x00): ByteArray {
        val clamped = level.coerceIn(EqPreset.BASSWAVE_MIN, EqPreset.BASSWAVE_MAX)
        return encodeFrame(CAT_BASSWAVE_LEVEL_SET, TYPE_SET, seq, byteArrayOf(0xFB.toByte(), 0x05, clamped.toByte()))
    }

    /**
     * Verified EQ presets (`TX 0x06/0x04`):
     *   - `BALANCED` = `0x00`
     *   - `VOCAL` ("Серенада") = `0x01`
     *   - `BASS` = `0x02`
     *   - `CUSTOM` = `0x04` (or sent via [encodeSetCustomEq])
     */
    fun encodeSetEq(preset: EqPreset, customBands: List<Int>, seq: Int = 0x00): ByteArray {
        if (preset == EqPreset.CUSTOM) {
            return encodeSetCustomEq(customBands, isNew = false, seq = seq)
        }
        val code = when (preset) {
            EqPreset.BALANCED -> 0x00
            EqPreset.VOCAL -> 0x01
            EqPreset.BASS -> 0x02
            EqPreset.CUSTOM -> 0x04
        }
        return encodeFrame(CAT_EQ_PRESET_SET, TYPE_SET, seq, byteArrayOf(code.toByte()))
    }

    /**
     * Verified custom 6-band EQ (`TX 0x18/0x04`):
     *   `[01=add/02=update] [0xFA 0x06] [0x00=init/0x04=active] [nameLen] [utf8_name] [0x06] ([freq_le16] [gain_s8])*6`
     * Frequencies: 62, 250, 1000, 4000, 8000, 16000 Hz; gain: -6..+6 dB (signed byte).
     */
    fun encodeSetCustomEq(
        bands: List<Int>,
        isNew: Boolean = false,
        name: String = DEFAULT_CUSTOM_EQ_NAME,
        seq: Int = 0x00
    ): ByteArray {
        val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
        val freqs = EqPreset.BAND_FREQS_HZ
        val payload = ByteArray(5 + nameBytes.size + 1 + freqs.size * 3)
        var p = 0
        payload[p++] = if (isNew) 0x01 else 0x02
        payload[p++] = 0xFA.toByte()
        payload[p++] = 0x06
        payload[p++] = if (isNew) 0x00 else 0x04
        payload[p++] = nameBytes.size.toByte()
        nameBytes.copyInto(payload, p)
        p += nameBytes.size
        payload[p++] = freqs.size.toByte()
        freqs.forEachIndexed { idx, hz ->
            val gain = bands.getOrElse(idx) { 0 }.coerceIn(EqPreset.MIN_DB, EqPreset.MAX_DB)
            payload[p++] = (hz and 0xFF).toByte()
            payload[p++] = ((hz ushr 8) and 0xFF).toByte()
            payload[p++] = gain.toByte()
        }
        return encodeFrame(CAT_CUSTOM_EQ_SET, TYPE_SET, seq, payload)
    }

    /**
     * 100% verified gesture mapping (`TX 0x01/0x04`):
     *   payload = `[0x01, ear, ctx, slotByte, actionByte]`
     *   - ear: `0x01`=Left, `0x02`=Right, `0x04`=Both (call context)
     *   - ctx: `0x01`=Before/after call, `0x06`=During call
     *   - slot (`ctx=0x01`): `0x01`=SINGLE_TAP, `0x02`=DOUBLE_TAP, `0x03`=TRIPLE_TAP,
     *                        `0x04`=TOUCH_AND_HOLD, `0x05`=VOLUME_SLIDER
     *   - slot (`ctx=0x06`): `0x02`=CALL_DOUBLE_TAP, `0x06`=CALL_LONG_PRESS
     *   - action: `0x00`=NONE, `0x01`=PLAY_PAUSE, `0x03`=VOICE_ASSISTANT, `0x05`=PREV_TRACK,
     *             `0x06`=NEXT_TRACK, `0x07`=VOLUME_CONTROL (on slider), `0x08`=CYCLE_NOISE_CONTROL (on hold),
     *             `0x0A`=SWITCH_TRACK (on slider), `0x11`=GAME_MODE, `0x1C`=REJECT_CALL, `0x1D`=ANSWER_END_CALL
     */
    fun encodeSetGesture(
        isLeft: Boolean,
        slot: GestureSlot,
        action: GestureAction,
        seq: Int = 0x00
    ): ByteArray {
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
            GestureSlot.TOUCH_AND_HOLD -> 0x04
            GestureSlot.VOLUME_SLIDER -> 0x05
            GestureSlot.CALL_DOUBLE_TAP -> 0x02
            GestureSlot.CALL_LONG_PRESS -> 0x06
        }
        val actionByte = when (action) {
            GestureAction.NONE -> 0x00
            GestureAction.PLAY_PAUSE -> 0x01
            GestureAction.VOICE_ASSISTANT -> 0x03
            GestureAction.PREV_TRACK -> 0x05
            GestureAction.NEXT_TRACK -> 0x06
            GestureAction.VOLUME_CONTROL -> 0x07
            GestureAction.CYCLE_NOISE_CONTROL -> 0x08
            GestureAction.SWITCH_TRACK -> 0x0A
            GestureAction.GAME_MODE -> 0x11
            GestureAction.REJECT_CALL -> 0x1C
            GestureAction.ANSWER_END_CALL -> 0x1D
        }
        return encodeFrame(
            CAT_GESTURE_SET,
            TYPE_SET,
            seq,
            byteArrayOf(0x01, ear.toByte(), ctx.toByte(), slotByte.toByte(), actionByte.toByte())
        )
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

            frame.category == CAT_STATUS_AND_NOISE && frame.cmdType == TYPE_PING && p.isNotEmpty() -> {
                // Push: 04/05 seq=ff -> EQ preset changed!
                parseEqPresetByte(p[0].toInt() and 0xFF)?.let { listOf(OnePlusEvent.EqUpdate(it)) }.orEmpty()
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

            frame.category == CAT_FEATURES_GET && frame.cmdType == TYPE_GET_RESP -> {
                parseFeaturesResponse(p)
            }

            frame.category == CAT_EQ_PRESET_GET && frame.cmdType == TYPE_GET_RESP -> {
                parseEqPresetResponse(p)?.let { listOf(it) }.orEmpty()
            }

            frame.category == CAT_BASSWAVE_LEVEL_GET && frame.cmdType == TYPE_GET_RESP -> {
                parseBassWaveLevelResponse(p)?.let { listOf(it) }.orEmpty()
            }

            frame.category == CAT_CUSTOM_EQ_GET && frame.cmdType == TYPE_GET_RESP -> {
                parseCustomEqResponse(p)?.let { listOf(it) }.orEmpty()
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
                0x0D -> events.addAll(parseFeaturesResponse(sub))
                0x0F -> parseEqPresetResponse(sub)?.let(events::add)
                0x22 -> parseCustomEqResponse(sub)?.let(events::add)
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
                if (p.size >= 5 && p[2] == 0x01.toByte()) {
                    val b0 = p[3].toInt() and 0xFF
                    val b1 = p[4].toInt() and 0xFF
                    when (p[1].toInt() and 0xFF) {
                        0x01 -> mapNoiseMask(b0 or (b1 shl 8))?.let { (m, d) ->
                            listOf(OnePlusEvent.NoiseModeUpdate(m, d))
                        }.orEmpty()
                        0x02 -> parseTouchHoldMask(b0, b1)?.let {
                            listOf(OnePlusEvent.TouchHoldModesUpdate(it))
                        }.orEmpty()
                        else -> emptyList()
                    }
                } else {
                    emptyList()
                }
            }
            0x05 -> {
                if (p.size >= 2) {
                    listOf(OnePlusEvent.GameModeUpdate(p[1] != 0x00.toByte()))
                } else emptyList()
            }
            0x06 -> parseConnectedDevicesPayload(p, offset = 1)?.let(::listOf).orEmpty()
            else -> emptyList()
        }
    }

    private fun parseFeaturesResponse(p: ByteArray): List<OnePlusEvent> {
        // Format: 00 <count> (featureId state)*
        if (p.size < 2 || p[0] != 0x00.toByte()) return emptyList()
        val count = p[1].toInt() and 0xFF
        val events = mutableListOf<OnePlusEvent>()
        var pos = 2
        repeat(count) {
            if (pos + 2 > p.size) return@repeat
            val id = p[pos].toInt() and 0xFF
            val enabled = p[pos + 1] != 0x00.toByte()
            pos += 2
            when (id) {
                FEATURE_AUTO_PAUSE -> events.add(OnePlusEvent.AutoPauseUpdate(enabled))
                FEATURE_GAME_MODE -> events.add(OnePlusEvent.GameModeUpdate(enabled))
                FEATURE_GOLDEN_SOUND -> events.add(OnePlusEvent.GoldenSoundUpdate(enabled))
                FEATURE_DUAL_CONNECTION -> events.add(OnePlusEvent.DualConnectionUpdate(enabled))
                FEATURE_HI_RES -> events.add(OnePlusEvent.HiResUpdate(enabled))
                FEATURE_3D_AUDIO -> events.add(
                    OnePlusEvent.SpatialAudioUpdate(
                        enabled = enabled,
                        mode = if (enabled) SpatialAudioMode.ON else SpatialAudioMode.OFF
                    )
                )
                FEATURE_BASSWAVE -> events.add(OnePlusEvent.BassWaveEnableUpdate(enabled))
            }
        }
        return events
    }

    private fun parseEqPresetResponse(p: ByteArray): OnePlusEvent.EqUpdate? {
        if (p.size < 2 || p[0] != 0x00.toByte()) return null
        return parseEqPresetByte(p[1].toInt() and 0xFF)?.let { OnePlusEvent.EqUpdate(it) }
    }

    private fun parseEqPresetByte(code: Int): EqPreset? = when (code) {
        0x00 -> EqPreset.BALANCED
        0x01 -> EqPreset.VOCAL
        0x02 -> EqPreset.BASS
        0x04 -> EqPreset.CUSTOM
        else -> null
    }

    private fun parseBassWaveLevelResponse(p: ByteArray): OnePlusEvent.BassWaveLevelUpdate? {
        // Expected: 00 FB 05 <signed_level>
        if (p.size < 4 || p[0] != 0x00.toByte() || p[1] != 0xFB.toByte() || p[2] != 0x05.toByte()) {
            return null
        }
        val level = p[3].toInt().coerceIn(EqPreset.BASSWAVE_MIN, EqPreset.BASSWAVE_MAX)
        return OnePlusEvent.BassWaveLevelUpdate(level)
    }

    private fun parseCustomEqResponse(p: ByteArray): OnePlusEvent.EqUpdate? {
        // Format: 00 <count> [activeFlag] [fa 06] [04] [nameLen] [utf8_name] [bandCount=6] ([freq_le16] [gain_s8])*6
        if (p.size < 8 || p[0] != 0x00.toByte()) return null
        val count = p[1].toInt() and 0xFF
        if (count == 0) return null
        val isActive = p[2] != 0x00.toByte()
        if (p.size < 7) return null
        val nameLen = p[6].toInt() and 0xFF
        var pos = 7 + nameLen
        if (pos >= p.size) return null
        val bandCount = p[pos].toInt() and 0xFF
        pos++
        if (bandCount <= 0 || pos + bandCount * 3 > p.size) return null
        val bands = mutableListOf<Int>()
        repeat(bandCount) {
            pos += 2 // freq_le16
            bands.add(p[pos].toInt().coerceIn(EqPreset.MIN_DB, EqPreset.MAX_DB))
            pos++
        }
        return if (isActive) {
            OnePlusEvent.EqUpdate(preset = EqPreset.CUSTOM, customBands = bands)
        } else {
            null
        }
    }

    private fun parseBatteryPairs(p: ByteArray, startIndex: Int): OnePlusEvent.BatteryUpdate? {
        // Verified against live OnePlus Buds 4 RX 0x2F/0x81 mod 0x06 + Android Fast Pair metadata:
        //   - bit 0x80 = charging flag (e.g. 0xDA = 0x80 | 0x5A -> 90% charging; 0x50 -> 80% not charging)
        //   - bits 0x7F = battery level (0..100%)
        if (startIndex >= p.size) return null
        val count = p[startIndex].toInt() and 0xFF
        var pos = startIndex + 1
        var left: Int? = null
        var right: Int? = null
        var caseLvl: Int? = null
        var leftCharging: Boolean? = null
        var rightCharging: Boolean? = null
        var caseCharging: Boolean? = null
        repeat(count) {
            if (pos + 2 > p.size) return@repeat
            val id = p[pos].toInt() and 0xFF
            val raw = p[pos + 1].toInt() and 0xFF
            pos += 2
            val charging = (raw and 0x80) != 0
            val level = raw and 0x7F
            if (level in 0..100) {
                when (id) {
                    0x01 -> {
                        left = level
                        leftCharging = charging
                    }
                    0x02 -> {
                        right = level
                        rightCharging = charging
                    }
                    0x03 -> {
                        caseLvl = level
                        caseCharging = charging
                    }
                }
            }
        }
        return if (left != null || right != null || caseLvl != null) {
            OnePlusEvent.BatteryUpdate(
                leftLevel = left,
                rightLevel = right,
                caseLevel = caseLvl,
                leftCharging = leftCharging,
                rightCharging = rightCharging,
                caseCharging = caseCharging
            )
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
        if (p.size < 5 || p[0] != 0x00.toByte() || p[2] != 0x01.toByte()) {
            return emptyList()
        }
        val b0 = p[3].toInt() and 0xFF
        val b1 = p[4].toInt() and 0xFF
        return when (p[1].toInt() and 0xFF) {
            0x01 -> mapNoiseMask(b0 or (b1 shl 8))?.let { (m, d) ->
                listOf(OnePlusEvent.NoiseModeUpdate(m, d))
            }.orEmpty()
            0x02 -> parseTouchHoldMask(b0, b1)?.let {
                listOf(OnePlusEvent.TouchHoldModesUpdate(it))
            }.orEmpty()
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

    private fun mapNoiseMask(maskLe16: Int): Pair<NoiseControlMode, AncDepth?>? = when (maskLe16) {
        0x0008 -> NoiseControlMode.OFF to null
        0x0100 -> NoiseControlMode.TRANSPARENCY to null
        0x0800 -> NoiseControlMode.ADAPTIVE to null
        0x0010 -> NoiseControlMode.ANC to AncDepth.HIGH
        0x0020 -> NoiseControlMode.ANC to AncDepth.MID
        0x0040 -> NoiseControlMode.ANC to AncDepth.LOW
        0x0080 -> NoiseControlMode.ANC to AncDepth.AUTO
        else -> null
    }

    private fun parseFirmwarePayload(p: ByteArray): OnePlusEvent.FirmwareUpdate? {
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
            if (pos + 10 > p.size) return@repeat
            val flags = p[pos + 8].toInt() and 0xFF // 0x01 = connected (this device), 0x00 = disconnected/peer
            val nameLen = p[pos + 9].toInt() and 0xFF
            if (pos + 10 + nameLen > p.size) return@repeat
            val stateByte = p[pos + 7].toInt() and 0xFF
            val name = String(p, pos + 10, nameLen, StandardCharsets.UTF_8).trim()
            if (name.isNotEmpty() && (stateByte != 0x00 || flags != 0x00)) {
                names.add(name)
            }
            pos += 10 + nameLen
        }
        return OnePlusEvent.ConnectedDevicesUpdate(names)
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
                ctx == 0x01 && slotByte == 0x04 -> GestureSlot.TOUCH_AND_HOLD
                ctx == 0x01 && slotByte == 0x05 -> GestureSlot.VOLUME_SLIDER
                ctx == 0x06 && slotByte == 0x02 -> GestureSlot.CALL_DOUBLE_TAP
                ctx == 0x06 && slotByte == 0x06 -> GestureSlot.CALL_LONG_PRESS
                else -> null
            } ?: return@repeat

            val action = when (actByte) {
                0x00 -> GestureAction.NONE
                0x01 -> GestureAction.PLAY_PAUSE
                0x03 -> GestureAction.VOICE_ASSISTANT
                0x05 -> GestureAction.PREV_TRACK
                0x06 -> GestureAction.NEXT_TRACK
                0x07 -> GestureAction.VOLUME_CONTROL
                0x08 -> GestureAction.CYCLE_NOISE_CONTROL
                0x0A -> GestureAction.SWITCH_TRACK
                0x11 -> GestureAction.GAME_MODE
                0x1C -> GestureAction.REJECT_CALL
                0x1D -> GestureAction.ANSWER_END_CALL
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
