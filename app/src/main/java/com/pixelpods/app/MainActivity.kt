package com.pixelpods.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixelpods.app.data.BudsRepository
import com.pixelpods.app.service.BudsService
import com.pixelpods.app.ui.MainScreen
import com.pixelpods.app.ui.i18n.LocalAppStrings
import com.pixelpods.app.ui.i18n.resolveStrings
import com.pixelpods.app.ui.theme.PixelPodsTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        BudsRepository.init(this)

        setContent {
            PixelPodsTheme {
                val state by BudsRepository.state.collectAsStateWithLifecycle()
                var hasPermissions by remember { mutableStateOf(checkBluetoothPermissions()) }
                var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(this)) }
                var ignoringBatteryOpt by remember { mutableStateOf(isIgnoringBatteryOptimizations()) }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasPermissions = checkBluetoothPermissions()
                            hasOverlay = Settings.canDrawOverlays(this@MainActivity)
                            ignoringBatteryOpt = isIgnoringBatteryOptimizations()
                            if (hasPermissions) {
                                BudsRepository.ensureConnectedIfBonded()
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    hasPermissions = checkBluetoothPermissions()
                    if (hasPermissions) {
                        BudsService.start(this)
                    }
                }

                LaunchedEffect(hasPermissions) {
                    if (hasPermissions) {
                        BudsService.start(this@MainActivity)
                    } else {
                        permissionLauncher.launch(requiredPermissions())
                    }
                }

                val appStrings = remember(state.languageOverride) { resolveStrings(state.languageOverride) }
                CompositionLocalProvider(LocalAppStrings provides appStrings) {
                    MainScreen(
                        state = state,
                        hasBluetoothPermissions = hasPermissions,
                        hasOverlayPermission = hasOverlay,
                        ignoringBatteryOptimizations = ignoringBatteryOpt,
                        onRequestPermissions = { permissionLauncher.launch(requiredPermissions()) },
                        onRequestOverlayPermission = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        },
                        onRequestBatteryOptimization = {
                            runCatching {
                                startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:$packageName")
                                    )
                                )
                            }.onFailure {
                                runCatching {
                                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                }
                            }
                        },
                        onReconnect = { BudsRepository.reconnectNow() },
                        onDisconnect = { BudsRepository.disconnectDevice() },
                        onNoiseControlModeChange = { BudsRepository.setNoiseControlMode(it) },
                        onAncDepthChange = { BudsRepository.setAncDepth(it) },
                        onDualConnectionChange = { BudsRepository.setDualConnectionEnabled(it) },
                        onHiResChange = { BudsRepository.setHiResEnabled(it) },
                        onSpatialAudioModeChange = { BudsRepository.setSpatialAudioMode(it) },
                        onEqPresetChange = { BudsRepository.setEqPreset(it) },
                        onCustomEqBandChange = { index, gain -> BudsRepository.setCustomEqBand(index, gain) },
                        onBassWaveEnabledChange = { BudsRepository.setBassWaveEnabled(it) },
                        onBassWaveLevelChange = { BudsRepository.setBassWaveLevel(it) },
                        onResetEq = { BudsRepository.resetCustomEq() },
                        onGoldenSoundChange = { BudsRepository.setGoldenSoundEnabled(it) },
                        onGameModeChange = { BudsRepository.setGameModeEnabled(it) },
                        onGestureActionChange = { isLeft, slot, action ->
                            BudsRepository.setGestureAction(isLeft, slot, action)
                        },
                        onTouchHoldModesChange = { isLeft, modes ->
                            BudsRepository.setTouchHoldModes(isLeft, modes)
                        },
                        onAutoPauseChange = { BudsRepository.setAutoPauseEnabled(it) },
                        onPopupEnabledChange = { BudsRepository.setPopupEnabled(it) },
                        onNotificationEnabledChange = { BudsRepository.setNotificationEnabled(it) },
                        onShowPopupPreview = { BudsRepository.showFastPairNow() },
                        onFindChannelToggle = { BudsRepository.toggleFindSound(it) },
                        onRename = { BudsRepository.renameBuds(it) },
                        onDemoModeChange = { BudsRepository.setDemoModeEnabled(it) },
                        onLanguageChange = { BudsRepository.setAppLanguage(it) }
                    )
                }
            }
        }
    }

    private fun requiredPermissions(): Array<String> = buildList {
        add(Manifest.permission.BLUETOOTH_CONNECT)
        add(Manifest.permission.BLUETOOTH_SCAN)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun checkBluetoothPermissions(): Boolean {
        val connect = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
        val scan = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.BLUETOOTH_SCAN
        ) == PackageManager.PERMISSION_GRANTED
        return connect && scan
    }
}
