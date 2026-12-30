package com.example.ui.game

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameAction
import com.example.data.GameKeyBindings
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.LevelCurve
import com.example.game.MAX_LEVEL
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.GoldRank
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.HudBorderCyan
import com.example.ui.theme.HudNavyFill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PauseBlue
import com.example.ui.theme.PauseCyan
import com.example.ui.theme.TextCyanLabel
import com.example.ui.theme.TextMutedBlue
import com.example.ui.theme.TextWhiteDigit

fun isTelevisionDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
}

/**
 * Adds a high-contrast gold focus ring and subtle scale feedback when focused via D-pad / TV remote / gamepad.
 * Has zero visual effect on touch-only mobile screens when not focused.
 */
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(12.dp),
    focusColor: Color = GoldRank,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    this
        .zIndex(if (isFocused) 2f else 0f)
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .scale(if (isFocused) 1.035f else 1f)
        .drawWithContent {
            drawContent()
            if (isFocused) {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = focusColor.copy(alpha = 0.16f),
                    style = Fill,
                )
                drawOutline(
                    outline = outline,
                    color = focusColor,
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
}

/**
 * Prevents single-line text fields from trapping Android TV / D-pad Up and Down navigation.
 * Moves focus to the adjacent vertical control (falling back to Next/Previous) and hides the IME,
 * while keeping OK/Enter and Left/Right available for editing text inside the field.
 */
fun Modifier.tvTextFieldFocusNavigation(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    this.onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionDown -> {
                keyboardController?.hide()
                if (!focusManager.moveFocus(FocusDirection.Down)) {
                    focusManager.moveFocus(FocusDirection.Next)
                }
                true
            }
            Key.DirectionUp -> {
                keyboardController?.hide()
                if (!focusManager.moveFocus(FocusDirection.Up)) {
                    focusManager.moveFocus(FocusDirection.Previous)
                }
                true
            }
            else -> false
        }
    }
}

/**
 * Compact vertical HUD panel used in widescreen, landscape tablet, and Android TV layouts (left of the board).
 */
