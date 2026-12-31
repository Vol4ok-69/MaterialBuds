package com.pixelpods.app.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.pixelpods.app.protocol.AncDepth
import com.pixelpods.app.protocol.EqPreset
import com.pixelpods.app.protocol.GestureAction
import com.pixelpods.app.protocol.GestureSlot
import com.pixelpods.app.protocol.NoiseControlMode
import com.pixelpods.app.protocol.PodPlacement
import com.pixelpods.app.protocol.SpatialAudioMode
import java.util.Locale

enum class AppLanguage(val code: String?, val shortLabel: String) {
    SYSTEM(null, "Auto"),
    RU("ru", "Русский"),
    UK("uk", "Українська"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code != null && it.code == code } ?: SYSTEM
    }
}

data class Strings(
    // Tabs
    val tabDevice: String,
    val tabControls: String,
    // Connection status
    val statusConnected: String,
    val statusSearching: String,
    val statusOffline: String,
    val statusDemo: String,
    val refreshCd: String,
    val renameCd: String,
    // Battery
    val left: String,
    val right: String,
    val chargingCase: String,
    val caseShort: String,
    val chargingCd: String,
    val lastSeenLabel: String,
    val inEar: String,
    val outOfEar: String,
    val inCase: String,
    // Noise control
    val sectionNoiseControl: String,
    val modeAnc: String,
    val modeAncShort: String,
    val modeAdaptive: String,
    val modeAdaptiveShort: String,
    val modeTransparency: String,
    val modeTransparencyShort: String,
    val modeOff: String,
    val modeOffShort: String,
    val ancDepthHigh: String,
    val ancDepthMid: String,
    val ancDepthLow: String,
    val ancDepthAuto: String,
    // Device management
    val sectionDeviceControl: String,
    val dualConnectionTitle: String,
    val dualConnectionSubtitle: String,
    val dualConnectionSheetDesc: String,
    val connectedDevicesLabel: String,
    val noConnectedDevices: String,
    val enabledLabel: String,
    val disabledLabel: String,
    // Audio effects
    val sectionAudioEffects: String,
    val hiResTitle: String,
    val hiResSubtitle: String,
    val spatialAudioTitle: String,
    val spatialAudioSubtitle: String,
    val spatialOff: String,
    val spatialOn: String,
    val spatialHiResNote: String,
    val eqTitle: String,
    val eqPresetBalanced: String,
    val eqPresetBass: String,
    val eqPresetVocal: String,
    val eqPresetCustom: String,
    val eqCustomHint: String,
    val eqReset: String,
    val bassWaveTitle: String,
    val bassWaveSubtitle: String,
    val bassWaveWeak: String,
    val bassWaveStrong: String,
    val goldenSoundTitle: String,
    val goldenSoundSubtitle: String,
    // Game mode
    val sectionGameFeatures: String,
    val gameModeTitle: String,
    val gameModeSubtitle: String,
    // Find earbuds
    val sectionFindMy: String,
    val stop: String,
    // App settings
    val sectionSettings: String,
    val autoPauseTitle: String,
    val autoPauseSubtitle: String,
    val popupTitle: String,
    val popupSubtitle: String,
    val popupPreviewCd: String,
    val notificationTitle: String,
    val notificationSubtitle: String,
    // About earbuds
    val sectionAboutBuds: String,
    val firmwareRowLabel: String,
    val modelLabel: String,
    val disconnectButton: String,
    // About app (neutral)
    val sectionAboutApp: String,
    val aboutAppSubtitle: String,
    // Controls / Gestures tab
    val gesturesSubtitle: String,
    val sectionBeforeAfterCall: String,
    val sectionDuringCall: String,
    val slotSingleTap: String,
    val slotDoubleTap: String,
    val slotTripleTap: String,
    val slotVolumeSlider: String,
    val slotTouchAndHold: String,
    val slotCallDoubleTap: String,
    val slotCallLongPress: String,
    val actionNone: String,
    val actionPlayPause: String,
    val actionNextTrack: String,
    val actionPrevTrack: String,
    val actionVoiceAssistant: String,
    val actionGameMode: String,
    val actionCycleNoiseControl: String,
    val actionVolumeControl: String,
    val actionVolumeControlDesc: String,
    val actionSwitchTrack: String,
    val actionSwitchTrackDesc: String,
    val actionAnswerEndCall: String,
    val actionRejectCall: String,
    val confirm: String,
    val touchHoldSheetSubtitle: (Int) -> String,
    val noiseAncDesc: String,
    val noiseAdaptiveDesc: String,
    val noiseTransparencyDesc: String,
    val noiseOffDesc: String,
    val modeOffDot: String,
    // Fast Pair & Permissions
    val openAppButton: String,
    val closeCd: String,
    val permBtTitle: String,
    val permBtDesc: String,
    val permBtButton: String,
    val permOverlayTitle: String,
    val permOverlayDesc: String,
    val permOverlayButton: String,
    val permBatteryTitle: String,
    val permBatteryDesc: String,
    val permBatteryButton: String,
    // Rename dialog
    val renameTitle: String,
    val renameLabel: String,
    val save: String,
    val cancel: String,
    // Developer Console
    val consoleTitle: String,
    val reconnect: String,
    val channelLabel: String,
    val channelDisconnected: String,
    val addressLabel: String,
    val noiseLabel: String,
    val languageLabel: String,
    val demoModeTitle: String,
    val demoModeSubtitle: String,
    val sdpUuidsLabel: String,
    val noSdpUuids: String,
    val copyLogs: String,
    val logsCopied: String,
    val consoleHint: String,
    val noPackets: String,
    // Notifications & Summary
    val notifWaiting: String,
    val notifChannelName: String,
    val notifChannelDesc: String,
    val summaryDisconnected: String,
    val summaryCasePrefix: String
) {
    fun noiseLabel(mode: NoiseControlMode): String = when (mode) {
        NoiseControlMode.ANC -> modeAnc
        NoiseControlMode.ADAPTIVE -> modeAdaptive
        NoiseControlMode.TRANSPARENCY -> modeTransparency
        NoiseControlMode.OFF -> modeOff
    }

    fun noiseShortLabel(mode: NoiseControlMode): String = when (mode) {
        NoiseControlMode.ANC -> modeAncShort
        NoiseControlMode.ADAPTIVE -> modeAdaptiveShort
        NoiseControlMode.TRANSPARENCY -> modeTransparencyShort
        NoiseControlMode.OFF -> modeOffShort
    }

    fun noiseDesc(mode: NoiseControlMode): String = when (mode) {
        NoiseControlMode.ANC -> noiseAncDesc
        NoiseControlMode.ADAPTIVE -> noiseAdaptiveDesc
        NoiseControlMode.TRANSPARENCY -> noiseTransparencyDesc
        NoiseControlMode.OFF -> noiseOffDesc
    }

    fun touchHoldLabel(mode: NoiseControlMode): String = when (mode) {
        NoiseControlMode.ANC -> modeAnc
        NoiseControlMode.ADAPTIVE -> modeAdaptive
        NoiseControlMode.TRANSPARENCY -> modeTransparency
        NoiseControlMode.OFF -> modeOffDot
    }

    fun touchHoldSummary(modes: Set<NoiseControlMode>): String =
        com.pixelpods.app.protocol.GestureConfig.TOUCH_HOLD_MODE_ORDER
            .filter { it in modes }
            .joinToString(" / ") { touchHoldLabel(it) }

    fun ancDepthLabel(depth: AncDepth): String = when (depth) {
        AncDepth.HIGH -> ancDepthHigh
        AncDepth.MID -> ancDepthMid
        AncDepth.LOW -> ancDepthLow
        AncDepth.AUTO -> ancDepthAuto
    }

    fun spatialLabel(mode: SpatialAudioMode): String = when (mode) {
        SpatialAudioMode.OFF -> spatialOff
        SpatialAudioMode.ON -> spatialOn
    }

    fun eqPresetLabel(preset: EqPreset): String = when (preset) {
        EqPreset.BALANCED -> eqPresetBalanced
        EqPreset.BASS -> eqPresetBass
        EqPreset.VOCAL -> eqPresetVocal
        EqPreset.CUSTOM -> eqPresetCustom
    }

    fun gestureSlotLabel(slot: GestureSlot): String = when (slot) {
        GestureSlot.SINGLE_TAP -> slotSingleTap
        GestureSlot.DOUBLE_TAP -> slotDoubleTap
        GestureSlot.TRIPLE_TAP -> slotTripleTap
        GestureSlot.VOLUME_SLIDER -> slotVolumeSlider
        GestureSlot.TOUCH_AND_HOLD -> slotTouchAndHold
        GestureSlot.CALL_DOUBLE_TAP -> slotCallDoubleTap
        GestureSlot.CALL_LONG_PRESS -> slotCallLongPress
    }

    fun gestureActionLabel(action: GestureAction): String = when (action) {
        GestureAction.NONE -> actionNone
        GestureAction.PLAY_PAUSE -> actionPlayPause
        GestureAction.NEXT_TRACK -> actionNextTrack
        GestureAction.PREV_TRACK -> actionPrevTrack
        GestureAction.VOICE_ASSISTANT -> actionVoiceAssistant
        GestureAction.GAME_MODE -> actionGameMode
        GestureAction.CYCLE_NOISE_CONTROL -> actionCycleNoiseControl
        GestureAction.VOLUME_CONTROL -> actionVolumeControl
        GestureAction.SWITCH_TRACK -> actionSwitchTrack
        GestureAction.ANSWER_END_CALL -> actionAnswerEndCall
        GestureAction.REJECT_CALL -> actionRejectCall
    }

    fun gestureActionDesc(action: GestureAction): String? = when (action) {
        GestureAction.VOLUME_CONTROL -> actionVolumeControlDesc
        GestureAction.SWITCH_TRACK -> actionSwitchTrackDesc
        else -> null
    }

    fun placementLabel(placement: PodPlacement): String? = when (placement) {
        PodPlacement.IN_EAR -> inEar
        PodPlacement.OUT_OF_EAR -> outOfEar
        PodPlacement.IN_CASE -> inCase
        PodPlacement.UNKNOWN -> null
    }
}

