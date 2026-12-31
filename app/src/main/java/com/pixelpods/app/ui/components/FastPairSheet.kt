package com.pixelpods.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pixelpods.app.protocol.BudsState
import com.pixelpods.app.protocol.PodPlacement
import com.pixelpods.app.ui.i18n.LocalAppStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Unified Material 3 Expressive Fast Pair popup matching MainScreen:
 * - Centered drag handle for swipe-down dismiss
 * - Left-aligned device title + circular close button
 * - 3 battery cards in a row (Left | Right | Case) with original studio PNG icons
 *   and straight/wavy progress bars (wavy only while charging)
 * - Full-width Dynamic Color pill button to open MaterialBuds
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FastPairHalfSheet(
    state: BudsState,
    autoDismissMs: Long = 6500L,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit
) {
    val s = LocalAppStrings.current
    val haptics = rememberBudsHaptics()
    val festiveMode = remember { isNewYearSeason() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var visible by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var dismissed by remember { mutableStateOf(false) }

    fun triggerDismiss() {
        if (dismissed) return
        dismissed = true
        visible = false
        scope.launch {
            delay(260)
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        visible = true
        if (autoDismissMs > 0) {
            delay(autoDismissMs)
            triggerDismiss()
        }
    }

    val animatedDragOffset by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "dragSnap"
    )

    val scrimAlpha by animateFloatAsState(
        targetValue = if (visible) 0.36f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "scrim"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { triggerDismiss() }
            )
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, animatedDragOffset.roundToInt().coerceAtLeast(0)) }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                            },
                            onDragEnd = {
                                val thresholdPx = with(density) { 72.dp.toPx() }
                                if (dragOffsetPx > thresholdPx) {
                                    triggerDismiss()
                                } else {
                                    dragOffsetPx = 0f
                                }
                            },
                            onDragCancel = { dragOffsetPx = 0f }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, start = 20.dp, end = 20.dp, bottom = 20.dp)
                ) {
                    // Centered grey drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f))
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Header: left-aligned device title + circular close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = state.deviceName,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (festiveMode) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        FilledTonalIconButton(
                            onClick = {
                                haptics.click()
                                triggerDismiss()
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = s.closeCd,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 3 battery cards in a row: Left | Right | Case
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PopupBatteryCard(
                            label = s.left,
                            level = state.leftBattery,
                            isCharging = state.leftCharging,
                            isCase = false,
                            showWave = state.leftCharging || (state.isConnected && state.isAudioPlaying && state.leftBattery != null && state.leftPlacement != PodPlacement.IN_CASE),
                            icon = { BudIcon(isLeft = true, modelName = state.modelName, size = 44.dp) },
                            modifier = Modifier.weight(1f)
                        )
                        PopupBatteryCard(
                            label = s.right,
                            level = state.rightBattery,
                            isCharging = state.rightCharging,
                            isCase = false,
                            showWave = state.rightCharging || (state.isConnected && state.isAudioPlaying && state.rightBattery != null && state.rightPlacement != PodPlacement.IN_CASE),
                            icon = { BudIcon(isLeft = false, modelName = state.modelName, size = 44.dp) },
                            modifier = Modifier.weight(1f)
                        )
                        PopupBatteryCard(
                            label = s.caseShort,
                            level = state.caseBattery,
                            isCharging = state.caseCharging,
                            isCase = true,
                            showWave = state.caseCharging,
                            icon = { BudsCaseIcon(modelName = state.modelName, size = 44.dp) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Full-width Dynamic Color pill button
                    Button(
                        onClick = {
                            haptics.click()
                            onOpenApp()
                            triggerDismiss()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = s.openAppButton,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PopupBatteryCard(
    label: String,
    level: Int?,
    isCharging: Boolean,
    isCase: Boolean,
    showWave: Boolean,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedLevel by animateIntAsState(
        targetValue = level ?: 0,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "popupLevel"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (level ?: 0) / 100f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "popupProgress"
    )

    val containerColor = when {
        level == null -> MaterialTheme.colorScheme.surfaceContainerHighest
        isCase -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val onContainerColor = when {
        level == null -> MaterialTheme.colorScheme.onSurfaceVariant
        isCase -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icon()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (level != null) "$animatedLevel%" else "—",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = onContainerColor,
                    maxLines = 1
                )
                if (isCharging) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = LocalAppStrings.current.chargingCd,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            LinearWavyProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = onContainerColor.copy(alpha = 0.16f),
                amplitude = { if (showWave) 0.55f else 0f },
                wavelength = 24.dp,
                waveSpeed = 14.dp
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = onContainerColor.copy(alpha = 0.82f),
                maxLines = 1
            )
        }
    }
}
