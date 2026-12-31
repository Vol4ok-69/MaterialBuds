package com.pixelpods.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixelpods.app.protocol.AncDepth
import com.pixelpods.app.protocol.BudsState
import com.pixelpods.app.protocol.ConnectionSource
import com.pixelpods.app.protocol.EqPreset
import com.pixelpods.app.protocol.FindChannel
import com.pixelpods.app.protocol.GestureAction
import com.pixelpods.app.protocol.GestureSlot
import com.pixelpods.app.protocol.NoiseControlMode
import com.pixelpods.app.protocol.PodPlacement
import com.pixelpods.app.protocol.SpatialAudioMode
import com.pixelpods.app.ui.components.BudIcon
import com.pixelpods.app.ui.components.BudsCaseIcon
import com.pixelpods.app.ui.components.SnowfallBackground
import com.pixelpods.app.ui.components.isNewYearSeason
import com.pixelpods.app.ui.components.rememberBudsHaptics
import com.pixelpods.app.ui.i18n.AppLanguage
import com.pixelpods.app.ui.i18n.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class MainTab {
    DEVICE,
    CONTROLS
}

private fun groupedShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(
        topStart = 24.dp, topEnd = 24.dp,
        bottomStart = 6.dp, bottomEnd = 6.dp
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = 6.dp, topEnd = 6.dp,
        bottomStart = 24.dp, bottomEnd = 24.dp
    )
    else -> RoundedCornerShape(6.dp)
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun MainScreen(
    state: BudsState,
    hasBluetoothPermissions: Boolean,
    hasOverlayPermission: Boolean,
    ignoringBatteryOptimizations: Boolean,
    onRequestPermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onNoiseControlModeChange: (NoiseControlMode) -> Unit,
    onAncDepthChange: (AncDepth) -> Unit,
    onDualConnectionChange: (Boolean) -> Unit,
    onHiResChange: (Boolean) -> Unit,
    onSpatialAudioModeChange: (SpatialAudioMode) -> Unit,
    onEqPresetChange: (EqPreset) -> Unit,
    onCustomEqBandChange: (Int, Int) -> Unit,
    onBassWaveEnabledChange: (Boolean) -> Unit,
    onBassWaveLevelChange: (Int) -> Unit,
    onResetEq: () -> Unit,
    onGoldenSoundChange: (Boolean) -> Unit,
    onGameModeChange: (Boolean) -> Unit,
    onGestureActionChange: (Boolean, GestureSlot, GestureAction) -> Unit,
    onTouchHoldModesChange: (Boolean, Set<NoiseControlMode>) -> Unit,
    onAutoPauseChange: (Boolean) -> Unit,
    onPopupEnabledChange: (Boolean) -> Unit,
    onNotificationEnabledChange: (Boolean) -> Unit,
    onShowPopupPreview: () -> Unit,
    onFindChannelToggle: (FindChannel) -> Unit,
    onRename: (String) -> Unit,
    onDemoModeChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val festiveMode = remember { isNewYearSeason() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var selectedTab by remember { mutableStateOf(MainTab.DEVICE) }
    var selectedGestureIsLeft by remember { mutableStateOf(true) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showConsoleSheet by remember { mutableStateOf(false) }
    var showDualConnectionSheet by remember { mutableStateOf(false) }
    var showSpatialAudioSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var editingGestureSlot by remember { mutableStateOf<GestureSlot?>(null) }
    var showTouchHoldSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        topBar = {
            val isCollapsed = scrollBehavior.state.collapsedFraction > 0.5f
            LargeTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCollapsed) 2.dp else 6.dp)
                    ) {
                        Text(
                            text = if (selectedTab == MainTab.DEVICE) state.deviceName else s.tabControls,
                            style = if (isCollapsed) {
                                MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp)
                            } else {
                                MaterialTheme.typography.headlineLarge
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isCollapsed && festiveMode && selectedTab == MainTab.DEVICE) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (!isCollapsed && selectedTab == MainTab.DEVICE) {
                            IconButton(
                                onClick = {
                                    haptics.click()
                                    showRenameDialog = true
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = s.renameCd,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                },
                actions = {
                    ConnectionStatusPill(
                        isConnected = state.isConnected,
                        isDemoMode = state.isDemoMode,
                        onLongClick = { showConsoleSheet = true }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledTonalIconButton(
                        onClick = {
                            haptics.click()
                            onReconnect()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = s.refreshCd,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                NavigationBarItem(
                    selected = selectedTab == MainTab.DEVICE,
                    onClick = {
                        if (selectedTab != MainTab.DEVICE) haptics.segmentTick()
                        selectedTab = MainTab.DEVICE
                    },
                    icon = { Icon(Icons.Rounded.Headphones, contentDescription = s.tabDevice) },
                    label = { Text(s.tabDevice) }
                )
                NavigationBarItem(
                    selected = selectedTab == MainTab.CONTROLS,
                    onClick = {
                        if (selectedTab != MainTab.CONTROLS) haptics.segmentTick()
                        selectedTab = MainTab.CONTROLS
                    },
                    icon = { Icon(Icons.Rounded.TouchApp, contentDescription = s.tabControls) },
                    label = { Text(s.tabControls) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (festiveMode) {
                SnowfallBackground(modifier = Modifier.fillMaxSize())
            }

            Crossfade(
                targetState = selectedTab,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "mainTabCrossfade"
            ) { tab ->
                when (tab) {
                    MainTab.DEVICE -> DeviceTabContent(
                        state = state,
                        hasBluetoothPermissions = hasBluetoothPermissions,
                        hasOverlayPermission = hasOverlayPermission,
                        ignoringBatteryOptimizations = ignoringBatteryOptimizations,
                        onRequestPermissions = onRequestPermissions,
                        onRequestOverlayPermission = onRequestOverlayPermission,
                        onRequestBatteryOptimization = onRequestBatteryOptimization,
                        onNoiseControlModeChange = onNoiseControlModeChange,
                        onAncDepthChange = onAncDepthChange,
                        onOpenDualConnection = { showDualConnectionSheet = true },
                        onHiResChange = onHiResChange,
                        onOpenSpatialAudio = { showSpatialAudioSheet = true },
                        onOpenEq = { showEqSheet = true },
                        onGoldenSoundChange = onGoldenSoundChange,
                        onGameModeChange = onGameModeChange,
                        onFindChannelToggle = onFindChannelToggle,
                        onAutoPauseChange = onAutoPauseChange,
                        onPopupEnabledChange = onPopupEnabledChange,
                        onShowPopupPreview = onShowPopupPreview,
                        onNotificationEnabledChange = onNotificationEnabledChange,
                        onDisconnect = onDisconnect
                    )

                    MainTab.CONTROLS -> ControlsTabContent(
                        state = state,
                        isLeftSelected = selectedGestureIsLeft,
                        onSideChange = { selectedGestureIsLeft = it },
                        onSlotClick = { slot ->
                            if (slot == GestureSlot.TOUCH_AND_HOLD) {
                                showTouchHoldSheet = true
                            } else {
                                editingGestureSlot = slot
                            }
                        }
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        RenameBudsDialog(
            currentName = state.deviceName,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                onRename(newName)
                showRenameDialog = false
            }
        )
    }

    if (showConsoleSheet) {
        DeveloperConsoleSheet(
            state = state,
            onDemoModeChange = onDemoModeChange,
            onLanguageChange = onLanguageChange,
            onReconnect = onReconnect,
            onDismiss = { showConsoleSheet = false }
        )
    }

    if (showDualConnectionSheet) {
        DualConnectionSheet(
            state = state,
            onEnabledChange = onDualConnectionChange,
            onDismiss = { showDualConnectionSheet = false }
        )
    }

    if (showSpatialAudioSheet) {
        SpatialAudioSheet(
            selectedMode = state.spatialAudioMode,
            onSelectMode = {
                onSpatialAudioModeChange(it)
            },
            onDismiss = { showSpatialAudioSheet = false }
        )
    }

    if (showEqSheet) {
        EqualizerSheet(
            preset = state.eqPreset,
            bands = state.activeEqBands,
            bassWaveEnabled = state.bassWaveEnabled,
            bassWaveLevel = state.bassWaveLevel,
            onPresetChange = onEqPresetChange,
            onBandChange = onCustomEqBandChange,
            onBassWaveEnabledChange = onBassWaveEnabledChange,
            onBassWaveLevelChange = onBassWaveLevelChange,
            onReset = onResetEq,
            onDismiss = { showEqSheet = false }
        )
    }

    editingGestureSlot?.let { slot ->
        val config = if (selectedGestureIsLeft) state.leftGestures else state.rightGestures
        GestureActionSheet(
            isLeft = selectedGestureIsLeft,
            slot = slot,
            selectedAction = config.actionFor(slot),
            onSelectAction = { action ->
                onGestureActionChange(selectedGestureIsLeft, slot, action)
                editingGestureSlot = null
            },
            onDismiss = { editingGestureSlot = null }
        )
    }

    if (showTouchHoldSheet) {
        val currentModes = if (selectedGestureIsLeft) state.leftTouchHoldModes else state.rightTouchHoldModes
        TouchHoldModesSheet(
            isLeft = selectedGestureIsLeft,
            initialModes = currentModes,
            onConfirm = { modes ->
                onTouchHoldModesChange(selectedGestureIsLeft, modes)
                showTouchHoldSheet = false
            },
            onDismiss = { showTouchHoldSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeviceTabContent(
    state: BudsState,
    hasBluetoothPermissions: Boolean,
    hasOverlayPermission: Boolean,
    ignoringBatteryOptimizations: Boolean,
    onRequestPermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onNoiseControlModeChange: (NoiseControlMode) -> Unit,
    onAncDepthChange: (AncDepth) -> Unit,
    onOpenDualConnection: () -> Unit,
    onHiResChange: (Boolean) -> Unit,
    onOpenSpatialAudio: () -> Unit,
    onOpenEq: () -> Unit,
    onGoldenSoundChange: (Boolean) -> Unit,
    onGameModeChange: (Boolean) -> Unit,
    onFindChannelToggle: (FindChannel) -> Unit,
    onAutoPauseChange: (Boolean) -> Unit,
    onPopupEnabledChange: (Boolean) -> Unit,
    onShowPopupPreview: () -> Unit,
    onNotificationEnabledChange: (Boolean) -> Unit,
    onDisconnect: () -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (!hasBluetoothPermissions) {
            item {
                PermissionCard(
                    icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                    title = s.permBtTitle,
                    description = s.permBtDesc,
                    buttonText = s.permBtButton,
                    onClick = onRequestPermissions
                )
            }
        }

        if (hasBluetoothPermissions && state.popupEnabled && !hasOverlayPermission) {
            item {
                PermissionCard(
                    icon = Icons.Rounded.Layers,
                    title = s.permOverlayTitle,
                    description = s.permOverlayDesc,
                    buttonText = s.permOverlayButton,
                    onClick = onRequestOverlayPermission
                )
            }
        }

        if (hasBluetoothPermissions && !ignoringBatteryOptimizations) {
            item {
                PermissionCard(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = s.permBatteryTitle,
                    description = s.permBatteryDesc,
                    buttonText = s.permBatteryButton,
                    onClick = onRequestBatteryOptimization
                )
            }
        }

        // Battery cards (Left, Right, Charging Case)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val leftPlacementLabel = s.placementLabel(state.leftPlacement)
                val rightPlacementLabel = s.placementLabel(state.rightPlacement)
                val reservePlacementSlot = leftPlacementLabel != null || rightPlacementLabel != null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PodBatteryCard(
                        title = s.left,
                        modelName = state.modelName,
                        isLeft = true,
                        level = state.leftBattery,
                        isCharging = state.leftCharging,
                        placement = state.leftPlacement,
                        reservePlacementSlot = reservePlacementSlot,
                        isConnected = state.isConnected,
                        isAudioPlaying = state.isAudioPlaying,
                        modifier = Modifier.weight(1f)
                    )
                    PodBatteryCard(
                        title = s.right,
                        modelName = state.modelName,
                        isLeft = false,
                        level = state.rightBattery,
                        isCharging = state.rightCharging,
                        placement = state.rightPlacement,
                        reservePlacementSlot = reservePlacementSlot,
                        isConnected = state.isConnected,
                        isAudioPlaying = state.isAudioPlaying,
                        modifier = Modifier.weight(1f)
                    )
                }

                CaseBatteryPillCard(
                    modelName = state.modelName,
                    level = state.caseBattery,
                    isCharging = state.caseCharging
                )

                if (!state.isConnected && state.lastUpdatedMs > 0L) {
                    val lastSeenText = remember(state.lastUpdatedMs, s.lastSeenLabel) {
                        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                        "${s.lastSeenLabel} · ${fmt.format(Date(state.lastUpdatedMs))}"
                    }
                    Text(
                        text = lastSeenText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 2.dp)
                    )
                }
            }
        }

        // Noise control (4 connected ToggleButtons: ANC / Adaptive / Transparency / Off)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionNoiseControl,
                    icon = Icons.Rounded.NoiseControlOff
                )
                val modes = NoiseControlMode.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    modes.forEachIndexed { index, mode ->
                        val isSelected = state.noiseControlMode == mode
                        val modeIcon = when (mode) {
                            NoiseControlMode.ANC -> Icons.Rounded.NoiseControlOff
                            NoiseControlMode.ADAPTIVE -> Icons.Rounded.AutoAwesome
                            NoiseControlMode.TRANSPARENCY -> Icons.Rounded.Hearing
                            NoiseControlMode.OFF -> Icons.Rounded.DoNotDisturbOn
                        }
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = {
                                haptics.segmentTick()
                                onNoiseControlModeChange(mode)
                            },
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .semantics { role = Role.RadioButton }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = s.noiseLabel(mode),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = s.noiseShortLabel(mode),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (state.noiseControlMode == NoiseControlMode.ANC) {
                    val depths = AncDepth.entries
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        depths.forEachIndexed { index, depth ->
                            val isSelected = state.ancDepth == depth
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = {
                                    haptics.segmentTick()
                                    onAncDepthChange(depth)
                                },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    depths.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { role = Role.RadioButton }
                            ) {
                                Text(
                                    text = s.ancDepthLabel(depth),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Device control: Dual Connection
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionDeviceControl,
                    icon = Icons.Rounded.Devices
                )
                ExpressiveNavigationCard(
                    shape = RoundedCornerShape(24.dp),
                    icon = Icons.Rounded.Devices,
                    title = s.dualConnectionTitle,
                    subtitle = if (state.dualConnectionEnabled && state.connectedDevices.isNotEmpty()) {
                        state.connectedDevices.joinToString(" · ")
                    } else {
                        s.dualConnectionSubtitle
                    },
                    valueText = if (state.dualConnectionEnabled) s.enabledLabel else s.disabledLabel,
                    onClick = {
                        haptics.click()
                        onOpenDualConnection()
                    }
                )
            }
        }

        // Audio effects (grouped 24dp/6dp cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionAudioEffects,
                    icon = Icons.Rounded.GraphicEq,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                ExpressiveSettingCard(
                    shape = groupedShape(0, 4),
                    icon = Icons.Rounded.HighQuality,
                    title = s.hiResTitle,
                    subtitle = s.hiResSubtitle,
                    checked = state.hiResEnabled,
                    onCheckedChange = onHiResChange
                )
                ExpressiveNavigationCard(
                    shape = groupedShape(1, 4),
                    icon = Icons.Rounded.SpatialAudio,
                    title = s.spatialAudioTitle,
                    subtitle = s.spatialAudioSubtitle,
                    valueText = s.spatialLabel(state.spatialAudioMode),
                    onClick = {
                        haptics.click()
                        onOpenSpatialAudio()
                    }
                )
                ExpressiveNavigationCard(
                    shape = groupedShape(2, 4),
                    icon = Icons.Rounded.Equalizer,
                    title = s.eqTitle,
                    subtitle = s.eqPresetLabel(state.eqPreset),
                    valueText = null,
                    onClick = {
                        haptics.click()
                        onOpenEq()
                    }
                )
                ExpressiveSettingCard(
                    shape = groupedShape(3, 4),
                    icon = Icons.Rounded.WorkspacePremium,
                    title = s.goldenSoundTitle,
                    subtitle = s.goldenSoundSubtitle,
                    checked = state.goldenSoundEnabled,
                    onCheckedChange = onGoldenSoundChange
                )
            }
        }

        // Game features
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionGameFeatures,
                    icon = Icons.Rounded.SportsEsports
                )
                ExpressiveSettingCard(
                    shape = RoundedCornerShape(24.dp),
                    icon = Icons.Rounded.SportsEsports,
                    title = s.gameModeTitle,
                    subtitle = s.gameModeSubtitle,
                    checked = state.gameModeEnabled,
                    onCheckedChange = onGameModeChange
                )
            }
        }

        // Find earbuds (Left / Right)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionFindMy,
                    icon = Icons.AutoMirrored.Rounded.VolumeUp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    val leftActive = state.findChannel == FindChannel.LEFT
                    val rightActive = state.findChannel == FindChannel.RIGHT
                    val leftCanFind = state.isConnected && state.leftPlacement != PodPlacement.IN_CASE
                    val rightCanFind = state.isConnected && state.rightPlacement != PodPlacement.IN_CASE

                    ToggleButton(
                        checked = leftActive,
                        enabled = leftCanFind || leftActive,
                        onCheckedChange = {
                            haptics.click()
                            onFindChannelToggle(FindChannel.LEFT)
                        },
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                        colors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            checkedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (leftActive) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (leftActive) s.stop else s.left,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    ToggleButton(
                        checked = rightActive,
                        enabled = rightCanFind || rightActive,
                        onCheckedChange = {
                            haptics.click()
                            onFindChannelToggle(FindChannel.RIGHT)
                        },
                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        colors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            checkedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (rightActive) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (rightActive) s.stop else s.right,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // App settings (grouped 24dp/6dp cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionSettings,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                ExpressiveSettingCard(
                    shape = groupedShape(0, 3),
                    icon = Icons.Rounded.PauseCircle,
                    title = s.autoPauseTitle,
                    subtitle = s.autoPauseSubtitle,
                    checked = state.autoPauseEnabled,
                    onCheckedChange = onAutoPauseChange
                )
                ExpressiveSettingCard(
                    shape = groupedShape(1, 3),
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    title = s.popupTitle,
                    subtitle = s.popupSubtitle,
                    checked = state.popupEnabled,
                    onCheckedChange = onPopupEnabledChange,
                    extraAction = {
                        FilledTonalIconButton(
                            onClick = {
                                haptics.click()
                                onShowPopupPreview()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = s.popupPreviewCd,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
                ExpressiveSettingCard(
                    shape = groupedShape(2, 3),
                    icon = Icons.Rounded.NotificationsActive,
                    title = s.notificationTitle,
                    subtitle = s.notificationSubtitle,
                    checked = state.notificationEnabled,
                    onCheckedChange = onNotificationEnabledChange
                )
            }
        }

        // About earbuds (Model, Firmware, Disconnect button)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionAboutBuds,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                InfoRowCard(
                    shape = groupedShape(0, 2),
                    label = s.modelLabel,
                    value = state.modelName
                )
                InfoRowCard(
                    shape = groupedShape(1, 2),
                    label = s.firmwareRowLabel,
                    value = state.firmwareVersion ?: "—"
                )
                if (state.isConnected) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            haptics.reject()
                            onDisconnect()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.disconnectButton)
                    }
                }
            }
        }

        // Neutral About app card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.sectionAboutApp,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = s.aboutAppSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ControlsTabContent(
    state: BudsState,
    isLeftSelected: Boolean,
    onSideChange: (Boolean) -> Unit,
    onSlotClick: (GestureSlot) -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val config = if (isLeftSelected) state.leftGestures else state.rightGestures

    val regularSlots = remember {
        listOf(
            GestureSlot.SINGLE_TAP,
            GestureSlot.DOUBLE_TAP,
            GestureSlot.TRIPLE_TAP,
            GestureSlot.VOLUME_SLIDER,
            GestureSlot.TOUCH_AND_HOLD
        )
    }
    val callSlots = remember {
        listOf(
            GestureSlot.CALL_DOUBLE_TAP,
            GestureSlot.CALL_LONG_PRESS
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = s.gesturesSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    ToggleButton(
                        checked = isLeftSelected,
                        onCheckedChange = {
                            if (!isLeftSelected) haptics.segmentTick()
                            onSideChange(true)
                        },
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                        colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton }
                    ) {
                        if (isLeftSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(s.left, style = MaterialTheme.typography.labelLarge)
                    }
                    ToggleButton(
                        checked = !isLeftSelected,
                        onCheckedChange = {
                            if (isLeftSelected) haptics.segmentTick()
                            onSideChange(false)
                        },
                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton }
                    ) {
                        if (!isLeftSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(s.right, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Before or after a call
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionBeforeAfterCall,
                    icon = Icons.Rounded.TouchApp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                regularSlots.forEachIndexed { index, slot ->
                    val actionLabel = if (slot == GestureSlot.TOUCH_AND_HOLD) {
                        val modes = if (isLeftSelected) state.leftTouchHoldModes else state.rightTouchHoldModes
                        s.touchHoldSummary(modes)
                    } else {
                        s.gestureActionLabel(config.actionFor(slot))
                    }
                    GestureSlotCard(
                        shape = groupedShape(index, regularSlots.size),
                        title = s.gestureSlotLabel(slot),
                        actionLabel = actionLabel,
                        onClick = { onSlotClick(slot) }
                    )
                }
            }
        }

        // During a call
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(
                    text = s.sectionDuringCall,
                    icon = Icons.Rounded.Call,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                callSlots.forEachIndexed { index, slot ->
                    GestureSlotCard(
                        shape = groupedShape(index, callSlots.size),
                        title = s.gestureSlotLabel(slot),
                        actionLabel = s.gestureActionLabel(config.actionFor(slot)),
                        onClick = { onSlotClick(slot) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ExpressiveSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ConnectionStatusPill(
    isConnected: Boolean,
    isDemoMode: Boolean,
    onLongClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val containerColor by animateColorAsState(
        targetValue = when {
            isDemoMode -> MaterialTheme.colorScheme.tertiaryContainer
            isConnected -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        label = "statusBg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isDemoMode -> MaterialTheme.colorScheme.onTertiaryContainer
            isConnected -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "statusFg"
    )

    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .height(36.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptics.longPress()
                    onLongClick()
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isConnected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDemoMode) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.primary
                        )
                )
            } else {
                LoadingIndicator(
                    modifier = Modifier.size(14.dp),
                    color = contentColor
                )
            }
            Text(
                text = when {
                    isDemoMode -> s.statusDemo
                    isConnected -> s.statusConnected
                    else -> s.statusSearching
                },
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PodBatteryCard(
    title: String,
    modelName: String,
    isLeft: Boolean,
    level: Int?,
    isCharging: Boolean,
    placement: PodPlacement,
    reservePlacementSlot: Boolean,
    isConnected: Boolean,
    isAudioPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedLevel by animateIntAsState(
        targetValue = level ?: 0,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "podLevel"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (level ?: 0) / 100f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "podProgress"
    )
    val showWave = isCharging || (isConnected && isAudioPlaying && level != null && placement != PodPlacement.IN_CASE)

    val containerColor = if (level != null) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val onContainerColor = if (level != null) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                BudIcon(
                    isLeft = isLeft,
                    modelName = modelName,
                    size = 48.dp
                )
                if (isCharging) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = LocalAppStrings.current.chargingCd,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(16.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = if (level != null) "$animatedLevel%" else "—",
                    style = MaterialTheme.typography.displayMedium,
                    color = onContainerColor
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = onContainerColor.copy(alpha = 0.8f)
                )
            }

            LinearWavyProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = onContainerColor.copy(alpha = 0.16f),
                amplitude = { if (showWave) 0.55f else 0f },
                wavelength = 28.dp,
                waveSpeed = 14.dp
            )

            val placementLabel = LocalAppStrings.current.placementLabel(placement)
            if (placementLabel != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = placementLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else if (reservePlacementSlot) {
                // Invisible spacer mirroring the placement badge so sibling PodBatteryCards match height exactly
                // and keep their LinearWavyProgressIndicator aligned regardless of font scale.
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .alpha(0f)
                        .clearAndSetSemantics {}
                ) {
                    Text(
                        text = LocalAppStrings.current.placementLabel(PodPlacement.IN_EAR) ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CaseBatteryPillCard(
    modelName: String,
    level: Int?,
    isCharging: Boolean
) {
    val animatedLevel by animateIntAsState(
        targetValue = level ?: 0,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "caseLevel"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (level ?: 0) / 100f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "caseProgress"
    )

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BudsCaseIcon(
                modelName = modelName,
                size = 52.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = LocalAppStrings.current.chargingCase,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isCharging) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = LocalAppStrings.current.chargingCd,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (level != null) "$animatedLevel%" else "—",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                LinearWavyProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.16f),
                    amplitude = { if (isCharging) 0.55f else 0f },
                    wavelength = 28.dp,
                    waveSpeed = 14.dp
                )
            }
        }
    }
}

@Composable
private fun ExpressiveSettingCard(
    shape: Shape,
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    extraAction: (@Composable () -> Unit)? = null
) {
    val haptics = rememberBudsHaptics()
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (extraAction != null) {
                Spacer(modifier = Modifier.width(6.dp))
                extraAction()
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = {
                    haptics.toggle(it)
                    onCheckedChange(it)
                },
                thumbContent = {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            )
        }
    }
}

@Composable
private fun ExpressiveNavigationCard(
    shape: Shape,
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String?,
    onClick: () -> Unit
) {
    val haptics = rememberBudsHaptics()
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable {
                haptics.click()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (valueText != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GestureSlotCard(
    shape: Shape,
    title: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val haptics = rememberBudsHaptics()
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable {
                haptics.click()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun InfoRowCard(
    shape: Shape,
    label: String,
    value: String
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Button(
                onClick = onClick,
                shape = CircleShape
            ) {
                Text(buttonText)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DualConnectionSheet(
    state: BudsState,
    onEnabledChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = s.dualConnectionTitle,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = s.dualConnectionSheetDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ExpressiveSettingCard(
                shape = RoundedCornerShape(24.dp),
                icon = Icons.Rounded.Devices,
                title = s.dualConnectionTitle,
                subtitle = if (state.dualConnectionEnabled) s.enabledLabel else s.disabledLabel,
                checked = state.dualConnectionEnabled,
                onCheckedChange = onEnabledChange
            )

            Text(
                text = s.connectedDevicesLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
            if (state.connectedDevices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.noConnectedDevices,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    state.connectedDevices.forEachIndexed { idx, deviceName ->
                        InfoRowCard(
                            shape = groupedShape(idx, state.connectedDevices.size),
                            label = deviceName,
                            value = s.statusConnected
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpatialAudioSheet(
    selectedMode: SpatialAudioMode,
    onSelectMode: (SpatialAudioMode) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = s.spatialAudioTitle,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = s.spatialAudioSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = s.spatialHiResNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SpatialAudioMode.entries.forEachIndexed { index, mode ->
                    val isSelected = selectedMode == mode
                    val shape = groupedShape(index, SpatialAudioMode.entries.size)
                    Surface(
                        shape = shape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable {
                                haptics.click()
                                onSelectMode(mode)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = s.spatialLabel(mode),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EqualizerSheet(
    preset: EqPreset,
    bands: List<Int>,
    bassWaveEnabled: Boolean,
    bassWaveLevel: Int,
    onPresetChange: (EqPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassWaveEnabledChange: (Boolean) -> Unit,
    onBassWaveLevelChange: (Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var localBassWaveLevel by remember(bassWaveLevel) { mutableIntStateOf(bassWaveLevel) }
    var localBands by remember(bands, preset) {
        mutableStateOf(List(EqPreset.BAND_LABELS.size) { bands.getOrElse(it) { 0 } })
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.eqTitle,
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(
                    onClick = {
                        haptics.reject()
                        onReset()
                    }
                ) {
                    Text(s.eqReset)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                EqPreset.entries.forEachIndexed { index, eqPreset ->
                    val isSelected = preset == eqPreset
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = {
                            haptics.segmentTick()
                            onPresetChange(eqPreset)
                        },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            EqPreset.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = s.eqPresetLabel(eqPreset),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = s.eqCustomHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.bassWaveTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = s.bassWaveSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = bassWaveEnabled,
                            onCheckedChange = {
                                haptics.toggle(it)
                                onBassWaveEnabledChange(it)
                            }
                        )
                    }
                    if (bassWaveEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.bassWaveWeak,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = localBassWaveLevel.toFloat(),
                                onValueChange = { newValue ->
                                    val rounded = newValue.roundToInt()
                                    if (rounded != localBassWaveLevel) {
                                        localBassWaveLevel = rounded
                                        haptics.sliderTick()
                                    }
                                },
                                onValueChangeFinished = {
                                    if (localBassWaveLevel != bassWaveLevel) {
                                        onBassWaveLevelChange(localBassWaveLevel)
                                    }
                                },
                                valueRange = EqPreset.BASSWAVE_MIN.toFloat()..EqPreset.BASSWAVE_MAX.toFloat(),
                                steps = EqPreset.BASSWAVE_MAX - EqPreset.BASSWAVE_MIN - 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = s.bassWaveStrong,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EqPreset.BAND_LABELS.forEachIndexed { index, freq ->
                        val gain = localBands.getOrElse(index) { 0 }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = freq,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(62.dp)
                            )
                            Slider(
                                value = gain.toFloat(),
                                onValueChange = { newValue ->
                                    val rounded = newValue.roundToInt()
                                    if (rounded != localBands.getOrElse(index) { 0 }) {
                                        localBands = localBands.toMutableList().apply { set(index, rounded) }
                                        haptics.sliderTick()
                                    }
                                },
                                onValueChangeFinished = {
                                    val committed = localBands.getOrElse(index) { 0 }
                                    if (committed != bands.getOrElse(index) { 0 }) {
                                        onBandChange(index, committed)
                                    }
                                },
                                valueRange = EqPreset.MIN_DB.toFloat()..EqPreset.MAX_DB.toFloat(),
                                steps = EqPreset.MAX_DB - EqPreset.MIN_DB - 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (gain > 0) "+$gain" else "$gain",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GestureActionSheet(
    isLeft: Boolean,
    slot: GestureSlot,
    selectedAction: GestureAction,
    onSelectAction: (GestureAction) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val actions = remember(slot) { GestureAction.availableFor(slot) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = s.gestureSlotLabel(slot),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = if (isLeft) s.left else s.right,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                actions.forEachIndexed { index, action ->
                    val isSelected = selectedAction == action
                    val shape = groupedShape(index, actions.size)
                    Surface(
                        shape = shape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable {
                                haptics.click()
                                onSelectAction(action)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = s.gestureActionLabel(action),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                s.gestureActionDesc(action)?.let { desc ->
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TouchHoldModesSheet(
    isLeft: Boolean,
    initialModes: Set<NoiseControlMode>,
    onConfirm: (Set<NoiseControlMode>) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember(initialModes) { mutableStateOf(initialModes) }
    val orderedModes = com.pixelpods.app.protocol.GestureConfig.TOUCH_HOLD_MODE_ORDER

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = s.slotTouchAndHold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = if (isLeft) s.left else s.right,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = s.touchHoldSheetSubtitle(selected.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                orderedModes.forEachIndexed { index, mode ->
                    val checked = mode in selected
                    val shape = groupedShape(index, orderedModes.size)
                    val toggle = {
                        val nextSelected = if (checked) selected - mode else selected + mode
                        if (checked && nextSelected.size < 2) {
                            haptics.reject()
                        } else {
                            haptics.toggle(!checked)
                        }
                        selected = nextSelected
                    }
                    Surface(
                        shape = shape,
                        color = if (checked) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable(onClick = toggle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.touchHoldLabel(mode),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (checked) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = s.noiseDesc(mode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (checked) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { toggle() }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(s.cancel)
                }
                Button(
                    onClick = {
                        if (selected.size >= 2) {
                            haptics.confirm()
                            onConfirm(selected)
                        } else {
                            haptics.reject()
                        }
                    },
                    enabled = selected.size >= 2,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(s.confirm)
                }
            }
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
private fun DeveloperConsoleSheet(
    state: BudsState,
    onDemoModeChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onReconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val consoleContext = LocalContext.current
    var logsCopied by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = s.consoleTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                FilledTonalButton(
                    onClick = {
                        haptics.click()
                        onReconnect()
                    },
                    shape = CircleShape
                ) {
                    Text(s.reconnect)
                }
            }

            // Connection diagnostics summary
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val sourceLabel = when (state.connectionSource) {
                        ConnectionSource.SPP_RFCOMM -> "SPP RFCOMM"
                        ConnectionSource.ANDROID_METADATA -> "Android BT Metadata"
                        ConnectionSource.DEMO_PREVIEW -> "Demo Preview"
                        ConnectionSource.DISCONNECTED -> s.channelDisconnected
                    }
                    Text(
                        text = "${s.channelLabel}: $sourceLabel · ${state.protocolStatusText}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val fwSuffix = state.firmwareVersion?.let { " · FW $it" }.orEmpty()
                    Text(
                        text = "${s.addressLabel}: ${state.deviceAddress ?: "—"} · ${s.modelLabel}: ${state.modelName}$fwSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${s.noiseLabel}: ${s.noiseLabel(state.noiseControlMode)} · ${state.codecLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "L=${state.leftBattery ?: "-"}% (${state.leftPlacement}) · R=${state.rightBattery ?: "-"}% (${state.rightPlacement}) · C=${state.caseBattery ?: "-"}%",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Local demo/preview mode toggle for OnePlus Buds 4
            ExpressiveSettingCard(
                shape = RoundedCornerShape(20.dp),
                icon = Icons.Rounded.Headphones,
                title = s.demoModeTitle,
                subtitle = s.demoModeSubtitle,
                checked = state.isDemoMode,
                onCheckedChange = onDemoModeChange
            )

            // Language override selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = s.languageLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val currentLang = AppLanguage.fromCode(state.languageOverride)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    AppLanguage.entries.forEachIndexed { index, lang ->
                        ToggleButton(
                            checked = currentLang == lang,
                            onCheckedChange = {
                                haptics.segmentTick()
                                onLanguageChange(lang)
                            },
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                AppLanguage.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = lang.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Discovered SDP UUIDs section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${s.sdpUuidsLabel} (${state.sdpUuids.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp, max = 140.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (state.sdpUuids.isEmpty()) {
                            Text(
                                text = s.noSdpUuids,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.sdpUuids.forEach { uuid ->
                                Text(
                                    text = uuid,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Hint + Copy Logs button (no external GitHub Issues link)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = s.consoleHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = {
                            val header = buildString {
                                appendLine("MaterialBuds v1.0.0")
                                appendLine("Device: ${state.deviceName} (${state.deviceAddress ?: "?"})")
                                appendLine("FW: ${state.firmwareVersion ?: "?"}")
                                appendLine("Channel: ${state.connectionSource} (${state.protocolStatusText})")
                                if (state.sdpUuids.isNotEmpty()) {
                                    appendLine("SDP UUIDs:")
                                    state.sdpUuids.forEach { appendLine("  $it") }
                                }
                                appendLine("---")
                            }
                            val payload = header + state.debugLogs.joinToString("\n")
                            val cm = consoleContext.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("MaterialBuds logs", payload))
                            haptics.confirm()
                            logsCopied = true
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (logsCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (logsCopied) s.logsCopied else s.copyLogs,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Logs output
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 240.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (state.debugLogs.isEmpty()) {
                        Text(
                            text = s.noPackets,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.debugLogs.forEach { line ->
                            Text(
                                text = line,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameBudsDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val maxLen = BudsState.MAX_DEVICE_NAME_LENGTH
    var text by remember { mutableStateOf(currentName.take(maxLen)) }
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
        title = { Text(s.renameTitle) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= maxLen) text = it },
                singleLine = true,
                label = { Text(s.renameLabel) },
                supportingText = { Text("${text.length} / $maxLen") },
                shape = RoundedCornerShape(16.dp)
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    haptics.confirm()
                    onConfirm(text)
                },
                enabled = text.isNotBlank()
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}
