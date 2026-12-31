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
import android.media.AudioPlaybackConfiguration
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import com.pixelpods.app.PopupActivity
import com.pixelpods.app.protocol.AncDepth
import com.pixelpods.app.protocol.BudsState
import com.pixelpods.app.protocol.ConnectionSource
import com.pixelpods.app.protocol.EqPreset
import com.pixelpods.app.protocol.FindChannel
import com.pixelpods.app.protocol.GestureAction
import com.pixelpods.app.protocol.GestureConfig
import com.pixelpods.app.protocol.GestureSlot
import com.pixelpods.app.protocol.NoiseControlMode
import com.pixelpods.app.protocol.OnePlusBluetoothClient
import com.pixelpods.app.protocol.OnePlusEvent
import com.pixelpods.app.protocol.OnePlusProtocol
import com.pixelpods.app.protocol.PodPlacement
import com.pixelpods.app.protocol.SpatialAudioMode
import com.pixelpods.app.tile.BudsTileService
import com.pixelpods.app.ui.i18n.AppLanguage
import com.pixelpods.app.ui.overlay.FastPairOverlayManager
import com.pixelpods.app.widget.BudsWidget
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

object BudsRepository {
    private const val PREFS_NAME = "materialbuds_prefs"
    private const val KEY_AUTO_PAUSE = "auto_pause"
    private const val KEY_POPUP = "popup_enabled"
    private const val KEY_NOTIFICATION = "notification_enabled"
    private const val KEY_LAST_CASE_BATTERY = "last_case_battery"
    private const val KEY_LAST_LEFT_BATTERY = "last_left_battery"
    private const val KEY_LAST_RIGHT_BATTERY = "last_right_battery"
    private const val KEY_LAST_UPDATED_MS = "last_updated_ms"
    private const val KEY_LAST_DEVICE_NAME = "last_device_name"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_NOISE_MODE = "noise_mode"
    private const val KEY_ANC_DEPTH = "anc_depth"
    private const val KEY_DUAL_CONNECTION = "dual_connection"
    private const val KEY_HI_RES = "hi_res_enabled"
    private const val KEY_SPATIAL_MODE = "spatial_audio_mode"
    private const val KEY_EQ_PRESET = "eq_preset"
    private const val KEY_EQ_CUSTOM_BANDS = "eq_custom_bands"
    private const val KEY_BASSWAVE_ENABLED = "basswave_enabled"
    private const val KEY_BASSWAVE_LEVEL = "basswave_level"
    private const val KEY_GOLDEN_SOUND = "golden_sound_enabled"
    private const val KEY_GAME_MODE = "game_mode_enabled"
    private const val KEY_DEMO_MODE = "demo_mode_enabled"

    private const val MAX_DEBUG_LOGS = 120

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var appContext: Context
    private lateinit var prefs: SharedPreferences
    private var initialized = false

    private val _state = MutableStateFlow(BudsState())
    val state: StateFlow<BudsState> = _state.asStateFlow()

    private val _demoModeEnabled = MutableStateFlow(false)
    val demoModeEnabled: StateFlow<Boolean> = _demoModeEnabled.asStateFlow()

    private var btClient: OnePlusBluetoothClient? = null
    private var pausedByUs: Boolean = false
    private var lastPopupTimeMs: Long = 0L
    private var findSoundJob: Job? = null
    private var widgetRefreshJob: Job? = null
    private var playbackWatchJob: Job? = null