val RussianStrings = Strings(
    tabDevice = "Устройство",
    tabControls = "Управление",
    statusConnected = "Подключены",
    statusSearching = "Поиск",
    statusOffline = "Не в сети",
    statusDemo = "Демо",
    refreshCd = "Переподключить",
    renameCd = "Переименовать",
    left = "Левый",
    right = "Правый",
    chargingCase = "Зарядный кейс",
    caseShort = "Кейс",
    chargingCd = "Заряжается",
    lastSeenLabel = "Последний раз",
    inEar = "В ухе",
    outOfEar = "Снаружи",
    inCase = "В кейсе",
    sectionNoiseControl = "Шумоподавление",
    modeAnc = "Шумоподавление",
    modeAncShort = "Шумодав",
    modeAdaptive = "Адаптивный",
    modeAdaptiveShort = "Адаптивн.",
    modeTransparency = "Прозрачность",
    modeTransparencyShort = "Прозрачн.",
    modeOff = "Выкл",
    modeOffShort = "Выкл",
    ancDepthHigh = "Высокий",
    ancDepthMid = "Средний",
    ancDepthLow = "Низкий",
    ancDepthAuto = "Авто",
    sectionDeviceControl = "Управление устройством",
    dualConnectionTitle = "Двойное соединение",
    dualConnectionSubtitle = "Одновременное подключение к двум устройствам",
    dualConnectionSheetDesc = "Наушники могут оставаться подключёнными к двум источникам и автоматически переключаться между ними.",
    connectedDevicesLabel = "Подключённые устройства",
    noConnectedDevices = "Список устройств недоступен",
    enabledLabel = "Вкл",
    disabledLabel = "Выкл",
    sectionAudioEffects = "Эффекты аудио",
    hiResTitle = "Режим высокого разрешения",
    hiResSubtitle = "Передача звука высокой чёткости (LHDC / Hi-Res)",
    spatialAudioTitle = "OnePlus 3D Audio",
    spatialAudioSubtitle = "Объёмное звучание с эффектом пространства",
    spatialOff = "Выкл",
    spatialOn = "Вкл",
    spatialHiResNote = "При включении OnePlus 3D Audio режим высокого разрешения (Hi-Res) выключается автоматически.",
    eqTitle = "Эквалайзер Sound Master",
    eqPresetBalanced = "Сбалансированный",
    eqPresetBass = "Басы",
    eqPresetVocal = "Серенада",
    eqPresetCustom = "Настраиваемый",
    eqCustomHint = "Настройте усиление полос (от −6 до +6 дБ)",
    eqReset = "Сбросить",
    bassWaveTitle = "BassWave™",
    bassWaveSubtitle = "Динамическое усиление глубоких басов",
    bassWaveWeak = "Слабое",
    bassWaveStrong = "Мощное",
    goldenSoundTitle = "Золотой профиль звука",
    goldenSoundSubtitle = "Персонализированная компенсация слуха",
    sectionGameFeatures = "Игровые функции",
    gameModeTitle = "Игровой режим",
    gameModeSubtitle = "Минимальная задержка звука в играх",
    sectionFindMy = "Поиск наушников",
    stop = "Стоп",
    sectionSettings = "Настройки приложения",
    autoPauseTitle = "Автопауза при вынимании",
    autoPauseSubtitle = "Пауза и продолжение медиа по датчику уха",
    popupTitle = "Всплывающее окно",
    popupSubtitle = "Карточка Fast Pair при подключении наушников",
    popupPreviewCd = "Превью Fast Pair",
    notificationTitle = "Уведомление в шторке",
    notificationSubtitle = "Показывать заряд в панели уведомлений",
    sectionAboutBuds = "О наушниках",
    firmwareRowLabel = "Версия прошивки",
    modelLabel = "Модель",
    disconnectButton = "Отключить",
    sectionAboutApp = "О приложении",
    aboutAppSubtitle = "MaterialBuds v1.0.0 · Для OnePlus Buds 4",
    gesturesSubtitle = "Настройте сенсорное управление отдельно для каждого наушника",
    sectionBeforeAfterCall = "До или после вызова",
    sectionDuringCall = "Во время вызова",
    slotSingleTap = "Касание",
    slotDoubleTap = "Двойное касание",
    slotTripleTap = "Тройное касание",
    slotVolumeSlider = "Ползунок",
    slotTouchAndHold = "Нажатие с удержанием",
    slotCallDoubleTap = "Двойное касание",
    slotCallLongPress = "Долгое нажатие с удержанием",
    actionNone = "Нет",
    actionPlayPause = "Воспроизведение/пауза",
    actionNextTrack = "Следующая композиция",
    actionPrevTrack = "Предыдущий",
    actionVoiceAssistant = "Голосовой помощник",
    actionGameMode = "Игровой режим",
    actionCycleNoiseControl = "Переключение режимов шумоподавления",
    actionVolumeControl = "Регулировка громкости",
    actionVolumeControlDesc = "Для регулировки громкости проведите пальцем вверх или вниз по стержню наушника.",
    actionSwitchTrack = "Переключить композицию",
    actionSwitchTrackDesc = "Для переключения между композициями проведите пальцем вверх или вниз по стержню наушника.",
    actionAnswerEndCall = "Ответить на вызов / завершить вызов",
    actionRejectCall = "Отклонить вызов",
    confirm = "Подтвердить",
    touchHoldSheetSubtitle = { count ->
        val word = when {
            count % 100 in 11..14 -> "вариантов"
            count % 10 == 1 -> "вариант"
            count % 10 in 2..4 -> "варианта"
            else -> "вариантов"
        }
        "Выбрано $count $word. Нажмите и удерживайте для переключения между ними."
    },
    noiseAncDesc = "Значительное подавление внешнего шума",
    noiseAdaptiveDesc = "Автоматическое снижение шума с учётом окружающей среды",
    noiseTransparencyDesc = "Может быть слышен внешний шум",
    noiseOffDesc = "Без эффекта шумоподавления",
    modeOffDot = "Выкл.",
    openAppButton = "Открыть MaterialBuds",
    closeCd = "Закрыть",
    permBtTitle = "Нужен доступ к Bluetooth",
    permBtDesc = "Разрешите доступ к устройствам поблизости, чтобы MaterialBuds мог подключаться к OnePlus Buds 4.",
    permBtButton = "Разрешить",
    permOverlayTitle = "Разрешите показ поверх окон",
    permOverlayDesc = "Чтобы всплывающее окно Fast Pair появлялось поверх любого приложения при подключении.",
    permOverlayButton = "Открыть настройки",
    permBatteryTitle = "Разрешите работу в фоне",
    permBatteryDesc = "Отключите оптимизацию батареи, чтобы автопауза и Fast Pair не засыпали при выключенном экране.",
    permBatteryButton = "Разрешить",
    renameTitle = "Переименовать наушники",
    renameLabel = "Новое имя",
    save = "Сохранить",
    cancel = "Отмена",
    consoleTitle = "Консоль OnePlus RFCOMM",
    reconnect = "Реконнект",
    channelLabel = "Канал",
    channelDisconnected = "Отключено",
    addressLabel = "Адрес",
    noiseLabel = "Шумоподавление",
    languageLabel = "Язык интерфейса",
    demoModeTitle = "Демо-режим OnePlus Buds 4",
    demoModeSubtitle = "Локальное превью всего UI без подключённых наушников",
    sdpUuidsLabel = "Обнаруженные SDP UUID",
    noSdpUuids = "UUID ещё не получены",
    copyLogs = "Копировать логи",
    logsCopied = "Скопировано",
    consoleHint = "Проприетарные опкоды OnePlus Buds 4 требуют проверки по HCI snoop log. Все RX/TX байты и SDP UUID выводятся ниже.",
    noPackets = "Нет пакетов",
    notifWaiting = "Ожидание подключения",
    notifChannelName = "Заряд OnePlus Buds 4",
    notifChannelDesc = "Показывает заряд наушников и кейса",
    summaryDisconnected = "Не подключены",
    summaryCasePrefix = "Кейс"
)

