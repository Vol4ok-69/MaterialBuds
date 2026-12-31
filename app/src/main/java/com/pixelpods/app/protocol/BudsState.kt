package com.pixelpods.app.protocol

enum class PodPlacement {
    IN_EAR,
    OUT_OF_EAR,
    IN_CASE,
    UNKNOWN
}

enum class NoiseControlMode {
    ANC,
    ADAPTIVE,
    TRANSPARENCY,
    OFF
}

enum class AncDepth {
    HIGH,
    MID,
    LOW,
    AUTO
}

enum class SpatialAudioMode {
    OFF,
    ON
}

enum class EqPreset(val defaultBands: List<Int>) {
    BALANCED(listOf(0, 0, 0, 0, 0, 0)),
    VOCAL(listOf(-1, 0, 3, 4, 2, 0)), // "Серенада" in HeyMelody (0x01)
    BASS(listOf(5, 4, 1, 0, 1, 2)),
    CUSTOM(listOf(0, 0, 0, 0, 0, 0));

    companion object {
        val BAND_LABELS = listOf("62 Hz", "250 Hz", "1 kHz", "4 kHz", "8 kHz", "16 kHz")
        val BAND_FREQS_HZ = listOf(62, 250, 1000, 4000, 8000, 16000)
        const val MIN_DB = -6
        const val MAX_DB = 6
        const val BASSWAVE_MIN = -5
        const val BASSWAVE_MAX = 5
    }
}

enum class GestureSlot {
    SINGLE_TAP,
    DOUBLE_TAP,
    TRIPLE_TAP,
    VOLUME_SLIDER,
    TOUCH_AND_HOLD,
    CALL_DOUBLE_TAP,
    CALL_LONG_PRESS
}

enum class GestureAction {
    NONE,
    PLAY_PAUSE,
    NEXT_TRACK,
    PREV_TRACK,
    VOICE_ASSISTANT,
    GAME_MODE,
    CYCLE_NOISE_CONTROL,
    VOLUME_CONTROL,
    SWITCH_TRACK,
    ANSWER_END_CALL,
    REJECT_CALL;

    companion object {
        fun availableFor(slot: GestureSlot): List<GestureAction> = when (slot) {
            GestureSlot.SINGLE_TAP -> listOf(NONE, PLAY_PAUSE)
            GestureSlot.DOUBLE_TAP -> listOf(NONE, PLAY_PAUSE, PREV_TRACK, NEXT_TRACK, VOICE_ASSISTANT, GAME_MODE)
            GestureSlot.TRIPLE_TAP -> listOf(NONE, PREV_TRACK, NEXT_TRACK, VOICE_ASSISTANT, GAME_MODE)
            GestureSlot.VOLUME_SLIDER -> listOf(NONE, VOLUME_CONTROL, SWITCH_TRACK)
            GestureSlot.TOUCH_AND_HOLD -> listOf(CYCLE_NOISE_CONTROL)
            GestureSlot.CALL_DOUBLE_TAP -> listOf(NONE, ANSWER_END_CALL)
            GestureSlot.CALL_LONG_PRESS -> listOf(NONE, REJECT_CALL)
        }
    }
}

data class GestureConfig(
    val singleTap: GestureAction = GestureAction.PLAY_PAUSE,
    val doubleTap: GestureAction = GestureAction.NEXT_TRACK,
    val tripleTap: GestureAction = GestureAction.PREV_TRACK,
    val volumeSlider: GestureAction = GestureAction.VOLUME_CONTROL,
    val touchAndHold: GestureAction = GestureAction.CYCLE_NOISE_CONTROL,
    val callDoubleTap: GestureAction = GestureAction.ANSWER_END_CALL,
    val callLongPress: GestureAction = GestureAction.REJECT_CALL
) {
    fun actionFor(slot: GestureSlot): GestureAction = when (slot) {
        GestureSlot.SINGLE_TAP -> singleTap
        GestureSlot.DOUBLE_TAP -> doubleTap
        GestureSlot.TRIPLE_TAP -> tripleTap
        GestureSlot.VOLUME_SLIDER -> volumeSlider
        GestureSlot.TOUCH_AND_HOLD -> touchAndHold
        GestureSlot.CALL_DOUBLE_TAP -> callDoubleTap
        GestureSlot.CALL_LONG_PRESS -> callLongPress
    }

    fun withAction(slot: GestureSlot, action: GestureAction): GestureConfig = when (slot) {
        GestureSlot.SINGLE_TAP -> copy(singleTap = action)
        GestureSlot.DOUBLE_TAP -> copy(doubleTap = action)
        GestureSlot.TRIPLE_TAP -> copy(tripleTap = action)
        GestureSlot.VOLUME_SLIDER -> copy(volumeSlider = action)
        GestureSlot.TOUCH_AND_HOLD -> copy(touchAndHold = action)
        GestureSlot.CALL_DOUBLE_TAP -> copy(callDoubleTap = action)
        GestureSlot.CALL_LONG_PRESS -> copy(callLongPress = action)
    }

    companion object {
        fun defaultLeft(): GestureConfig = GestureConfig(
            singleTap = GestureAction.PLAY_PAUSE,
            doubleTap = GestureAction.PREV_TRACK,
            tripleTap = GestureAction.NEXT_TRACK,
            volumeSlider = GestureAction.VOLUME_CONTROL,
            touchAndHold = GestureAction.CYCLE_NOISE_CONTROL,
            callDoubleTap = GestureAction.ANSWER_END_CALL,
            callLongPress = GestureAction.REJECT_CALL
        )

        fun defaultRight(): GestureConfig = GestureConfig(
            singleTap = GestureAction.PLAY_PAUSE,
            doubleTap = GestureAction.PREV_TRACK,
            tripleTap = GestureAction.NEXT_TRACK,
            volumeSlider = GestureAction.VOLUME_CONTROL,
            touchAndHold = GestureAction.CYCLE_NOISE_CONTROL,
            callDoubleTap = GestureAction.ANSWER_END_CALL,
            callLongPress = GestureAction.REJECT_CALL
        )

        val DEFAULT_TOUCH_HOLD_MODES: Set<NoiseControlMode> =
            setOf(NoiseControlMode.ANC, NoiseControlMode.TRANSPARENCY)

        val TOUCH_HOLD_MODE_ORDER: List<NoiseControlMode> = listOf(
            NoiseControlMode.ANC,
            NoiseControlMode.ADAPTIVE,
            NoiseControlMode.TRANSPARENCY,
            NoiseControlMode.OFF
        )
    }
}