    @Volatile
    private var activeFindTrack: AudioTrack? = null
    @Volatile
    private var findActive: Boolean = false
    @Volatile
    private var findToken: Long = 0L
    @Volatile
    private var savedMediaVolume: Int? = null
    private var audioManagerRef: AudioManager? = null
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val savedCase = prefs.getInt(KEY_LAST_CASE_BATTERY, -1).takeIf { it in 0..100 }
        val savedLeft = prefs.getInt(KEY_LAST_LEFT_BATTERY, -1).takeIf { it in 0..100 }
        val savedRight = prefs.getInt(KEY_LAST_RIGHT_BATTERY, -1).takeIf { it in 0..100 }
        val savedUpdatedMs = prefs.getLong(KEY_LAST_UPDATED_MS, 0L)
        val savedName = prefs.getString(KEY_LAST_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
        val savedNoise = enumByNameOrDefault(prefs.getString(KEY_NOISE_MODE, null), NoiseControlMode.ANC)
        val savedAncDepth = enumByNameOrDefault(prefs.getString(KEY_ANC_DEPTH, null), AncDepth.AUTO)
        val savedSpatial = enumByNameOrDefault(prefs.getString(KEY_SPATIAL_MODE, null), SpatialAudioMode.OFF)
        val savedEqPreset = enumByNameOrDefault(prefs.getString(KEY_EQ_PRESET, null), EqPreset.BALANCED)
        val savedEqBands = parseEqBands(prefs.getString(KEY_EQ_CUSTOM_BANDS, null))
        val savedBassWaveEnabled = prefs.getBoolean(KEY_BASSWAVE_ENABLED, false)
        val savedBassWaveLevel = prefs.getInt(KEY_BASSWAVE_LEVEL, 2).coerceIn(EqPreset.BASSWAVE_MIN, EqPreset.BASSWAVE_MAX)
        val savedDemo = prefs.getBoolean(KEY_DEMO_MODE, false)

        _demoModeEnabled.value = savedDemo

        _state.update {
            it.copy(
                deviceName = savedName ?: BudsState.DEFAULT_DEVICE_NAME,
                modelName = BudsState.DEFAULT_DEVICE_NAME,
                leftBattery = savedLeft,
                rightBattery = savedRight,
                caseBattery = savedCase,
                lastUpdatedMs = savedUpdatedMs,
                noiseControlMode = savedNoise,
                ancDepth = savedAncDepth,
                dualConnectionEnabled = prefs.getBoolean(KEY_DUAL_CONNECTION, false),
                hiResEnabled = prefs.getBoolean(KEY_HI_RES, false),
                onePlus3dAudioEnabled = savedSpatial != SpatialAudioMode.OFF,
                spatialAudioMode = savedSpatial,
                eqPreset = savedEqPreset,
                customEqBands = savedEqBands,
                bassWaveEnabled = savedBassWaveEnabled,
                bassWaveLevel = savedBassWaveLevel,
                goldenSoundEnabled = prefs.getBoolean(KEY_GOLDEN_SOUND, false),
                gameModeEnabled = prefs.getBoolean(KEY_GAME_MODE, false),
                leftGestures = loadGestureConfig(isLeft = true),
                rightGestures = loadGestureConfig(isLeft = false),
                leftTouchHoldModes = loadTouchHoldModes(isLeft = true),
                rightTouchHoldModes = loadTouchHoldModes(isLeft = false),
                autoPauseEnabled = prefs.getBoolean(KEY_AUTO_PAUSE, true),
                popupEnabled = prefs.getBoolean(KEY_POPUP, true),
                notificationEnabled = prefs.getBoolean(KEY_NOTIFICATION, true),
                languageOverride = prefs.getString(KEY_APP_LANGUAGE, null),
                isDemoMode = savedDemo
            )
        }

        if (savedDemo) {
            applyDemoSnapshot()
        }

        btClient = OnePlusBluetoothClient(
            scope = scope,
            onConnected = { uuid, method ->
                _state.update {
                    it.copy(
                        isConnected = true,
                        connectionSource = ConnectionSource.SPP_RFCOMM,
                        protocolStatusText = "$method (${uuid.take(8)}…)",
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
                notifyExternalSurfaces()
                updateAudioPlaybackState()
            },
            onDisconnected = { reason ->
                val bonded = findConnectedOrBondedBuds()
                val btStillConnected = bonded?.let { isDeviceConnected(it) } == true
                _state.update { current ->
                    if (current.isDemoMode) return@update current
                    val nextConnected = btStillConnected
                    val nextSource = if (btStillConnected) ConnectionSource.ANDROID_METADATA else ConnectionSource.DISCONNECTED
                    if (!nextConnected) {
                        stopFindSound()
                        playbackWatchJob?.cancel()
                        playbackWatchJob = null
                    }
                    current.copy(
                        isConnected = nextConnected,
                        connectionSource = nextSource,
                        isAudioPlaying = if (nextConnected) current.isAudioPlaying else false,
                        leftCharging = if (nextConnected) current.leftCharging else false,
                        rightCharging = if (nextConnected) current.rightCharging else false,
                        caseCharging = if (nextConnected) current.caseCharging else false,
                        leftPlacement = if (nextConnected) current.leftPlacement else PodPlacement.UNKNOWN,
                        rightPlacement = if (nextConnected) current.rightPlacement else PodPlacement.UNKNOWN,
                        protocolStatusText = reason
                    )
                }
                notifyExternalSurfaces()
            },
            onSdpUuidsDiscovered = { uuids ->
                _state.update { it.copy(sdpUuids = uuids) }
            },
            onEvent = ::handleProtocolEvent,
            onLog = ::appendLog
        )

        initialized = true
    }

    fun currentDisplayState(): BudsState = _state.value

    fun setDemoModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_MODE, enabled).apply()
        _demoModeEnabled.value = enabled
        if (enabled) {
            applyDemoSnapshot()
            appendLog("Демо-режим OnePlus Buds 4 включён (локальное превью)")
        } else {
            stopFindSound()
            val savedCase = prefs.getInt(KEY_LAST_CASE_BATTERY, -1).takeIf { it in 0..100 }
            val savedLeft = prefs.getInt(KEY_LAST_LEFT_BATTERY, -1).takeIf { it in 0..100 }
            val savedRight = prefs.getInt(KEY_LAST_RIGHT_BATTERY, -1).takeIf { it in 0..100 }
            _state.update {
                it.copy(
                    isDemoMode = false,
                    isConnected = btClient?.isConnected == true,
                    connectionSource = if (btClient?.isConnected == true) ConnectionSource.SPP_RFCOMM else ConnectionSource.DISCONNECTED,
                    firmwareVersion = null,
                    connectedDevices = emptyList(),
                    leftBattery = savedLeft,
                    rightBattery = savedRight,
                    caseBattery = savedCase,
                    leftCharging = false,
                    rightCharging = false,
                    caseCharging = false,
                    leftPlacement = PodPlacement.UNKNOWN,
                    rightPlacement = PodPlacement.UNKNOWN,
                    protocolStatusText = if (btClient?.isConnected == true) "RFCOMM" else "Ожидание подключения"
                )
            }
            appendLog("Демо-режим выключен")
            ensureConnectedIfBonded()
        }
        notifyExternalSurfaces()
    }

