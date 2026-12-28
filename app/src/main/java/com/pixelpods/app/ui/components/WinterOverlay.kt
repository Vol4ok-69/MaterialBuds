package com.pixelpods.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Returns true during the New Year / winter holiday season:
 * December 15 through January 15 (local system time).
 */
fun isNewYearSeason(calendar: Calendar = Calendar.getInstance()): Boolean {
    val month = calendar.get(Calendar.MONTH)
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    return (month == Calendar.DECEMBER && day >= 15) ||
        (month == Calendar.JANUARY && day <= 15)
}

private data class Snowflake(
    val xSeed: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speed: Float,
    val alpha: Float,
    val swayAmp: Float,
    val swayPhase: Float
)

/**
 * Calm, minimal falling snow background rendered on a single Canvas.
 * Runs smoothly with zero per-frame allocations and only mounts during Dec 15 – Jan 15.
 */
@Composable
fun SnowfallBackground(modifier: Modifier = Modifier) {
    val flakes = remember {
        val rng = Random(2027)
        List(36) {
            Snowflake(
                xSeed = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                radiusDp = 1.4f + rng.nextFloat() * 2.2f,
                speed = 0.55f + rng.nextFloat() * 0.9f,
                alpha = 0.16f + rng.nextFloat() * 0.30f,
                swayAmp = 0.012f + rng.nextFloat() * 0.022f,
                swayPhase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "snowfall")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snowProgress"
    )

    val flakeColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        for (flake in flakes) {
            val yNorm = (flake.yOffset + progress * flake.speed) % 1f
            val sway = sin((progress * 2f * PI.toFloat() * flake.speed) + flake.swayPhase) * flake.swayAmp
            val x = ((flake.xSeed + sway) % 1f + 1f) % 1f * w
            val y = yNorm * h
            drawCircle(
                color = flakeColor.copy(alpha = flake.alpha),
                radius = flake.radiusDp * density,
                center = Offset(x, y)
            )
        }
    }
}
