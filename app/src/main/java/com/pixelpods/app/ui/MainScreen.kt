package com.pixelpods.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixelpods.app.data.AirPodsRepository
import com.pixelpods.app.protocol.AapProtocol
import com.pixelpods.app.protocol.AirPodsModel
import com.pixelpods.app.protocol.AirPodsState
import com.pixelpods.app.protocol.ConnectionSource
import com.pixelpods.app.protocol.FindChannel
import com.pixelpods.app.protocol.HeadGesture
import com.pixelpods.app.protocol.ListeningMode
import com.pixelpods.app.protocol.MicMode
import com.pixelpods.app.protocol.PodPlacement
import com.pixelpods.app.ui.components.AirPodIcon
import com.pixelpods.app.ui.components.AirPodsCaseIcon
import com.pixelpods.app.ui.components.SnowfallBackground
import com.pixelpods.app.ui.components.isNewYearSeason
import com.pixelpods.app.ui.i18n.AppLanguage
import com.pixelpods.app.ui.i18n.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Main screen in a calm, restrained Google Material 3 Expressive style:
 * - Expressive Google Sans Flex typography & spring physics motion
 * - Battery cards immediately under the header with clean flat 2D AirPods 4 icons
 * - Calm blue tonal palette (primaryContainer + secondaryContainer, no loud accents)
 * - Wavy progress indicators for Left, Right, and Charging Case
 * - Shape-morphing connected ToggleButtons + grouped Android 16/17 settings cards
 */
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun MainScreen(
    state: AirPodsState,
    hasBluetoothPermissions: Boolean,
    hasOverlayPermission: Boolean,
    ignoringBatteryOptimizations: Boolean,
    onRequestPermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onReconnect: () -> Unit,
    onListeningModeChange: (ListeningMode) -> Unit,
    onConversationAwarenessChange: (Boolean) -> Unit,
    onAdaptiveVolumeChange: (Boolean) -> Unit,
    onMicModeChange: (MicMode) -> Unit,
    onAutoPauseChange: (Boolean) -> Unit,
    onPopupEnabledChange: (Boolean) -> Unit,
    onNotificationEnabledChange: (Boolean) -> Unit,
    onHeadGesturesEnabledChange: (Boolean) -> Unit,
    onHeadGestureTestActiveChange: (Boolean) -> Unit,
    onShowPopupPreview: () -> Unit,
    onFindChannelToggle: (FindChannel) -> Unit,
    onRename: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val festiveMode = remember { isNewYearSeason() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var showRenameDialog by remember { mutableStateOf(false) }
    var showConsoleSheet by remember { mutableStateOf(false) }
    var showHeadTestSheet by remember { mutableStateOf(false) }
    val previewModelOverride by AirPodsRepository.previewModelOverride.collectAsState()
    var previewListeningMode by remember { mutableStateOf(ListeningMode.ANC) }
    var previewConversationAwareness by remember { mutableStateOf(true) }

    val displayState = remember(state, previewModelOverride, previewListeningMode, previewConversationAwareness) {
        val overrideModel = previewModelOverride
        if (overrideModel == null) {
            state
        } else {
            state.copy(
                model = overrideModel,
                modelLabel = "${overrideModel.displayName} (демо)",
                listeningMode = if (overrideModel.supportsAdaptive || previewListeningMode != ListeningMode.ADAPTIVE) {
                    previewListeningMode
                } else {
                    ListeningMode.ANC
                },
                listeningModeReportedByDevice = overrideModel.supportsAnc,
                conversationAwarenessEnabled = previewConversationAwareness,
                conversationAwarenessReported = overrideModel.supportsConversationAwareness
            )
        }
    }

    val effectiveOnListeningModeChange: (ListeningMode) -> Unit = { mode ->
        if (previewModelOverride != null) {
            previewListeningMode = mode
        } else {
            onListeningModeChange(mode)
        }
    }
    val effectiveOnConversationAwarenessChange: (Boolean) -> Unit = { enabled ->
        if (previewModelOverride != null) {
            previewConversationAwareness = enabled
        } else {
            onConversationAwarenessChange(enabled)
        }
    }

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
                            text = displayState.deviceName,
                            style = if (isCollapsed) {
                                MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp)
                            } else {
                                MaterialTheme.typography.headlineLarge
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isCollapsed && festiveMode) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (!isCollapsed) {
                            IconButton(
                                onClick = { showRenameDialog = true },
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
                        isConnected = displayState.isConnected,
                        onLongClick = { showConsoleSheet = true }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledTonalIconButton(
                        onClick = onReconnect,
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
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (festiveMode) {
                SnowfallBackground(modifier = Modifier.fillMaxSize())
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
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

            // Battery cards directly below header (Left, Right, Charging Case)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PodBatteryCard(
                            title = s.left,
                            model = displayState.model,
                            isLeft = true,
                            level = displayState.leftBattery,
                            isCharging = displayState.leftCharging,
                            placement = displayState.leftPlacement,
                            modifier = Modifier.weight(1f)
                        )
                        PodBatteryCard(
                            title = s.right,
                            model = displayState.model,
                            isLeft = false,
                            level = displayState.rightBattery,
                            isCharging = displayState.rightCharging,
                            placement = displayState.rightPlacement,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    CaseBatteryPillCard(
                        model = displayState.model,
                        level = displayState.caseBattery,
                        isCharging = displayState.caseCharging
                    )

                    if (!displayState.isConnected && displayState.lastUpdatedMs > 0L) {
                        val lastSeenText = remember(displayState.lastUpdatedMs, s.lastSeenLabel) {
                            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                            "${s.lastSeenLabel} · ${fmt.format(Date(displayState.lastUpdatedMs))}"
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

            // Noise Control (ANC / Transparency / Adaptive / Off) — only for capable models or devices reporting 0x0D
            if (displayState.supportsNoiseControl) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExpressiveSectionLabel(
                            text = s.sectionNoiseControl,
                            icon = Icons.Rounded.NoiseControlOff
                        )
                        val modes = displayState.availableListeningModes
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            modes.forEachIndexed { index, mode ->
                                val isSelected = displayState.listeningMode == mode
                                val modeIcon = when (mode) {
                                    ListeningMode.OFF -> Icons.Rounded.DoNotDisturbOn
                                    ListeningMode.TRANSPARENCY -> Icons.Rounded.Hearing
                                    ListeningMode.ADAPTIVE -> Icons.Rounded.AutoAwesome
                                    ListeningMode.ANC -> Icons.Rounded.NoiseControlOff
                                }
                                ToggleButton(
                                    checked = isSelected,
                                    onCheckedChange = { effectiveOnListeningModeChange(mode) },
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
                                            contentDescription = s.listeningLabel(mode),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = s.listeningShortLabel(mode),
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
            }

            // TACTIC 5: Shape-Morphing Connected ButtonGroup for Microphone
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveSectionLabel(text = s.sectionMic, icon = Icons.Rounded.Mic)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        MicMode.entries.forEachIndexed { index, mode ->
                            val isSelected = state.micMode == mode
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = { onMicModeChange(mode) },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    MicMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { role = Role.RadioButton }
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = s.micLabel(mode),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // TACTIC 5: Shape-Morphing Connected ToggleButtons for Find My AirPods
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveSectionLabel(text = s.sectionFindMy, icon = Icons.AutoMirrored.Rounded.VolumeUp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val leftActive = state.findChannel == FindChannel.LEFT
                        val rightActive = state.findChannel == FindChannel.RIGHT
                        val leftCanFind = displayState.isConnected && displayState.leftPlacement != PodPlacement.IN_CASE
                        val rightCanFind = displayState.isConnected && displayState.rightPlacement != PodPlacement.IN_CASE

                        ToggleButton(
                            checked = leftActive,
                            enabled = leftCanFind || leftActive,
                            onCheckedChange = { onFindChannelToggle(FindChannel.LEFT) },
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
                            onCheckedChange = { onFindChannelToggle(FindChannel.RIGHT) },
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

            // TACTIC 4: Authentic Android 16/17 Expressive Grouped Settings Cards (2dp split-corner stack)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ExpressiveSectionLabel(
                        text = s.sectionSettings,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    if (displayState.supportsConversationAwareness) {
                        ExpressiveSettingCard(
                            shape = RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = 24.dp,
                                bottomStart = 6.dp,
                                bottomEnd = 6.dp
                            ),
                            icon = Icons.Rounded.RecordVoiceOver,
                            title = s.conversationTitle,
                            subtitle = s.conversationSubtitle,
                            checked = displayState.conversationAwarenessEnabled,
                            onCheckedChange = effectiveOnConversationAwarenessChange
                        )
                    }
                    val showAdaptiveVolume = displayState.model.supportsAdaptive
                    if (showAdaptiveVolume) {
                        ExpressiveSettingCard(
                            shape = if (displayState.supportsConversationAwareness) {
                                RoundedCornerShape(6.dp)
                            } else {
                                RoundedCornerShape(
                                    topStart = 24.dp,
                                    topEnd = 24.dp,
                                    bottomStart = 6.dp,
                                    bottomEnd = 6.dp
                                )
                            },
                            icon = Icons.Rounded.Tune,
                            title = s.adaptiveVolumeTitle,
                            subtitle = s.adaptiveVolumeSubtitle,
                            checked = displayState.adaptiveVolumeEnabled,
                            onCheckedChange = onAdaptiveVolumeChange
                        )
                    }
                    ExpressiveSettingCard(
                        shape = if (displayState.supportsConversationAwareness || showAdaptiveVolume) {
                            RoundedCornerShape(6.dp)
                        } else {
                            RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = 24.dp,
                                bottomStart = 6.dp,
                                bottomEnd = 6.dp
                            )
                        },
                        icon = Icons.Rounded.PauseCircle,
                        title = s.autoPauseTitle,
                        subtitle = s.autoPauseSubtitle,
                        checked = state.autoPauseEnabled,
                        onCheckedChange = onAutoPauseChange
                    )
                    ExpressiveSettingCard(
                        shape = RoundedCornerShape(6.dp),
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        title = s.popupTitle,
                        subtitle = s.popupSubtitle,
                        checked = state.popupEnabled,
                        onCheckedChange = onPopupEnabledChange,
                        extraAction = {
                            FilledTonalIconButton(
                                onClick = onShowPopupPreview,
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
                        shape = RoundedCornerShape(
                            topStart = 6.dp,
                            topEnd = 6.dp,
                            bottomStart = 24.dp,
                            bottomEnd = 24.dp
                        ),
                        icon = Icons.Rounded.NotificationsActive,
                        title = s.notificationTitle,
                        subtitle = s.notificationSubtitle,
                        checked = state.notificationEnabled,
                        onCheckedChange = onNotificationEnabledChange
                    )
                }
            }

            // Clean About section (Model number, Serial number cycle L/R/Case like iOS, Firmware version)
            if (displayState.hardwareModelNumber != null ||
                displayState.serialNumber != null ||
                displayState.firmwareVersion != null
            ) {
                item {
                    val serialCycle = remember(
                        displayState.serialNumber,
                        displayState.serialLeft,
                        displayState.serialRight,
                        s.serialRowLabel,
                        s.left,
                        s.right
                    ) {
                        buildList {
                            displayState.serialNumber?.let { add(s.serialRowLabel to it) }
                            displayState.serialLeft?.let { add("${s.serialRowLabel} (${s.left})" to it) }
                            displayState.serialRight?.let { add("${s.serialRowLabel} (${s.right})" to it) }
                        }
                    }
                    var serialIdx by remember { mutableIntStateOf(0) }
                    val safeSerialIdx = if (serialCycle.isEmpty()) 0 else serialIdx % serialCycle.size

                    val infoRows = buildList {
                        displayState.hardwareModelNumber?.let { add(Triple(s.modelLabel, it, false)) }
                        serialCycle.getOrNull(safeSerialIdx)?.let { (lbl, valStr) ->
                            add(Triple(lbl, valStr, serialCycle.size > 1))
                        }
                        displayState.firmwareVersion?.let { add(Triple(s.firmwareRowLabel, it, false)) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ExpressiveSectionLabel(
                            text = s.sectionAbout,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        infoRows.forEachIndexed { idx, (label, value, isClickable) ->
                            val shape = when {
                                infoRows.size == 1 -> RoundedCornerShape(24.dp)
                                idx == 0 -> RoundedCornerShape(
                                    topStart = 24.dp, topEnd = 24.dp,
                                    bottomStart = 6.dp, bottomEnd = 6.dp
                                )
                                idx == infoRows.lastIndex -> RoundedCornerShape(
                                    topStart = 6.dp, topEnd = 6.dp,
                                    bottomStart = 24.dp, bottomEnd = 24.dp
                                )
                                else -> RoundedCornerShape(6.dp)
                            }
                            Surface(
                                shape = shape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .then(
                                        if (isClickable) {
                                            Modifier.clickable { serialIdx = (safeSerialIdx + 1) % serialCycle.size }
                                        } else {
                                            Modifier
                                        }
                                    )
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
                                        color = if (isClickable) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtle Support / Tip card at the very bottom (CloudTips)
            item {
                val context = LocalContext.current
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://pay.cloudtips.ru/p/ff89901a"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.supportTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = s.supportSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
        }
    }

    if (showRenameDialog) {
        RenameAirPodsDialog(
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
            state = displayState,
            previewModelOverride = previewModelOverride,
            onPreviewModelChange = { AirPodsRepository.setPreviewModelOverride(it) },
            onReconnect = onReconnect,
            onDismiss = { showConsoleSheet = false }
        )
    }

    if (showHeadTestSheet) {
        HeadGestureTestSheet(
            state = state,
            onActiveChange = onHeadGestureTestActiveChange,
            onDismiss = { showHeadTestSheet = false }
        )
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
    onLongClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isConnected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        label = "statusBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isConnected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "statusFg"
    )

    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .clip(CircleShape)
            .combinedClickable(
                onClick = {},
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isConnected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            } else {
                LoadingIndicator(
                    modifier = Modifier.size(14.dp),
                    color = contentColor
                )
            }
            Text(
                text = if (isConnected) LocalAppStrings.current.statusConnected else LocalAppStrings.current.statusSearching,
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
    model: AirPodsModel,
    isLeft: Boolean,
    level: Int?,
    isCharging: Boolean,
    placement: PodPlacement,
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
                AirPodIcon(
                    model = model,
                    isLeft = isLeft,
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
                    .height(10.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = onContainerColor.copy(alpha = 0.16f),
                amplitude = { if (isCharging) 0.9f else 0f }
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
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CaseBatteryPillCard(
    model: AirPodsModel,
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
            AirPodsCaseIcon(
                model = model,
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
                        .height(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.16f),
                    amplitude = { if (isCharging) 0.9f else 0f }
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
                onCheckedChange = onCheckedChange,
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

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class
)
@Composable
private fun DeveloperConsoleSheet(
    state: AirPodsState,
    previewModelOverride: AirPodsModel?,
    onPreviewModelChange: (AirPodsModel?) -> Unit,
    onReconnect: () -> Unit,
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
                FilledTonalButton(onClick = onReconnect, shape = CircleShape) {
                    Text(s.reconnect)
                }
            }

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
                        ConnectionSource.AAP_L2CAP -> "AAP L2CAP (1%)"
                        ConnectionSource.BLE_ADVERTISEMENT -> "BLE (10%)"
                        ConnectionSource.DISCONNECTED -> s.channelDisconnected
                    }
                    Text(
                        text = "${s.channelLabel}: $sourceLabel · ${state.aapStatusText}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val hwSuffix = state.hardwareModelNumber?.let { " ($it)" }.orEmpty()
                    val fwSuffix = state.firmwareVersion?.let { " · FW $it" }.orEmpty()
                    Text(
                        text = "${s.addressLabel}: ${state.deviceAddress ?: "—"} · ${s.modelLabel}: ${state.modelLabel}$hwSuffix$fwSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.supportsNoiseControl) {
                        Text(
                            text = "${s.noiseLabel}: ${s.listeningLabel(state.listeningMode)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "L=${state.leftBattery ?: "-"}% (${state.leftPlacement}) · R=${state.rightBattery ?: "-"}% (${state.rightPlacement}) · C=${state.caseBattery ?: "-"}%",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Language override selector (Auto follows system language)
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
                            onCheckedChange = { AirPodsRepository.setAppLanguage(lang) },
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

            // UI preview switcher for ALL AirPods models (local only — does not send Bluetooth commands)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = s.previewModelsLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val options: List<Pair<String, AirPodsModel?>> = listOf(
                    s.previewReal to null,
                    "1" to AirPodsModel.AIRPODS_1,
                    "2" to AirPodsModel.AIRPODS_2,
                    "3" to AirPodsModel.AIRPODS_3,
                    "4" to AirPodsModel.AIRPODS_4,
                    "4 ANC" to AirPodsModel.AIRPODS_4_ANC,
                    "5" to AirPodsModel.AIRPODS_5,
                    "5 Wireless" to AirPodsModel.AIRPODS_5_ANC,
                    "Pro 1" to AirPodsModel.AIRPODS_PRO_1,
                    "Pro 2" to AirPodsModel.AIRPODS_PRO_2_LIGHTNING,
                    "Pro 2 C" to AirPodsModel.AIRPODS_PRO_2_USBC,
                    "Pro 3" to AirPodsModel.AIRPODS_PRO_3
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { (label, model) ->
                        val isSelected = previewModelOverride == model
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = { onPreviewModelChange(model) },
                            colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 12.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Bug report hint + one-tap Copy Logs & GitHub Issues
            val consoleContext = LocalContext.current
            var logsCopied by remember { mutableStateOf(false) }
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
                        text = s.consoleBugHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val header = buildString {
                                    appendLine("MaterialPods v1.0.0")
                                    appendLine("Model: ${state.modelLabel} (${state.hardwareModelNumber ?: "?"})")
                                    appendLine("FW: ${state.firmwareVersion ?: "?"}")
                                    appendLine("Channel: ${state.connectionSource} (${state.aapStatusText})")
                                    appendLine("---")
                                }
                                val payload = header + state.debugLogs.joinToString("\n")
                                val cm = consoleContext.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("MaterialPods logs", payload))
                                logsCopied = true
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (logsCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (logsCopied) s.logsCopied else s.copyLogs,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                runCatching {
                                    consoleContext.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/numlock14/MaterialPods/issues"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.openIssues,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 260.dp)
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
private fun RenameAirPodsDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val maxLen = AapProtocol.MAX_DEVICE_NAME_LENGTH
    var text by remember { mutableStateOf(currentName.take(maxLen)) }
    val s = LocalAppStrings.current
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
                onClick = { onConfirm(text) },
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeadGestureTestSheet(
    state: AirPodsState,
    onActiveChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DisposableEffect(Unit) {
        onActiveChange(true)
        onDispose {
            onActiveChange(false)
        }
    }

    val animatedPitch by animateFloatAsState(
        targetValue = state.headPitchDeg,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "headPitch"
    )
    val animatedYaw by animateFloatAsState(
        targetValue = state.headYawDeg,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "headYaw"
    )

    val gridColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
    val dotColor = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val s = LocalAppStrings.current
            Text(
                text = s.headTestTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(144.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxRadius = size.minDimension * 0.36f

                    drawLine(
                        color = gridColor,
                        start = Offset(cx - maxRadius, cy),
                        end = Offset(cx + maxRadius, cy),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(cx, cy - maxRadius),
                        end = Offset(cx, cy + maxRadius),
                        strokeWidth = 2.dp.toPx()
                    )

                    val dx = (animatedYaw / 35f).coerceIn(-1f, 1f) * maxRadius
                    val dy = (animatedPitch / 35f).coerceIn(-1f, 1f) * maxRadius

                    drawCircle(
                        color = dotColor.copy(alpha = 0.22f),
                        radius = 20.dp.toPx(),
                        center = Offset(cx + dx, cy + dy)
                    )
                    drawCircle(
                        color = dotColor,
                        radius = 10.dp.toPx(),
                        center = Offset(cx + dx, cy + dy)
                    )
                }
            }

            val badgeText = s.headGestureBadge(state.lastHeadGesture, state.isConnected)
            val badgeContainer = when (state.lastHeadGesture) {
                HeadGesture.NOD_ACCEPT -> MaterialTheme.colorScheme.primaryContainer
                HeadGesture.SHAKE_REJECT -> MaterialTheme.colorScheme.errorContainer
                HeadGesture.NONE -> MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val badgeContent = when (state.lastHeadGesture) {
                HeadGesture.NOD_ACCEPT -> MaterialTheme.colorScheme.onPrimaryContainer
                HeadGesture.SHAKE_REJECT -> MaterialTheme.colorScheme.onErrorContainer
                HeadGesture.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                shape = CircleShape,
                color = badgeContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.lastHeadGesture != HeadGesture.NONE) {
                        Icon(
                            imageVector = if (state.lastHeadGesture == HeadGesture.NOD_ACCEPT) {
                                Icons.Rounded.Check
                            } else {
                                Icons.Rounded.Close
                            },
                            contentDescription = null,
                            tint = badgeContent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeContent
                    )
                }
            }

            Text(
                text = s.headHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
