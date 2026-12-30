package com.example.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.HudBorderCyan
import com.example.ui.theme.HudNavyFill
import com.example.ui.theme.PauseBlue
import com.example.ui.theme.PauseCyan
import com.example.ui.theme.TextCyanLabel
import com.example.ui.theme.TextMutedBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Prominent mobile arcade controls with clear localized labels:
 * Left, Right (auto-repeat on hold), Rotate, and instant Hard Drop, plus compact Hold & Soft Drop.
 */
@Composable
fun TouchControls(
    enabled: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
    onRotate: () -> Unit,
    onHold: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Primary row: clear, large 左右移動 / 旋轉 / 直接下降 controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LabeledRepeatButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                label = stringResource(R.string.ctrl_left),
                contentDescription = stringResource(R.string.ctrl_left_cd),
                enabled = enabled,
                repeatDelayMs = 140L,
                repeatIntervalMs = 50L,
                onAction = onMoveLeft,
                modifier = Modifier
                    .weight(1.05f)
                    .testTag("btn_left"),
            )
            LabeledRepeatButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                label = stringResource(R.string.ctrl_right),
                contentDescription = stringResource(R.string.ctrl_right_cd),
                enabled = enabled,
                repeatDelayMs = 140L,
                repeatIntervalMs = 50L,
                onAction = onMoveRight,
                modifier = Modifier
                    .weight(1.05f)
                    .testTag("btn_right"),
            )
            LabeledActionButton(
                icon = Icons.Filled.RotateRight,
                label = stringResource(R.string.ctrl_rotate),
                contentDescription = stringResource(R.string.ctrl_rotate_cd),
                enabled = enabled,
                style = ButtonStyle.ROTATE,
                onClick = onRotate,
                modifier = Modifier
                    .weight(1.05f)
                    .testTag("btn_rotate"),
            )
            LabeledActionButton(
                icon = Icons.Filled.KeyboardDoubleArrowDown,
                label = stringResource(R.string.ctrl_hard_drop),
                contentDescription = stringResource(R.string.ctrl_hard_drop_cd),
                enabled = enabled,
                style = ButtonStyle.HARD_DROP,
                onClick = onHardDrop,
                modifier = Modifier
                    .weight(1.15f)
                    .testTag("btn_hard_drop"),
            )
        }

        // Secondary compact row: Hold & Soft Drop
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompactSecondaryRepeatButton(
                icon = Icons.Filled.KeyboardArrowDown,
                label = stringResource(R.string.ctrl_soft_drop),
                contentDescription = stringResource(R.string.ctrl_soft_drop_cd),
                enabled = enabled,
                onAction = onSoftDrop,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_soft_drop"),
            )
            CompactSecondaryButton(
                icon = Icons.Filled.SwapHoriz,
                label = stringResource(R.string.ctrl_hold),
                contentDescription = stringResource(R.string.ctrl_hold_cd),
                enabled = enabled,
                onClick = onHold,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_hold"),
            )
        }
    }
}

/**
 * Left-thumb arcade touch pad for landscape tablets: Left, Right (auto-repeat) and Soft Drop.
 */
@Composable
fun SideLeftTouchControls(
    enabled: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onSoftDrop: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val primaryHeight = if (large) 72.dp else 60.dp
    val secondaryHeight = if (large) 52.dp else 48.dp
    val iconSize = if (large) 32.dp else 28.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LabeledRepeatButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                label = stringResource(R.string.ctrl_left),
                contentDescription = stringResource(R.string.ctrl_left_cd),
                enabled = enabled,
                repeatDelayMs = 140L,
                repeatIntervalMs = 50L,
                onAction = onMoveLeft,
                buttonHeight = primaryHeight,
                iconSize = iconSize,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_left"),
            )
            LabeledRepeatButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                label = stringResource(R.string.ctrl_right),
                contentDescription = stringResource(R.string.ctrl_right_cd),
                enabled = enabled,
                repeatDelayMs = 140L,
                repeatIntervalMs = 50L,
                onAction = onMoveRight,
                buttonHeight = primaryHeight,
                iconSize = iconSize,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_right"),
            )
        }

        CompactSecondaryRepeatButton(
            icon = Icons.Filled.KeyboardArrowDown,
            label = stringResource(R.string.ctrl_soft_drop),
            contentDescription = stringResource(R.string.ctrl_soft_drop_cd),
            enabled = enabled,
            onAction = onSoftDrop,
            buttonHeight = secondaryHeight,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_soft_drop"),
        )
    }
}

/**
 * Right-thumb arcade touch pad for landscape tablets: Rotate, Hard Drop, and Hold.
 */
