package com.pixelpods.app.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.SystemClock
import android.view.KeyEvent
import com.pixelpods.app.PopupActivity
import com.pixelpods.app.protocol.AapEvent
import com.pixelpods.app.protocol.AapL2capClient
import com.pixelpods.app.protocol.AapProtocol
import com.pixelpods.app.protocol.AirPodsModel
import com.pixelpods.app.protocol.AirPodsState
import com.pixelpods.app.protocol.BleAirPodsReading
import com.pixelpods.app.protocol.BleAirPodsScanner
import com.pixelpods.app.protocol.ConnectionSource
import com.pixelpods.app.protocol.FindChannel
import com.pixelpods.app.protocol.HeadGesture
import com.pixelpods.app.protocol.HeadGestureDetector
import com.pixelpods.app.protocol.ListeningMode
import com.pixelpods.app.protocol.MicMode
import com.pixelpods.app.protocol.PodPlacement
import com.pixelpods.app.service.CallGestureController
import com.pixelpods.app.tile.AirPodsTileService
import com.pixelpods.app.ui.i18n.AppLanguage
import com.pixelpods.app.ui.overlay.FastPairOverlayManager
import com.pixelpods.app.widget.AirPodsWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

object AirPodsRepository {
    private const val PREFS_NAME = "materialpods_prefs"
    private const val KEY_AUTO_PAUSE = "auto_pause"
    private const val KEY_POPUP = "popup_enabled"
    private const val KEY_NOTIFICATION = "notification_enabled"
    private const val KEY_HEAD_GESTURES = "head_gestures_enabled"
    private const val KEY_LAST_CASE_BATTERY = "last_case_battery"
    private const val KEY_LAST_LEFT_BATTERY = "last_left_battery"
    private const val KEY_LAST_RIGHT_BATTERY = "last_right_battery"
    private const val KEY_LAST_UPDATED_MS = "last_updated_ms"
    private const val KEY_LAST_MODEL = "last_airpods_model"
    private const val KEY_LAST_DEVICE_NAME = "last_device_name"
    private const val KEY_APP_LANGUAGE = "app_language"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var appContext: Context
    private lateinit var prefs: SharedPreferences
    private var initialized = false

    private val _state = MutableStateFlow(AirPodsState())
    val state: StateFlow<AirPodsState> = _state.asStateFlow()

    private val _previewModelOverride = MutableStateFlow<AirPodsModel?>(null)
    val previewModelOverride: StateFlow<AirPodsModel?> = _previewModelOverride.asStateFlow()

    fun setPreviewModelOverride(model: AirPodsModel?) {
        _previewModelOverride.value = model
        notifyExternalSurfaces()
    }

    fun currentDisplayState(): AirPodsState {
        val base = _state.value
        val override = _previewModelOverride.value ?: return base
        return base.copy(
            model = override,
            modelLabel = "${override.displayName} (демо)"
        )
    }

