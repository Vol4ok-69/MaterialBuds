package com.pixelpods.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pixelpods.app.R
import com.pixelpods.app.protocol.BudsState

/**
 * Single mapping point for OnePlus Buds 4 earbud and charging case drawables.
 */
object BudsDrawables {
    @DrawableRes
    fun leftPod(modelName: String = BudsState.DEFAULT_DEVICE_NAME): Int =
        R.drawable.ic_oneplus_buds4_left

    @DrawableRes
    fun rightPod(modelName: String = BudsState.DEFAULT_DEVICE_NAME): Int =
        R.drawable.ic_oneplus_buds4_right

    @DrawableRes
    fun case(modelName: String = BudsState.DEFAULT_DEVICE_NAME): Int =
        R.drawable.ic_oneplus_buds4_case
}

@Composable
fun BudIcon(
    isLeft: Boolean,
    modelName: String = BudsState.DEFAULT_DEVICE_NAME,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    Image(
        painter = painterResource(
            id = if (isLeft) BudsDrawables.leftPod(modelName) else BudsDrawables.rightPod(modelName)
        ),
        contentDescription = if (isLeft) "Левый $modelName" else "Правый $modelName",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun BudsCaseIcon(
    modelName: String = BudsState.DEFAULT_DEVICE_NAME,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    Image(
        painter = painterResource(id = BudsDrawables.case(modelName)),
        contentDescription = "Зарядный кейс $modelName",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