@Composable
fun SideRightTouchControls(
    enabled: Boolean,
    onRotate: () -> Unit,
    onHardDrop: () -> Unit,
    onHold: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val primaryHeight = if (large) 72.dp else 60.dp
    val secondaryHeight = if (large) 52.dp else 48.dp
    val iconSize = if (large) 32.dp else 28.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LabeledActionButton(
                icon = Icons.Filled.RotateRight,
                label = stringResource(R.string.ctrl_rotate),
                contentDescription = stringResource(R.string.ctrl_rotate_cd),
                enabled = enabled,
                style = ButtonStyle.ROTATE,
                onClick = onRotate,
                buttonHeight = primaryHeight,
                iconSize = iconSize,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_rotate"),
            )
            LabeledActionButton(
                icon = Icons.Filled.KeyboardDoubleArrowDown,
                label = stringResource(R.string.ctrl_hard_drop),
                contentDescription = stringResource(R.string.ctrl_hard_drop_cd),
                enabled = enabled,
                style = ButtonStyle.HARD_DROP,
                onClick = onHardDrop,
                buttonHeight = primaryHeight,
                iconSize = iconSize,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_hard_drop"),
            )
        }

        CompactSecondaryButton(
            icon = Icons.Filled.SwapHoriz,
            label = stringResource(R.string.ctrl_hold),
            contentDescription = stringResource(R.string.ctrl_hold_cd),
            enabled = enabled,
            onClick = onHold,
            buttonHeight = secondaryHeight,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_hold"),
        )
    }
}

private enum class ButtonStyle { ROTATE, HARD_DROP }

@Composable
private fun LabeledRepeatButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    repeatDelayMs: Long,
    repeatIntervalMs: Long,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 60.dp,
    iconSize: Dp = 28.dp,
) {
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E2960), HudNavyFill),
                ),
            )
            .border(
                width = 1.8.dp,
                color = if (enabled) HudBorderCyan else HudBorderCyan.copy(alpha = 0.28f),
                shape = shape,
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        onAction()
                        val job = scope.launch {
                            delay(repeatDelayMs)
                            while (isActive) {
                                onAction()
                                delay(repeatIntervalMs)
                            }
                        }
                        try {
                            tryAwaitRelease()
                        } finally {
                            job.cancel()
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) HudBorderBright else HudBorderCyan.copy(alpha = 0.35f),
                modifier = Modifier.size(iconSize),
            )
            Text(
                text = label,
                color = if (enabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LabeledActionButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    style: ButtonStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 60.dp,
    iconSize: Dp = 28.dp,
) {
    val shape = RoundedCornerShape(14.dp)
    val isDrop = style == ButtonStyle.HARD_DROP
    val bgBrush = when {
        !enabled -> Brush.verticalGradient(listOf(HudNavyFill, HudNavyFill))
        isDrop -> Brush.verticalGradient(listOf(PauseCyan, PauseBlue))
        else -> Brush.verticalGradient(listOf(Color(0xFF7B44E8), Color(0xFF3E1996)))
    }
    val borderColor = when {
        !enabled -> HudBorderCyan.copy(alpha = 0.28f)
        isDrop -> Color.White.copy(alpha = 0.8f)
        else -> Color(0xFFD2B2FF)
    }
    val fgColor = when {
        !enabled -> HudBorderCyan.copy(alpha = 0.35f)
        isDrop -> Color(0xFF041736)
        else -> Color.White
    }

    Box(
        modifier = modifier
            .height(buttonHeight)
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = if (isDrop) PauseCyan else Color(0xFF9E66FF),
                        spotColor = if (isDrop) PauseCyan else Color(0xFF9E66FF),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(bgBrush)
            .border(width = 2.dp, color = borderColor, shape = shape)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fgColor,
                modifier = Modifier.size(iconSize),
            )
            Text(
                text = label,
                color = fgColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CompactSecondaryRepeatButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 48.dp,
) {
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(shape)
            .background(HudNavyFill.copy(alpha = 0.9f))
            .border(
                width = 1.2.dp,
                color = if (enabled) HudBorderCyan.copy(alpha = 0.72f) else HudBorderCyan.copy(alpha = 0.25f),
                shape = shape,
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        onAction()
                        val job = scope.launch {
                            delay(75L)
                            while (isActive) {
                                onAction()
                                delay(42L)
                            }
                        }
                        try {
                            tryAwaitRelease()
                        } finally {
                            job.cancel()
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                color = if (enabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CompactSecondaryButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 48.dp,
) {
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(shape)
            .background(HudNavyFill.copy(alpha = 0.9f))
            .border(
                width = 1.2.dp,
                color = if (enabled) HudBorderCyan.copy(alpha = 0.72f) else HudBorderCyan.copy(alpha = 0.25f),
                shape = shape,
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                color = if (enabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
