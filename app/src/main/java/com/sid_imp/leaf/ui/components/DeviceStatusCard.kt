package com.sid_imp.leaf.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sid_imp.leaf.R
import com.sid_imp.leaf.fastboot.DeviceInfo
import com.sid_imp.leaf.fastboot.FastbootMode
import com.sid_imp.leaf.ui.theme.*

@Composable
fun DeviceStatusCard(
    mode: FastbootMode,
    deviceInfo: DeviceInfo?,
    onRefreshScan: () -> Unit,
    isAdbAwaitingAuth: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isFastbootConnected = mode.isBootloaderOrFastbootd
    val isAdbConnected = mode.isAdbConnected
    val isConnected = isFastbootConnected || isAdbConnected || mode == FastbootMode.OS_MTP

    val palette = LocalLeafPalette.current
    val targetAccent = when (mode) {
        FastbootMode.BOOTLOADER, FastbootMode.FASTBOOTD -> palette.primary
        FastbootMode.ADB_SIDELOAD -> palette.secondary
        FastbootMode.ADB_RECOVERY, FastbootMode.ADB, FastbootMode.OS_MTP -> palette.mint
        FastbootMode.RECONNECTING -> palette.secondary
        FastbootMode.DISCONNECTED -> if (isAdbAwaitingAuth) OneUiAmber else OneUiDangerRed
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(220),
        label = "oneUiStatusAccent"
    )

    val containerBg by animateColorAsState(
        targetValue = when {
            isConnected -> accentColor.copy(alpha = 0.14f)
            mode == FastbootMode.RECONNECTING -> palette.secondary.copy(alpha = 0.14f)
            isAdbAwaitingAuth -> OneUiAmberSurface
            else -> palette.surface
        },
        animationSpec = tween(220),
        label = "oneUiStatusBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isConnected || mode == FastbootMode.RECONNECTING -> accentColor.copy(alpha = 0.45f)
            isAdbAwaitingAuth -> OneUiAmber.copy(alpha = 0.45f)
            else -> palette.border
        },
        animationSpec = tween(220),
        label = "oneUiStatusBorder"
    )

    val badgeIcon = when {
        mode == FastbootMode.ADB_SIDELOAD -> Icons.Default.SystemUpdate
        isFastbootConnected -> Icons.Default.Bolt
        isAdbConnected || mode == FastbootMode.OS_MTP -> Icons.Default.Usb
        else -> Icons.Default.UsbOff
    }

    val titleText = when (mode) {
        FastbootMode.BOOTLOADER -> stringResource(R.string.status_bootloader_ready)
        FastbootMode.FASTBOOTD -> stringResource(R.string.status_fastbootd_ready)
        FastbootMode.ADB_SIDELOAD -> stringResource(R.string.status_sideload_ready)
        FastbootMode.ADB_RECOVERY -> stringResource(R.string.status_recovery_adb_ready)
        FastbootMode.ADB -> stringResource(R.string.status_adb_connected)
        FastbootMode.OS_MTP -> "File Transfer (MTP) Ready"
        FastbootMode.RECONNECTING -> stringResource(R.string.status_reconnecting)
        FastbootMode.DISCONNECTED -> if (isAdbAwaitingAuth) {
            stringResource(R.string.status_waiting_usb_allow)
        } else {
            stringResource(R.string.status_no_phone)
        }
    }

    // Never display device serial number for privacy
    val subtitleText = when (mode) {
        FastbootMode.BOOTLOADER, FastbootMode.FASTBOOTD -> {
            val slotSuffix = deviceInfo?.currentSlot?.takeIf {
                it.equals("a", true) || it.equals("b", true)
            }?.uppercase()?.let { " • " + stringResource(R.string.sub_slot_label, it) } ?: ""
            if (deviceInfo != null && deviceInfo.productName != "Unknown") {
                "${deviceInfo.productName}$slotSuffix"
            } else {
                stringResource(R.string.sub_connected_usb_otg) + slotSuffix
            }
        }
        FastbootMode.ADB_SIDELOAD -> {
            if (deviceInfo != null && deviceInfo.productName != "Unknown" && deviceInfo.productName != "Recovery Sideload") {
                "${deviceInfo.productName} • Recovery Sideload"
            } else {
                stringResource(R.string.sub_ready_sideload)
            }
        }
        FastbootMode.ADB_RECOVERY -> {
            if (deviceInfo != null && deviceInfo.productName != "Unknown" && deviceInfo.productName != "ADB Recovery") {
                "${deviceInfo.productName} • Recovery"
            } else {
                stringResource(R.string.sub_recovery_adb_active)
            }
        }
        FastbootMode.ADB -> {
            if (deviceInfo != null && deviceInfo.productName != "Unknown") {
                "${deviceInfo.productName} • ADB"
            } else {
                stringResource(R.string.sub_adb_device_ready)
            }
        }
        FastbootMode.OS_MTP -> {
            val name = deviceInfo?.productName?.takeIf { it.isNotBlank() && it != "Unknown" } ?: "Android Device"
            "$name • OS File Transfer (MTP)"
        }
        FastbootMode.RECONNECTING -> stringResource(R.string.sub_waiting_reconnect)
        FastbootMode.DISCONNECTED -> {
            if (isAdbAwaitingAuth) {
                stringResource(R.string.sub_tap_allow_usb)
            } else {
                stringResource(R.string.sub_plug_cable)
            }
        }
    }

    val isPulsing = mode == FastbootMode.RECONNECTING || isAdbAwaitingAuth
    val dotAlpha = if (isPulsing) {
        val infinite = rememberInfiniteTransition(label = "statusPulse")
        val a by infinite.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "statusDotAlpha"
        )
        a
    } else {
        1f
    }

    val metrics = LocalLeafUiMetrics.current
    val readableAccent = readableAccentOnDark(accentColor)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(metrics.cardCornerRadiusDp.dp))
            .background(containerBg)
            .border(1.dp, borderColor, androidx.compose.foundation.shape.RoundedCornerShape(metrics.cardCornerRadiusDp.dp))
            .oneUiBounceClick(pressedScale = 0.975f, onClick = onRefreshScan)
            .padding(
                horizontal = metrics.cardPaddingDp.dp,
                vertical = (metrics.innerCardPaddingDp).dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            val iconCircleBg = if (mode == FastbootMode.DISCONNECTED && !isAdbAwaitingAuth) {
                OneUiDangerBadge
            } else {
                accentColor.copy(alpha = 0.20f)
            }
            Box(
                modifier = Modifier
                    .size(metrics.badgeMediumSizeDp.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .background(iconCircleBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = readableAccent,
                    modifier = Modifier.size((metrics.badgeMediumSizeDp * 0.50f).dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    fontFamily = IosRoundedFontFamily,
                    fontSize = metrics.bodySp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = readableAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitleText,
                    fontFamily = IosRoundedFontFamily,
                    fontSize = metrics.subtitleSp.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isAdbAwaitingAuth && !isConnected) OneUiAmber else OneUiTextSecondary,
                    maxLines = if (metrics.isCompactWidth) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(10.dp)
                .graphicsLayer { alpha = dotAlpha }
                .clip(CircleShape)
                .background(readableAccent)
        )
    }
}