    private var aapClient: AapL2capClient? = null
    private var bleScanner: BleAirPodsScanner? = null
    private var callGestureController: CallGestureController? = null
    private val headGestureDetector = HeadGestureDetector()
    private var primaryIsLeft: Boolean = true
    private var pausedByUs: Boolean = false
    private var lastPopupTimeMs: Long = 0L
    private var popupShownForCurrentOpen: Boolean = false
    private var lastLidClosedSinceMs: Long = 0L
    private var lastBleReadingMs: Long = 0L
    private var findSoundJob: Job? = null
    private var widgetRefreshJob: Job? = null
    @Volatile
    private var activeFindTrack: AudioTrack? = null
    private var headFallbackJob: Job? = null
    @Volatile
    private var isCallRinging: Boolean = false
    @Volatile
    private var headTestActive: Boolean = false
    @Volatile
    private var headTrackingRequested: Boolean = false
    @Volatile
    private var headPacketsReceived: Int = 0
    private var lastHeadUiUpdateMs: Long = 0L
    @Volatile
    private var findActive: Boolean = false
    @Volatile
    private var savedMediaVolume: Int? = null

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedCase = prefs.getInt(KEY_LAST_CASE_BATTERY, -1).takeIf { it in 0..100 }
        val savedLeft = prefs.getInt(KEY_LAST_LEFT_BATTERY, -1).takeIf { it in 0..100 }
        val savedRight = prefs.getInt(KEY_LAST_RIGHT_BATTERY, -1).takeIf { it in 0..100 }
        val savedUpdatedMs = prefs.getLong(KEY_LAST_UPDATED_MS, 0L)
        callGestureController = CallGestureController(
            context = appContext,
            onRingingChanged = ::onCallRingingChanged,
            onLog = ::appendLog
        )
        // Head Gestures temporarily hidden/disabled until call handling is finalized
        val effectiveHeadGestures = false
        val savedModel = AirPodsModel.fromStorageKey(prefs.getString(KEY_LAST_MODEL, null))
        val savedName = prefs.getString(KEY_LAST_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
        _state.update {
            it.copy(
                deviceName = savedName ?: it.deviceName,
                model = savedModel,
                modelLabel = savedModel.displayName,
                leftBattery = savedLeft,
                rightBattery = savedRight,
                caseBattery = savedCase,
                lastUpdatedMs = savedUpdatedMs,
                autoPauseEnabled = prefs.getBoolean(KEY_AUTO_PAUSE, true),
                popupEnabled = prefs.getBoolean(KEY_POPUP, true),
                notificationEnabled = prefs.getBoolean(KEY_NOTIFICATION, true),
                languageOverride = prefs.getString(KEY_APP_LANGUAGE, null),
                headGesturesEnabled = effectiveHeadGestures
            )
        }
        if (effectiveHeadGestures) {
            callGestureController?.startListening()
        }

        aapClient = AapL2capClient(
            scope = scope,
            onConnected = { method ->
                _state.update {
                    it.copy(
                        isConnected = true,
                        connectionSource = ConnectionSource.AAP_L2CAP,
                        aapStatusText = "AAP ($method)",
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
                if (isCallRinging && _state.value.headGesturesEnabled) {
                    startHeadTrackingStream()
                }
                notifyExternalSurfaces()
            },
            onDisconnected = { reason ->
                val btStillConnected = findConnectedOrBondedAirPods()?.let { isDeviceConnected(it) } == true
                _state.update { current ->
                    val wasAap = current.connectionSource == ConnectionSource.AAP_L2CAP
                    val nextSource = if (wasAap) {
                        ConnectionSource.DISCONNECTED
                    } else {
                        current.connectionSource
                    }
                    val nextConnected = if (wasAap) {
                        btStillConnected
                    } else {
                        current.isConnected
                    }
                    if (!nextConnected) {
                        stopFindSound()
                    }
                    current.copy(
                        isConnected = nextConnected,
                        connectionSource = nextSource,
                        leftCharging = if (nextConnected) current.leftCharging else false,
                        rightCharging = if (nextConnected) current.rightCharging else false,
                        caseCharging = if (nextConnected) current.caseCharging else false,
                        leftPlacement = if (nextConnected) current.leftPlacement else PodPlacement.UNKNOWN,
                        rightPlacement = if (nextConnected) current.rightPlacement else PodPlacement.UNKNOWN,
                        aapStatusText = reason
                    )
                }
                notifyExternalSurfaces()
            },
            onEvent = ::handleAapEvent,
            onLog = ::appendLog
        )

        val btManager = appContext.getSystemService(BluetoothManager::class.java)
        bleScanner = BleAirPodsScanner(
            adapter = btManager?.adapter,
            onReading = ::handleBleReading,
            onLog = ::appendLog
        )
        initialized = true
    }

    @SuppressLint("MissingPermission")
    fun startMonitoring() {
        if (!initialized) return
        bleScanner?.start()
        val airPods = findConnectedOrBondedAirPods()
        if (airPods != null) {
            appendLog("Найдены AirPods: ${airPods.name ?: airPods.address}")
            val savedName = prefs.getString(KEY_LAST_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
            _state.update {
                it.copy(
                    deviceName = savedName ?: airPods.name ?: "AirPods",
                    deviceAddress = airPods.address
                )
            }
            if (isDeviceConnected(airPods)) {
                aapClient?.connect(airPods)
            } else {
                appendLog("AirPods сопряжены, ожидание подключения")
            }
        } else {
            appendLog("Сопряжённые AirPods не найдены")
        }
    }

    fun stopMonitoring() {
        bleScanner?.stop()
        setHeadGestureTestActive(false)
        stopHeadTrackingStream()
        callGestureController?.stopListening()
        aapClient?.disconnect()
        stopFindSound()
    }

    @SuppressLint("MissingPermission")
    fun onBluetoothDeviceConnected(device: BluetoothDevice) {
        if (!isAirPodsDevice(device)) return
        appendLog("Bluetooth подключён: ${device.name ?: device.address}")
        val savedName = prefs.getString(KEY_LAST_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
        _state.update {
            it.copy(
                deviceName = savedName ?: device.name ?: "AirPods",
                deviceAddress = device.address,
                isConnected = true
            )
        }
        aapClient?.connect(device)
        if (!popupShownForCurrentOpen) {
            popupShownForCurrentOpen = true
            maybeShowPopup()
        }
    }

    @SuppressLint("MissingPermission")
    fun onBluetoothDeviceDisconnected(device: BluetoothDevice) {
        if (!isAirPodsDevice(device)) return
        appendLog("Bluetooth отключён: ${device.name ?: device.address}")
        aapClient?.disconnect()
        stopFindSound()
        pausedByUs = false
        popupShownForCurrentOpen = false
        lastLidClosedSinceMs = 0L
        lastPopupTimeMs = 0L
        _state.update {
            it.copy(
                isConnected = false,
                connectionSource = ConnectionSource.DISCONNECTED,
                hardwareModelNumber = null,
                serialNumber = null,
                serialLeft = null,
                serialRight = null,
                listeningModeReportedByDevice = false,
                conversationAwarenessReported = false,
                adaptiveVolumeReported = false,
                leftCharging = false,
                rightCharging = false,
                caseCharging = false,
                leftPlacement = PodPlacement.UNKNOWN,
                rightPlacement = PodPlacement.UNKNOWN,
                aapStatusText = "Отключено"
            )
        }
        notifyExternalSurfaces()
    }

    @SuppressLint("MissingPermission")
    fun reconnectNow() {
        val device = findConnectedOrBondedAirPods()
        if (device != null) {
            appendLog("Переподключение к ${device.name ?: device.address}")
            aapClient?.connect(device, force = true)
        } else {
            appendLog("AirPods не найдены среди сопряжённых устройств")
        }
    }

    @SuppressLint("MissingPermission")
    fun ensureConnectedIfBonded() {
        if (!initialized) return
        if (aapClient?.isConnected == true) return
        val device = findConnectedOrBondedAirPods() ?: return
        if (isDeviceConnected(device)) {
            aapClient?.connect(device)
        }
    }

    fun setMicMode(mode: MicMode) {
        _state.update { it.copy(micMode = mode) }
        scope.launch {
            aapClient?.sendRaw(AapProtocol.setMicModePacket(mode))
        }
    }

    fun setListeningMode(mode: ListeningMode) {
        val current = _state.value
        _state.update { it.copy(listeningMode = mode) }
        scope.launch {
            if (mode == ListeningMode.OFF && current.supportsAdaptiveMode && !current.allowOffListeningMode) {
                aapClient?.sendRaw(AapProtocol.setAllowOffListeningModePacket(true))
                delay(40)
            }
            aapClient?.sendRaw(AapProtocol.setListeningModePacket(mode))
        }
    }

    fun setConversationAwarenessEnabled(enabled: Boolean) {
        _state.update { it.copy(conversationAwarenessEnabled = enabled) }
        scope.launch {
            aapClient?.sendRaw(AapProtocol.setConversationAwarenessPacket(enabled))
        }
    }

    fun setAdaptiveVolumeEnabled(enabled: Boolean) {
        _state.update { it.copy(adaptiveVolumeEnabled = enabled) }
        scope.launch {
            aapClient?.sendRaw(AapProtocol.setAdaptiveVolumePacket(enabled))
        }
    }

    fun renameAirPods(newName: String) {
        val trimmed = newName.trim().take(AapProtocol.MAX_DEVICE_NAME_LENGTH)
        if (trimmed.isEmpty()) return
        prefs.edit().putString(KEY_LAST_DEVICE_NAME, trimmed).apply()
        _state.update { it.copy(deviceName = trimmed) }
        scope.launch {
            aapClient?.sendRaw(AapProtocol.setRenamePacket(trimmed))
        }
        notifyExternalSurfaces()
    }

    fun setAutoPauseEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PAUSE, enabled).apply()
        _state.update { it.copy(autoPauseEnabled = enabled) }
    }

    fun setPopupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_POPUP, enabled).apply()
        _state.update { it.copy(popupEnabled = enabled) }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATION, enabled).apply()
        _state.update { it.copy(notificationEnabled = enabled) }
    }

    fun setAppLanguage(language: AppLanguage) {
        if (language.code == null) {
            prefs.edit().remove(KEY_APP_LANGUAGE).apply()
        } else {
            prefs.edit().putString(KEY_APP_LANGUAGE, language.code).apply()
        }
        _state.update { it.copy(languageOverride = language.code) }
        notifyExternalSurfaces()
    }

    fun hasCallGesturePermissions(): Boolean = callGestureController?.hasCallPermissions() == true

    fun setHeadGesturesEnabled(enabled: Boolean) {
        val canEnable = enabled && hasCallGesturePermissions()
        prefs.edit().putBoolean(KEY_HEAD_GESTURES, canEnable).apply()
        _state.update { it.copy(headGesturesEnabled = canEnable) }
        if (canEnable) {
            callGestureController?.startListening()
            appendLog("Жесты головой включены (кивок — принять, покачать — сбросить)")
        } else {
            callGestureController?.stopListening()
            if (!headTestActive) {
                stopHeadTrackingStream()
            }
        }
    }

    fun setHeadGestureTestActive(active: Boolean) {
        headTestActive = active
        if (active) {
            headGestureDetector.reset()
            _state.update {
                it.copy(
                    lastHeadGesture = HeadGesture.NONE,
                    headPitchDeg = 0f,
                    headYawDeg = 0f
                )
            }
            startHeadTrackingStream()
        } else if (!isCallRinging) {
            stopHeadTrackingStream()
        }
    }

    fun onVoipCallNotificationChanged(ringing: Boolean) {
        if (!initialized) return
        callGestureController?.onVoipNotificationRingingChanged(ringing)
    }

    private fun onCallRingingChanged(ringing: Boolean) {
        isCallRinging = ringing
        val current = _state.value
        if (ringing && current.headGesturesEnabled && (current.isConnected || aapClient?.isConnected == true)) {
            appendLog("Входящий звонок: запускаю датчик жестов головой")
            headGestureDetector.reset()
            startHeadTrackingStream()
        } else if (!ringing && !headTestActive) {
            stopHeadTrackingStream()
        }
    }

    private fun startHeadTrackingStream() {
        if (headTrackingRequested) return
        if (aapClient?.isConnected != true) {
            appendLog("Жесты головой: нет активного AAP-подключения")
            return
        }
        headTrackingRequested = true
        headPacketsReceived = 0
        headGestureDetector.reset()
        _state.update { it.copy(headTrackingActive = true) }

        headFallbackJob?.cancel()
        headFallbackJob = scope.launch {
            appendLog("Запуск DEVMOTION6 AirPods 4 (service 16, 50 Hz)...")
            aapClient?.sendRaw(AapProtocol.OWNS_CONNECTION)
            delay(80)
            aapClient?.sendRaw(AapProtocol.START_HEAD_TRACKING_DEVMOTION6)
            delay(750)
            if (headTrackingRequested && headPacketsReceived == 0) {
                appendLog("Проба DEVMOTION6 25 Hz (service 16)...")
                aapClient?.sendRaw(AapProtocol.START_HEAD_TRACKING_DEVMOTION6_25HZ)
                delay(750)
            }
            if (headTrackingRequested && headPacketsReceived == 0) {
                appendLog("Проба ACTIVITY (service 14)...")
                aapClient?.sendRaw(AapProtocol.START_HEAD_TRACKING_H2)
            }
        }
    }

    private fun stopHeadTrackingStream() {
        headFallbackJob?.cancel()
        headFallbackJob = null
        val wasRequested = headTrackingRequested
        headTrackingRequested = false
        headGestureDetector.reset()
        _state.update {
            it.copy(
                headTrackingActive = false,
                headPitchDeg = 0f,
                headYawDeg = 0f
            )
        }
        if (wasRequested && aapClient?.isConnected == true) {
            scope.launch {
                aapClient?.sendRaw(AapProtocol.STOP_HEAD_TRACKING_DEVMOTION6)
                delay(60)
                aapClient?.sendRaw(AapProtocol.STOP_HEAD_TRACKING_H2)
            }
        }
    }

    fun toggleFindSound(channel: FindChannel) {
        if (_state.value.findChannel == channel) {
            stopFindSound()
            return
        }
        stopFindSound()
        if (channel == FindChannel.NONE) return
        if (!_state.value.isConnected) {
            appendLog("Поиск отменён: AirPods не подключены")
            return
        }
        val placement = when (channel) {
            FindChannel.LEFT -> _state.value.leftPlacement
            FindChannel.RIGHT -> _state.value.rightPlacement
            FindChannel.NONE -> PodPlacement.UNKNOWN
        }
        if (placement == PodPlacement.IN_CASE) {
            appendLog("Поиск отменён: наушник в кейсе")
            return
        }

        val am = appContext.getSystemService(AudioManager::class.java)
        if (am != null && savedMediaVolume == null) {
            savedMediaVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        }
        findActive = true
        _state.update { it.copy(findChannel = channel) }
        val token = System.nanoTime()
        findToken = token
        findSoundJob = scope.launch(Dispatchers.IO) {
            playChimeLoop(channel, token)
        }
    }

    @Volatile
    private var findToken: Long = 0L

    fun stopFindSound() {
        findActive = false
        findToken = 0L
        findSoundJob?.cancel()
        findSoundJob = null
        val oldTrack = activeFindTrack
        activeFindTrack = null
        if (oldTrack != null) {
            runCatching { oldTrack.pause() }
            runCatching { oldTrack.flush() }
            runCatching { oldTrack.stop() }
            runCatching { oldTrack.release() }
        }
        val volumeToRestore = savedMediaVolume
        savedMediaVolume = null
        _state.update { it.copy(findChannel = FindChannel.NONE) }
        if (volumeToRestore != null) {
            restoreVolumeReliably(volumeToRestore)
        }
    }

    private fun restoreVolumeReliably(targetVol: Int) {
        val am = appContext.getSystemService(AudioManager::class.java) ?: return
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0) }
        // Re-apply after Bluetooth AVRCP / AudioTrack teardown settles so volume NEVER sticks at max
        scope.launch {
            delay(260)
            if (!findActive) {
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0) }
            }
        }
    }

    fun showFastPairNow() {
        launchFastPairPopup()
    }

    private fun handleAapEvent(event: AapEvent) {
        when (event) {
            is AapEvent.BatteryUpdate -> {
                val now = System.currentTimeMillis()
                val editor = prefs.edit().putLong(KEY_LAST_UPDATED_MS, now)
                event.caseLevel?.let { editor.putInt(KEY_LAST_CASE_BATTERY, it) }
                event.leftLevel?.let { if (!event.leftDisconnected) editor.putInt(KEY_LAST_LEFT_BATTERY, it) }
                event.rightLevel?.let { if (!event.rightDisconnected) editor.putInt(KEY_LAST_RIGHT_BATTERY, it) }
                editor.apply()
                _state.update { current ->
                    // Keep last known exact case battery when lid is closed (caseDisconnected = true)
                    val resolvedCase = event.caseLevel ?: current.caseBattery
                    val resolvedCaseCharging = if (event.caseDisconnected) {
                        false
                    } else {
                        event.caseCharging ?: current.caseCharging
                    }
                    current.copy(
                        isConnected = true,
                        connectionSource = ConnectionSource.AAP_L2CAP,
                        leftBattery = if (event.leftDisconnected) null else (event.leftLevel ?: current.leftBattery),
                        rightBattery = if (event.rightDisconnected) null else (event.rightLevel ?: current.rightBattery),
                        caseBattery = resolvedCase,
                        leftCharging = event.leftCharging ?: current.leftCharging,
                        rightCharging = event.rightCharging ?: current.rightCharging,
                        caseCharging = resolvedCaseCharging,
                        lastUpdatedMs = now
                    )
                }
                notifyExternalSurfaces()
            }

            is AapEvent.PrimaryPodUpdate -> {
                primaryIsLeft = event.primaryIsLeft
            }

            is AapEvent.EarDetectionUpdate -> {
                val prev = _state.value
                val newLeft = if (primaryIsLeft) event.primary else event.secondary
                val newRight = if (primaryIsLeft) event.secondary else event.primary
                _state.update {
                    it.copy(
                        leftPlacement = newLeft,
                        rightPlacement = newRight,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
                handleAutoPauseTransition(
                    prevLeft = prev.leftPlacement,
                    prevRight = prev.rightPlacement,
                    newLeft = newLeft,
                    newRight = newRight
                )
                val activeChannel = _state.value.findChannel
                if ((activeChannel == FindChannel.LEFT && newLeft == PodPlacement.IN_CASE) ||
                    (activeChannel == FindChannel.RIGHT && newRight == PodPlacement.IN_CASE)
                ) {
                    stopFindSound()
                }
                notifyExternalSurfaces()
            }

            is AapEvent.MicModeUpdate -> {
                _state.update { it.copy(micMode = event.mode) }
            }

            is AapEvent.EarDetectionSettingUpdate -> {
                _state.update { it.copy(earDetectionEnabled = event.enabled) }
            }

            is AapEvent.ListeningModeUpdate -> {
                _state.update {
                    it.copy(
                        listeningMode = event.mode,
                        listeningModeReportedByDevice = true,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
            }

            is AapEvent.ConversationAwarenessUpdate -> {
                _state.update {
                    it.copy(
                        conversationAwarenessEnabled = event.enabled,
                        conversationAwarenessReported = true,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
            }

            is AapEvent.AdaptiveVolumeUpdate -> {
                _state.update {
                    it.copy(
                        adaptiveVolumeEnabled = event.enabled,
                        adaptiveVolumeReported = true,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
            }

            is AapEvent.AllowOffModeUpdate -> {
                _state.update { it.copy(allowOffListeningMode = event.allowed) }
            }

            is AapEvent.DeviceMetadataUpdate -> {
                event.detectedModel?.let { detected ->
                    prefs.edit().putString(KEY_LAST_MODEL, detected.name).apply()
                }
                val liveName = event.advertisedName?.trim()?.takeIf { it.isNotEmpty() }
                    ?.take(AapProtocol.MAX_DEVICE_NAME_LENGTH)
                if (liveName != null) {
                    prefs.edit().putString(KEY_LAST_DEVICE_NAME, liveName).apply()
                }
                _state.update { current ->
                    val resolvedModel = event.detectedModel ?: current.model
                    current.copy(
                        deviceName = liveName ?: current.deviceName,
                        model = resolvedModel,
                        modelLabel = resolvedModel.displayName,
                        hardwareModelNumber = event.modelNumber ?: current.hardwareModelNumber,
                        serialNumber = event.serialNumber ?: current.serialNumber,
                        serialLeft = event.serialLeft ?: current.serialLeft,
                        serialRight = event.serialRight ?: current.serialRight,
                        firmwareVersion = event.firmwareVersion ?: current.firmwareVersion,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
                val modelInfo = event.detectedModel?.displayName ?: event.modelNumber ?: "AirPods"
                val fwInfo = event.firmwareVersion?.let { " · FW $it" }.orEmpty()
                appendLog("Модель AAP: $modelInfo${event.modelNumber?.let { " ($it)" }.orEmpty()}$fwInfo")
                notifyExternalSurfaces()
            }

            is AapEvent.HeadOrientationUpdate -> {
                headPacketsReceived++
                val now = System.currentTimeMillis()
                val (relPitch, relYaw, gesture) = headGestureDetector.onQuaternion(
                    nowMs = now,
                    qx = event.qx,
                    qy = event.qy,
                    qz = event.qz,
                    qw = event.qw
                )

                // Throttle UI tilt indicator updates to ~25 fps
                if (headTestActive && (now - lastHeadUiUpdateMs >= 40L || gesture != HeadGesture.NONE)) {
                    lastHeadUiUpdateMs = now
                    _state.update {
                        it.copy(
                            headTrackingActive = true,
                            headPitchDeg = relPitch,
                            headYawDeg = relYaw
                        )
                    }
                }

                if (gesture != HeadGesture.NONE) {
                    _state.update {
                        it.copy(
                            lastHeadGesture = gesture,
                            lastHeadGestureMs = now
                        )
                    }
                    when (gesture) {
                        HeadGesture.NOD_ACCEPT -> {
                            appendLog("Распознан жест: КИВОК (принять)")
                            if (isCallRinging && _state.value.headGesturesEnabled) {
                                callGestureController?.acceptRingingCall()
                                stopHeadTrackingStream()
                            }
                        }
                        HeadGesture.SHAKE_REJECT -> {
                            appendLog("Распознан жест: ПОКАЧИВАНИЕ (отклонить)")
                            if (isCallRinging && _state.value.headGesturesEnabled) {
                                callGestureController?.rejectRingingCall()
                                stopHeadTrackingStream()
                            }
                        }
                        HeadGesture.NONE -> Unit
                    }
                }
            }

            is AapEvent.UnknownPacket -> Unit
        }
    }

    private fun handleBleReading(reading: BleAirPodsReading) {
        val now = reading.timestampMs
        val silenceMs = if (lastBleReadingMs == 0L) 0L else now - lastBleReadingMs
        lastBleReadingMs = now

        val currentState = _state.value
        val wearingAnyBud = currentState.leftPlacement == PodPlacement.IN_EAR ||
            currentState.rightPlacement == PodPlacement.IN_EAR ||
            reading.leftInEar ||
            reading.rightInEar

        if (!reading.lidOpen) {
            if (lastLidClosedSinceMs == 0L) {
                lastLidClosedSinceMs = now
            }
            // Only reset latch after lid has stayed genuinely closed for >= 4 seconds
            if (now - lastLidClosedSinceMs >= 4_000L) {
                popupShownForCurrentOpen = false
            }
        } else {
            lastLidClosedSinceMs = 0L
            // Reset only after a long quiet gap (> 60s) when no earbud is worn
            if (silenceMs > 60_000L && !wearingAnyBud) {
                popupShownForCurrentOpen = false
            }
        }

        // Show Fast Pair popup ONCE per genuine lid opening; never while wearing earbuds
        if (reading.lidOpen && !popupShownForCurrentOpen && !wearingAnyBud) {
            popupShownForCurrentOpen = true
            maybeShowPopup()
        }

        // Never overwrite exact 1% AAP telemetry with coarse 10% BLE readings
        if (aapClient?.isConnected == true) {
            val shouldUpdateModel = _state.value.hardwareModelNumber == null &&
                reading.model != AirPodsModel.UNKNOWN
            val shouldUpdateCase = _state.value.caseBattery == null && reading.caseBattery != null
            if (shouldUpdateModel || shouldUpdateCase) {
                if (shouldUpdateModel) {
                    prefs.edit().putString(KEY_LAST_MODEL, reading.model.name).apply()
                }
                if (shouldUpdateCase) {
                    prefs.edit().putInt(KEY_LAST_CASE_BATTERY, reading.caseBattery!!).apply()
                }
                _state.update { current ->
                    current.copy(
                        caseBattery = reading.caseBattery ?: current.caseBattery,
                        caseCharging = if (shouldUpdateCase) reading.caseCharging else current.caseCharging,
                        model = if (shouldUpdateModel) reading.model else current.model,
                        modelLabel = if (shouldUpdateModel) reading.modelName else current.modelLabel
                    )
                }
                notifyExternalSurfaces()
            }
            return
        }

        if (reading.model != AirPodsModel.UNKNOWN) {
            prefs.edit().putString(KEY_LAST_MODEL, reading.model.name).apply()
        }
        val bleNow = System.currentTimeMillis()
        val editor = prefs.edit().putLong(KEY_LAST_UPDATED_MS, bleNow)
        reading.caseBattery?.let { editor.putInt(KEY_LAST_CASE_BATTERY, it) }
        reading.leftBattery?.let { editor.putInt(KEY_LAST_LEFT_BATTERY, it) }
        reading.rightBattery?.let { editor.putInt(KEY_LAST_RIGHT_BATTERY, it) }
        editor.apply()
        _state.update { current ->
            val resolvedModel = if (reading.model != AirPodsModel.UNKNOWN) reading.model else current.model
            current.copy(
                model = resolvedModel,
                modelLabel = resolvedModel.displayName,
                isConnected = reading.lidOpen || reading.leftInEar || reading.rightInEar,
                connectionSource = if (reading.lidOpen || reading.leftInEar || reading.rightInEar) {
                    ConnectionSource.BLE_ADVERTISEMENT
                } else {
                    ConnectionSource.DISCONNECTED
                },
                leftBattery = reading.leftBattery ?: current.leftBattery,
                rightBattery = reading.rightBattery ?: current.rightBattery,
                caseBattery = reading.caseBattery ?: current.caseBattery,
                leftCharging = reading.leftCharging,
                rightCharging = reading.rightCharging,
                caseCharging = reading.caseCharging,
                leftPlacement = if (reading.leftInEar) PodPlacement.IN_EAR else current.leftPlacement,
                rightPlacement = if (reading.rightInEar) PodPlacement.IN_EAR else current.rightPlacement,
                lastUpdatedMs = bleNow
            )
        }
        notifyExternalSurfaces()
    }

    private fun handleAutoPauseTransition(
        prevLeft: PodPlacement,
        prevRight: PodPlacement,
        newLeft: PodPlacement,
        newRight: PodPlacement
    ) {
        if (!_state.value.autoPauseEnabled) return
        val audioManager = appContext.getSystemService(AudioManager::class.java) ?: return

        val podRemoved = (prevLeft == PodPlacement.IN_EAR && newLeft != PodPlacement.IN_EAR) ||
            (prevRight == PodPlacement.IN_EAR && newRight != PodPlacement.IN_EAR)
        val podInserted = (prevLeft != PodPlacement.IN_EAR && newLeft == PodPlacement.IN_EAR) ||
            (prevRight != PodPlacement.IN_EAR && newRight == PodPlacement.IN_EAR)

        if (podRemoved) {
            if (audioManager.isMusicActive) {
                dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PAUSE)
                pausedByUs = true
                appendLog("Автопауза: наушник вынут из уха")
            }
        } else if (podInserted && pausedByUs) {
            pausedByUs = false
            // Small delay lets Bluetooth A2DP audio focus settle before resuming playback
            scope.launch {
                delay(220)
                if (!audioManager.isMusicActive) {
                    dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY)
                    appendLog("Автовоспроизведение: наушник вставлен в ухо")
                }
            }
        }
    }

    private fun dispatchMediaKey(audioManager: AudioManager, keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private suspend fun playChimeLoop(channel: FindChannel, token: Long) {
        val am = appContext.getSystemService(AudioManager::class.java)
        val maxVol = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
        val currentVol = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
        if (am != null && savedMediaVolume == null) {
            savedMediaVolume = currentVol
        }

        val targetPlacement = when (channel) {
            FindChannel.LEFT -> _state.value.leftPlacement
            FindChannel.RIGHT -> _state.value.rightPlacement
            FindChannel.NONE -> PodPlacement.UNKNOWN
        }
        val targetIsInEar = targetPlacement == PodPlacement.IN_EAR
        val targetVol = if (targetIsInEar) {
            // Protect user's ears if the selected bud is currently worn
            currentVol.coerceAtMost((maxVol * 0.55f).toInt().coerceAtLeast(1))
        } else {
            maxVol
        }
        val startVol = if (targetIsInEar) {
            targetVol
        } else {
            currentVol.coerceAtLeast((maxVol * 0.45f).toInt().coerceAtLeast(1)).coerceAtMost(targetVol)
        }

        val sampleRate = 48000
        val beepDurationMs = 170
        val samplesPerBeep = sampleRate * beepDurationMs / 1000

        fun buildTone(freqHz: Double): ShortArray {
            val buf = ShortArray(samplesPerBeep * 2)
            for (i in 0 until samplesPerBeep) {
                val env = when {
                    i < 380 -> i / 380.0
                    i > samplesPerBeep - 380 -> (samplesPerBeep - i) / 380.0
                    else -> 1.0
                }
                val primary = sin(2.0 * PI * freqHz * i / sampleRate)
                val harmonic = 0.25 * sin(2.0 * PI * (freqHz * 1.5) * i / sampleRate)
                val sample = ((primary + harmonic) * 0.78 * Short.MAX_VALUE * env)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
                // Strict stereo interleaving: even = LEFT, odd = RIGHT
                buf[i * 2] = if (channel == FindChannel.LEFT) sample else 0
                buf[i * 2 + 1] = if (channel == FindChannel.RIGHT) sample else 0
            }
            return buf
        }

        val chirpLow = buildTone(3150.0)
        val chirpHigh = buildTone(3950.0)
        val silenceGap = ShortArray((sampleRate * 120 / 1000) * 2)

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        // Align buffer strictly to stereo frame boundary (4 bytes = 2 channels * 16-bit)
        val rawBufBytes = maxOf(minBuf, chirpLow.size * 4)
        val alignedBufBytes = rawBufBytes - (rawBufBytes % 4)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(alignedBufBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (!findActive || findToken != token) {
            runCatching { track.release() }
            return
        }
        activeFindTrack = track

        try {
            if (am != null && findActive && findToken == token) {
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, startVol, 0) }
            }
            // Also enforce hardware stereo panning at the AudioTrack level as a double guarantee
            val leftGain = if (channel == FindChannel.LEFT) 1.0f else 0.0f
            val rightGain = if (channel == FindChannel.RIGHT) 1.0f else 0.0f
            runCatching { track.setStereoVolume(leftGain, rightGain) }
            runCatching { track.flush() }
            track.play()
            var cycle = 0
            val rampCycles = 4
            while (findActive && findToken == token && findSoundJob?.isActive == true && _state.value.isConnected) {
                if (am != null && !targetIsInEar && cycle <= rampCycles && findActive && findToken == token) {
                    val fraction = cycle.toFloat() / rampCycles.toFloat()
                    val stepVol = (startVol + (targetVol - startVol) * fraction).toInt().coerceIn(startVol, maxVol)
                    runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, stepVol, 0) }
                }
                cycle++
                if (!findActive || findToken != token) break
                track.write(chirpLow, 0, chirpLow.size)
                if (!findActive || findToken != token) break
                track.write(silenceGap, 0, silenceGap.size)
                if (!findActive || findToken != token) break
                track.write(chirpHigh, 0, chirpHigh.size)
                delay(520)
            }
        } catch (_: Exception) {
        } finally {
            if (activeFindTrack === track) {
                activeFindTrack = null
            }
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
            val vol = savedMediaVolume
            if (vol != null && !findActive) {
                savedMediaVolume = null
                restoreVolumeReliably(vol)
            }
        }
    }

    private fun maybeShowPopup() {
        if (!_state.value.popupEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastPopupTimeMs < 30_000L) return
        lastPopupTimeMs = now
        launchFastPairPopup()
    }

    private fun launchFastPairPopup() {
        if (FastPairOverlayManager.canDrawOverlays(appContext)) {
            FastPairOverlayManager.show(appContext)
        } else {
            runCatching {
                val intent = Intent(appContext, PopupActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                appContext.startActivity(intent)
            }
        }
    }

    private fun notifyExternalSurfaces() {
        widgetRefreshJob?.cancel()
        widgetRefreshJob = scope.launch {
            delay(180)
            runCatching { AirPodsWidget.refreshAll(appContext) }
            runCatching { AirPodsTileService.requestListeningState(appContext) }
        }
    }

    private fun appendLog(message: String) {
        val entry = "[${timeFormat.format(Date())}] $message"
        _state.update { current ->
            current.copy(debugLogs = (listOf(entry) + current.debugLogs).take(30))
        }
    }

    @SuppressLint("MissingPermission")
    private fun findConnectedOrBondedAirPods(): BluetoothDevice? {
        val btManager = appContext.getSystemService(BluetoothManager::class.java) ?: return null
        val adapter: BluetoothAdapter = btManager.adapter ?: return null
        val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
        return bonded.firstOrNull { isAirPodsDevice(it) && isDeviceConnected(it) }
            ?: bonded.firstOrNull { isAirPodsDevice(it) }
    }

    @SuppressLint("MissingPermission")
    fun isAirPodsDevice(device: BluetoothDevice): Boolean {
        val name = runCatching { device.name }.getOrNull().orEmpty()
        if (name.contains("AirPods", ignoreCase = true)) return true
        val uuids = runCatching { device.uuids }.getOrNull().orEmpty()
        return uuids.any { it.uuid.toString().equals(AapProtocol.AAP_SERVICE_UUID, ignoreCase = true) }
    }

    @SuppressLint("MissingPermission")
    private fun isDeviceConnected(device: BluetoothDevice): Boolean {
        val hiddenConnected = runCatching {
            val method = BluetoothDevice::class.java.getMethod("isConnected")
            method.invoke(device) as? Boolean
        }.getOrNull()
        if (hiddenConnected != null) return hiddenConnected

        val btManager = appContext.getSystemService(BluetoothManager::class.java) ?: return false
        return btManager.getConnectionState(device, BluetoothProfile.GATT) == BluetoothProfile.STATE_CONNECTED
    }
}