    private fun applyDemoSnapshot() {
        _state.update { current ->
            current.copy(
                isDemoMode = true,
                isConnected = true,
                connectionSource = ConnectionSource.DEMO_PREVIEW,
                deviceAddress = "AA:BB:CC:13:81:05",
                modelName = BudsState.DEFAULT_DEVICE_NAME,
                firmwareVersion = BudsState.DEMO_FIRMWARE_VERSION,
                leftBattery = 92,
                rightBattery = 88,
                caseBattery = 65,
                leftCharging = false,
                rightCharging = false,
                caseCharging = true,
                leftPlacement = PodPlacement.IN_EAR,
                rightPlacement = PodPlacement.IN_EAR,
                connectedDevices = if (current.dualConnectionEnabled) {
                    listOf("Pixel 9 Pro", "Laptop")
                } else {
                    listOf("Pixel 9 Pro")
                },
                protocolStatusText = "Demo preview (локально)",
                lastUpdatedMs = System.currentTimeMillis()
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startMonitoring() {
        if (!initialized) return
        registerAudioPlaybackCallback()
        if (_state.value.isDemoMode) {
            appendLog("Запуск в демо-режиме OnePlus Buds 4")
            return
        }
        val buds = findConnectedOrBondedBuds()
        if (buds != null) {
            appendLog("Найдены наушники: ${buds.name ?: buds.address}")
            val savedName = prefs.getString(KEY_LAST_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
            val uuids = OnePlusBluetoothClient.listDeviceUuids(buds)
            _state.update {
                it.copy(
                    deviceName = savedName ?: buds.name ?: BudsState.DEFAULT_DEVICE_NAME,
                    deviceAddress = buds.address,
                    sdpUuids = uuids
                )
            }
            if (isDeviceConnected(buds)) {
                applyStandardBatteryFallback(buds)
                btClient?.connect(buds)
            } else {
                appendLog("OnePlus Buds 4 сопряжены, ожидание подключения")
            }
        } else {
            appendLog("Сопряжённые OnePlus Buds 4 не найдены")
        }
    }

    fun stopMonitoring() {
        unregisterAudioPlaybackCallback()
        btClient?.disconnect(notify = false)
        stopFindSound()
    }

    private fun registerAudioPlaybackCallback() {
        val am = appContext.getSystemService(AudioManager::class.java) ?: return
        if (playbackCallback == null) {
            val cb = object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
                    updateAudioPlaybackState(am)
                }
            }
            playbackCallback = cb
            audioManagerRef = am
            runCatching { am.registerAudioPlaybackCallback(cb, Handler(Looper.getMainLooper())) }
        }
        updateAudioPlaybackState(am)
    }

    private fun unregisterAudioPlaybackCallback() {
        playbackWatchJob?.cancel()
        playbackWatchJob = null
        val cb = playbackCallback ?: return
        val am = audioManagerRef
        playbackCallback = null
        audioManagerRef = null
        if (am != null) {
            runCatching { am.unregisterAudioPlaybackCallback(cb) }
        }
        _state.update { it.copy(isAudioPlaying = false) }
    }

    private fun setAudioPlaying(playing: Boolean, reason: String) {
        var changed = false
        _state.update {
            if (it.isAudioPlaying != playing) {
                changed = true
                it.copy(isAudioPlaying = playing)
            } else {
                it
            }
        }
        if (changed) {
            appendLog("Audio playing=$playing ($reason)")
        }
    }

    private fun stopPlaybackWatcherAndClear() {
        playbackWatchJob?.cancel()
        playbackWatchJob = null
        setAudioPlaying(false, "stop")
    }

    private fun updateAudioPlaybackState(
        am: AudioManager? = audioManagerRef ?: appContext.getSystemService(AudioManager::class.java)
    ) {
        if (findActive || !_state.value.isConnected) {
            stopPlaybackWatcherAndClear()
            return
        }
        val playing = runCatching { am?.isMusicActive == true }.getOrDefault(false)
        setAudioPlaying(playing, "immediate")

        playbackWatchJob?.cancel()
        playbackWatchJob = scope.launch {
            // AudioFlinger can keep isMusicActive=true briefly (~200-600 ms) after pause.
            for (waitMs in longArrayOf(350L, 550L)) {
                delay(waitMs)
                if (findActive || !_state.value.isConnected) {
                    setAudioPlaying(false, "guard")
                    return@launch
                }
                val nowPlaying = runCatching { am?.isMusicActive == true }.getOrDefault(false)
                setAudioPlaying(nowPlaying, "recheck_${waitMs}ms")
                if (!nowPlaying) return@launch
            }
            // While audio is actively playing, check once per second and exit as soon as it stops.
            while (_state.value.isAudioPlaying && _state.value.isConnected && !findActive) {
                delay(1000L)
                if (findActive || !_state.value.isConnected) {
                    setAudioPlaying(false, "poll_guard")
                    return@launch
                }
                val nowPlaying = runCatching { am?.isMusicActive == true }.getOrDefault(false)
                if (!nowPlaying) {
                    setAudioPlaying(false, "poll")
                    return@launch
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun onBluetoothDeviceConnected(device: BluetoothDevice) {
        if (!OnePlusBluetoothClient.isOnePlusBudsDevice(device)) return
        appendLog("Bluetooth подключён: ${device.name ?: device.address}")
        val savedName = prefs.getString(KEY_LAST_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }
        val uuids = OnePlusBluetoothClient.listDeviceUuids(device)
        _state.update {
            it.copy(
                deviceName = savedName ?: device.name ?: BudsState.DEFAULT_DEVICE_NAME,
                deviceAddress = device.address,
                sdpUuids = uuids,
                isConnected = true,
                connectionSource = if (it.isDemoMode) ConnectionSource.DEMO_PREVIEW else ConnectionSource.ANDROID_METADATA,
                lastUpdatedMs = System.currentTimeMillis()
            )
        }
        applyStandardBatteryFallback(device)
        updateAudioPlaybackState()
        btClient?.connect(device)
        maybeShowPopup()
        notifyExternalSurfaces()
    }

    @SuppressLint("MissingPermission")
    fun onBluetoothDeviceDisconnected(device: BluetoothDevice) {
        if (!OnePlusBluetoothClient.isOnePlusBudsDevice(device)) return
        appendLog("Bluetooth отключён: ${device.name ?: device.address}")
        btClient?.disconnect(notify = false)
        stopFindSound()
        stopPlaybackWatcherAndClear()
        pausedByUs = false
        if (_state.value.isDemoMode) return
        _state.update {
            it.copy(
                isConnected = false,
                connectionSource = ConnectionSource.DISCONNECTED,
                isAudioPlaying = false,
                firmwareVersion = null,
                connectedDevices = emptyList(),
                leftCharging = false,
                rightCharging = false,
                caseCharging = false,
                leftPlacement = PodPlacement.UNKNOWN,
                rightPlacement = PodPlacement.UNKNOWN,
                protocolStatusText = "Отключено"
            )
        }
        notifyExternalSurfaces()
    }

    @SuppressLint("MissingPermission")
    fun onBatteryLevelChanged(device: BluetoothDevice, batteryLevel: Int) {
        if (!OnePlusBluetoothClient.isOnePlusBudsDevice(device)) return
        if (batteryLevel !in 0..100) return
        appendLog("BT ACTION_BATTERY_LEVEL_CHANGED: $batteryLevel%")
        applyStandardBatteryFallback(device, broadcastLevel = batteryLevel)
    }

    @SuppressLint("MissingPermission")
    fun reconnectNow() {
        if (_state.value.isDemoMode) {
            applyDemoSnapshot()
            appendLog("Демо-состояние обновлено")
            notifyExternalSurfaces()
            return
        }
        val device = findConnectedOrBondedBuds()
        if (device != null) {
            appendLog("Переподключение к ${device.name ?: device.address}")
            applyStandardBatteryFallback(device)
            btClient?.connect(device, force = true)
        } else {
            appendLog("OnePlus Buds 4 не найдены среди сопряжённых устройств")
        }
    }

    fun disconnectDevice() {
        stopFindSound()
        stopPlaybackWatcherAndClear()
        if (_state.value.isDemoMode) {
            setDemoModeEnabled(false)
            return
        }
        btClient?.disconnect(notify = true)
        val device = findConnectedOrBondedBuds()
        if (device != null) {
            appendLog("RFCOMM отключён для ${device.name ?: device.address} (системное A2DP отключение выполняется в настройках Bluetooth)")
        }
        _state.update {
            it.copy(
                isConnected = false,
                connectionSource = ConnectionSource.DISCONNECTED,
                isAudioPlaying = false,
                connectedDevices = emptyList(),
                protocolStatusText = "Отключено пользователем"
            )
        }
        notifyExternalSurfaces()
    }

    @SuppressLint("MissingPermission")
    fun ensureConnectedIfBonded() {
        if (!initialized || _state.value.isDemoMode) return
        if (btClient?.isConnected == true) return
        val device = findConnectedOrBondedBuds() ?: return
        if (isDeviceConnected(device)) {
            applyStandardBatteryFallback(device)
            btClient?.connect(device)
        }
    }

    fun setNoiseControlMode(mode: NoiseControlMode) {
        prefs.edit().putString(KEY_NOISE_MODE, mode.name).apply()
        _state.update { it.copy(noiseControlMode = mode) }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetNoiseMode(mode, client.nextSeq()),
                    label = "setNoiseMode($mode)"
                )
            }
        }
    }

    fun setAncDepth(depth: AncDepth) {
        prefs.edit().putString(KEY_ANC_DEPTH, depth.name).apply()
        _state.update { it.copy(noiseControlMode = NoiseControlMode.ANC, ancDepth = depth) }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetAncDepth(depth, client.nextSeq()),
                    label = "setAncDepth($depth)"
                )
            }
        }
    }

