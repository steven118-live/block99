package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameAction
import com.example.data.GameKeyBindings
import com.example.data.formatAndroidKeyLabel
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldRank
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.HudBorderCyan
import com.example.ui.theme.HudNavyFill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PauseBlue
import com.example.ui.theme.PauseCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextCyanLabel
import com.example.ui.theme.TextMutedBlue
import com.example.ui.theme.TextWhiteDigit

@Composable
fun KeyBindingsEditorOverlay(
    keyBindings: GameKeyBindings,
    onBindKey: (GameAction, Int) -> Unit,
    onResetBindings: () -> Unit,
    onRegisterKeyCapture: (((Int?) -> Unit)?) -> Unit,
    onDismiss: () -> Unit,
) {
    var listeningAction by remember { mutableStateOf<GameAction?>(null) }
    var feedbackText by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val firstRowFocus = remember { FocusRequester() }

    val boundOkTemplate = stringResource(R.string.keybind_updated_notice)
    val swappedTemplate = stringResource(R.string.keybind_swapped_notice)
    val canceledNotice = stringResource(R.string.keybind_canceled_notice)
    val resetNotice = stringResource(R.string.keybind_reset_notice)

    val actionLabels = mapOf(
        GameAction.MOVE_LEFT to stringResource(R.string.tv_hint_move_left),
        GameAction.MOVE_RIGHT to stringResource(R.string.tv_hint_move_right),
        GameAction.SOFT_DROP to stringResource(R.string.tv_hint_soft),
        GameAction.ROTATE to stringResource(R.string.tv_hint_rotate),
        GameAction.HARD_DROP to stringResource(R.string.tv_hint_drop),
        GameAction.HOLD to stringResource(R.string.tv_hint_hold),
        GameAction.PAUSE to stringResource(R.string.tv_hint_pause),
    )

    BackHandler {
        if (listeningAction != null) {
            listeningAction = null
            feedbackText = canceledNotice
            feedbackIsError = false
        } else {
            onDismiss()
        }
    }

    // Wire hardware key capture into MainActivity while actively waiting for a remote/gamepad button press
    DisposableEffect(listeningAction) {
        val currentAction = listeningAction
        if (currentAction != null) {
            onRegisterKeyCapture { capturedKeyCode ->
                if (capturedKeyCode == null) {
                    listeningAction = null
                    feedbackText = canceledNotice
                    feedbackIsError = false
                } else {
                    val existingOwner = GameAction.entries.firstOrNull {
                        it != currentAction && keyBindings.keyFor(it) == capturedKeyCode
                    }
                    onBindKey(currentAction, capturedKeyCode)
                    val label = formatAndroidKeyLabel(capturedKeyCode)
                    val actionTitle = actionLabels[currentAction].orEmpty()
                    feedbackText = if (existingOwner != null) {
                        val otherTitle = actionLabels[existingOwner].orEmpty()
                        swappedTemplate.format(actionTitle, label, otherTitle)
                    } else {
                        boundOkTemplate.format(actionTitle, label)
                    }
                    feedbackIsError = false
                    listeningAction = null
                }
            }
        } else {
            onRegisterKeyCapture(null)
        }
        onDispose {
            onRegisterKeyCapture(null)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { firstRowFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD4050D26))
            .focusGroup()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(HudNavyFill)
                .border(2.dp, HudBorderCyan, RoundedCornerShape(18.dp))
                .padding(18.dp)
                .verticalScroll(rememberScrollState())
                .testTag("key_bindings_editor_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Gamepad, contentDescription = null, tint = GoldRank, modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.keybind_editor_title),
                        color = TextWhiteDigit,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                }
                IconButton(
                    onClick = {
                        listeningAction = null
                        onDismiss()
                    },
                    modifier = Modifier
                        .tvFocusHighlight(CircleShape)
                        .testTag("close_key_bindings_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_keybind), tint = TextCyanLabel)
                }
            }

            Text(
                text = if (listeningAction != null) {
                    stringResource(R.string.keybind_listening_prompt, actionLabels[listeningAction].orEmpty())
                } else {
                    stringResource(R.string.keybind_editor_hint)
                },
                color = if (listeningAction != null) GoldRank else TextMutedBlue,
                fontWeight = if (listeningAction != null) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GameAction.entries.forEachIndexed { idx, action ->
                    val isListening = listeningAction == action
                    val keyLabel = keyBindings.displayLabel(action)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (idx == 0) Modifier.focusRequester(firstRowFocus) else Modifier)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isListening) Color(0xFF3A2B08) else Color(0xFF0A1D47))
                            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable {
                                feedbackText = null
                                listeningAction = if (isListening) null else action
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("keybind_row_${action.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = actionIcon(action),
                                contentDescription = null,
                                tint = if (isListening) GoldRank else TextCyanLabel,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = actionLabels[action].orEmpty(),
                                color = if (isListening) GoldRank else TextWhiteDigit,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isListening) GoldRank else Color(0xFF14316B))
                                .border(1.dp, HudBorderCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (isListening) stringResource(R.string.keybind_press_any) else keyLabel,
                                color = if (isListening) Color(0xFF1F1600) else TextCyanLabel,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (feedbackText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = feedbackText.orEmpty(),
                    color = if (feedbackIsError) ErrorCoral else SuccessGreen,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        listeningAction = null
                        onResetBindings()
                        feedbackText = resetNotice
                        feedbackIsError = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HudBorderCyan.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(0.45f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("reset_key_bindings_button"),
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = ErrorCoral, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_reset_default_keys),
                        color = ErrorCoral,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
                Button(
                    onClick = {
                        listeningAction = null
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color(0xFF041736),
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(0.55f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(PauseCyan, HudBorderBright, PauseBlue)))
                        .testTag("done_key_bindings_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_done),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun actionIcon(action: GameAction): ImageVector = when (action) {
    GameAction.MOVE_LEFT -> Icons.AutoMirrored.Filled.KeyboardArrowLeft
    GameAction.MOVE_RIGHT -> Icons.AutoMirrored.Filled.KeyboardArrowRight
    GameAction.SOFT_DROP -> Icons.Filled.KeyboardArrowDown
    GameAction.ROTATE -> Icons.Filled.RotateRight
    GameAction.HARD_DROP -> Icons.Filled.KeyboardDoubleArrowDown
    GameAction.HOLD -> Icons.Filled.SwapHoriz
    GameAction.PAUSE -> Icons.Filled.Pause
}
