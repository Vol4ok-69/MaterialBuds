package com.pixelpods.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.pixelpods.app.MainActivity
import com.pixelpods.app.R
import com.pixelpods.app.data.AirPodsRepository
import com.pixelpods.app.protocol.AirPodsState
import com.pixelpods.app.ui.components.AirPodsDrawables
import com.pixelpods.app.ui.i18n.Strings
import com.pixelpods.app.ui.i18n.resolveStrings

class AirPodsWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_1X1, SIZE_2X1, SIZE_2X2, SIZE_2X3, SIZE_2X4)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        AirPodsRepository.init(context)
        val state = AirPodsRepository.currentDisplayState()
        val s = resolveStrings(state.languageOverride)
        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                when {
                    size.height < 95.dp && size.width < 110.dp -> Tiny1x1CaseWidget(state)
                    size.height < 95.dp -> Strip2x1Widget(state)
                    size.width < 190.dp -> Compact2x2Widget(state, s)
                    size.width < 260.dp -> Medium2x3Widget(state, s)
                    else -> Wide2x4Widget(state, s)
                }
            }
        }
    }

    /**
     * 1×1 ultra-minimal widget: charging case icon + exact %.
     */
    @Composable
    private fun Tiny1x1CaseWidget(state: AirPodsState) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(GlanceTheme.colors.secondaryContainer)
                .clickable(actionStartActivity<MainActivity>())
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(AirPodsDrawables.case(state.model)),
                contentDescription = "Case",
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(26.dp)
            )
            Text(
                text = state.caseBattery?.let { "$it%${if (state.caseCharging) "⚡" else ""}" } ?: "—",
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }

    /**
     * 2×1 sleek horizontal strip: L | R | Case with compact icons and percentages.
     */
    @Composable
    private fun Strip2x1Widget(state: AirPodsState) {
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .clickable(actionStartActivity<MainActivity>())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StripBatteryItem(
                iconRes = AirPodsDrawables.leftPod(state.model),
                level = state.leftBattery,
                charging = state.leftCharging,
                isCase = false,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            StripBatteryItem(
                iconRes = AirPodsDrawables.rightPod(state.model),
                level = state.rightBattery,
                charging = state.rightCharging,
                isCase = false,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            StripBatteryItem(
                iconRes = AirPodsDrawables.case(state.model),
                level = state.caseBattery,
                charging = state.caseCharging,
                isCase = true,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
            )
        }
    }

    @Composable
    private fun StripBatteryItem(
        iconRes: Int,
        level: Int?,
        charging: Boolean,
        isCase: Boolean,
        modifier: GlanceModifier
    ) {
        val bg = if (isCase) GlanceTheme.colors.secondaryContainer else GlanceTheme.colors.primaryContainer
        val fg = if (isCase) GlanceTheme.colors.onSecondaryContainer else GlanceTheme.colors.onPrimaryContainer

        Column(
            modifier = modifier
                .cornerRadius(16.dp)
                .background(bg)
                .padding(horizontal = 2.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(20.dp)
            )
            Text(
                text = level?.let { "$it%${if (charging) "⚡" else ""}" } ?: "—",
                maxLines = 1,
                style = TextStyle(
                    color = fg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }

    /**
     * 2×2 minimal square layout:
     * Clean header + 3 sleek horizontal battery rows (Left, Right, Case) with studio PNG icons.
     */
    @Composable
    private fun Compact2x2Widget(state: AirPodsState, s: Strings) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(28.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .clickable(actionStartActivity<MainActivity>())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.deviceName,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            CompactBatteryRow(
                iconRes = AirPodsDrawables.leftPod(state.model),
                label = "L",
                level = state.leftBattery,
                charging = state.leftCharging,
                isCase = false
            )
            Spacer(modifier = GlanceModifier.height(5.dp))
            CompactBatteryRow(
                iconRes = AirPodsDrawables.rightPod(state.model),
                label = "R",
                level = state.rightBattery,
                charging = state.rightCharging,
                isCase = false
            )
            Spacer(modifier = GlanceModifier.height(5.dp))
            CompactBatteryRow(
                iconRes = AirPodsDrawables.case(state.model),
                label = s.caseShort,
                level = state.caseBattery,
                charging = state.caseCharging,
                isCase = true
            )
        }
    }

    @Composable
    private fun CompactBatteryRow(
        iconRes: Int,
        label: String,
        level: Int?,
        charging: Boolean,
        isCase: Boolean
    ) {
        val bg = if (isCase) GlanceTheme.colors.secondaryContainer else GlanceTheme.colors.primaryContainer
        val fg = if (isCase) GlanceTheme.colors.onSecondaryContainer else GlanceTheme.colors.onPrimaryContainer

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(14.dp)
                .background(bg)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(20.dp)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = label,
                maxLines = 1,
                style = TextStyle(
                    color = fg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = level?.let { "$it%${if (charging) "⚡" else ""}" } ?: "—",
                maxLines = 1,
                style = TextStyle(
                    color = fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }

    /**
     * 2×3 balanced layout:
     * Header with status + 3 vertical cards (L | R | Кейс) with 28dp studio PNG icons.
     */
    @Composable
    private fun Medium2x3Widget(state: AirPodsState, s: Strings) {
        ThreeColumnWidget(
            state = state,
            s = s,
            leftLabel = "L",
            rightLabel = "R",
            caseLabel = s.caseShort,
            iconSize = 26.dp,
            percentSp = 13,
            outerPadding = 8.dp,
            cardGap = 4.dp
        )
    }

    /**
     * 2×4 full Material You Pixel layout:
     * Spacious header + 3 full cards matching MainScreen & FastPair popup.
     */
    @Composable
    private fun Wide2x4Widget(state: AirPodsState, s: Strings) {
        ThreeColumnWidget(
            state = state,
            s = s,
            leftLabel = s.left,
            rightLabel = s.right,
            caseLabel = s.caseShort,
            iconSize = 36.dp,
            percentSp = 17,
            outerPadding = 14.dp,
            cardGap = 8.dp
        )
    }

    @Composable
    private fun ThreeColumnWidget(
        state: AirPodsState,
        s: Strings,
        leftLabel: String,
        rightLabel: String,
        caseLabel: String,
        iconSize: Dp,
        percentSp: Int,
        outerPadding: Dp,
        cardGap: Dp
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(28.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .clickable(actionStartActivity<MainActivity>())
                .padding(outerPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.deviceName,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = if (state.isConnected) s.statusConnected else s.statusOffline,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetBatteryCard(
                    iconRes = AirPodsDrawables.leftPod(state.model),
                    label = leftLabel,
                    level = state.leftBattery,
                    charging = state.leftCharging,
                    isCase = false,
                    iconSize = iconSize,
                    percentSp = percentSp,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                )
                Spacer(modifier = GlanceModifier.width(cardGap))
                WidgetBatteryCard(
                    iconRes = AirPodsDrawables.rightPod(state.model),
                    label = rightLabel,
                    level = state.rightBattery,
                    charging = state.rightCharging,
                    isCase = false,
                    iconSize = iconSize,
                    percentSp = percentSp,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                )
                Spacer(modifier = GlanceModifier.width(cardGap))
                WidgetBatteryCard(
                    iconRes = AirPodsDrawables.case(state.model),
                    label = caseLabel,
                    level = state.caseBattery,
                    charging = state.caseCharging,
                    isCase = true,
                    iconSize = iconSize,
                    percentSp = percentSp,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                )
            }
        }
    }

    @Composable
    private fun WidgetBatteryCard(
        iconRes: Int,
        label: String,
        level: Int?,
        charging: Boolean,
        isCase: Boolean,
        iconSize: Dp,
        percentSp: Int,
        modifier: GlanceModifier
    ) {
        val bg = if (isCase) GlanceTheme.colors.secondaryContainer else GlanceTheme.colors.primaryContainer
        val fg = if (isCase) GlanceTheme.colors.onSecondaryContainer else GlanceTheme.colors.onPrimaryContainer

        Column(
            modifier = modifier
                .cornerRadius(20.dp)
                .background(bg)
                .padding(vertical = 8.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(iconSize)
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = level?.let { "$it%${if (charging) "⚡" else ""}" } ?: "—",
                maxLines = 1,
                style = TextStyle(
                    color = fg,
                    fontSize = percentSp.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = label,
                maxLines = 1,
                style = TextStyle(
                    color = fg,
                    fontSize = 10.sp
                )
            )
        }
    }

    companion object {
        private val SIZE_1X1 = DpSize(56.dp, 56.dp)
        private val SIZE_2X1 = DpSize(140.dp, 56.dp)
        private val SIZE_2X2 = DpSize(120.dp, 120.dp)
        private val SIZE_2X3 = DpSize(200.dp, 120.dp)
        private val SIZE_2X4 = DpSize(270.dp, 120.dp)

        suspend fun refreshAll(context: Context) {
            AirPodsWidget().updateAll(context)
        }
    }
}

class AirPodsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AirPodsWidget()
}