    fun setDualConnectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DUAL_CONNECTION, enabled).apply()
        _state.update { current ->
            val updatedDevices = if (current.isDemoMode) {
                if (enabled) listOf("Pixel 9 Pro", "Laptop") else listOf("Pixel 9 Pro")
            } else {
                current.connectedDevices
            }
            current.copy(
                dualConnectionEnabled = enabled,
                connectedDevices = updatedDevices
            )
        }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetDualConnection(enabled, client.nextSeq()),
                    label = "setDualConnection($enabled)"
                )
            }
        }
    }

    fun setHiResEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HI_RES, enabled).apply()
        _state.update { it.copy(hiResEnabled = enabled) }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetHiRes(enabled, client.nextSeq()),
                    label = "setHiRes($enabled)"
                )
            }
        }
    }

    fun setSpatialAudioMode(mode: SpatialAudioMode) {
        val enabled = mode != SpatialAudioMode.OFF
        val editor = prefs.edit().putString(KEY_SPATIAL_MODE, mode.name)
        if (enabled && _state.value.hiResEnabled) {
            // HeyMelody automatically disables Hi-Res when enabling OnePlus 3D Audio
            editor.putBoolean(KEY_HI_RES, false)
        }
        editor.apply()
        _state.update {
            it.copy(
                onePlus3dAudioEnabled = enabled,
                spatialAudioMode = mode,
                hiResEnabled = if (enabled) false else it.hiResEnabled
            )
        }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSet3dAudio(enabled, mode, client.nextSeq()),
                    label = "set3dAudio($enabled, $mode)"
                )
                if (enabled) {
                    delay(40)
                    client.sendPacket(
                        bytes = OnePlusProtocol.encodeSetHiRes(false, client.nextSeq()),
                        label = "setHiRes(false_for_3d)"
                    )
                }
            }
        }
    }

    fun setEqPreset(preset: EqPreset) {
        prefs.edit().putString(KEY_EQ_PRESET, preset.name).apply()
        _state.update { it.copy(eqPreset = preset) }
        if (!_state.value.isDemoMode) {
            val bands = if (preset == EqPreset.CUSTOM) _state.value.customEqBands else preset.defaultBands
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetEq(preset, bands, client.nextSeq()),
                    label = "setEq($preset)"
                )
            }
        }
    }

    fun setCustomEqBand(index: Int, gainDb: Int) {
        val clamped = gainDb.coerceIn(EqPreset.MIN_DB, EqPreset.MAX_DB)
        val base = if (_state.value.eqPreset == EqPreset.CUSTOM) {
            _state.value.customEqBands
        } else {
            _state.value.eqPreset.defaultBands
        }
        if (index !in base.indices) return
        val updated = base.toMutableList().apply { set(index, clamped) }
        prefs.edit()
            .putString(KEY_EQ_PRESET, EqPreset.CUSTOM.name)
            .putString(KEY_EQ_CUSTOM_BANDS, updated.joinToString(","))
            .apply()
        _state.update {
            it.copy(
                eqPreset = EqPreset.CUSTOM,
                customEqBands = updated
            )
        }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetCustomEq(updated, isNew = false, seq = client.nextSeq()),
                    label = "setCustomEq($updated)"
                )
            }
        }
    }

    fun setBassWaveEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BASSWAVE_ENABLED, enabled).apply()
        _state.update { it.copy(bassWaveEnabled = enabled) }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetBassWaveEnabled(enabled, client.nextSeq()),
                    label = "setBassWaveEnabled($enabled)"
                )
            }
        }
    }

    fun setBassWaveLevel(level: Int) {
        val clamped = level.coerceIn(EqPreset.BASSWAVE_MIN, EqPreset.BASSWAVE_MAX)
        prefs.edit().putInt(KEY_BASSWAVE_LEVEL, clamped).apply()
        _state.update { it.copy(bassWaveLevel = clamped) }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetBassWaveLevel(clamped, client.nextSeq()),
                    label = "setBassWaveLevel($clamped)"
                )
            }
        }
    }

    fun resetCustomEq() {
        val zeros = EqPreset.BALANCED.defaultBands
        prefs.edit()
            .putString(KEY_EQ_PRESET, EqPreset.BALANCED.name)
            .putString(KEY_EQ_CUSTOM_BANDS, zeros.joinToString(","))
            .apply()
        _state.update {
            it.copy(
                eqPreset = EqPreset.BALANCED,
                customEqBands = zeros
            )
        }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetEq(EqPreset.BALANCED, zeros, client.nextSeq()),
                    label = "setEq(BALANCED)"
                )
            }
        }
    }

    fun setGoldenSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GOLDEN_SOUND, enabled).apply()
        _state.update { it.copy(goldenSoundEnabled = enabled) }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetGoldenSound(enabled, client.nextSeq()),
                    label = "setGoldenSound($enabled)"
                )
            }
        }
    }

    fun setGameModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GAME_MODE, enabled).apply()
        _state.update { it.copy(gameModeEnabled = enabled) }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetGameMode(enabled, client.nextSeq()),
                    label = "setGameMode($enabled)"
                )
            }
        }
    }

    fun setTouchHoldModes(isLeft: Boolean, modes: Set<NoiseControlMode>) {
        if (modes.size < 2) return
        // Confirmed in HeyMelody: OnePlus Buds 4 uses a single global Touch & Hold cycle mask for both earbuds
        saveTouchHoldModes(isLeft = true, modes = modes)
        saveTouchHoldModes(isLeft = false, modes = modes)
        _state.update {
            it.copy(
                leftTouchHoldModes = modes,
                rightTouchHoldModes = modes
            )
        }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetTouchHoldModes(isLeft, modes, client.nextSeq()),
                    label = "setTouchHoldModes($modes)"
                )
            }
        }
    }

    fun setGestureAction(isLeft: Boolean, slot: GestureSlot, action: GestureAction) {
        saveGestureAction(isLeft, slot, action)
        _state.update { current ->
            if (isLeft) {
                current.copy(leftGestures = current.leftGestures.withAction(slot, action))
            } else {
                current.copy(rightGestures = current.rightGestures.withAction(slot, action))
            }
        }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetGesture(isLeft, slot, action, client.nextSeq()),
                    label = "setGesture(${if (isLeft) "L" else "R"}, $slot, $action)"
                )
            }
        }
    }

    fun renameBuds(newName: String) {
        val trimmed = newName.trim().take(BudsState.MAX_DEVICE_NAME_LENGTH)
        if (trimmed.isEmpty()) return
        prefs.edit().putString(KEY_LAST_DEVICE_NAME, trimmed).apply()
        _state.update { it.copy(deviceName = trimmed) }
        notifyExternalSurfaces()
    }

    fun setAutoPauseEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PAUSE, enabled).apply()
        _state.update { it.copy(autoPauseEnabled = enabled) }
        if (!_state.value.isDemoMode) {
            scope.launch {
                val client = btClient ?: return@launch
                client.sendPacket(
                    bytes = OnePlusProtocol.encodeSetAutoPause(enabled, client.nextSeq()),
                    label = "setAutoPause($enabled)"
                )
            }
        }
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

    fun toggleFindSound(channel: FindChannel) {
        if (_state.value.findChannel == channel) {
            stopFindSound()
            return
        }
        stopFindSound()
        if (channel == FindChannel.NONE) return
        if (!_state.value.isConnected) {
            appendLog("Поиск отменён: наушники не подключены")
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
        _state.update { it.copy(findChannel = channel, isAudioPlaying = false) }
        val token = System.nanoTime()
        findToken = token
        findSoundJob = scope.launch(Dispatchers.IO) {
            playChimeLoop(channel, token)
        }
    }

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
        updateAudioPlaybackState()
    }

    fun showFastPairNow() {
        launchFastPairPopup()
    }

    private fun handleProtocolEvent(event: OnePlusEvent) {
        val now = System.currentTimeMillis()
        when (event) {
            is OnePlusEvent.BatteryUpdate -> {
                val editor = prefs.edit().putLong(KEY_LAST_UPDATED_MS, now)
                event.caseLevel?.let { editor.putInt(KEY_LAST_CASE_BATTERY, it) }
                event.leftLevel?.let { editor.putInt(KEY_LAST_LEFT_BATTERY, it) }
                event.rightLevel?.let { editor.putInt(KEY_LAST_RIGHT_BATTERY, it) }
                editor.apply()
                _state.update { current ->
                    current.copy(
                        leftBattery = event.leftLevel ?: current.leftBattery,
                        rightBattery = event.rightLevel ?: current.rightBattery,
                        caseBattery = event.caseLevel ?: current.caseBattery,
                        leftCharging = event.leftCharging ?: current.leftCharging,
                        rightCharging = event.rightCharging ?: current.rightCharging,
                        caseCharging = event.caseCharging ?: current.caseCharging,
                        lastUpdatedMs = now
                    )
                }
                notifyExternalSurfaces()
            }

            is OnePlusEvent.EarDetectionUpdate -> {
                val prev = _state.value
                _state.update {
                    it.copy(
                        leftPlacement = event.leftPlacement,
                        rightPlacement = event.rightPlacement,
                        lastUpdatedMs = now
                    )
                }
                handleAutoPauseTransition(
                    prevLeft = prev.leftPlacement,
                    prevRight = prev.rightPlacement,
                    newLeft = event.leftPlacement,
                    newRight = event.rightPlacement
                )
                val activeChannel = _state.value.findChannel
                if ((activeChannel == FindChannel.LEFT && event.leftPlacement == PodPlacement.IN_CASE) ||
                    (activeChannel == FindChannel.RIGHT && event.rightPlacement == PodPlacement.IN_CASE)
                ) {
                    stopFindSound()
                }
                notifyExternalSurfaces()
            }

            is OnePlusEvent.NoiseModeUpdate -> {
                val editor = prefs.edit().putString(KEY_NOISE_MODE, event.mode.name)
                event.ancDepth?.let { editor.putString(KEY_ANC_DEPTH, it.name) }
                editor.apply()
                _state.update {
                    it.copy(
                        noiseControlMode = event.mode,
                        ancDepth = event.ancDepth ?: it.ancDepth,
                        lastUpdatedMs = now
                    )
                }
            }

            is OnePlusEvent.ConnectedDevicesUpdate -> {
                _state.update {
                    it.copy(
                        connectedDevices = event.devices,
                        lastUpdatedMs = now
                    )
                }
            }

            is OnePlusEvent.GameModeUpdate -> {
                prefs.edit().putBoolean(KEY_GAME_MODE, event.enabled).apply()
                _state.update { it.copy(gameModeEnabled = event.enabled, lastUpdatedMs = now) }
            }

            is OnePlusEvent.HiResUpdate -> {
                prefs.edit().putBoolean(KEY_HI_RES, event.enabled).apply()
                _state.update { it.copy(hiResEnabled = event.enabled, lastUpdatedMs = now) }
            }

            is OnePlusEvent.SpatialAudioUpdate -> {
                prefs.edit().putString(KEY_SPATIAL_MODE, event.mode.name).apply()
                _state.update {
                    it.copy(
                        onePlus3dAudioEnabled = event.enabled,
                        spatialAudioMode = event.mode,
                        lastUpdatedMs = now
                    )
                }
            }

            is OnePlusEvent.EqUpdate -> {
                val editor = prefs.edit().putString(KEY_EQ_PRESET, event.preset.name)
                event.customBands?.let { editor.putString(KEY_EQ_CUSTOM_BANDS, it.joinToString(",")) }
                editor.apply()
                _state.update {
                    it.copy(
                        eqPreset = event.preset,
                        customEqBands = event.customBands ?: it.customEqBands,
                        lastUpdatedMs = now
                    )
                }
            }

            is OnePlusEvent.BassWaveEnableUpdate -> {
                prefs.edit().putBoolean(KEY_BASSWAVE_ENABLED, event.enabled).apply()
                _state.update { it.copy(bassWaveEnabled = event.enabled, lastUpdatedMs = now) }
            }

            is OnePlusEvent.BassWaveLevelUpdate -> {
                prefs.edit().putInt(KEY_BASSWAVE_LEVEL, event.level).apply()
                _state.update { it.copy(bassWaveLevel = event.level, lastUpdatedMs = now) }
            }

            is OnePlusEvent.AutoPauseUpdate -> {
                prefs.edit().putBoolean(KEY_AUTO_PAUSE, event.enabled).apply()
                _state.update { it.copy(autoPauseEnabled = event.enabled, lastUpdatedMs = now) }
            }

            is OnePlusEvent.GoldenSoundUpdate -> {
                prefs.edit().putBoolean(KEY_GOLDEN_SOUND, event.enabled).apply()
                _state.update { it.copy(goldenSoundEnabled = event.enabled, lastUpdatedMs = now) }
            }

            is OnePlusEvent.DualConnectionUpdate -> {
                prefs.edit().putBoolean(KEY_DUAL_CONNECTION, event.enabled).apply()
                _state.update {
                    it.copy(
                        dualConnectionEnabled = event.enabled,
                        connectedDevices = if (event.connectedDevices.isNotEmpty()) {
                            event.connectedDevices
                        } else {
                            it.connectedDevices
                        },
                        lastUpdatedMs = now
                    )
                }
            }

            is OnePlusEvent.GestureUpdate -> {
                saveGestureAction(event.isLeft, event.slot, event.action)
                _state.update { current ->
                    if (event.isLeft) {
                        current.copy(leftGestures = current.leftGestures.withAction(event.slot, event.action))
                    } else {
                        current.copy(rightGestures = current.rightGestures.withAction(event.slot, event.action))
                    }
                }
            }

            is OnePlusEvent.TouchHoldModesUpdate -> {
                if (event.modes.size >= 2) {
                    saveTouchHoldModes(isLeft = true, modes = event.modes)
                    saveTouchHoldModes(isLeft = false, modes = event.modes)
                    _state.update {
                        it.copy(
                            leftTouchHoldModes = event.modes,
                            rightTouchHoldModes = event.modes,
                            lastUpdatedMs = now
                        )
                    }
                }
            }

            is OnePlusEvent.FirmwareUpdate -> {
                _state.update { it.copy(firmwareVersion = event.version, lastUpdatedMs = now) }
            }

            is OnePlusEvent.HeartbeatPing,
            is OnePlusEvent.UnknownPacket -> Unit
        }
    }

    private fun applyStandardBatteryFallback(device: BluetoothDevice, broadcastLevel: Int? = null) {
        if (_state.value.isDemoMode) return
        val reading = OnePlusBluetoothClient.readStandardBattery(device)
        val overall = broadcastLevel ?: reading.overallBattery
        val left = reading.leftBattery ?: overall
        val right = reading.rightBattery ?: overall
        val caseLvl = reading.caseBattery

        if (left == null && right == null && caseLvl == null) return

        val now = System.currentTimeMillis()
        val editor = prefs.edit().putLong(KEY_LAST_UPDATED_MS, now)
        left?.let { editor.putInt(KEY_LAST_LEFT_BATTERY, it) }
        right?.let { editor.putInt(KEY_LAST_RIGHT_BATTERY, it) }
        caseLvl?.let { editor.putInt(KEY_LAST_CASE_BATTERY, it) }
        editor.apply()

        _state.update { current ->
            val nextSource = if (current.connectionSource == ConnectionSource.SPP_RFCOMM) {
                ConnectionSource.SPP_RFCOMM
            } else {
                ConnectionSource.ANDROID_METADATA
            }
            current.copy(
                isConnected = true,
                connectionSource = nextSource,
                leftBattery = left ?: current.leftBattery,
                rightBattery = right ?: current.rightBattery,
                caseBattery = caseLvl ?: current.caseBattery,
                leftCharging = reading.leftCharging ?: current.leftCharging,
                rightCharging = reading.rightCharging ?: current.rightCharging,
                caseCharging = reading.caseCharging ?: current.caseCharging,
                protocolStatusText = if (current.connectionSource == ConnectionSource.SPP_RFCOMM) {
                    current.protocolStatusText
                } else {
                    "Android BT metadata (fallback)"
                },
                lastUpdatedMs = now
            )
        }
        appendLog(
            "BT fallback battery: L=${left ?: "-"}% R=${right ?: "-"}% C=${caseLvl ?: "-"}%"
        )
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

    private fun restoreVolumeReliably(targetVol: Int) {
        val am = appContext.getSystemService(AudioManager::class.java) ?: return
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0) }
        scope.launch {
            delay(260)
            if (!findActive) {
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0) }
            }
        }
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
            // Stereo L/R isolation is already strictly enforced by interleaved samples in buildTone().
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
            runCatching { BudsWidget.refreshAll(appContext) }
            runCatching { BudsTileService.requestListeningState(appContext) }
        }
    }

    private fun appendLog(message: String) {
        val entry = "[${timeFormat.format(Date())}] $message"
        _state.update { current ->
            current.copy(debugLogs = (listOf(entry) + current.debugLogs).take(MAX_DEBUG_LOGS))
        }
    }

    private fun touchHoldPrefKey(isLeft: Boolean): String =
        "touch_hold_modes_${if (isLeft) "l" else "r"}"

    private fun saveTouchHoldModes(isLeft: Boolean, modes: Set<NoiseControlMode>) {
        prefs.edit().putString(touchHoldPrefKey(isLeft), modes.joinToString(",") { it.name }).apply()
    }

    private fun loadTouchHoldModes(isLeft: Boolean): Set<NoiseControlMode> {
        val raw = prefs.getString(touchHoldPrefKey(isLeft), null) ?: return GestureConfig.DEFAULT_TOUCH_HOLD_MODES
        val parsed = raw.split(",")
            .mapNotNull { token -> runCatching { NoiseControlMode.valueOf(token.trim()) }.getOrNull() }
            .toSet()
        return if (parsed.size >= 2) parsed else GestureConfig.DEFAULT_TOUCH_HOLD_MODES
    }

    private fun gesturePrefKey(isLeft: Boolean, slot: GestureSlot): String =
        "gesture_${if (isLeft) "l" else "r"}_${slot.name.lowercase(Locale.ROOT)}"

    private fun saveGestureAction(isLeft: Boolean, slot: GestureSlot, action: GestureAction) {
        prefs.edit().putString(gesturePrefKey(isLeft, slot), action.name).apply()
    }

    private fun loadGestureConfig(isLeft: Boolean): GestureConfig {
        val base = if (isLeft) GestureConfig.defaultLeft() else GestureConfig.defaultRight()
        var config = base
        for (slot in GestureSlot.entries) {
            val saved = prefs.getString(gesturePrefKey(isLeft, slot), null)
            if (saved != null) {
                val action = runCatching { GestureAction.valueOf(saved) }.getOrNull()
                if (action != null) {
                    config = config.withAction(slot, action)
                }
            }
        }
        return config
    }

    private fun parseEqBands(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return EqPreset.BALANCED.defaultBands
        val parsed = raw.split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(EqPreset.MIN_DB, EqPreset.MAX_DB) }
        return if (parsed.size == EqPreset.BAND_LABELS.size) parsed else EqPreset.BALANCED.defaultBands
    }

    private inline fun <reified T : Enum<T>> enumByNameOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    @SuppressLint("MissingPermission")
    private fun findConnectedOrBondedBuds(): BluetoothDevice? {
        val btManager = appContext.getSystemService(BluetoothManager::class.java) ?: return null
        val adapter: BluetoothAdapter = btManager.adapter ?: return null
        val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
        return bonded.firstOrNull { OnePlusBluetoothClient.isOnePlusBudsDevice(it) && isDeviceConnected(it) }
            ?: bonded.firstOrNull { OnePlusBluetoothClient.isOnePlusBudsDevice(it) }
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

    fun isOnePlusBudsDevice(device: BluetoothDevice): Boolean =
        OnePlusBluetoothClient.isOnePlusBudsDevice(device)
}
