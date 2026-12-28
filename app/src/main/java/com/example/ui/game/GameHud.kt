package com.example.ui.game

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.LevelCurve
import com.example.game.MAX_LEVEL
import com.example.game.Tetromino
import com.example.ui.theme.ChakraPetchFontFamily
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

/**
 * Top arcade HUD styled directly after the user's attached screenshot:
 * BEST & SCORE deep-navy cyan-bordered bars + circular Pause button + LV/99 & audio/ranking bar.
 */
@Composable
fun GameHud(
    snapshot: GameSnapshot,
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    useCustomPlaylist: Boolean = false,
    playlistCount: Int = 0,
    currentTrackIndex: Int = -1,
    onTogglePause: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Row 1: BEST capsule + Pause button (matching screenshot top bar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScoreCapsule(
                label = "BEST",
                value = snapshot.bestScore.toString(),
                modifier = Modifier.weight(1f),
            )
            val canPause = snapshot.phase == GamePhase.PLAYING || snapshot.phase == GamePhase.PAUSED
            val isPaused = snapshot.phase == GamePhase.PAUSED
            // Prominent glowing cyan Pause / Resume button (min 48dp touch target)
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .then(
                        if (canPause) {
                            Modifier.shadow(8.dp, RoundedCornerShape(24.dp), ambientColor = PauseCyan, spotColor = PauseCyan)
                        } else {
                            Modifier
                        },
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (canPause) {
                            Brush.verticalGradient(listOf(PauseCyan, PauseBlue))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF1D3566), Color(0xFF112247)))
                        },
                    )
                    .border(
                        width = 1.8.dp,
                        color = if (canPause) Color.White.copy(alpha = 0.72f) else HudBorderCyan.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .clickable(enabled = canPause, onClick = onTogglePause)
                    .padding(horizontal = 12.dp)
                    .testTag("pause_button"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = stringResource(if (isPaused) R.string.hud_cd_resume else R.string.hud_cd_pause),
                        tint = if (canPause) Color(0xFF041838) else TextMutedBlue.copy(alpha = 0.55f),
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(if (isPaused) R.string.hud_resume else R.string.hud_pause),
                        color = if (canPause) Color(0xFF041838) else TextMutedBlue.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        // Row 2: SCORE capsule + compact utility icons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ScoreCapsule(
                label = "SCORE",
                value = snapshot.score.toString(),
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onOpenLeaderboard,
                modifier = Modifier.testTag("leaderboard_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = stringResource(R.string.hud_cd_leaderboard),
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(24.dp),
                )
            }
            IconButton(
                onClick = onToggleMusic,
                modifier = Modifier.testTag("music_toggle_button"),
            ) {
                Icon(
                    imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                    contentDescription = stringResource(if (musicEnabled) R.string.hud_cd_music_off else R.string.hud_cd_music_on),
                    tint = if (musicEnabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onToggleSfx,
                modifier = Modifier.testTag("sfx_toggle_button"),
            ) {
                Icon(
                    imageVector = if (sfxEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    contentDescription = stringResource(if (sfxEnabled) R.string.hud_cd_sfx_off else R.string.hud_cd_sfx_on),
                    tint = if (sfxEnabled) TextCyanLabel else TextMutedBlue.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Row 3: Mode-aware Level (01/99), progress bar, Lines (x/target 排) & BPM Tier badge
        val isStageMode = snapshot.gameMode == com.example.game.GameMode.STAGE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(HudNavyFill)
                .border(1.2.dp, HudBorderCyan.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (isStageMode) {
                    "LV ${snapshot.level.toString().padStart(2, '0')}/$MAX_LEVEL"
                } else {
                    stringResource(R.string.hud_single_level, snapshot.level)
                },
                color = Color(0xFFFFD54F),
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
            )
            if (snapshot.bonusMode) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (snapshot.combo >= 2) Color(0xFF4A3100) else Color(0xFF332600),
                        )
                        .border(
                            1.dp,
                            if (snapshot.combo >= 2) Color(0xFFFFE066) else Color(0xFFFFC107).copy(alpha = 0.75f),
                            RoundedCornerShape(6.dp),
                        )
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(if (snapshot.combo >= 2) R.string.bonus_combo_badge else R.string.bonus_short_tag),
                        color = Color(0xFFFFE066),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        maxLines = 1,
                    )
                }
            }
            val showSpeedProgress = !isStageMode && snapshot.singleSpeedUpEnabled
            if (isStageMode || showSpeedProgress) {
                val targetLines = if (isStageMode) snapshot.stageTargetLines else snapshot.singleSpeedStepLines
                LinearProgressIndicator(
                    progress = {
                        (snapshot.linesInCurrentLevel.toFloat() / targetLines.coerceAtLeast(1))
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (snapshot.bonusMode) Color(0xFFFFD54F) else HudBorderBright,
                    trackColor = Color(0xFF173164),
                )
                Text(
                    text = stringResource(R.string.hud_lines_progress, snapshot.linesInCurrentLevel, targetLines),
                    color = TextWhiteDigit,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.hud_lines_count, snapshot.lines),
                    color = TextWhiteDigit,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            val isPlayingCustom = useCustomPlaylist && playlistCount > 0
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF193572))
                    .border(
                        1.dp,
                        if (isPlayingCustom) Color(0xFFFFD54F).copy(alpha = 0.7f) else TextCyanLabel.copy(alpha = 0.5f),
                        RoundedCornerShape(6.dp),
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (isPlayingCustom) {
                        if (currentTrackIndex in 0 until playlistCount) {
                            "MP3 ${currentTrackIndex + 1}/$playlistCount"
                        } else {
                            "MP3 $playlistCount"
                        }
                    } else {
                        "${LevelCurve.tierLabel(snapshot.musicTier)} ${snapshot.musicBpm}"
                    },
                    color = if (isPlayingCustom) Color(0xFFFFE066) else TextCyanLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

@Composable
private fun ScoreCapsule(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(HudNavyFill)
            .border(1.8.dp, HudBorderCyan, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = TextCyanLabel,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = 1.6.sp,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            color = TextWhiteDigit,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            letterSpacing = 1.sp,
            maxLines = 1,
        )
    }
}

/**
 * Compact side panel card displaying HOLD or NEXT jewel pieces.
 */
@Composable
fun MiniPieceCard(
    title: String,
    pieces: List<Tetromino?>,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(HudNavyFill)
            .border(1.5.dp, HudBorderCyan.copy(alpha = 0.85f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            color = TextCyanLabel,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
        )
        pieces.forEach { piece ->
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (piece != null) {
                    Canvas(modifier = Modifier.size(44.dp, 30.dp)) {
                        val cells = piece.cells(0)
                        val minX = cells.minOf { it.x }
                        val maxX = cells.maxOf { it.x }
                        val minY = cells.minOf { it.y }
                        val maxY = cells.maxOf { it.y }
                        val pieceW = (maxX - minX + 1)
                        val pieceH = (maxY - minY + 1)
                        val cell = minOf(size.width / pieceW.coerceAtLeast(2), size.height / pieceH.coerceAtLeast(2))
                        val offsetX = (size.width - pieceW * cell) / 2f
                        val offsetY = (size.height - pieceH * cell) / 2f
                        for (pt in cells) {
                            drawJewelCell(
                                topLeft = Offset(offsetX + (pt.x - minX) * cell, offsetY + (pt.y - minY) * cell),
                                cellSize = cell,
                                palette = piece.palette,
                                alpha = if (dimmed) 0.45f else 1f,
                            )
                        }
                    }
                }
            }
        }
    }
}
