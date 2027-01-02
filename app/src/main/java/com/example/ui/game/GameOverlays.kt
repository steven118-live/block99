package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import android.content.Context
import android.view.inputmethod.InputMethodManager
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.GameKeyBindings
import com.example.data.LeaderboardEntry
import com.example.data.MAX_PLAYER_ROSTER_SIZE
import com.example.data.MAX_PLAYLIST_SIZE
import com.example.data.PlaylistPlayMode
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
    playerRoster: List<String>,
    savedPlayerNames: Set<String>,
    selectedMode: GameMode,
    selectedStageTarget: Int,
    singleSpeedUpEnabled: Boolean,
    singleSpeedStepLines: Int,
    milestonePopupEnabled: Boolean,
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
    onEditPlayerRoster: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectStageTarget: (Int) -> Unit,
    onToggleSingleSpeedUp: (Boolean) -> Unit,
    onSelectSingleSpeedStep: (Int) -> Unit,
    onToggleMilestonePopup: (Boolean) -> Unit,
    onToggleBonusMode: (Boolean) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onToggleUseCustomPlaylist: (Boolean) -> Unit,
    onEditPlaylist: () -> Unit,
    onResumeSaved: () -> Unit,
    onStart: () -> Unit,
    onResetAll: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenLeaderboard: () -> Unit,
    keyBindings: GameKeyBindings = GameKeyBindings.defaults(),
    onEditKeyBindings: () -> Unit = {},
    repeatSingleTrack: Boolean = false,
    playlistPlayMode: PlaylistPlayMode = if (repeatSingleTrack) PlaylistPlayMode.REPEAT_ONE else PlaylistPlayMode.ORDER,
    currentTrackName: String = "",
    unavailableCount: Int = 0,
    musicVolume: Float = 0.85f,
    sfxVolume: Float = 0.85f,
    onAdjustMusicVolume: (Float) -> Unit = {},
    onAdjustSfxVolume: (Float) -> Unit = {},
    onPrevTrack: () -> Unit = {},
    onNextTrack: () -> Unit = {},
    isHomeMusicPlaying: Boolean = false,
    onToggleHomeMusicPlay: () -> Unit = {},
    onCyclePlayMode: () -> Unit = {},
) {
    var customTargetDraft by remember {
        mutableStateOf(
            if (selectedStageTarget in STAGE_LINE_PRESETS) "" else selectedStageTarget.toString(),
        )
    }
    var customSpeedStepDraft by remember {
        mutableStateOf(
            if (singleSpeedStepLines in STAGE_LINE_PRESETS) "" else singleSpeedStepLines.toString(),
        )
    }
    var levelDraft by remember { mutableStateOf(selectedLevel.toString()) }
    var resetNoticeVisible by remember { mutableStateOf(false) }

    val readyContext = LocalContext.current
    val readyIsTv = remember(readyContext) { isTelevisionDevice(readyContext) }
    val readyInitialFocus = remember { FocusRequester() }
    LaunchedEffect(readyIsTv) {
        if (readyIsTv) runCatching { readyInitialFocus.requestFocus() }
    }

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
                fontSize = 21.sp,
                letterSpacing = 1.8.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                color = GoldRank,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF142E63))
                    .border(1.dp, GoldRank.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = 2.dp)
                    .testTag("app_version_badge"),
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
                            text = stringResource(R.string.saved_detected_for_player, playerName),
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val savedModeLabel = gameModeLabel(savedGame.gameMode)
                    val speedTag = if (savedGame.gameMode == GameMode.SINGLE_STAGE) {
                        " · " + if (savedGame.singleSpeedUpEnabled) {
                            stringResource(R.string.single_speed_tag, savedGame.singleSpeedStepLines)
                        } else {
                            stringResource(R.string.single_fixed_tag)
                        }
                    } else {
                        ""
                    }
                    val bonusTag = speedTag + if (savedGame.bonusMode) stringResource(R.string.bonus_dot_tag) else ""
                    val progressText = when {
                        savedGame.gameMode == GameMode.STAGE -> stringResource(
                            R.string.saved_progress_stage,
                            savedModeLabel,
                            bonusTag,
                            savedGame.level,
                            savedGame.linesInCurrentLevel,
                            savedGame.stageTargetLines,
                            savedGame.score,
                        )
                        savedGame.singleSpeedUpEnabled -> stringResource(
                            R.string.saved_progress_stage,
                            savedModeLabel,
                            bonusTag,
                            savedGame.level,
                            savedGame.linesInCurrentLevel,
                            savedGame.singleSpeedStepLines,
                            savedGame.score,
                        )
                        else -> stringResource(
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
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(PauseCyan, PauseBlue))
                                else Brush.horizontalGradient(listOf(Color(0xFF0A1D47), Color(0xFF0A1D47))),
                            )
                            .border(
                                width = 1.dp,
                                color = HudBorderCyan.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .then(if (mode == GameMode.STAGE) Modifier.focusRequester(readyInitialFocus) else Modifier)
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
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF1E4C9C) else Color(0xFF0A1D47))
                                .border(
                                    width = 1.dp,
                                    color = HudBorderCyan.copy(alpha = 0.45f),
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
                if (readyIsTv) {
                    TvNumericStepperField(
                        label = stringResource(R.string.custom_target_label),
                        value = selectedStageTarget,
                        minValue = MIN_STAGE_TARGET_LINES,
                        maxValue = MAX_STAGE_TARGET_LINES,
                        step = 10,
                        testTag = "custom_target_input",
                        onValueCommit = { parsed ->
                            customTargetDraft = if (parsed in STAGE_LINE_PRESETS) "" else parsed.toString()
                            onSelectStageTarget(parsed)
                        },
                    )
                } else {
                    val targetFocusManager = LocalFocusManager.current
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
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                if (!targetFocusManager.moveFocus(FocusDirection.Down)) {
                                    targetFocusManager.moveFocus(FocusDirection.Next)
                                }
                            },
                        ),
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
                            .tvTextFieldFocusNavigation()
                            .testTag("custom_target_input"),
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.single_speed_mode_label),
                    color = TextCyanLabel,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val speedOptions = listOf(
                        true to stringResource(R.string.single_speed_on),
                        false to stringResource(R.string.single_speed_off),
                    )
                    speedOptions.forEach { (isSpeedUp, label) ->
                        val active = singleSpeedUpEnabled == isSpeedUp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF1E4C9C) else Color(0xFF0A1D47))
                                .border(
                                    width = 1.dp,
                                    color = HudBorderCyan.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { onToggleSingleSpeedUp(isSpeedUp) }
                                .testTag(if (isSpeedUp) "single_speed_on" else "single_speed_off"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = if (active) GoldRank else TextWhiteDigit,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (singleSpeedUpEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.single_speed_step_header, singleSpeedStepLines),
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
                            val active = singleSpeedStepLines == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) Color(0xFF1E4C9C) else Color(0xFF0A1D47))
                                    .border(
                                        width = 1.dp,
                                        color = HudBorderCyan.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        customSpeedStepDraft = ""
                                        onSelectSingleSpeedStep(preset)
                                    }
                                    .testTag("speed_preset_$preset"),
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
                    if (readyIsTv) {
                        TvNumericStepperField(
                            label = stringResource(R.string.single_speed_custom_label),
                            value = singleSpeedStepLines,
                            minValue = MIN_STAGE_TARGET_LINES,
                            maxValue = MAX_STAGE_TARGET_LINES,
                            step = 10,
                            testTag = "custom_speed_step_input",
                            onValueCommit = { parsed ->
                                customSpeedStepDraft = if (parsed in STAGE_LINE_PRESETS) "" else parsed.toString()
                                onSelectSingleSpeedStep(parsed)
                            },
                        )
                    } else {
                        val speedFocusManager = LocalFocusManager.current
                        OutlinedTextField(
                            value = customSpeedStepDraft,
                            onValueChange = { raw ->
                                val digitsOnly = raw.filter { it.isDigit() }.take(5)
                                customSpeedStepDraft = digitsOnly
                                digitsOnly.toIntOrNull()?.let { parsed ->
                                    if (parsed in MIN_STAGE_TARGET_LINES..MAX_STAGE_TARGET_LINES) {
                                        onSelectSingleSpeedStep(parsed)
                                    }
                                }
                            },
                            label = { Text(stringResource(R.string.single_speed_custom_label), color = TextMutedBlue, fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = {
                                    if (!speedFocusManager.moveFocus(FocusDirection.Down)) {
                                        speedFocusManager.moveFocus(FocusDirection.Next)
                                    }
                                },
                            ),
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
                                .tvTextFieldFocusNavigation()
                                .testTag("custom_speed_step_input"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Milestone & Stage Clear Score Popup Toggle Card (placed directly above Bonus Mode, default ON)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (milestonePopupEnabled) Color(0xFF0E3D36) else Color(0xFF0A1D47))
                    .border(
                        width = 1.dp,
                        color = HudBorderCyan.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onToggleMilestonePopup(!milestonePopupEnabled) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("milestone_popup_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = if (milestonePopupEnabled) SuccessGreen else TextMutedBlue,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.milestone_toggle_title),
                            color = if (milestonePopupEnabled) SuccessGreen else TextWhiteDigit,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (milestonePopupEnabled) {
                            Text(
                                text = stringResource(R.string.milestone_toggle_on),
                                color = Color(0xFF041D12),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(SuccessGreen)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.milestone_toggle_desc),
                        color = if (milestonePopupEnabled) Color(0xFFB6FFE0) else TextMutedBlue,
                        fontSize = 10.sp,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = milestonePopupEnabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF041D12),
                        checkedTrackColor = SuccessGreen,
                        uncheckedThumbColor = TextMutedBlue,
                        uncheckedTrackColor = Color(0xFF132A5C),
                        uncheckedBorderColor = HudBorderCyan.copy(alpha = 0.45f),
                    ),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bonus Mode Toggle Card (works in both modes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (bonusModeEnabled) Color(0xFF3A2B08) else Color(0xFF0A1D47))
                    .border(
                        width = 1.dp,
                        color = HudBorderCyan.copy(alpha = 0.45f),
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
                    onCheckedChange = null,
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
                currentTrackName = currentTrackName,
                unavailableCount = unavailableCount,
                notice = customMusicNotice,
                onToggleUsePlaylist = onToggleUseCustomPlaylist,
                onEditPlaylist = onEditPlaylist,
                onPrevTrack = onPrevTrack,
                onNextTrack = onNextTrack,
                repeatSingleTrack = repeatSingleTrack,
                playlistPlayMode = playlistPlayMode,
                showPreviewPlayButton = true,
                isPreviewPlaying = isHomeMusicPlaying,
                onTogglePreviewPlay = onToggleHomeMusicPlay,
                onCyclePlayMode = onCyclePlayMode,
            )

            Spacer(modifier = Modifier.height(8.dp))

            VolumeStepperRow(
                icon = Icons.Filled.MusicNote,
                label = stringResource(R.string.music_volume_label),
                volume = musicVolume,
                accentColor = TextCyanLabel,
                onAdjust = onAdjustMusicVolume,
                testTagPrefix = "ready_music_volume",
            )
            Spacer(modifier = Modifier.height(6.dp))
            VolumeStepperRow(
                icon = Icons.Filled.VolumeUp,
                label = stringResource(R.string.sfx_volume_label),
                volume = sfxVolume,
                accentColor = SuccessGreen,
                onAdjust = onAdjustSfxVolume,
                testTagPrefix = "ready_sfx_volume",
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Player Nickname Dropdown + Edit Roster button (add/edit/delete/reset live ONLY inside the editor)
            PlayerDropdownCard(
                currentPlayerName = playerName,
                playerRoster = playerRoster,
                savedPlayerNames = savedPlayerNames,
                onSelectPlayer = {
                    resetNoticeVisible = false
                    onPlayerNameChange(it)
                },
                onEditRoster = onEditPlayerRoster,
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
            if (readyIsTv) {
                TvNumericStepperField(
                    label = stringResource(
                        if (selectedMode == GameMode.STAGE) R.string.level_input_stage else R.string.level_input_single,
                        MAX_LEVEL,
                    ),
                    value = selectedLevel,
                    minValue = 1,
                    maxValue = MAX_LEVEL,
                    step = 1,
                    testTag = "start_level_input",
                    onValueCommit = { parsed ->
                        levelDraft = parsed.toString()
                        resetNoticeVisible = false
                        onSelectLevel(parsed)
                    },
                )
            } else {
                val levelFocusManager = LocalFocusManager.current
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
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            if (!levelFocusManager.moveFocus(FocusDirection.Down)) {
                                levelFocusManager.moveFocus(FocusDirection.Next)
                            }
                        },
                    ),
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
                        .tvTextFieldFocusNavigation()
                        .testTag("start_level_input"),
                )
            }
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
                        customTargetDraft.toIntOrNull()?.let { parsed ->
                            if (parsed in MIN_STAGE_TARGET_LINES..MAX_STAGE_TARGET_LINES) {
                                onSelectStageTarget(parsed)
                            }
                        }
                        customSpeedStepDraft.toIntOrNull()?.let { parsed ->
                            if (parsed in MIN_STAGE_TARGET_LINES..MAX_STAGE_TARGET_LINES) {
                                onSelectSingleSpeedStep(parsed)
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
                        customTargetDraft = ""
                        customSpeedStepDraft = ""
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
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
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
            if (readyIsTv) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onEditKeyBindings,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HudBorderCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("ready_edit_key_bindings_button"),
                ) {
                    Icon(Icons.Filled.Gamepad, contentDescription = null, tint = TextCyanLabel, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_edit_key_bindings),
                        color = TextWhiteDigit,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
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
                    .tvFocusHighlight(RoundedCornerShape(12.dp))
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
    val scContext = LocalContext.current
    val scIsTv = remember(scContext) { isTelevisionDevice(scContext) }
    val scFocus = remember { FocusRequester() }
    LaunchedEffect(scIsTv) { if (scIsTv) runCatching { scFocus.requestFocus() } }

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
                    .focusRequester(scFocus)
                    .testTag("next_stage_button"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onReturnToTitle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, TextMutedBlue.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tvFocusHighlight(RoundedCornerShape(12.dp)),
            ) {
                Text(stringResource(R.string.btn_save_and_home), color = TextMutedBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MilestoneScoreOverlay(
    snapshot: GameSnapshot,
    onContinue: () -> Unit,
    onReturnToTitle: () -> Unit,
) {
    val msContext = LocalContext.current
    val msIsTv = remember(msContext) { isTelevisionDevice(msContext) }
    val msFocus = remember { FocusRequester() }
    LaunchedEffect(msIsTv) { if (msIsTv) runCatching { msFocus.requestFocus() } }

    OverlayBackdrop {
        NeonModalCard(modifier = Modifier.testTag("milestone_score_overlay")) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = GoldRank,
                modifier = Modifier.size(46.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.milestone_clear_title, snapshot.milestoneLines),
                color = GoldRank,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val bonusLabel = if (snapshot.bonusMode) stringResource(R.string.bonus_parens) else ""
            Text(
                text = stringResource(R.string.milestone_clear_subtitle, snapshot.milestoneLines, bonusLabel),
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
                    .border(1.dp, GoldRank.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatChip("SCORE", snapshot.score.toString(), TextCyanLabel)
                StatChip("LEVEL", "${snapshot.level}/$MAX_LEVEL", GoldRank)
                StatChip("LINES", stringResource(R.string.milestone_lines_chip, snapshot.lines), SuccessGreen)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.max_combo_label, snapshot.maxCombo),
                color = TextMutedBlue,
                fontSize = 12.sp,
            )
            Spacer(modifier = Modifier.height(16.dp))
            NeonPrimaryButton(
                text = stringResource(R.string.btn_continue_game),
                icon = Icons.Filled.PlayArrow,
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(msFocus)
                    .testTag("continue_milestone_button"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onReturnToTitle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, TextMutedBlue.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tvFocusHighlight(RoundedCornerShape(12.dp))
                    .testTag("milestone_save_home_button"),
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
    keyBindings: GameKeyBindings = GameKeyBindings.defaults(),
    onEditKeyBindings: () -> Unit = {},
    repeatSingleTrack: Boolean = false,
    playlistPlayMode: PlaylistPlayMode = if (repeatSingleTrack) PlaylistPlayMode.REPEAT_ONE else PlaylistPlayMode.ORDER,
    currentTrackName: String = "",
    unavailableCount: Int = 0,
    musicVolume: Float = 0.85f,
    sfxVolume: Float = 0.85f,
    onAdjustMusicVolume: (Float) -> Unit = {},
    onAdjustSfxVolume: (Float) -> Unit = {},
    onPrevTrack: () -> Unit = {},
    onNextTrack: () -> Unit = {},
    onCyclePlayMode: () -> Unit = {},
) {
    BackHandler(onBack = onResume)
    val pauseContext = LocalContext.current
    val pauseIsTv = remember(pauseContext) { isTelevisionDevice(pauseContext) }
    val resumeFocus = remember { FocusRequester() }
    LaunchedEffect(pauseIsTv) {
        if (pauseIsTv) runCatching { resumeFocus.requestFocus() }
    }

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
                val lineText = when {
                    snapshot.gameMode == GameMode.STAGE -> "${snapshot.linesInCurrentLevel}/${snapshot.stageTargetLines}"
                    snapshot.singleSpeedUpEnabled -> "${snapshot.linesInCurrentLevel}/${snapshot.singleSpeedStepLines}"
                    else -> stringResource(R.string.stat_clear_lines, snapshot.lines)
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
                    .focusRequester(resumeFocus)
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
                    .tvFocusHighlight(RoundedCornerShape(12.dp))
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
            VolumeStepperRow(
                icon = Icons.Filled.MusicNote,
                label = stringResource(R.string.music_volume_label),
                volume = musicVolume,
                accentColor = TextCyanLabel,
                onAdjust = onAdjustMusicVolume,
                testTagPrefix = "pause_music_volume",
            )
            Spacer(modifier = Modifier.height(6.dp))
            VolumeStepperRow(
                icon = Icons.Filled.VolumeUp,
                label = stringResource(R.string.sfx_volume_label),
                volume = sfxVolume,
                accentColor = SuccessGreen,
                onAdjust = onAdjustSfxVolume,
                testTagPrefix = "pause_sfx_volume",
            )
            Spacer(modifier = Modifier.height(8.dp))
            CustomMusicCard(
                useCustomPlaylist = useCustomPlaylist,
                playlistCount = playlistCount,
                currentTrackIndex = currentTrackIndex,
                currentTrackName = currentTrackName,
                unavailableCount = unavailableCount,
                notice = customMusicNotice,
                onToggleUsePlaylist = onToggleUseCustomPlaylist,
                onEditPlaylist = onEditPlaylist,
                onPrevTrack = onPrevTrack,
                onNextTrack = onNextTrack,
                repeatSingleTrack = repeatSingleTrack,
                playlistPlayMode = playlistPlayMode,
                onCyclePlayMode = onCyclePlayMode,
            )
            if (pauseIsTv) {
                Spacer(modifier = Modifier.height(10.dp))
                TvControlsLegendCard(keyBindings = keyBindings)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onEditKeyBindings,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HudBorderCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("pause_edit_key_bindings_button"),
                ) {
                    Icon(Icons.Filled.Gamepad, contentDescription = null, tint = TextCyanLabel, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_edit_key_bindings),
                        color = TextWhiteDigit,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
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
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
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
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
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
    val goContext = LocalContext.current
    val goIsTv = remember(goContext) { isTelevisionDevice(goContext) }
    val goFocus = remember { FocusRequester() }
    LaunchedEffect(goIsTv) { if (goIsTv) runCatching { goFocus.requestFocus() } }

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
                text = when {
                    snapshot.gameMode == GameMode.STAGE ->
                        stringResource(R.string.gameover_mode_stage, snapshot.stageTargetLines, endBonusTag)
                    snapshot.singleSpeedUpEnabled ->
                        stringResource(R.string.gameover_mode_single_speed, snapshot.singleSpeedStepLines, endBonusTag)
                    else ->
                        stringResource(R.string.gameover_mode_single_fixed, endBonusTag)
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
                    .focusRequester(goFocus)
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
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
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
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp)),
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

    val lbContext = LocalContext.current
    val lbIsTv = remember(lbContext) { isTelevisionDevice(lbContext) }
    val lbCloseFocus = remember { FocusRequester() }
    LaunchedEffect(lbIsTv) { if (lbIsTv) runCatching { lbCloseFocus.requestFocus() } }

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
                            modifier = Modifier.tvFocusHighlight(CircleShape).testTag("clear_leaderboard_button"),
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.cd_clear_leaderboard), tint = TextMutedBlue)
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(lbCloseFocus).tvFocusHighlight(CircleShape).testTag("close_leaderboard_button"),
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
    val ctx = LocalContext.current
    val isTv = remember(ctx) { isTelevisionDevice(ctx) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC2050D26))
            .focusGroup()
            .then(if (isTv) Modifier else Modifier.imePadding())
            .padding(horizontal = 16.dp, vertical = if (isTv) 10.dp else 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun NeonModalCard(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 460.dp,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = maxWidth)
            .clip(RoundedCornerShape(18.dp))
            .background(HudNavyFill)
            .border(2.dp, HudBorderCyan, RoundedCornerShape(18.dp))
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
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
            .tvFocusHighlight(RoundedCornerShape(12.dp))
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
        modifier = modifier
            .height(48.dp)
            .tvFocusHighlight(RoundedCornerShape(12.dp)),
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
private fun VolumeStepperRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    volume: Float,
    accentColor: Color,
    onAdjust: (Float) -> Unit,
    testTagPrefix: String,
) {
    val clamped = volume.coerceIn(0f, 1f)
    val percent = (clamped * 100f).roundToInt()
    val volContext = LocalContext.current
    val volIsTv = remember(volContext) { isTelevisionDevice(volContext) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .tvFocusHighlight(RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A1D47))
            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) {
                    false
                } else {
                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            onAdjust(-0.05f)
                            true
                        }
                        Key.DirectionRight -> {
                            onAdjust(0.05f)
                            true
                        }
                        else -> false
                    }
                }
            }
            .then(if (volIsTv) Modifier.focusable() else Modifier)
            .padding(horizontal = 10.dp)
            .testTag("${testTagPrefix}_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (percent > 0) accentColor else TextMutedBlue,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            color = TextWhiteDigit,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(min = 56.dp, max = 96.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF132A5C)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor),
            )
        }
        Text(
            text = "$percent%",
            color = accentColor,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 34.dp),
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(28.dp)
                .then(
                    if (volIsTv) {
                        Modifier.focusProperties { canFocus = false }
                    } else {
                        Modifier.tvFocusHighlight(CircleShape)
                    },
                )
                .clip(CircleShape)
                .background(Color(0xFF132A5C))
                .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), CircleShape)
                .clickable(enabled = percent > 0) { onAdjust(-0.05f) }
                .testTag("${testTagPrefix}_down"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Remove,
                contentDescription = stringResource(R.string.cd_volume_down, label),
                tint = if (percent > 0) TextCyanLabel else TextMutedBlue.copy(alpha = 0.35f),
                modifier = Modifier.size(16.dp),
            )
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(28.dp)
                .then(
                    if (volIsTv) {
                        Modifier.focusProperties { canFocus = false }
                    } else {
                        Modifier.tvFocusHighlight(CircleShape)
                    },
                )
                .clip(CircleShape)
                .background(Color(0xFF132A5C))
                .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), CircleShape)
                .clickable(enabled = percent < 100) { onAdjust(0.05f) }
                .testTag("${testTagPrefix}_up"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.cd_volume_up, label),
                tint = if (percent < 100) TextCyanLabel else TextMutedBlue.copy(alpha = 0.35f),
                modifier = Modifier.size(16.dp),
            )
        }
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
    repeatSingleTrack: Boolean = false,
    playlistPlayMode: PlaylistPlayMode = if (repeatSingleTrack) PlaylistPlayMode.REPEAT_ONE else PlaylistPlayMode.ORDER,
    currentTrackName: String = "",
    unavailableCount: Int = 0,
    onPrevTrack: () -> Unit = {},
    onNextTrack: () -> Unit = {},
    showPreviewPlayButton: Boolean = false,
    isPreviewPlaying: Boolean = false,
    onTogglePreviewPlay: () -> Unit = {},
    onCyclePlayMode: () -> Unit = {},
) {
    val activePlaylist = useCustomPlaylist && playlistCount > 0
    val musicContext = LocalContext.current
    val musicIsTv = remember(musicContext) { isTelevisionDevice(musicContext) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (useCustomPlaylist) Color(0xFF24345E) else Color(0xFF0A1D47))
            .border(
                width = 1.dp,
                color = HudBorderCyan.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .tvFocusHighlight(RoundedCornerShape(10.dp))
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
                                when (playlistPlayMode) {
                                    PlaylistPlayMode.REPEAT_ONE ->
                                        stringResource(R.string.music_sub_repeat_one, currentTrackIndex + 1, playlistCount)
                                    PlaylistPlayMode.SHUFFLE ->
                                        stringResource(R.string.music_sub_shuffle, currentTrackIndex + 1, playlistCount)
                                    PlaylistPlayMode.ORDER ->
                                        stringResource(R.string.music_sub_playing, currentTrackIndex + 1, playlistCount)
                                }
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
                onCheckedChange = null,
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
        if (activePlaylist) {
            val modeIcon = when (playlistPlayMode) {
                PlaylistPlayMode.REPEAT_ONE -> Icons.Filled.RepeatOne
                PlaylistPlayMode.SHUFFLE -> Icons.Filled.Shuffle
                PlaylistPlayMode.ORDER -> Icons.Filled.Repeat
            }
            val modeTint = when (playlistPlayMode) {
                PlaylistPlayMode.REPEAT_ONE -> GoldRank
                PlaylistPlayMode.SHUFFLE -> SuccessGreen
                PlaylistPlayMode.ORDER -> TextCyanLabel
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0A1D47))
                    .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("music_now_playing_row"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = if (isPreviewPlaying) SuccessGreen else GoldRank,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = currentTrackName.ifBlank { "—" },
                        color = if (isPreviewPlaying) GoldRank else TextWhiteDigit,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF132A5C))
                            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onPrevTrack)
                            .testTag("music_prev_track_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_prev_track),
                            tint = TextCyanLabel,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    if (showPreviewPlayButton) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isPreviewPlaying) GoldRank else Color(0xFF1A438A))
                                .border(
                                    1.dp,
                                    if (isPreviewPlaying) GoldRank else HudBorderCyan.copy(alpha = 0.65f),
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable(onClick = onTogglePreviewPlay)
                                .testTag("music_preview_play_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPreviewPlaying) R.string.cd_pause_music else R.string.cd_play_music,
                                ),
                                tint = if (isPreviewPlaying) Color(0xFF1F1600) else TextWhiteDigit,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF132A5C))
                            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onNextTrack)
                            .testTag("music_next_track_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_track),
                            tint = TextCyanLabel,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (playlistPlayMode == PlaylistPlayMode.ORDER) Color(0xFF132A5C)
                                else Color(0xFF24345E),
                            )
                            .border(
                                1.dp,
                                if (playlistPlayMode == PlaylistPlayMode.ORDER) HudBorderCyan.copy(alpha = 0.45f)
                                else modeTint.copy(alpha = 0.85f),
                                RoundedCornerShape(8.dp),
                            )
                            .clickable(onClick = onCyclePlayMode)
                            .testTag("music_play_mode_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = stringResource(R.string.cd_cycle_play_mode),
                            tint = modeTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        } else if (showPreviewPlayButton && !useCustomPlaylist) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isPreviewPlaying) GoldRank else Color(0xFF132A5C))
                    .border(
                        1.dp,
                        if (isPreviewPlaying) GoldRank else HudBorderCyan.copy(alpha = 0.45f),
                        RoundedCornerShape(10.dp),
                    )
                    .clickable(onClick = onTogglePreviewPlay)
                    .testTag("music_preview_play_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (isPreviewPlaying) Color(0xFF1F1600) else TextCyanLabel,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (isPreviewPlaying) R.string.btn_preview_pause_music else R.string.btn_preview_play_music,
                    ),
                    color = if (isPreviewPlaying) Color(0xFF1F1600) else TextWhiteDigit,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
        }
        if (unavailableCount > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = ErrorCoral,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.music_unavailable_warning, unavailableCount),
                    color = ErrorCoral,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        OutlinedButton(
            onClick = onEditPlaylist,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.2.dp, HudBorderCyan.copy(alpha = 0.85f)),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .tvFocusHighlight(RoundedCornerShape(10.dp))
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
    repeatSingleTrack: Boolean,
    playlistPlayMode: PlaylistPlayMode = if (repeatSingleTrack) PlaylistPlayMode.REPEAT_ONE else PlaylistPlayMode.ORDER,
    notice: CustomMusicNotice?,
    onAddMp3: () -> Unit,
    onToggleRepeatSingle: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onMoveTrackUp: (String) -> Unit,
    onMoveTrackDown: (String) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onResetPlaylist: () -> Unit,
    onDismiss: () -> Unit,
    unavailableTrackIds: Set<String> = emptySet(),
    onCleanUnavailable: () -> Unit = {},
) {
    BackHandler(onBack = onDismiss)
    val isFull = tracks.size >= MAX_PLAYLIST_SIZE

    val plContext = LocalContext.current
    val plIsTv = remember(plContext) { isTelevisionDevice(plContext) }
    val plFocus = remember { FocusRequester() }
    LaunchedEffect(plIsTv) { if (plIsTv) runCatching { plFocus.requestFocus() } }

    OverlayBackdrop {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val isCompact = plIsTv || maxHeight < 640.dp
            val gapSm = if (isCompact) 6.dp else 8.dp
            val gapMd = if (isCompact) 6.dp else 10.dp
            val gapFooter = if (isCompact) 8.dp else 12.dp
            NeonModalCard(
                maxWidth = if (isCompact) 620.dp else 460.dp,
                horizontalPadding = if (isCompact) 16.dp else 18.dp,
                verticalPadding = if (isCompact) 12.dp else 18.dp,
                modifier = Modifier.testTag("playlist_editor_overlay"),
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
                    modifier = Modifier.tvFocusHighlight(CircleShape).testTag("close_playlist_editor_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_playlist), tint = TextCyanLabel)
                }
            }
            Text(
                text = stringResource(R.string.playlist_editor_hint, MAX_PLAYLIST_SIZE),
                color = TextMutedBlue,
                fontSize = 11.sp,
                maxLines = if (isCompact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(gapMd))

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
                        .then(if (!isFull) Modifier.focusRequester(plFocus) else Modifier)
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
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
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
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

            Spacer(modifier = Modifier.height(gapSm))

            // 3-way playback mode cycle: Loop All in Order -> Repeat Single Track -> Shuffle
            val isModeHighlighted = playlistPlayMode != PlaylistPlayMode.ORDER
            val modeAccent = when (playlistPlayMode) {
                PlaylistPlayMode.REPEAT_ONE -> GoldRank
                PlaylistPlayMode.SHUFFLE -> SuccessGreen
                PlaylistPlayMode.ORDER -> TextCyanLabel
            }
            val modeIcon = when (playlistPlayMode) {
                PlaylistPlayMode.REPEAT_ONE -> Icons.Filled.RepeatOne
                PlaylistPlayMode.SHUFFLE -> Icons.Filled.Shuffle
                PlaylistPlayMode.ORDER -> Icons.Filled.Repeat
            }
            val modeLabelRes = when (playlistPlayMode) {
                PlaylistPlayMode.REPEAT_ONE -> R.string.playlist_repeat_single_on
                PlaylistPlayMode.SHUFFLE -> R.string.playlist_shuffle_on
                PlaylistPlayMode.ORDER -> R.string.playlist_repeat_all_on
            }
            val modeBadgeRes = when (playlistPlayMode) {
                PlaylistPlayMode.REPEAT_ONE -> R.string.playlist_repeat_badge_one
                PlaylistPlayMode.SHUFFLE -> R.string.playlist_repeat_badge_shuffle
                PlaylistPlayMode.ORDER -> R.string.playlist_repeat_badge_all
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isModeHighlighted) Color(0xFF24345E) else Color(0xFF0A1D47))
                    .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleRepeatSingle)
                    .padding(horizontal = 12.dp)
                    .testTag("playlist_repeat_single_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        tint = modeAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(modeLabelRes),
                        color = if (isModeHighlighted) modeAccent else TextWhiteDigit,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(modeBadgeRes),
                    color = if (isModeHighlighted) Color(0xFF041736) else TextCyanLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isModeHighlighted) modeAccent else Color(0xFF14316B))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }

            if (unavailableTrackIds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(gapSm))
                OutlinedButton(
                    onClick = onCleanUnavailable,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, ErrorCoral.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF2B1020),
                        contentColor = ErrorCoral,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("playlist_clean_unavailable_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = null,
                        tint = ErrorCoral,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.playlist_clean_unavailable, unavailableTrackIds.size),
                        color = ErrorCoral,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }

            if (notice != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatMusicNotice(notice),
                    color = if (notice.isError) ErrorCoral else SuccessGreen,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = if (isCompact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(gapMd))

            if (tracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 84.dp, max = 150.dp)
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
                        .weight(1f, fill = false)
                        .heightIn(max = if (isCompact) 320.dp else 300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(tracks, key = { _, item -> item.id }) { idx, track ->
                        val isUnavailable = track.id in unavailableTrackIds
                        val isPlayingThis = !isUnavailable && idx == currentTrackIndex && (useCustomPlaylist || tracks.isNotEmpty())
                        val isActivelyPlaying = !isUnavailable && useCustomPlaylist && idx == currentTrackIndex
                        val canMoveUp = idx > 0
                        val canMoveDown = idx < tracks.lastIndex
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isUnavailable -> Color(0xFF241320)
                                        isActivelyPlaying -> Color(0xFF1E3E82)
                                        else -> Color(0xFF0A1D47)
                                    },
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isUnavailable) ErrorCoral.copy(alpha = 0.6f) else HudBorderCyan.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable(enabled = !isUnavailable) { onSelectTrack(idx) }
                                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 2.dp)
                                .testTag("playlist_track_row_$idx"),
                        ) {
                            // Top row: track number + FULL song name with maximum horizontal space
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isUnavailable -> ErrorCoral.copy(alpha = 0.2f)
                                                isActivelyPlaying -> GoldRank.copy(alpha = 0.25f)
                                                else -> Color(0xFF16336B)
                                            },
                                        )
                                        .border(
                                            1.dp,
                                            when {
                                                isUnavailable -> ErrorCoral.copy(alpha = 0.8f)
                                                isActivelyPlaying -> GoldRank
                                                else -> HudBorderCyan.copy(alpha = 0.55f)
                                            },
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = when {
                                            isUnavailable -> ErrorCoral
                                            isActivelyPlaying -> GoldRank
                                            else -> TextCyanLabel
                                        },
                                        fontFamily = OrbitronFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    )
                                }
                                Text(
                                    text = track.displayName,
                                    color = when {
                                        isUnavailable -> TextMutedBlue.copy(alpha = 0.65f)
                                        isActivelyPlaying -> GoldRank
                                        else -> TextWhiteDigit
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isUnavailable) {
                                    Text(
                                        text = stringResource(R.string.playlist_track_unavailable_badge),
                                        color = Color(0xFF2B0A14),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(ErrorCoral)
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            // Bottom row: status hint on left + accessible 48dp reorder/remove icons on right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = when {
                                        isUnavailable ->
                                            stringResource(R.string.music_unavailable_warning, 1)
                                        isActivelyPlaying && playlistPlayMode == PlaylistPlayMode.REPEAT_ONE ->
                                            stringResource(R.string.playlist_current_repeat_one)
                                        isActivelyPlaying && playlistPlayMode == PlaylistPlayMode.SHUFFLE ->
                                            stringResource(R.string.playlist_current_shuffle)
                                        isActivelyPlaying ->
                                            stringResource(R.string.playlist_current_track)
                                        isPlayingThis && playlistPlayMode == PlaylistPlayMode.REPEAT_ONE ->
                                            stringResource(R.string.playlist_selected_repeat_one)
                                        else ->
                                            stringResource(R.string.playlist_tap_to_select)
                                    },
                                    color = when {
                                        isUnavailable -> ErrorCoral.copy(alpha = 0.9f)
                                        isActivelyPlaying -> GoldRank.copy(alpha = 0.92f)
                                        else -> TextMutedBlue.copy(alpha = 0.72f)
                                    },
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 32.dp),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                            .tvFocusHighlight(CircleShape)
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
                                            .tvFocusHighlight(CircleShape)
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
                                            .tvFocusHighlight(CircleShape)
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
            }

            Spacer(modifier = Modifier.height(gapFooter))
            NeonPrimaryButton(
                text = stringResource(R.string.btn_done),
                icon = Icons.Filled.PlayArrow,
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFull) Modifier.focusRequester(plFocus) else Modifier)
                    .testTag("done_playlist_editor_button"),
            )
            }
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
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF1E4C9C) else Color(0xFF081739))
                            .border(
                                width = 1.dp,
                                color = HudBorderCyan.copy(alpha = 0.45f),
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
private fun PlayerDropdownCard(
    currentPlayerName: String,
    playerRoster: List<String>,
    savedPlayerNames: Set<String>,
    onSelectPlayer: (String) -> Unit,
    onEditRoster: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val normalizedRoster = remember(playerRoster, currentPlayerName) {
        if (currentPlayerName.isNotBlank() && currentPlayerName !in playerRoster) {
            listOf(currentPlayerName) + playerRoster
        } else {
            playerRoster
        }
    }
    val hasCurrentSave = currentPlayerName.trim() in savedPlayerNames

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A1D47))
            .border(1.dp, HudBorderCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF102A63))
                    .border(
                        width = 1.2.dp,
                        color = if (expanded) HudBorderBright else HudBorderCyan.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { expanded = true }
                    .padding(horizontal = 12.dp)
                    .testTag("player_dropdown_trigger"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = stringResource(R.string.cd_select_player),
                    tint = TextCyanLabel,
                    modifier = Modifier.size(19.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.player_name_label),
                        color = TextCyanLabel,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                    )
                    Text(
                        text = currentPlayerName,
                        color = TextWhiteDigit,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (hasCurrentSave) {
                    Text(
                        text = stringResource(R.string.roster_saved_badge),
                        color = Color(0xFF041D12),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SuccessGreen)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = TextCyanLabel,
                    modifier = Modifier.size(22.dp),
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(Color(0xFF0C2150))
                    .border(1.dp, HudBorderCyan, RoundedCornerShape(10.dp)),
            ) {
                normalizedRoster.forEachIndexed { idx, name ->
                    val isSelected = name == currentPlayerName
                    val hasSave = name.trim() in savedPlayerNames
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = name,
                                    color = if (isSelected) GoldRank else TextWhiteDigit,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (hasSave) {
                                    Text(
                                        text = stringResource(R.string.roster_saved_badge),
                                        color = Color(0xFF041D12),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(SuccessGreen)
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.Check else Icons.Filled.Person,
                                contentDescription = null,
                                tint = if (isSelected) GoldRank else TextMutedBlue,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectPlayer(name)
                        },
                        modifier = Modifier
                            .tvFocusHighlight(RoundedCornerShape(8.dp))
                            .testTag("player_dropdown_item_$idx"),
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onEditRoster,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.2.dp, HudBorderCyan.copy(alpha = 0.85f)),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .tvFocusHighlight(RoundedCornerShape(10.dp))
                .testTag("edit_player_roster_button"),
        ) {
            Icon(Icons.Filled.Group, contentDescription = null, tint = TextCyanLabel, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.btn_edit_roster, playerRoster.size, MAX_PLAYER_ROSTER_SIZE),
                color = TextCyanLabel,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * Dedicated Player Roster Editor modal.
 * Add / Edit (rename) / Delete / Reset controls appear ONLY here, mirroring PlaylistEditorOverlay.
 * Home Reset preserves this list.
 */
@Composable
fun PlayerRosterEditorOverlay(
    currentPlayerName: String,
    roster: List<String>,
    savedPlayerNames: Set<String>,
    notice: CustomMusicNotice?,
    onSelectPlayer: (String) -> Unit,
    onAddPlayer: (String) -> Unit,
    onRenamePlayer: (String, String) -> Unit,
    onRemovePlayer: (String) -> Unit,
    onResetRoster: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val defaultNameTemplate = stringResource(R.string.roster_default_name_template)
    val nextDefaultName = remember(roster, defaultNameTemplate) {
        var n = 1
        var candidate = String.format(defaultNameTemplate, n)
        while (roster.any { it.equals(candidate, ignoreCase = true) } && n < 999) {
            n++
            candidate = String.format(defaultNameTemplate, n)
        }
        candidate.take(20)
    }
    var newPlayerDraft by remember(roster, defaultNameTemplate) { mutableStateOf(nextDefaultName) }
    var editingName by remember { mutableStateOf<String?>(null) }
    var editDraft by remember { mutableStateOf("") }
    val isFull = roster.size >= MAX_PLAYER_ROSTER_SIZE
    val trimmedNew = newPlayerDraft.trim()
    val isNewDuplicate = trimmedNew.isNotEmpty() && roster.any { it.equals(trimmedNew, ignoreCase = true) }

    val prContext = LocalContext.current
    val prHostView = LocalView.current
    val prKeyboardController = LocalSoftwareKeyboardController.current
    val prImm = remember(prContext) { prContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager }
    val prIsTv = remember(prContext) { isTelevisionDevice(prContext) }
    val prFocus = remember { FocusRequester() }
    val editInputFocus = remember { FocusRequester() }
    val rosterListState = rememberLazyListState()
    var restoreRowFocusName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(prIsTv) { if (prIsTv) runCatching { prFocus.requestFocus() } }
    LaunchedEffect(editingName, roster) {
        val target = editingName ?: return@LaunchedEffect
        val targetIdx = roster.indexOf(target)
        withFrameNanos { }
        if (targetIdx >= 0) {
            runCatching { rosterListState.animateScrollToItem(targetIdx) }
        }
        runCatching { editInputFocus.requestFocus() }
        prKeyboardController?.show()
        // Wait briefly for phone/TV soft keyboard resize so the edited row scrolls cleanly above the keyboard
        delay(180L)
        if (editingName == target) {
            val latestIdx = roster.indexOf(target)
            if (latestIdx >= 0) {
                runCatching { rosterListState.animateScrollToItem(latestIdx) }
            }
            if (prIsTv) {
                prKeyboardController?.show()
                runCatching { prImm?.showSoftInput(prHostView, InputMethodManager.SHOW_IMPLICIT) }
            }
        }
    }

    OverlayBackdrop {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val isImeCompact = !prIsTv && maxHeight < 500.dp
            NeonModalCard(
                verticalPadding = if (isImeCompact) 10.dp else 18.dp,
                horizontalPadding = if (isImeCompact) 14.dp else 18.dp,
                modifier = Modifier.testTag("player_roster_editor_overlay"),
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
                    Icon(Icons.Filled.Group, contentDescription = null, tint = GoldRank, modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.roster_editor_title, roster.size, MAX_PLAYER_ROSTER_SIZE),
                        color = TextWhiteDigit,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isImeCompact) 15.sp else 18.sp,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.focusRequester(prFocus).tvFocusHighlight(CircleShape).testTag("close_roster_editor_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_roster), tint = TextCyanLabel)
                }
            }
            if (!isImeCompact) {
                Text(
                    text = stringResource(R.string.roster_editor_hint, MAX_PLAYER_ROSTER_SIZE),
                    color = TextMutedBlue,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(if (isImeCompact) 4.dp else 10.dp))

            if (!(isImeCompact && editingName != null)) {
            val newPlayerFocusManager = LocalFocusManager.current
            OutlinedTextField(
                value = newPlayerDraft,
                onValueChange = { if (it.length <= 20) newPlayerDraft = it },
                label = { Text(stringResource(R.string.roster_input_label), color = TextMutedBlue, fontSize = 11.sp) },
                leadingIcon = {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = if (isNewDuplicate) ErrorCoral else TextCyanLabel, modifier = Modifier.size(18.dp))
                },
                isError = isNewDuplicate,
                supportingText = if (isNewDuplicate) {
                    { Text(stringResource(R.string.roster_notice_duplicate, trimmedNew), color = ErrorCoral, fontSize = 10.sp) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { newPlayerFocusManager.clearFocus() },
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HudBorderBright,
                    unfocusedBorderColor = HudBorderCyan.copy(alpha = 0.55f),
                    errorBorderColor = ErrorCoral,
                    focusedTextColor = TextWhiteDigit,
                    unfocusedTextColor = TextWhiteDigit,
                    cursorColor = HudBorderBright,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .tvTextFieldFocusNavigation()
                    .testTag("roster_new_player_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onAddPlayer(newPlayerDraft)
                    },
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
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("roster_add_player_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_add_player),
                        tint = if (!isFull) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.roster_add_btn),
                        color = if (!isFull) TextCyanLabel else TextMutedBlue.copy(alpha = 0.4f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = {
                        editingName = null
                        editDraft = ""
                        onResetRoster()
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.4.dp, ErrorCoral.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF2B1020),
                        contentColor = ErrorCoral,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("roster_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_roster),
                        tint = ErrorCoral,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = stringResource(R.string.btn_reset),
                        color = ErrorCoral,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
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

            if (roster.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A1D47))
                        .border(1.dp, HudBorderCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.roster_empty),
                        color = TextMutedBlue,
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                    )
                }
            } else {
                LazyColumn(
                    state = rosterListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 68.dp, max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(roster, key = { _, name -> name }) { idx, name ->
                        val isEditingThis = editingName == name
                        val isActive = name == currentPlayerName
                        val hasSave = name.trim() in savedPlayerNames
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isActive) Color(0xFF1E3E82) else Color(0xFF0A1D47))
                                .border(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = if (isActive) GoldRank else HudBorderCyan.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isEditingThis) {
                                val editPlayerFocusManager = LocalFocusManager.current
                                OutlinedTextField(
                                    value = editDraft,
                                    onValueChange = { if (it.length <= 20) editDraft = it },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = { editPlayerFocusManager.clearFocus() },
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldRank,
                                        unfocusedBorderColor = HudBorderCyan.copy(alpha = 0.6f),
                                        focusedTextColor = TextWhiteDigit,
                                        unfocusedTextColor = TextWhiteDigit,
                                        cursorColor = GoldRank,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(editInputFocus)
                                        .tvTextFieldFocusNavigation()
                                        .testTag("roster_edit_input_$idx"),
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .tvFocusHighlight(CircleShape)
                                        .clip(CircleShape)
                                        .clickable {
                                            val targetName = editDraft.trim().ifEmpty { name }
                                            onRenamePlayer(name, editDraft)
                                            editingName = null
                                            editDraft = ""
                                            restoreRowFocusName = targetName
                                        }
                                        .testTag("roster_save_edit_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.cd_save_player),
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .tvFocusHighlight(CircleShape)
                                        .clip(CircleShape)
                                        .clickable {
                                            editingName = null
                                            editDraft = ""
                                            restoreRowFocusName = name
                                        }
                                        .testTag("roster_cancel_edit_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_cancel_edit),
                                        tint = TextMutedBlue,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            } else {
                                val rowEditFocus = remember(name) { FocusRequester() }
                                LaunchedEffect(restoreRowFocusName, name) {
                                    if (restoreRowFocusName == name) {
                                        withFrameNanos { }
                                        runCatching { rowEditFocus.requestFocus() }
                                        restoreRowFocusName = null
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tvFocusHighlight(RoundedCornerShape(8.dp))
                                        .clickable { onSelectPlayer(name) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = if (isActive) GoldRank else TextCyanLabel,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = name,
                                        color = if (isActive) GoldRank else TextWhiteDigit,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isActive) {
                                        Text(
                                            text = stringResource(R.string.roster_active_badge),
                                            color = Color(0xFF1F1600),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(GoldRank)
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        )
                                    }
                                    if (hasSave) {
                                        Text(
                                            text = stringResource(R.string.roster_saved_badge),
                                            color = Color(0xFF041D12),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(SuccessGreen)
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .focusRequester(rowEditFocus)
                                        .tvFocusHighlight(CircleShape)
                                        .clip(CircleShape)
                                        .clickable {
                                            editingName = name
                                            editDraft = name
                                        }
                                        .testTag("roster_edit_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.cd_edit_player, name),
                                        tint = TextCyanLabel,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .tvFocusHighlight(CircleShape)
                                        .clip(CircleShape)
                                        .clickable { onRemovePlayer(name) }
                                        .testTag("roster_remove_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_remove_player, name),
                                        tint = ErrorCoral,
                                        modifier = Modifier.size(19.dp),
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
                    .testTag("done_roster_editor_button"),
            )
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
