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
import com.pixelpods.app.protocol.AirPodsModel

object AirPodsDrawables {
    @DrawableRes
    fun leftPod(model: AirPodsModel): Int = when (model) {
        AirPodsModel.AIRPODS_1,
        AirPodsModel.AIRPODS_2 -> R.drawable.ic_airpods_12_left
        AirPodsModel.AIRPODS_3 -> R.drawable.ic_airpods_3_left
        AirPodsModel.AIRPODS_PRO_1 -> R.drawable.ic_airpods_pro_1_left
        AirPodsModel.AIRPODS_PRO_2_LIGHTNING,
        AirPodsModel.AIRPODS_PRO_2_USBC -> R.drawable.ic_airpods_pro_2_left
        AirPodsModel.AIRPODS_PRO_3 -> R.drawable.ic_airpods_pro_3_left
        AirPodsModel.AIRPODS_4,
        AirPodsModel.AIRPODS_4_ANC,
        AirPodsModel.AIRPODS_5,
        AirPodsModel.AIRPODS_5_ANC,
        AirPodsModel.UNKNOWN -> R.drawable.ic_airpod4_left
    }

    @DrawableRes
    fun rightPod(model: AirPodsModel): Int = when (model) {
        AirPodsModel.AIRPODS_1,
        AirPodsModel.AIRPODS_2 -> R.drawable.ic_airpods_12_right
        AirPodsModel.AIRPODS_3 -> R.drawable.ic_airpods_3_right
        AirPodsModel.AIRPODS_PRO_1 -> R.drawable.ic_airpods_pro_1_right
        AirPodsModel.AIRPODS_PRO_2_LIGHTNING,
        AirPodsModel.AIRPODS_PRO_2_USBC -> R.drawable.ic_airpods_pro_2_right
        AirPodsModel.AIRPODS_PRO_3 -> R.drawable.ic_airpods_pro_3_right
        AirPodsModel.AIRPODS_4,
        AirPodsModel.AIRPODS_4_ANC,
        AirPodsModel.AIRPODS_5,
        AirPodsModel.AIRPODS_5_ANC,
        AirPodsModel.UNKNOWN -> R.drawable.ic_airpod4_right
    }

    @DrawableRes
    fun case(model: AirPodsModel): Int = when (model) {
        AirPodsModel.AIRPODS_1,
        AirPodsModel.AIRPODS_2 -> R.drawable.ic_airpods_12_case
        AirPodsModel.AIRPODS_3 -> R.drawable.ic_airpods_3_case
        AirPodsModel.AIRPODS_PRO_1 -> R.drawable.ic_airpods_pro_1_case
        AirPodsModel.AIRPODS_PRO_2_LIGHTNING,
        AirPodsModel.AIRPODS_PRO_2_USBC -> R.drawable.ic_airpods_pro_2_case
        AirPodsModel.AIRPODS_PRO_3 -> R.drawable.ic_airpods_pro_3_case
        AirPodsModel.AIRPODS_4,
        AirPodsModel.AIRPODS_4_ANC,
        AirPodsModel.AIRPODS_5,
        AirPodsModel.AIRPODS_5_ANC,
        AirPodsModel.UNKNOWN -> R.drawable.ic_airpods4_case
    }
}

@Composable
fun AirPodIcon(
    model: AirPodsModel,
    isLeft: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    Image(
        painter = painterResource(
            id = if (isLeft) AirPodsDrawables.leftPod(model) else AirPodsDrawables.rightPod(model)
        ),
        contentDescription = if (isLeft) "Левый ${model.displayName}" else "Правый ${model.displayName}",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun AirPodsCaseIcon(
    model: AirPodsModel,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    Image(
        painter = painterResource(id = AirPodsDrawables.case(model)),
        contentDescription = "Зарядный кейс ${model.displayName}",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun AirPod4Icon(
    isLeft: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) = AirPodIcon(model = AirPodsModel.AIRPODS_4, isLeft = isLeft, modifier = modifier, size = size)

@Composable
fun AirPods4CaseIcon(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) = AirPodsCaseIcon(model = AirPodsModel.AIRPODS_4, modifier = modifier, size = size)