@Composable
fun TvHudSidePanel(
    snapshot: GameSnapshot,
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    useCustomPlaylist: Boolean,
    playlistCount: Int,
    currentTrackIndex: Int,
    onTogglePause: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onHoldClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    compactForTouch: Boolean = false,
    showHoldCard: Boolean = true,
    interactive: Boolean = true,
) {
    val isStageMode = snapshot.gameMode == GameMode.STAGE
    val showSpeedProgress = !isStageMode && snapshot.singleSpeedUpEnabled
    val isPlayingCustom = useCustomPlaylist && playlistCount > 0

    Column(
        modifier = if (compactForTouch) modifier.verticalScroll(rememberScrollState()) else modifier,
        verticalArrangement = Arrangement.spacedBy(if (compactForTouch) 6.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (compactForTouch) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CompactStatCard(
                    label = "BEST",
                    value = snapshot.bestScore.toString(),
                    valueColor = GoldRank,
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
                CompactStatCard(
                    label = "SCORE",
                    value = snapshot.score.toString(),
                    valueColor = TextCyanLabel,
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            CompactStatCard("BEST", snapshot.bestScore.toString(), GoldRank)
            CompactStatCard("SCORE", snapshot.score.toString(), TextCyanLabel)
        }

        // Level + Progress + Lines + BGM Badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(HudNavyFill)
                .border(1.4.dp, HudBorderCyan.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = if (compactForTouch) 6.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactForTouch) 4.dp else 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isStageMode) {
                        "LV ${snapshot.level.toString().padStart(2, '0')}/$MAX_LEVEL"
                    } else {
                        stringResource(R.string.hud_single_level, snapshot.level)
                    },
                    color = GoldRank,
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                )
                if (snapshot.bonusMode) {
                    Text(
                        text = stringResource(if (snapshot.combo >= 2) R.string.bonus_combo_badge else R.string.bonus_short_tag),
                        color = Color(0xFFFFE066),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (snapshot.combo >= 2) Color(0xFF4A3100) else Color(0xFF332600))
                            .border(1.dp, Color(0xFFFFC107).copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }

            if (isStageMode || showSpeedProgress) {
                val targetLines = if (isStageMode) snapshot.stageTargetLines else snapshot.singleSpeedStepLines
                LinearProgressIndicator(
                    progress = { (snapshot.linesInCurrentLevel.toFloat() / targetLines.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (snapshot.bonusMode) GoldRank else HudBorderBright,
                    trackColor = Color(0xFF173164),
                )
                Text(
                    text = stringResource(R.string.hud_lines_progress, snapshot.linesInCurrentLevel, targetLines),
                    color = TextWhiteDigit,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            } else {
                Text(
                    text = stringResource(R.string.hud_lines_count, snapshot.lines),
                    color = TextWhiteDigit,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }

            Text(
                text = if (isPlayingCustom) {
                    if (currentTrackIndex in 0 until playlistCount) {
                        "MP3 ${currentTrackIndex + 1}/$playlistCount"
                    } else {
                        "MP3 $playlistCount"
                    }
                } else {
                    "${LevelCurve.tierLabel(snapshot.musicTier)} ${snapshot.musicBpm} BPM"
                },
                color = if (isPlayingCustom) Color(0xFFFFE066) else TextCyanLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // HOLD card (optional on compact landscape tablets where it can live in the right column)
        if (showHoldCard) {
            MiniPieceCard(
                title = "HOLD",
                pieces = listOf(snapshot.holdPiece),
                dimmed = !snapshot.canHold,
                onClick = onHoldClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!compactForTouch) {
            Spacer(modifier = Modifier.weight(1f))
        }

        // Pause / Resume pill button
        val canPause = interactive && (snapshot.phase == GamePhase.PLAYING || snapshot.phase == GamePhase.PAUSED)
        val isPaused = snapshot.phase == GamePhase.PAUSED
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .tvFocusHighlight(RoundedCornerShape(24.dp))
                .then(
                    if (canPause) {
                        Modifier.shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = PauseCyan, spotColor = PauseCyan)
                    } else {
                        Modifier
                    },
                )
                .clip(RoundedCornerShape(24.dp))
                .background(
                    if (canPause) Brush.verticalGradient(listOf(PauseCyan, PauseBlue))
                    else Brush.verticalGradient(listOf(Color(0xFF1D3566), Color(0xFF112247))),
                )
                .border(
                    width = 1.6.dp,
                    color = if (canPause) Color.White.copy(alpha = 0.72f) else HudBorderCyan.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(24.dp),
                )
                .clickable(enabled = canPause, onClick = onTogglePause)
                .testTag("tv_pause_button"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = stringResource(if (isPaused) R.string.hud_cd_resume else R.string.hud_cd_pause),
                    tint = if (canPause) Color(0xFF041838) else TextMutedBlue.copy(alpha = 0.55f),
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(if (isPaused) R.string.hud_resume else R.string.hud_pause),
                    color = if (canPause) Color(0xFF041838) else TextMutedBlue.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        // Utility icon buttons row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(HudNavyFill)
                .border(1.dp, HudBorderCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onOpenLeaderboard,
                enabled = interactive,
                modifier = Modifier
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .testTag("tv_leaderboard_button"),
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = stringResource(R.string.hud_cd_leaderboard), tint = GoldRank)
            }
            IconButton(
                onClick = onToggleMusic,
                enabled = interactive,
                modifier = Modifier
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .testTag("tv_music_toggle_button"),
            ) {
                Icon(
                    imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                    contentDescription = stringResource(if (musicEnabled) R.string.hud_cd_music_off else R.string.hud_cd_music_on),
                    tint = if (musicEnabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.55f),
                )
            }
            IconButton(
                onClick = onToggleSfx,
                enabled = interactive,
                modifier = Modifier
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .testTag("tv_sfx_toggle_button"),
            ) {
                Icon(
                    imageVector = if (sfxEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    contentDescription = stringResource(if (sfxEnabled) R.string.hud_cd_sfx_off else R.string.hud_cd_sfx_on),
                    tint = if (sfxEnabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.55f),
                )
            }
        }
    }
}

@Composable
private fun CompactStatCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(HudNavyFill)
            .border(1.6.dp, HudBorderCyan, RoundedCornerShape(12.dp))
            .padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 5.dp else 8.dp,
            ),
    ) {
        Text(
            text = label,
            color = TextCyanLabel,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 10.sp else 11.sp,
            letterSpacing = if (compact) 1.sp else 1.4.sp,
            maxLines = 1,
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 16.sp else 20.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Clean remote / gamepad control legend displayed beside the board on Android TV & widescreen layouts.
 */
@Composable
fun TvControlsLegendCard(
    keyBindings: GameKeyBindings = GameKeyBindings.defaults(),
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(HudNavyFill)
            .border(1.2.dp, HudBorderCyan.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(Icons.Filled.Tv, contentDescription = null, tint = GoldRank, modifier = Modifier.size(16.dp))
            Text(
                text = stringResource(R.string.tv_hint_title),
                color = GoldRank,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LegendKeyRow(
            keyLabel = "${keyBindings.displayLabel(GameAction.MOVE_LEFT)} ${keyBindings.displayLabel(GameAction.MOVE_RIGHT)}",
            actionLabel = stringResource(R.string.tv_hint_move),
        )
        LegendKeyRow(
            keyLabel = keyBindings.displayLabel(GameAction.ROTATE),
            actionLabel = stringResource(R.string.tv_hint_rotate),
        )
        LegendKeyRow(
            keyLabel = keyBindings.displayLabel(GameAction.SOFT_DROP),
            actionLabel = stringResource(R.string.tv_hint_soft),
        )
        LegendKeyRow(
            keyLabel = keyBindings.displayLabel(GameAction.HARD_DROP),
            actionLabel = stringResource(R.string.tv_hint_drop),
        )
        LegendKeyRow(
            keyLabel = keyBindings.displayLabel(GameAction.HOLD),
            actionLabel = stringResource(R.string.tv_hint_hold),
        )
        LegendKeyRow(
            keyLabel = keyBindings.displayLabel(GameAction.PAUSE),
            actionLabel = stringResource(R.string.tv_hint_pause),
        )
    }
}

@Composable
private fun LegendKeyRow(keyLabel: String, actionLabel: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF14316B))
                .border(1.dp, HudBorderCyan.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp),
        ) {
            Text(
                text = keyLabel,
                color = TextCyanLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
            )
        }
        Text(
            text = actionLabel,
            color = TextWhiteDigit,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