val UkrainianStrings = Strings(
    tabDevice = "Пристрій",
    tabControls = "Керування",
    statusConnected = "Підключені",
    statusSearching = "Пошук",
    statusOffline = "Не в мережі",
    statusDemo = "Демо",
    refreshCd = "Перепідключити",
    renameCd = "Перейменувати",
    left = "Лівий",
    right = "Правий",
    chargingCase = "Зарядний кейс",
    caseShort = "Кейс",
    chargingCd = "Заряджається",
    lastSeenLabel = "Останній раз",
    inEar = "У вусі",
    outOfEar = "Ззовні",
    inCase = "У кейсі",
    sectionNoiseControl = "Шумозаглушення",
    modeAnc = "Шумозаглушення",
    modeAncShort = "Шумодав",
    modeAdaptive = "Адаптивний",
    modeAdaptiveShort = "Адаптив.",
    modeTransparency = "Прозорість",
    modeTransparencyShort = "Прозор.",
    modeOff = "Вимк",
    modeOffShort = "Вимк",
    ancDepthHigh = "Високий",
    ancDepthMid = "Середній",
    ancDepthLow = "Низький",
    ancDepthAuto = "Авто",
    sectionDeviceControl = "Керування пристроєм",
    dualConnectionTitle = "Подвійне з'єднання",
    dualConnectionSubtitle = "Одночасне підключення до двох пристроїв",
    dualConnectionSheetDesc = "Навушники можуть залишатися підключеними до двох джерел і автоматично перемикатися між ними.",
    connectedDevicesLabel = "Підключені пристрої",
    noConnectedDevices = "Список пристроїв недоступний",
    enabledLabel = "Увімк",
    disabledLabel = "Вимк",
    sectionAudioEffects = "Ефекти аудіо",
    hiResTitle = "Режим високої роздільної здатності",
    hiResSubtitle = "Передавання звуку високої чіткості (LHDC / Hi-Res)",
    spatialAudioTitle = "OnePlus 3D Audio",
    spatialAudioSubtitle = "Об'ємне звучання з ефектом простору",
    spatialOff = "Вимк",
    spatialOn = "Увімк",
    spatialHiResNote = "Під час увімкнення OnePlus 3D Audio режим високої роздільної здатності (Hi-Res) вимикається автоматично.",
    eqTitle = "Еквалайзер Sound Master",
    eqPresetBalanced = "Збалансований",
    eqPresetBass = "Баси",
    eqPresetVocal = "Серенада",
    eqPresetCustom = "Настроюваний",
    eqCustomHint = "Налаштуйте підсилення смуг (від −6 до +6 дБ)",
    eqReset = "Скинути",
    bassWaveTitle = "BassWave™",
    bassWaveSubtitle = "Динамічне підсилення глибоких басів",
    bassWaveWeak = "Слабке",
    bassWaveStrong = "Потужне",
    goldenSoundTitle = "Золотий профіль звуку",
    goldenSoundSubtitle = "Персоналізована компенсація слуху",
    sectionGameFeatures = "Ігрові функції",
    gameModeTitle = "Ігровий режим",
    gameModeSubtitle = "Мінімальна затримка звуку в іграх",
    sectionFindMy = "Пошук навушників",
    stop = "Стоп",
    sectionSettings = "Налаштування застосунку",
    autoPauseTitle = "Автопауза при вийманні",
    autoPauseSubtitle = "Пауза та продовження медіа за датчиком вуха",
    popupTitle = "Спливаюче вікно",
    popupSubtitle = "Картка Fast Pair при підключенні навушників",
    popupPreviewCd = "Прев'ю Fast Pair",
    notificationTitle = "Сповіщення у шторці",
    notificationSubtitle = "Показувати заряд у панелі сповіщень",
    sectionAboutBuds = "Про навушники",
    firmwareRowLabel = "Версія прошивки",
    modelLabel = "Модель",
    disconnectButton = "Відключити",
    sectionAboutApp = "Про застосунок",
    aboutAppSubtitle = "MaterialBuds v1.0.0 · Для OnePlus Buds 4",
    gesturesSubtitle = "Налаштуйте сенсорне керування окремо для кожного навушника",
    sectionBeforeAfterCall = "До або після виклику",
    sectionDuringCall = "Під час виклику",
    slotSingleTap = "Дотик",
    slotDoubleTap = "Подвійний дотик",
    slotTripleTap = "Потрійний дотик",
    slotVolumeSlider = "Повзунок",
    slotTouchAndHold = "Натискання з утриманням",
    slotCallDoubleTap = "Подвійний дотик",
    slotCallLongPress = "Довге натискання з утриманням",
    actionNone = "Немає",
    actionPlayPause = "Відтворення/пауза",
    actionNextTrack = "Наступна композиція",
    actionPrevTrack = "Попередній",
    actionVoiceAssistant = "Голосовий помічник",
    actionGameMode = "Ігровий режим",
    actionCycleNoiseControl = "Перемикання режимів шумозаглушення",
    actionVolumeControl = "Регулювання гучності",
    actionVolumeControlDesc = "Щоб відрегулювати гучність, проведіть пальцем угору або вниз по ніжці навушника.",
    actionSwitchTrack = "Перемкнути композицію",
    actionSwitchTrackDesc = "Щоб перемикати композиції, проведіть пальцем угору або вниз по ніжці навушника.",
    actionAnswerEndCall = "Відповісти на виклик / завершити виклик",
    actionRejectCall = "Відхилити виклик",
    confirm = "Підтвердити",
    touchHoldSheetSubtitle = { count ->
        val word = when {
            count % 100 in 11..14 -> "варіантів"
            count % 10 == 1 -> "варіант"
            count % 10 in 2..4 -> "варіанта"
            else -> "варіантів"
        }
        "Вибрано $count $word. Натисніть і утримуйте для перемикання між ними."
    },
    noiseAncDesc = "Значне придушення зовнішнього шуму",
    noiseAdaptiveDesc = "Автоматичне зниження шуму з урахуванням навколишнього середовища",
    noiseTransparencyDesc = "Може бути чутно зовнішній шум",
    noiseOffDesc = "Без ефекту шумозаглушення",
    modeOffDot = "Вимк.",
    openAppButton = "Відкрити MaterialBuds",
    closeCd = "Закрити",
    permBtTitle = "Потрібен доступ до Bluetooth",
    permBtDesc = "Дозвольте доступ до пристроїв поруч, щоб MaterialBuds міг підключатися до OnePlus Buds 4.",
    permBtButton = "Дозволити",
    permOverlayTitle = "Дозвольте показ поверх вікон",
    permOverlayDesc = "Щоб спливаюче вікно Fast Pair з'являлося поверх будь-якого застосунку при підключенні.",
    permOverlayButton = "Відкрити налаштування",
    permBatteryTitle = "Дозвольте роботу у фоні",
    permBatteryDesc = "Вимкніть оптимізацію батареї, щоб автопауза і Fast Pair не засинали при вимкненому екрані.",
    permBatteryButton = "Дозволити",
    renameTitle = "Перейменувати навушники",
    renameLabel = "Нова назва",
    save = "Зберегти",
    cancel = "Скасувати",
    consoleTitle = "Консоль OnePlus RFCOMM",
    reconnect = "Реконект",
    channelLabel = "Канал",
    channelDisconnected = "Відключено",
    addressLabel = "Адреса",
    noiseLabel = "Шумозаглушення",
    languageLabel = "Мова інтерфейсу",
    demoModeTitle = "Демо-режим OnePlus Buds 4",
    demoModeSubtitle = "Локальне прев'ю всього UI без підключених навушників",
    sdpUuidsLabel = "Виявлені SDP UUID",
    noSdpUuids = "UUID ще не отримані",
    copyLogs = "Копіювати логи",
    logsCopied = "Скопійовано",
    consoleHint = "Пропрієтарні опкоди OnePlus Buds 4 потребують перевірки за HCI snoop log. Усі RX/TX байти та SDP UUID виводяться нижче.",
    noPackets = "Немає пакетів",
    notifWaiting = "Очікування підключення",
    notifChannelName = "Заряд OnePlus Buds 4",
    notifChannelDesc = "Показує заряд навушників і кейса",
    summaryDisconnected = "Не підключені",
    summaryCasePrefix = "Кейс"
)

