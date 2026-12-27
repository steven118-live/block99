package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LeaderboardEntry
import com.example.data.MAX_PLAYLIST_SIZE
import com.example.data.PlaylistTrack
import com.example.data.UiState
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.LevelCurve
import com.example.game.MAX_LEVEL
import com.example.game.MAX_STAGE_TARGET_LINES
import com.example.game.MIN_STAGE_TARGET_LINES
import com.example.game.STAGE_LINE_PRESETS
import com.example.game.SavedGameState
import com.example.ui.theme.BronzeRank
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldRank
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.HudBorderCyan
import com.example.ui.theme.HudNavyFill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PauseBlue
import com.example.ui.theme.PauseCyan
import com.example.ui.theme.SilverRank
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextCyanLabel
import com.example.ui.theme.TextMutedBlue
import com.example.ui.theme.TextWhiteDigit

@Composable
fun ReadyOverlay(
    playerName: String,
    selectedMode: GameMode,
    selectedStageTarget: Int,
    bonusModeEnabled: Boolean,
    selectedLevel: Int,
    highestUnlockedLevel: Int,
    bestScore: Long,
    savedGame: SavedGameState?,
    useCustomPlaylist: Boolean,
    playlistCount: Int,
    currentTrackIndex: Int,
    customMusicNotice: CustomMusicNotice?,
    selectedLanguageTag: String,
    onPlayerNameChange: (String) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectStageTarget: (Int) -> Unit,
    onToggleBonusMode: (Boolean) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onToggleUseCustomPlaylist: (Boolean) -> Unit,
    onEditPlaylist: () -> Unit,
    onResumeSaved: () -> Unit,
    onStart: () -> Unit,
    onResetAll: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenLeaderboard: () -> Unit,
) {
    var nameDraft by remember(playerName) { mutableStateOf(playerName) }
    var customTargetDraft by remember {
        mutableStateOf(
            if (selectedStageTarget in STAGE_LINE_PRESETS) "" else selectedStageTarget.toString(),
        )
    }
    var levelDraft by remember { mutableStateOf(selectedLevel.toString()) }
    var resetNoticeVisible by remember { mutableStateOf(false) }
    val defaultPlayerName = stringResource(R.string.default_player_name)

    OverlayBackdrop {
        NeonModalCard(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .testTag("ready_overlay"),
        ) {
            Text(
                text = "BLOCK RUSH 99",
                color = TextCyanLabel,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 1.6.sp,
            )
            Text(
                text = stringResource(R.string.game_title_display),
                color = TextWhiteDigit,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.best_record, bestScore),
                color = GoldRank,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )

            // Resume Saved Game Banner (shown whenever an interrupted save exists in either mode)
            if (savedGame != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF14356F))
                        .border(1.8.dp, SuccessGreen.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdded,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.saved_detected_title),
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                    val savedModeLabel = gameModeLabel(savedGame.gameMode)
                    val bonusTag = if (savedGame.bonusMode) stringResource(R.string.bonus_dot_tag) else ""
                    val progressText = if (savedGame.gameMode == GameMode.STAGE) {
                        stringResource(
                            R.string.saved_progress_stage,
                            savedModeLabel,
                            bonusTag,
                            savedGame.level,
                            savedGame.linesInCurrentLevel,
                            savedGame.stageTargetLines,
                            savedGame.score,
                        )
                    } else {
                        stringResource(
                            R.string.saved_progress_single,
                            savedModeLabel,
                            bonusTag,
                            savedGame.level,
                            savedGame.lines,
                            savedGame.score,
                        )
                    }
                    Text(
                        text = progressText,
                        color = TextWhiteDigit,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                    )
                    Button(
                        onClick = onResumeSaved,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color(0xFF041D12),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("resume_saved_button"),
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.resume_saved_btn), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Switcher
            Text(
                text = stringResource(R.string.select_mode_label),
                color = TextMutedBlue,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GameMode.entries.forEach { mode ->
                    val selected = selectedMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(PauseCyan, PauseBlue))
                                else Brush.horizontalGradient(listOf(Color(0xFF0A1D47), Color(0xFF0A1D47))),
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Color.White.copy(alpha = 0.8f) else HudBorderCyan.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectMode(mode) }
                            .testTag("mode_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = gameModeLabel(mode),
                            color = if (selected) Color(0xFF041736) else TextWhiteDigit,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Stage Target Lines selector (only for Stage Mode)
            if (selectedMode == GameMode.STAGE) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.stage_target_header, selectedStageTarget),
                    color = TextCyanLabel,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    STAGE_LINE_PRESETS.forEach { preset ->
                        val active = selectedStageTarget == preset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF1E4C9C) else Color(0xFF0A1D47))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) GoldRank else HudBorderCyan.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    customTargetDraft = ""
                                    onSelectStageTarget(preset)
                                }
                                .testTag("preset_$preset"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.preset_lines, preset),
                                color = if (active) GoldRank else TextWhiteDigit,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = customTargetDraft,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(5)
                        customTargetDraft = digitsOnly
                        digitsOnly.toIntOrNull()?.let { parsed ->
                            if (parsed in MIN_STAGE_TARGET_LINES..MAX_STAGE_TARGET_LINES) {
                                onSelectStageTarget(parsed)
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.custom_target_label), color = TextMutedBlue, fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldRank,
                        unfocusedBorderColor = HudBorderCyan.copy(alpha = 0.5f),
                        focusedTextColor = TextWhiteDigit,
                        unfocusedTextColor = TextWhiteDigit,
                        cursorColor = GoldRank,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_target_input"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bonus Mode Toggle Card (works in both modes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (bonusModeEnabled) Color(0xFF2B2106) else Color(0xFF0A1D47))
                    .border(
                        width = if (bonusModeEnabled) 1.8.dp else 1.dp,
                        color = if (bonusModeEnabled) GoldRank else HudBorderCyan.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onToggleBonusMode(!bonusModeEnabled) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("bonus_mode_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (bonusModeEnabled) GoldRank else TextMutedBlue,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.bonus_mode_title),
                            color = if (bonusModeEnabled) GoldRank else TextWhiteDigit,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                        if (bonusModeEnabled) {
                            Text(
                                text = stringResource(R.string.bonus_mode_on),
                                color = Color(0xFF1F1600),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(GoldRank)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.bonus_mode_desc),
                        color = if (bonusModeEnabled) Color(0xFFFFE599) else TextMutedBlue,
                        fontSize = 10.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = bonusModeEnabled,
                    onCheckedChange = onToggleBonusMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1F1600),
                        checkedTrackColor = GoldRank,
                        uncheckedThumbColor = TextMutedBlue,
                        uncheckedTrackColor = Color(0xFF132A5C),
                        uncheckedBorderColor = HudBorderCyan.copy(alpha = 0.45f),
                    ),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Background Music source switch (Default vs MP3 Playlist) + Edit Playlist button
            CustomMusicCard(
                useCustomPlaylist = useCustomPlaylist,
                playlistCount = playlistCount,
                currentTrackIndex = currentTrackIndex,
                notice = customMusicNotice,
                onToggleUsePlaylist = onToggleUseCustomPlaylist,
                onEditPlaylist = onEditPlaylist,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Player Nickname
            OutlinedTextField(
                value = nameDraft,
                onValueChange = {
                    if (it.length <= 20) {
                        nameDraft = it
                        onPlayerNameChange(it)
                    }
                },
                label = { Text(stringResource(R.string.player_name_label), color = TextCyanLabel, fontSize = 11.sp) },
                leadingIcon = {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = TextCyanLabel, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HudBorderBright,
                    unfocusedBorderColor = HudBorderCyan.copy(alpha = 0.65f),
                    focusedTextColor = TextWhiteDigit,
                    unfocusedTextColor = TextWhiteDigit,
                    cursorColor = HudBorderBright,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_name_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Starting / Challenge Level direct input (matching custom target lines style)
            Text(
                text = if (selectedMode == GameMode.STAGE) {
                    stringResource(R.string.level_header_stage, selectedLevel, highestUnlockedLevel, MAX_LEVEL)
                } else {
                    stringResource(R.string.level_header_single, selectedLevel, MAX_LEVEL)
                },
                color = TextCyanLabel,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = levelDraft,
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }.take(2)
                    levelDraft = digitsOnly
                    resetNoticeVisible = false
                    digitsOnly.toIntOrNull()?.let { parsed ->
                        if (parsed in 1..MAX_LEVEL) {
                            onSelectLevel(parsed)
                        }
                    }
                },
                label = {
                    Text(
                        text = stringResource(
                            if (selectedMode == GameMode.STAGE) R.string.level_input_stage else R.string.level_input_single,
                            MAX_LEVEL,
                        ),
                        color = TextMutedBlue,
                        fontSize = 11.sp,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HudBorderBright,
                    unfocusedBorderColor = HudBorderCyan.copy(alpha = 0.55f),
                    focusedTextColor = TextWhiteDigit,
                    unfocusedTextColor = TextWhiteDigit,
                    cursorColor = HudBorderBright,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_level_input"),
            )
            Spacer(modifier = Modifier.height(4.dp))
            val usingPlaylistReady = useCustomPlaylist && playlistCount > 0
            Text(
                text = if (usingPlaylistReady) {
                    stringResource(R.string.bgm_status_playlist, playlistCount)
                } else {
                    stringResource(
                        R.string.bgm_status_default,
                        LevelCurve.tierLabel(LevelCurve.musicTier(selectedLevel)),
                        LevelCurve.musicBpm(selectedLevel, false),
                    )
                },
                color = if (usingPlaylistReady) GoldRank else TextCyanLabel,
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFontFamily,
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NeonPrimaryButton(
                    text = stringResource(if (savedGame != null) R.string.btn_restart_new else R.string.btn_start_game),
                    icon = if (savedGame != null) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
                    onClick = {
                        resetNoticeVisible = false
                        onPlayerNameChange(nameDraft)
                        customTargetDraft.toIntOrNull()?.let { parsed ->
                            if (parsed in MIN_STAGE_TARGET_LINES..MAX_STAGE_TARGET_LINES) {
                                onSelectStageTarget(parsed)
                            }
                        }
                        levelDraft.toIntOrNull()?.let { parsed ->
                            if (parsed in 1..MAX_LEVEL) {
                                onSelectLevel(parsed)
                            }
                        }
                        onStart()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("start_game_button"),
                )
                OutlinedButton(
                    onClick = {
                        nameDraft = defaultPlayerName
                        customTargetDraft = ""
                        levelDraft = "1"
                        resetNoticeVisible = true
                        onResetAll()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, ErrorCoral.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF2B1020),
                        contentColor = ErrorCoral,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("reset_all_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_all),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_reset),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                    )
                }
            }
            if (resetNoticeVisible) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.reset_done_notice),
                    color = SuccessGreen,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LanguageSelectorCard(
                selectedLanguageTag = selectedLanguageTag,
                onSelectLanguage = onSelectLanguage,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenLeaderboard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, GoldRank.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ready_leaderboard_button"),
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldRank, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_view_leaderboard), color = GoldRank, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StageClearOverlay(
    snapshot: GameSnapshot,
    onNextStage: () -> Unit,
    onReturnToTitle: () -> Unit,
) {
    OverlayBackdrop {
        NeonModalCard(modifier = Modifier.testTag("stage_clear_overlay")) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = GoldRank,
                modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.stage_clear_title, snapshot.level),
                color = GoldRank,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 1.5.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val bonusLabel = if (snapshot.bonusMode) stringResource(R.string.bonus_parens) else ""
            Text(
                text = stringResource(R.string.stage_clear_subtitle, snapshot.stageTargetLines, bonusLabel),
                color = SuccessGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1D47))
                    .border(1.dp, GoldRank.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatChip("SCORE", snapshot.score.toString(), TextCyanLabel)
                StatChip("CLEAR", stringResource(R.string.stat_clear_lines, snapshot.linesInCurrentLevel), GoldRank)
                StatChip("NEXT", "LV ${(snapshot.level + 1).coerceAtMost(MAX_LEVEL)}", SuccessGreen)
            }
            Spacer(modifier = Modifier.height(16.dp))
            NeonPrimaryButton(
                text = stringResource(R.string.btn_next_stage, (snapshot.level + 1).coerceAtMost(MAX_LEVEL)),
                icon = Icons.Filled.PlayArrow,
                onClick = onNextStage,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("next_stage_button"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onReturnToTitle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, TextMutedBlue.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.btn_save_and_home), color = TextMutedBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PauseOverlay(
    snapshot: GameSnapshot,
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    useCustomPlaylist: Boolean,
    playlistCount: Int,
    currentTrackIndex: Int,
    customMusicNotice: CustomMusicNotice?,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onToggleUseCustomPlaylist: (Boolean) -> Unit,
    onEditPlaylist: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onReturnToTitle: () -> Unit,
) {
    BackHandler(onBack = onResume)

    OverlayBackdrop {
        NeonModalCard(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .testTag("pause_overlay"),
        ) {
            Text(
                text = stringResource(R.string.pause_title),
                color = TextCyanLabel,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 1.8.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val pauseBonusTag = if (snapshot.bonusMode) stringResource(R.string.bonus_dot_tag) else ""
            Text(
                text = stringResource(R.string.pause_subtitle, gameModeLabel(snapshot.gameMode), pauseBonusTag),
                color = SuccessGreen,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1D47))
                    .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatChip("SCORE", snapshot.score.toString(), TextCyanLabel)
                StatChip("LEVEL", "${snapshot.level}/$MAX_LEVEL", GoldRank)
                val lineText = if (snapshot.gameMode == GameMode.STAGE) {
                    "${snapshot.linesInCurrentLevel}/${snapshot.stageTargetLines}"
                } else {
                    stringResource(R.string.stat_clear_lines, snapshot.lines)
                }
                StatChip("LINES", lineText, SuccessGreen)
            }
            Spacer(modifier = Modifier.height(16.dp))
            NeonPrimaryButton(
                text = stringResource(R.string.btn_resume_game),
                icon = Icons.Filled.PlayArrow,
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("resume_button"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRestart,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, HudBorderCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("restart_button"),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextCyanLabel, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_restart), color = TextWhiteDigit, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TogglePillButton(
                    icon = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                    label = stringResource(if (musicEnabled) R.string.toggle_music_on else R.string.toggle_music_off),
                    active = musicEnabled,
                    onClick = onToggleMusic,
                    modifier = Modifier.weight(1f),
                )
                TogglePillButton(
                    icon = if (sfxEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    label = stringResource(if (sfxEnabled) R.string.toggle_sfx_on else R.string.toggle_sfx_off),
                    active = sfxEnabled,
                    onClick = onToggleSfx,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            CustomMusicCard(
                useCustomPlaylist = useCustomPlaylist,
                playlistCount = playlistCount,
                currentTrackIndex = currentTrackIndex,
                notice = customMusicNotice,
                onToggleUsePlaylist = onToggleUseCustomPlaylist,
                onEditPlaylist = onEditPlaylist,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenLeaderboard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, GoldRank.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_leaderboard_button"),
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldRank, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_leaderboard), color = GoldRank, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onReturnToTitle,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, TextMutedBlue.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("return_to_title_button"),
                ) {
                    Text(stringResource(R.string.btn_save_home_short), color = TextMutedBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    snapshot: GameSnapshot,
    saveStatus: ScoreSaveStatus,
    onPlayAgain: () -> Unit,
    onReturnToTitle: () -> Unit,
    onOpenLeaderboard: () -> Unit,
) {
    val isVictory = snapshot.phase == GamePhase.VICTORY
    OverlayBackdrop {
        NeonModalCard(modifier = Modifier.testTag("game_over_overlay")) {
            Text(
                text = stringResource(if (isVictory) R.string.victory_title else R.string.gameover_title),
                color = if (isVictory) GoldRank else ErrorCoral,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 1.5.sp,
            )
            val endBonusTag = if (snapshot.bonusMode) stringResource(R.string.bonus_dot_tag) else ""
            Text(
                text = if (snapshot.gameMode == GameMode.STAGE) {
                    stringResource(R.string.gameover_mode_stage, snapshot.stageTargetLines, endBonusTag)
                } else {
                    stringResource(R.string.gameover_mode_single, endBonusTag)
                },
                color = TextMutedBlue,
                fontSize = 12.sp,
            )
            if (saveStatus.isNewRecord) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x33FFD54F))
                        .border(1.dp, GoldRank, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.new_record_badge),
                        color = GoldRank,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatChip("SCORE", snapshot.score.toString(), TextCyanLabel)
                StatChip("LEVEL", "${snapshot.level}/$MAX_LEVEL", GoldRank)
                StatChip("LINES", stringResource(R.string.stat_clear_lines, snapshot.lines), SuccessGreen)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.max_combo_label, snapshot.maxCombo),
                color = TextMutedBlue,
                fontSize = 12.sp,
            )

            Spacer(modifier = Modifier.height(8.dp))
            when {
                saveStatus.isSaving -> Text(stringResource(R.string.saving_score), color = TextCyanLabel, fontSize = 12.sp)
                saveStatus.savedOk && snapshot.score > 0L -> Text(stringResource(R.string.score_saved_local), color = SuccessGreen, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
            NeonPrimaryButton(
                text = stringResource(R.string.btn_play_again),
                icon = Icons.Filled.Refresh,
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("play_again_button"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenLeaderboard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, GoldRank.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("gameover_leaderboard_button"),
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldRank, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_leaderboard), color = GoldRank, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onReturnToTitle,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, TextMutedBlue.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.btn_home), color = TextMutedBlue, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun LeaderboardOverlay(
    state: UiState<List<LeaderboardEntry>>,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    OverlayBackdrop {
        NeonModalCard(modifier = Modifier.testTag("leaderboard_overlay")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldRank, modifier = Modifier.size(24.dp))
                    Text(
                        text = stringResource(R.string.leaderboard_title),
                        color = TextWhiteDigit,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state is UiState.Success && state.data.isNotEmpty()) {
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("clear_leaderboard_button"),
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.cd_clear_leaderboard), tint = TextMutedBlue)
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_leaderboard_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_leaderboard), tint = TextCyanLabel)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (state) {
                UiState.Loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = TextCyanLabel)
                }
                is UiState.Error -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.leaderboard_error),
                        color = ErrorCoral,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                    )
                }
                is UiState.Success -> {
                    val entries = state.data
                    if (entries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.leaderboard_empty),
                                color = TextMutedBlue,
                                textAlign = TextAlign.Center,
                                fontSize = 14.sp,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            itemsIndexed(entries, key = { _, item -> item.id }) { idx, entry ->
                                val rank = idx + 1
                                val rankColor = when (rank) {
                                    1 -> GoldRank
                                    2 -> SilverRank
                                    3 -> BronzeRank
                                    else -> TextMutedBlue
                                }
                                val baseTag = if (entry.mode == GameMode.STAGE.name) {
                                    if (entry.targetLines > 0) {
                                        stringResource(R.string.mode_stage_short_lines, entry.targetLines)
                                    } else {
                                        stringResource(R.string.mode_stage_short)
                                    }
                                } else {
                                    stringResource(R.string.mode_single_short)
                                }
                                val modeTag = if (entry.bonusMode) {
                                    "$baseTag·${stringResource(R.string.bonus_short_tag)}"
                                } else {
                                    baseTag
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (rank == 1) Color(0xFF194285) else Color(0xFF0A1D47))
                                        .border(
                                            width = if (rank == 1) 1.5.dp else 1.dp,
                                            color = if (rank == 1) GoldRank.copy(alpha = 0.7f) else HudBorderCyan.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(rankColor.copy(alpha = 0.2f))
                                            .border(1.dp, rankColor.copy(alpha = 0.7f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = rank.toString(),
                                            color = rankColor,
                                            fontFamily = OrbitronFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.displayName,
                                            color = TextWhiteDigit,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.leaderboard_row_meta,
                                                modeTag,
                                                entry.level,
                                                entry.lines,
                                                entry.maxCombo,
                                            ),
                                            color = TextMutedBlue,
                                            fontSize = 11.sp,
                                            fontFamily = JetBrainsMonoFontFamily,
                                        )
                                    }
                                    Text(
                                        text = entry.score.toString(),
                                        color = if (rank == 1) GoldRank else TextCyanLabel,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayBackdrop(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC2050D26))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun NeonModalCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 410.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(HudNavyFill)
            .border(2.dp, HudBorderCyan, RoundedCornerShape(18.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}

@Composable
private fun NeonPrimaryButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color(0xFF041736),
        ),
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(listOf(PauseCyan, HudBorderBright, PauseBlue))),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = text, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
private fun TogglePillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (active) HudBorderCyan else TextMutedBlue.copy(alpha = 0.35f),
        ),
        modifier = modifier.height(48.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (active) TextCyanLabel else TextMutedBlue.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (active) TextWhiteDigit else TextMutedBlue.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = TextMutedBlue, fontSize = 11.sp, fontFamily = ChakraPetchFontFamily)
        Text(value, color = color, fontSize = 17.sp, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CustomMusicCard(
    useCustomPlaylist: Boolean,
    playlistCount: Int,
    currentTrackIndex: Int,
    notice: CustomMusicNotice?,
    onToggleUsePlaylist: (Boolean) -> Unit,
    onEditPlaylist: () -> Unit,
) {
    val activePlaylist = useCustomPlaylist && playlistCount > 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (useCustomPlaylist) Color(0xFF132859) else Color(0xFF0A1D47))
            .border(
                width = if (activePlaylist) 1.5.dp else 1.dp,
                color = if (activePlaylist) GoldRank.copy(alpha = 0.85f) else HudBorderCyan.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleUsePlaylist(!useCustomPlaylist) }
                .testTag("music_source_switch_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.LibraryMusic,
                    contentDescription = null,
                    tint = if (activePlaylist) GoldRank else TextCyanLabel,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(if (useCustomPlaylist) R.string.music_card_playlist else R.string.music_card_default),
                        color = if (activePlaylist) GoldRank else TextWhiteDigit,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val statusSub = when {
                        useCustomPlaylist && playlistCount > 0 -> {
                            if (currentTrackIndex in 0 until playlistCount) {
                                stringResource(R.string.music_sub_playing, currentTrackIndex + 1, playlistCount)
                            } else {
                                stringResource(R.string.music_sub_ready, playlistCount, MAX_PLAYLIST_SIZE)
                            }
                        }
                        useCustomPlaylist -> stringResource(R.string.music_sub_empty)
                        playlistCount > 0 -> stringResource(R.string.music_sub_saved, playlistCount)
                        else -> stringResource(R.string.music_sub_default)
                    }
                    Text(
                        text = statusSub,
                        color = TextMutedBlue,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
                checked = useCustomPlaylist,
                onCheckedChange = onToggleUsePlaylist,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF1F1600),
                    checkedTrackColor = GoldRank,
                    uncheckedThumbColor = TextCyanLabel,
                    uncheckedTrackColor = Color(0xFF132A5C),
                    uncheckedBorderColor = HudBorderCyan.copy(alpha = 0.55f),
                ),
                modifier = Modifier.testTag("music_source_switch"),
            )
        }
        OutlinedButton(
            onClick = onEditPlaylist,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.2.dp, HudBorderCyan.copy(alpha = 0.85f)),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("edit_playlist_button"),
        ) {
            Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = TextCyanLabel, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.btn_edit_playlist, playlistCount, MAX_PLAYLIST_SIZE),
                color = TextCyanLabel,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }
        if (notice != null && useCustomPlaylist && playlistCount == 0) {
            Text(
                text = formatMusicNotice(notice),
                color = if (notice.isError) ErrorCoral else SuccessGreen,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Dedicated MP3 Playlist Editor modal.
 * All playlist editing actions (+ *.mp3, ↑/↓ sort, - remove track, Reset clear playlist) appear ONLY here.
 */
@Composable
fun PlaylistEditorOverlay(
    tracks: List<PlaylistTrack>,
    currentTrackIndex: Int,
    useCustomPlaylist: Boolean,
    notice: CustomMusicNotice?,
    onAddMp3: () -> Unit,
    onMoveTrackUp: (String) -> Unit,
    onMoveTrackDown: (String) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onResetPlaylist: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val isFull = tracks.size >= MAX_PLAYLIST_SIZE

    OverlayBackdrop {
        NeonModalCard(modifier = Modifier.testTag("playlist_editor_overlay")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = GoldRank, modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.playlist_editor_title, tracks.size, MAX_PLAYLIST_SIZE),
                        color = TextWhiteDigit,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_playlist_editor_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_playlist), tint = TextCyanLabel)
                }
            }
            Text(
                text = stringResource(R.string.playlist_editor_hint, MAX_PLAYLIST_SIZE),
                color = TextMutedBlue,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Playlist editing action controls (+ *.mp3 and Reset) — shown ONLY inside this editor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onAddMp3,
                    enabled = !isFull,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.4.dp,
                        if (!isFull) HudBorderCyan else TextMutedBlue.copy(alpha = 0.35f),
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("playlist_add_mp3_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_add_mp3),
                        tint = if (!isFull) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(if (isFull) R.string.btn_playlist_full else R.string.btn_add_mp3),
                        color = if (!isFull) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = onResetPlaylist,
                    enabled = tracks.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.4.dp,
                        if (tracks.isNotEmpty()) ErrorCoral.copy(alpha = 0.85f) else TextMutedBlue.copy(alpha = 0.3f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (tracks.isNotEmpty()) Color(0xFF2B1020) else Color.Transparent,
                        contentColor = ErrorCoral,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("playlist_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_playlist),
                        tint = if (tracks.isNotEmpty()) ErrorCoral else TextMutedBlue.copy(alpha = 0.4f),
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = stringResource(R.string.btn_reset),
                        color = if (tracks.isNotEmpty()) ErrorCoral else TextMutedBlue.copy(alpha = 0.4f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }

            if (notice != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatMusicNotice(notice),
                    color = if (notice.isError) ErrorCoral else SuccessGreen,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (tracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A1D47))
                        .border(1.dp, HudBorderCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.playlist_empty),
                        color = TextMutedBlue,
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(tracks, key = { _, item -> item.id }) { idx, track ->
                        val isPlayingThis = useCustomPlaylist && idx == currentTrackIndex
                        val canMoveUp = idx > 0
                        val canMoveDown = idx < tracks.lastIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPlayingThis) Color(0xFF1E3E82) else Color(0xFF0A1D47))
                                .border(
                                    width = if (isPlayingThis) 1.5.dp else 1.dp,
                                    color = if (isPlayingThis) GoldRank else HudBorderCyan.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlayingThis) GoldRank.copy(alpha = 0.25f) else Color(0xFF16336B))
                                    .border(1.dp, if (isPlayingThis) GoldRank else HudBorderCyan.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = if (isPlayingThis) GoldRank else TextCyanLabel,
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.displayName,
                                    color = if (isPlayingThis) GoldRank else TextWhiteDigit,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (isPlayingThis) {
                                    Text(
                                        text = stringResource(R.string.playlist_current_track),
                                        color = GoldRank.copy(alpha = 0.9f),
                                        fontSize = 9.sp,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = canMoveUp) { onMoveTrackUp(track.id) }
                                        .testTag("playlist_up_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = stringResource(R.string.cd_move_up, track.displayName),
                                        tint = if (canMoveUp) TextCyanLabel else TextMutedBlue.copy(alpha = 0.28f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = canMoveDown) { onMoveTrackDown(track.id) }
                                        .testTag("playlist_down_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.cd_move_down, track.displayName),
                                        tint = if (canMoveDown) TextCyanLabel else TextMutedBlue.copy(alpha = 0.28f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveTrack(track.id) }
                                        .testTag("playlist_remove_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = stringResource(R.string.cd_remove_track, track.displayName),
                                        tint = ErrorCoral,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            NeonPrimaryButton(
                text = stringResource(R.string.btn_done),
                icon = Icons.Filled.PlayArrow,
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("done_playlist_editor_button"),
            )
        }
    }
}

@Composable
private fun LanguageSelectorCard(
    selectedLanguageTag: String,
    onSelectLanguage: (String) -> Unit,
) {
    val systemLabel = stringResource(R.string.language_follow_system)
    val rowOne = listOf(
        "" to systemLabel,
        "zh-TW" to "繁中",
        "en" to "English",
    )
    val rowTwo = listOf(
        "zh-CN" to "簡中",
        "ja" to "日本語",
        "ko" to "한국어",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A1D47))
            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("language_selector_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = null,
                tint = TextCyanLabel,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.language_label),
                color = TextCyanLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        listOf(rowOne, rowTwo).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowItems.forEach { (tag, label) ->
                    val selected = selectedLanguageTag == tag
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF1E4C9C) else Color(0xFF081739))
                            .border(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = if (selected) GoldRank else HudBorderCyan.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectLanguage(tag) }
                            .testTag("lang_chip_${tag.ifBlank { "system" }}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (selected) GoldRank else TextWhiteDigit,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun gameModeLabel(mode: GameMode): String = stringResource(
    when (mode) {
        GameMode.STAGE -> R.string.mode_stage
        GameMode.SINGLE_STAGE -> R.string.mode_single_stage
    },
)

@Composable
private fun formatMusicNotice(notice: CustomMusicNotice): String {
    val nestedRes = notice.nestedErrorResId
    if (nestedRes != null && notice.nestedErrorArg != null) {
        val inner = stringResource(nestedRes, notice.nestedErrorArg)
        return stringResource(notice.resId, *(notice.args + inner).toTypedArray())
    }
    return if (notice.args.isEmpty()) {
        stringResource(notice.resId)
    } else {
        stringResource(notice.resId, *notice.args.toTypedArray())
    }
}