enum class ConnectionSource {
    SPP_RFCOMM,
    ANDROID_METADATA,
    DEMO_PREVIEW,
    DISCONNECTED
}

enum class FindChannel {
    NONE,
    LEFT,
    RIGHT
}

data class BudsState(
    val deviceName: String = DEFAULT_DEVICE_NAME,
    val deviceAddress: String? = null,
    val modelName: String = DEFAULT_DEVICE_NAME,
    val firmwareVersion: String? = null,
    val isConnected: Boolean = false,
    val connectionSource: ConnectionSource = ConnectionSource.DISCONNECTED,
    val isDemoMode: Boolean = false,
    // Battery & placement
    val leftBattery: Int? = null,
    val rightBattery: Int? = null,
    val caseBattery: Int? = null,
    val leftCharging: Boolean = false,
    val rightCharging: Boolean = false,
    val caseCharging: Boolean = false,
    val leftPlacement: PodPlacement = PodPlacement.UNKNOWN,
    val rightPlacement: PodPlacement = PodPlacement.UNKNOWN,
    val isAudioPlaying: Boolean = false,
    // Noise control
    val noiseControlMode: NoiseControlMode = NoiseControlMode.ANC,
    val ancDepth: AncDepth = AncDepth.AUTO,
    // Connectivity
    val dualConnectionEnabled: Boolean = false,
    val connectedDevices: List<String> = emptyList(),
    // Audio effects
    val hiResEnabled: Boolean = false,
    val onePlus3dAudioEnabled: Boolean = false,
    val spatialAudioMode: SpatialAudioMode = SpatialAudioMode.OFF,
    val eqPreset: EqPreset = EqPreset.BALANCED,
    val customEqBands: List<Int> = EqPreset.BALANCED.defaultBands,
    val bassWaveEnabled: Boolean = false,
    val bassWaveLevel: Int = 2,
    val goldenSoundEnabled: Boolean = false,
    // Game mode
    val gameModeEnabled: Boolean = false,
    // Gestures (per earbud)
    val leftGestures: GestureConfig = GestureConfig.defaultLeft(),
    val rightGestures: GestureConfig = GestureConfig.defaultRight(),
    val leftTouchHoldModes: Set<NoiseControlMode> = GestureConfig.DEFAULT_TOUCH_HOLD_MODES,
    val rightTouchHoldModes: Set<NoiseControlMode> = GestureConfig.DEFAULT_TOUCH_HOLD_MODES,
    // App settings
    val autoPauseEnabled: Boolean = true,
    val popupEnabled: Boolean = true,
    val notificationEnabled: Boolean = true,
    val languageOverride: String? = null,
    // Find earbuds
    val findChannel: FindChannel = FindChannel.NONE,
    // Diagnostics
    val protocolStatusText: String = "Ожидание подключения",
    val sdpUuids: List<String> = emptyList(),
    val lastUpdatedMs: Long = 0L,
    val debugLogs: List<String> = emptyList()
) {
    val activeEqBands: List<Int>
        get() = if (eqPreset == EqPreset.CUSTOM) customEqBands else eqPreset.defaultBands

    val codecLabel: String
        get() = if (hiResEnabled) "LHDC 5.0 · Hi-Res" else "AAC"

    fun summaryString(casePrefix: String = "Кейс", disconnectedText: String = "Не подключены"): String {
        val parts = buildList {
            leftBattery?.let { add("L $it%${if (leftCharging) "⚡" else ""}") }
            rightBattery?.let { add("R $it%${if (rightCharging) "⚡" else ""}") }
            caseBattery?.let { add("$casePrefix $it%${if (caseCharging) "⚡" else ""}") }
        }
        return if (parts.isEmpty()) disconnectedText else parts.joinToString(" · ")
    }

    companion object {
        const val DEFAULT_DEVICE_NAME = "OnePlus Buds 4"
        const val MAX_DEVICE_NAME_LENGTH = 32
        const val DEMO_FIRMWARE_VERSION = "138.138.105"
    }
}