val EnglishStrings = Strings(
    tabDevice = "Device",
    tabControls = "Controls",
    statusConnected = "Connected",
    statusSearching = "Searching",
    statusOffline = "Offline",
    statusDemo = "Demo",
    refreshCd = "Reconnect",
    renameCd = "Rename",
    left = "Left",
    right = "Right",
    chargingCase = "Charging case",
    caseShort = "Case",
    chargingCd = "Charging",
    lastSeenLabel = "Last seen",
    inEar = "In ear",
    outOfEar = "Out",
    inCase = "In case",
    sectionNoiseControl = "Noise control",
    modeAnc = "Noise cancellation",
    modeAncShort = "ANC",
    modeAdaptive = "Adaptive",
    modeAdaptiveShort = "Adaptive",
    modeTransparency = "Transparency",
    modeTransparencyShort = "Transp.",
    modeOff = "Off",
    modeOffShort = "Off",
    ancDepthHigh = "High",
    ancDepthMid = "Moderate",
    ancDepthLow = "Low",
    ancDepthAuto = "Auto",
    sectionDeviceControl = "Device control",
    dualConnectionTitle = "Dual connection",
    dualConnectionSubtitle = "Connect to two devices simultaneously",
    dualConnectionSheetDesc = "Your earbuds stay paired to two active sources and switch seamlessly between them.",
    connectedDevicesLabel = "Connected devices",
    noConnectedDevices = "Device list unavailable",
    enabledLabel = "On",
    disabledLabel = "Off",
    sectionAudioEffects = "Audio effects",
    hiResTitle = "Hi-Res mode",
    hiResSubtitle = "High-resolution audio transmission (LHDC / Hi-Res)",
    spatialAudioTitle = "OnePlus 3D Audio",
    spatialAudioSubtitle = "Spatial soundstage effect",
    spatialOff = "Off",
    spatialOn = "On",
    spatialHiResNote = "Hi-Res mode is automatically turned off when OnePlus 3D Audio is enabled.",
    eqTitle = "Sound Master EQ",
    eqPresetBalanced = "Balanced",
    eqPresetBass = "Bass",
    eqPresetVocal = "Serenade",
    eqPresetCustom = "Custom",
    eqCustomHint = "Adjust band gain (−6 to +6 dB)",
    eqReset = "Reset",
    bassWaveTitle = "BassWave™",
    bassWaveSubtitle = "Dynamic enhancement for deep bass",
    bassWaveWeak = "Weak",
    bassWaveStrong = "Strong",
    goldenSoundTitle = "Golden Sound",
    goldenSoundSubtitle = "Personalized hearing compensation profile",
    sectionGameFeatures = "Game features",
    gameModeTitle = "Game mode",
    gameModeSubtitle = "Low-latency audio for gaming",
    sectionFindMy = "Find earbuds",
    stop = "Stop",
    sectionSettings = "App settings",
    autoPauseTitle = "Auto-pause on removal",
    autoPauseSubtitle = "Pause and resume playback using ear detection",
    popupTitle = "Fast Pair popup",
    popupSubtitle = "Show card when earbuds connect",
    popupPreviewCd = "Preview Fast Pair",
    notificationTitle = "Status notification",
    notificationSubtitle = "Show battery levels in the notification shade",
    sectionAboutBuds = "About earbuds",
    firmwareRowLabel = "Firmware version",
    modelLabel = "Model",
    disconnectButton = "Disconnect",
    sectionAboutApp = "About app",
    aboutAppSubtitle = "MaterialBuds v1.0.0 · For OnePlus Buds 4",
    gesturesSubtitle = "Customize touch controls independently for each earbud",
    sectionBeforeAfterCall = "Before or after a call",
    sectionDuringCall = "During a call",
    slotSingleTap = "Tap",
    slotDoubleTap = "Double tap",
    slotTripleTap = "Triple tap",
    slotVolumeSlider = "Slider",
    slotTouchAndHold = "Touch & hold",
    slotCallDoubleTap = "Double tap",
    slotCallLongPress = "Long press & hold",
    actionNone = "None",
    actionPlayPause = "Play/Pause",
    actionNextTrack = "Next track",
    actionPrevTrack = "Previous",
    actionVoiceAssistant = "Voice assistant",
    actionGameMode = "Game mode",
    actionCycleNoiseControl = "Switch noise control modes",
    actionVolumeControl = "Volume control",
    actionVolumeControlDesc = "Slide up or down on the earbud stem to adjust volume.",
    actionSwitchTrack = "Switch tracks",
    actionSwitchTrackDesc = "Slide up or down on the earbud stem to switch between tracks.",
    actionAnswerEndCall = "Answer / End call",
    actionRejectCall = "Reject call",
    confirm = "Confirm",
    touchHoldSheetSubtitle = { count ->
        val word = if (count == 1) "option" else "options"
        "$count $word selected. Press and hold to switch between them."
    },
    noiseAncDesc = "Significantly reduces external noise",
    noiseAdaptiveDesc = "Automatically adjusts noise reduction to your surroundings",
    noiseTransparencyDesc = "External sound can be heard",
    noiseOffDesc = "No noise control effect",
    modeOffDot = "Off",
    openAppButton = "Open MaterialBuds",
    closeCd = "Close",
    permBtTitle = "Bluetooth access required",
    permBtDesc = "Allow nearby devices access so MaterialBuds can connect to OnePlus Buds 4.",
    permBtButton = "Allow",
    permOverlayTitle = "Allow display over apps",
    permOverlayDesc = "Needed to show the Fast Pair popup on top of any app when connecting.",
    permOverlayButton = "Open settings",
    permBatteryTitle = "Allow background activity",
    permBatteryDesc = "Disable battery optimization so auto-pause and Fast Pair stay reliable when the screen is off.",
    permBatteryButton = "Allow",
    renameTitle = "Rename earbuds",
    renameLabel = "New name",
    save = "Save",
    cancel = "Cancel",
    consoleTitle = "OnePlus RFCOMM console",
    reconnect = "Reconnect",
    channelLabel = "Channel",
    channelDisconnected = "Disconnected",
    addressLabel = "Address",
    noiseLabel = "Noise control",
    languageLabel = "App language",
    demoModeTitle = "OnePlus Buds 4 demo mode",
    demoModeSubtitle = "Preview the full UI locally without connected earbuds",
    sdpUuidsLabel = "Discovered SDP UUIDs",
    noSdpUuids = "No UUIDs discovered yet",
    copyLogs = "Copy logs",
    logsCopied = "Copied",
    consoleHint = "Proprietary OnePlus Buds 4 opcodes still need verification via HCI snoop log. All RX/TX bytes and SDP UUIDs appear below.",
    noPackets = "No packets yet",
    notifWaiting = "Waiting for connection",
    notifChannelName = "OnePlus Buds 4 battery",
    notifChannelDesc = "Shows battery level for earbuds and case",
    summaryDisconnected = "Disconnected",
    summaryCasePrefix = "Case"
)

fun resolveStrings(overrideCode: String?, locale: Locale = Locale.getDefault()): Strings {
    val lang = when (overrideCode) {
        "ru" -> "ru"
        "uk" -> "uk"
        "en" -> "en"
        else -> locale.language.lowercase(Locale.ROOT)
    }
    return when (lang) {
        "ru" -> RussianStrings
        "uk" -> UkrainianStrings
        else -> EnglishStrings
    }
}

val LocalAppStrings = staticCompositionLocalOf<Strings> { EnglishStrings }
