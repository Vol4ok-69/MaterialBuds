package com.pixelpods.app.protocol

enum class PodPlacement {
    IN_EAR,
    OUT_OF_EAR,
    IN_CASE,
    UNKNOWN
}

enum class MicMode(val aapValue: Byte, val labelRu: String) {
    AUTO(0x00, "Авто"),
    ALWAYS_LEFT(0x02, "Левый"),
    ALWAYS_RIGHT(0x01, "Правый")
}

enum class ListeningMode(
    val aapValue: Byte,
    val labelRu: String,
    val shortLabelRu: String
) {
    OFF(0x01, "Выкл", "Выкл"),
    TRANSPARENCY(0x03, "Прозрачность", "Прозрачн."),
    ADAPTIVE(0x04, "Адаптивный", "Адаптивн."),
    ANC(0x02, "Шумоподавление", "Шумодав")
}

enum class ConnectionSource {
    AAP_L2CAP,
    BLE_ADVERTISEMENT,
    DISCONNECTED
}

enum class FindChannel {
    NONE,
    LEFT,
    RIGHT
}

enum class HeadGesture {
    NONE,
    NOD_ACCEPT,
    SHAKE_REJECT
}

data class AirPodsState(
    val deviceName: String = "AirPods",
    val deviceAddress: String? = null,
    val model: AirPodsModel = AirPodsModel.UNKNOWN,
    val modelLabel: String = "AirPods",
    val hardwareModelNumber: String? = null,
    val serialNumber: String? = null,
    val serialLeft: String? = null,
    val serialRight: String? = null,
    val firmwareVersion: String? = null,
    val isConnected: Boolean = false,
    val connectionSource: ConnectionSource = ConnectionSource.DISCONNECTED,
    val leftBattery: Int? = null,
    val rightBattery: Int? = null,
    val caseBattery: Int? = null,
    val leftCharging: Boolean = false,
    val rightCharging: Boolean = false,
    val caseCharging: Boolean = false,
    val leftPlacement: PodPlacement = PodPlacement.UNKNOWN,
    val rightPlacement: PodPlacement = PodPlacement.UNKNOWN,
    val micMode: MicMode = MicMode.AUTO,
    val listeningMode: ListeningMode = ListeningMode.OFF,
    val listeningModeReportedByDevice: Boolean = false,
    val conversationAwarenessEnabled: Boolean = false,
    val conversationAwarenessReported: Boolean = false,
    val adaptiveVolumeEnabled: Boolean = false,
    val adaptiveVolumeReported: Boolean = false,
    val allowOffListeningMode: Boolean = true,
    val earDetectionEnabled: Boolean = true,
    val autoPauseEnabled: Boolean = true,
    val popupEnabled: Boolean = true,
    val notificationEnabled: Boolean = true,
    val languageOverride: String? = null,
    val headGesturesEnabled: Boolean = false,
    val headTrackingActive: Boolean = false,
    val headPitchDeg: Float = 0f,
    val headYawDeg: Float = 0f,
    val lastHeadGesture: HeadGesture = HeadGesture.NONE,
    val lastHeadGestureMs: Long = 0L,
    val findChannel: FindChannel = FindChannel.NONE,
    val codecInfo: String = "AAC · 44.1 kHz",
    val aapStatusText: String = "Ожидание подключения",
    val lastUpdatedMs: Long = 0L,
    val debugLogs: List<String> = emptyList()
) {
    val isExactAccuracy: Boolean
        get() = connectionSource == ConnectionSource.AAP_L2CAP

    val supportsNoiseControl: Boolean
        get() = model.supportsAnc || listeningModeReportedByDevice

    val supportsAdaptiveMode: Boolean
        get() = model.supportsAdaptive || listeningMode == ListeningMode.ADAPTIVE

    val supportsConversationAwareness: Boolean
        get() = model.supportsConversationAwareness || conversationAwarenessReported

    val availableListeningModes: List<ListeningMode>
        get() = when {
            !supportsNoiseControl -> emptyList()
            supportsAdaptiveMode -> listOf(
                ListeningMode.OFF,
                ListeningMode.TRANSPARENCY,
                ListeningMode.ADAPTIVE,
                ListeningMode.ANC
            )
            else -> listOf(
                ListeningMode.OFF,
                ListeningMode.TRANSPARENCY,
                ListeningMode.ANC
            )
        }

    fun summaryString(casePrefix: String = "Кейс", disconnectedText: String = "Не подключены"): String {
        val parts = buildList {
            leftBattery?.let { add("L $it%${if (leftCharging) "⚡" else ""}") }
            rightBattery?.let { add("R $it%${if (rightCharging) "⚡" else ""}") }
            caseBattery?.let { add("$casePrefix $it%${if (caseCharging) "⚡" else ""}") }
        }
        return if (parts.isEmpty()) disconnectedText else parts.joinToString(" · ")
    }
}
