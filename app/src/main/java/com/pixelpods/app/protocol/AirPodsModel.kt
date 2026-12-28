package com.pixelpods.app.protocol

enum class AirPodsModel(
    val displayName: String,
    val bleModelIds: Set<Int>,
    val hardwareNumbers: Set<String>,
    val supportsAnc: Boolean,
    val supportsAdaptive: Boolean,
    val supportsConversationAwareness: Boolean,
    val supportsHeadGestures: Boolean
) {
    AIRPODS_1(
        displayName = "AirPods (1-го пок.)",
        bleModelIds = setOf(0x0220),
        hardwareNumbers = setOf("A1523", "A1722"),
        supportsAnc = false,
        supportsAdaptive = false,
        supportsConversationAwareness = false,
        supportsHeadGestures = false
    ),
    AIRPODS_2(
        displayName = "AirPods (2-го пок.)",
        bleModelIds = setOf(0x0F20),
        hardwareNumbers = setOf("A2031", "A2032"),
        supportsAnc = false,
        supportsAdaptive = false,
        supportsConversationAwareness = false,
        supportsHeadGestures = false
    ),
    AIRPODS_3(
        displayName = "AirPods 3",
        bleModelIds = setOf(0x1320),
        hardwareNumbers = setOf("A2564", "A2565"),
        supportsAnc = false,
        supportsAdaptive = false,
        supportsConversationAwareness = false,
        supportsHeadGestures = false
    ),
    AIRPODS_4(
        displayName = "AirPods 4",
        bleModelIds = setOf(0x1920),
        hardwareNumbers = setOf("A3050", "A3053", "A3054"),
        supportsAnc = false,
        supportsAdaptive = false,
        supportsConversationAwareness = false,
        supportsHeadGestures = true
    ),
    AIRPODS_4_ANC(
        displayName = "AirPods 4 (ANC)",
        bleModelIds = setOf(0x1B20),
        hardwareNumbers = setOf("A3055", "A3056", "A3057"),
        supportsAnc = true,
        supportsAdaptive = true,
        supportsConversationAwareness = true,
        supportsHeadGestures = true
    ),
    AIRPODS_5(
        displayName = "AirPods 5",
        bleModelIds = emptySet(),
        hardwareNumbers = setOf("A3530", "A3531", "A3532", "A3533"),
        supportsAnc = true,
        supportsAdaptive = true,
        supportsConversationAwareness = true,
        supportsHeadGestures = true
    ),
    AIRPODS_5_ANC(
        displayName = "AirPods 5 (Wireless)",
        bleModelIds = emptySet(),
        hardwareNumbers = setOf("A3439", "A3440", "A3441"),
        supportsAnc = true,
        supportsAdaptive = true,
        supportsConversationAwareness = true,
        supportsHeadGestures = true
    ),
    AIRPODS_PRO_1(
        displayName = "AirPods Pro",
        bleModelIds = setOf(0x0E20),
        hardwareNumbers = setOf("A2083", "A2084"),
        supportsAnc = true,
        supportsAdaptive = false,
        supportsConversationAwareness = false,
        supportsHeadGestures = false
    ),
    AIRPODS_PRO_2_LIGHTNING(
        displayName = "AirPods Pro 2",
        bleModelIds = setOf(0x1420),
        hardwareNumbers = setOf("A2698", "A2699", "A2931"),
        supportsAnc = true,
        supportsAdaptive = true,
        supportsConversationAwareness = true,
        supportsHeadGestures = true
    ),
    AIRPODS_PRO_2_USBC(
        displayName = "AirPods Pro 2 (USB-C)",
        bleModelIds = setOf(0x2420),
        hardwareNumbers = setOf("A3047", "A3048", "A3049"),
        supportsAnc = true,
        supportsAdaptive = true,
        supportsConversationAwareness = true,
        supportsHeadGestures = true
    ),
    AIRPODS_PRO_3(
        displayName = "AirPods Pro 3",
        bleModelIds = setOf(0x2720),
        hardwareNumbers = setOf("A3063", "A3064", "A3065", "A3122"),
        supportsAnc = true,
        supportsAdaptive = true,
        supportsConversationAwareness = true,
        supportsHeadGestures = true
    ),
    UNKNOWN(
        displayName = "AirPods",
        bleModelIds = emptySet(),
        hardwareNumbers = emptySet(),
        supportsAnc = false,
        supportsAdaptive = false,
        supportsConversationAwareness = false,
        supportsHeadGestures = false
    );

    companion object {
        private const val AIRPODS_MAX_USBC_BLE_ID = 0x2D20

        fun fromBleModelId(modelId: Int): AirPodsModel? {
            entries.firstOrNull { modelId in it.bleModelIds }?.let { return it }
            // Accept newer unknown AirPods BLE IDs ending in 0x20 (excluding AirPods Max)
            val highByte = (modelId shr 8) and 0xFF
            val lowByte = modelId and 0xFF
            if (lowByte == 0x20 && highByte >= 0x25 && modelId != AIRPODS_MAX_USBC_BLE_ID) {
                return UNKNOWN
            }
            return null
        }

        fun fromModelNumber(modelNumber: String?): AirPodsModel? {
            if (modelNumber.isNullOrBlank()) return null
            val normalized = modelNumber.trim().uppercase()
            return entries.firstOrNull { normalized in it.hardwareNumbers }
        }

        fun fromStorageKey(name: String?): AirPodsModel =
            entries.firstOrNull { it.name == name } ?: UNKNOWN
    }
}
