package com.pixelpods.app.protocol

/**
 * Protocol codec boundary for OnePlus Buds 4.
 *
 * IMPORTANT: Proprietary OnePlus/OPPO/HeyMelody RFCOMM opcodes for OnePlus Buds 4
 * have NOT yet been captured or verified from an HCI snoop log.
 * Do NOT add unverified magic bytes here. Each encoder returns `null` until its
 * exact packet framing, opcode, and checksum are verified against real hardware.
 */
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

    data class FirmwareUpdate(
        val version: String
    ) : OnePlusEvent

    data class UnknownPacket(
        val hex: String
    ) : OnePlusEvent
}

object OnePlusProtocol {

    /**
     * Encodes a command to switch noise control mode (ANC / Adaptive / Transparency / Off).
     */
    fun encodeSetNoiseMode(mode: NoiseControlMode): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — encodeSetNoiseMode($mode)
        return null
    }

    /**
     * Encodes a command to toggle low-latency Game Mode.
     */
    fun encodeSetGameMode(enabled: Boolean): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — encodeSetGameMode($enabled)
        return null
    }

    /**
     * Encodes a command to toggle Hi-Res / LHDC mode.
     */
    fun encodeSetHiRes(enabled: Boolean): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — encodeSetHiRes($enabled)
        return null
    }

    /**
     * Encodes a command to configure OnePlus 3D Audio mode.
     */
    fun encodeSet3dAudio(enabled: Boolean, mode: SpatialAudioMode): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — encodeSet3dAudio($enabled, $mode)
        return null
    }

    /**
     * Encodes a command to select Sound Master EQ preset or custom band gains.
     */
    fun encodeSetEq(preset: EqPreset, customBands: List<Int>): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — encodeSetEq($preset, $customBands)
        return null
    }

    /**
     * Encodes a command to toggle Golden Sound personalized audio profile.
     */
    fun encodeSetGoldenSound(enabled: Boolean): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — encodeSetGoldenSound($enabled)
        return null
    }

    /**
     * Encodes a command to toggle Dual Connection (multipoint).
     */
    fun encodeSetDualConnection(enabled: Boolean): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — encodeSetDualConnection($enabled)
        return null
    }

    /**
     * Encodes a command to update a touch gesture mapping on left or right earbud.
     */
    fun encodeSetGesture(isLeft: Boolean, slot: GestureSlot, action: GestureAction): ByteArray? {
        // TODO("Verify opcode via HCI snoop log") — encodeSetGesture(isLeft=$isLeft, slot=$slot, action=$action)
        return null
    }

    /**
     * Parses an incoming RFCOMM frame from the earbuds.
     * Until framing and opcodes are verified via HCI snoop log, raw bytes are preserved as [OnePlusEvent.UnknownPacket].
     */
    fun parsePacket(bytes: ByteArray): OnePlusEvent {
        // TODO("Verify opcode via HCI snoop log") — parsePacket(${bytes.size} bytes)
        return OnePlusEvent.UnknownPacket(hex = bytes.toHexString())
    }

    fun ByteArray.toHexString(): String =
        joinToString(" ") { byte -> "%02X".format(byte.toInt() and 0xFF) }
}
