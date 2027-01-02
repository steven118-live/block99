package com.example.ui.game

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.annotation.StringRes
import com.example.R
import com.example.audio.DynamicAudioEngine
import com.example.audio.MusicNotificationState
import com.example.audio.MusicPlaybackCallbacks
import com.example.audio.MusicPlaybackController
import com.example.data.CustomMusicStore
import com.example.data.GameAction
import com.example.data.GameKeyBindings
import com.example.data.GamePreferences
import com.example.data.GameSaveStore
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.LocalGameSettings
import com.example.data.MAX_PLAYER_ROSTER_SIZE
import com.example.data.MAX_PLAYLIST_SIZE
import com.example.data.PlaylistImportError
import com.example.data.PlaylistPlayMode
import com.example.data.PlaylistTrack
import com.example.data.SaveSlotKey
import com.example.data.SelectedAudioEntry
import com.example.data.UiState
import com.example.game.GameEvent
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.MAX_LEVEL
import com.example.game.MAX_STAGE_TARGET_LINES
import com.example.game.MIN_STAGE_TARGET_LINES
import com.example.game.SavedGameState
import com.example.game.TetrisEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ScoreSaveStatus(
    val isSaving: Boolean = false,
    val isNewRecord: Boolean = false,
    val savedOk: Boolean = false,
)

data class CustomMusicNotice(
    @StringRes val resId: Int,
    val args: List<Any> = emptyList(),
    val nestedErrorResId: Int? = null,
    val nestedErrorArg: String? = null,
    val isError: Boolean = false,
)

class GameViewModel(
    private val repository: LeaderboardRepository,
    private val preferences: GamePreferences,
    private val saveStore: GameSaveStore,
    private val customMusicStore: CustomMusicStore,
) : ViewModel() {

    private val audioEngine = DynamicAudioEngine()
    private val engine = TetrisEngine(onEvent = ::handleGameEvent)

    private val _snapshot = MutableStateFlow(engine.snapshot())
    val snapshot: StateFlow<GameSnapshot> = _snapshot.asStateFlow()

    private val _settings = MutableStateFlow(LocalGameSettings())
    val settings: StateFlow<LocalGameSettings> = _settings.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.STAGE)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _selectedStageTarget = MutableStateFlow(100)
    val selectedStageTarget: StateFlow<Int> = _selectedStageTarget.asStateFlow()

    private val _singleSpeedUpEnabled = MutableStateFlow(true)
    val singleSpeedUpEnabled: StateFlow<Boolean> = _singleSpeedUpEnabled.asStateFlow()

    private val _singleSpeedStepLines = MutableStateFlow(100)
    val singleSpeedStepLines: StateFlow<Int> = _singleSpeedStepLines.asStateFlow()

    private val _bonusModeEnabled = MutableStateFlow(false)
    val bonusModeEnabled: StateFlow<Boolean> = _bonusModeEnabled.asStateFlow()

    private val _milestonePopupEnabled = MutableStateFlow(true)
    val milestonePopupEnabled: StateFlow<Boolean> = _milestonePopupEnabled.asStateFlow()

    private val _selectedStartLevel = MutableStateFlow(1)
    val selectedStartLevel: StateFlow<Int> = _selectedStartLevel.asStateFlow()

    private val _savedGamesBySlot = MutableStateFlow<Map<SaveSlotKey, SavedGameState>>(emptyMap())

    val savedGame: StateFlow<SavedGameState?> =
        combine(_settings, _selectedMode, _savedGamesBySlot) { local, mode, map ->
            map[saveStore.slotKey(local.playerName, mode)]
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    val savedPlayerNames: StateFlow<Set<String>> =
        combine(_selectedMode, _savedGamesBySlot) { mode, map ->
            map.keys.filter { it.gameMode == mode }.map { it.playerKey }.toSet()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptySet(),
        )

    private val _showLeaderboard = MutableStateFlow(false)
    val showLeaderboard: StateFlow<Boolean> = _showLeaderboard.asStateFlow()

    private val _saveStatus = MutableStateFlow(ScoreSaveStatus())
    val saveStatus: StateFlow<ScoreSaveStatus> = _saveStatus.asStateFlow()

    private val _customMusicNotice = MutableStateFlow<CustomMusicNotice?>(null)
    val customMusicNotice: StateFlow<CustomMusicNotice?> = _customMusicNotice.asStateFlow()

    private val _playlist = MutableStateFlow<List<PlaylistTrack>>(emptyList())
    val playlist: StateFlow<List<PlaylistTrack>> = _playlist.asStateFlow()

    private val _unavailableTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val unavailableTrackIds: StateFlow<Set<String>> = _unavailableTrackIds.asStateFlow()

    private val _currentTrackIndex = MutableStateFlow(-1)
    val currentTrackIndex: StateFlow<Int> = _currentTrackIndex.asStateFlow()

    private val _homeMusicPreview = MutableStateFlow(false)
    val isHomeMusicPlaying: StateFlow<Boolean> = _homeMusicPreview.asStateFlow()

    private val _homeMusicSessionActive = MutableStateFlow(false)

    @Volatile
    private var configuredTrackIds: List<String> = emptyList()

    private val _showPlaylistEditor = MutableStateFlow(false)
    val showPlaylistEditor: StateFlow<Boolean> = _showPlaylistEditor.asStateFlow()

    private val _showPlayerRosterEditor = MutableStateFlow(false)
    val showPlayerRosterEditor: StateFlow<Boolean> = _showPlayerRosterEditor.asStateFlow()

    private val _showKeyBindingsEditor = MutableStateFlow(false)
    val showKeyBindingsEditor: StateFlow<Boolean> = _showKeyBindingsEditor.asStateFlow()

    private val _playerRosterNotice = MutableStateFlow<CustomMusicNotice?>(null)
    val playerRosterNotice: StateFlow<CustomMusicNotice?> = _playerRosterNotice.asStateFlow()

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeTopScores()
            .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error("leaderboard_error"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    private val supportsMediaNotification: Boolean = !isTelevisionDevice(customMusicStore.context)

    private var gameLoopJob: Job? = null
    private var lastSubmittedGame = false
    private var initializedModeFromPrefs = false
    private var playlistLoaded = false
    private var savesLoaded = false
    private var activeSessionPlayerName: String = "方塊玩家"

    private val musicPlaybackCallbacks = object : MusicPlaybackCallbacks {
        override fun onPlayPause() {
            if (_homeMusicPreview.value) {
                onPause()
            } else {
                onPlay()
            }
        }

        override fun onPlay() {
            if (engine.snapshot().phase != GamePhase.READY) return
            if (!_settings.value.musicEnabled) {
                audioEngine.setPreferences(true, _settings.value.sfxEnabled)
                viewModelScope.launch { preferences.setMusicEnabled(true) }
            }
            _homeMusicSessionActive.value = true
            _homeMusicPreview.value = true
            audioEngine.setKeepAwakeInBackground(true)
            audioEngine.setMusicPlaying(true)
            syncMusicNotification(notifyService = false)
        }

        override fun onPause() {
            _homeMusicPreview.value = false
            audioEngine.setKeepAwakeInBackground(false)
            if (engine.snapshot().phase == GamePhase.READY) {
                audioEngine.setMusicPlaying(false)
            }
            syncMusicNotification(notifyService = false)
        }

        override fun onPrevious() {
            prevPlaylistTrack()
        }

        override fun onNext() {
            nextPlaylistTrack()
        }

        override fun onCyclePlayMode() {
            cyclePlaylistPlayMode(notifyService = false)
        }

        override fun onStop() {
            _homeMusicPreview.value = false
            _homeMusicSessionActive.value = false
            audioEngine.setKeepAwakeInBackground(false)
            if (engine.snapshot().phase == GamePhase.READY) {
                audioEngine.setMusicPlaying(false)
            }
            MusicPlaybackController.updateStateOnly(
                MusicNotificationState(active = false, isPlaying = false),
            )
        }
    }

    init {
        audioEngine.attachContext(customMusicStore.context)
        if (supportsMediaNotification) {
            MusicPlaybackController.setCallbacks(musicPlaybackCallbacks)
        }
        audioEngine.setOnTrackChangedListener { engineIdx ->
            val ids = configuredTrackIds
            val mappedIdx = if (engineIdx in ids.indices) {
                val targetId = ids[engineIdx]
                _playlist.value.indexOfFirst { it.id == targetId }
            } else {
                -1
            }
            _currentTrackIndex.value = mappedIdx
            if (_homeMusicSessionActive.value) {
                syncMusicNotification()
            }
        }
        audioEngine.setOnAudioFocusLostListener {
            if (_homeMusicPreview.value) {
                _homeMusicPreview.value = false
                audioEngine.setKeepAwakeInBackground(false)
                syncMusicNotification()
            }
        }
        audioEngine.start()

        viewModelScope.launch {
            preferences.settings.collect { local ->
                _settings.value = local
                engine.setBestScore(local.bestScore)
                engine.setMilestonePopupEnabled(local.milestonePopupEnabled)
                audioEngine.setPreferences(local.musicEnabled, local.sfxEnabled)
                audioEngine.setVolumes(local.musicVolume, local.sfxVolume)
                if (!initializedModeFromPrefs) {
                    initializedModeFromPrefs = true
                    _selectedMode.value = local.lastGameMode
                    _selectedStageTarget.value = local.lastStageTargetLines
                    _singleSpeedUpEnabled.value = local.singleSpeedUpEnabled
                    _singleSpeedStepLines.value = local.singleSpeedStepLines
                    _bonusModeEnabled.value = local.bonusModeEnabled
                    _milestonePopupEnabled.value = local.milestonePopupEnabled
                    activeSessionPlayerName = local.playerName
                }
                if (!savesLoaded) {
                    savesLoaded = true
                    saveStore.loadAll(legacyOwnerName = local.playerName)
                    val allowed = (local.playerRoster + local.playerName).toSet()
                    _savedGamesBySlot.value = saveStore.retainOnly(allowed)
                }
                if (!playlistLoaded) {
                    playlistLoaded = true
                    val loaded = customMusicStore.loadPlaylist(legacyDisplayName = local.customMusicName)
                    _playlist.value = loaded
                    applyPlaylistToEngine(
                        tracks = loaded,
                        usePlaylist = local.useCustomPlaylist,
                        resetToFirst = true,
                        repeatSingle = local.repeatSingleTrack,
                        mode = local.playMode,
                    )
                }
                _snapshot.value = engine.snapshot()
            }
        }

        startGameLoop()
    }

    fun selectGameMode(mode: GameMode) {
        _selectedMode.value = mode
        if (mode == GameMode.STAGE) {
            _selectedStartLevel.value = _selectedStartLevel.value.coerceIn(1, highestUnlockedLevel())
        }
        viewModelScope.launch {
            preferences.setGameModeConfig(mode, _selectedStageTarget.value, _bonusModeEnabled.value)
        }
    }

    fun selectStageTargetLines(target: Int) {
        val clamped = target.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        _selectedStageTarget.value = clamped
        viewModelScope.launch {
            preferences.setGameModeConfig(_selectedMode.value, clamped, _bonusModeEnabled.value)
        }
    }

    fun setBonusModeEnabled(enabled: Boolean) {
        _bonusModeEnabled.value = enabled
        viewModelScope.launch {
            preferences.setGameModeConfig(_selectedMode.value, _selectedStageTarget.value, enabled)
        }
    }

    fun setSingleSpeedUpEnabled(enabled: Boolean) {
        _singleSpeedUpEnabled.value = enabled
        viewModelScope.launch {
            preferences.setSingleSpeedConfig(enabled, _singleSpeedStepLines.value)
        }
    }

    fun selectSingleSpeedStepLines(step: Int) {
        val clamped = step.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        _singleSpeedStepLines.value = clamped
        viewModelScope.launch {
            preferences.setSingleSpeedConfig(_singleSpeedUpEnabled.value, clamped)
        }
    }

    fun setMilestonePopupEnabled(enabled: Boolean) {
        _milestonePopupEnabled.value = enabled
        engine.setMilestonePopupEnabled(enabled)
        viewModelScope.launch {
            preferences.setMilestonePopupEnabled(enabled)
        }
    }

    fun selectStartLevel(level: Int) {
        _selectedStartLevel.value = level.coerceIn(1, MAX_LEVEL)
    }

    fun startNewGame() {
        stopHomeMusicSession()
        lastSubmittedGame = false
        _saveStatus.value = ScoreSaveStatus()
        val mode = _selectedMode.value
        val target = _selectedStageTarget.value.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        val speedUp = _singleSpeedUpEnabled.value
        val speedStep = _singleSpeedStepLines.value.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        val bonus = _bonusModeEnabled.value
        val milestonePopup = _milestonePopupEnabled.value
        val level = _selectedStartLevel.value.coerceIn(1, MAX_LEVEL)
        val playerKey = saveStore.playerKey(_settings.value.playerName)
        activeSessionPlayerName = playerKey

        viewModelScope.launch {
            preferences.setGameModeConfig(mode, target, bonus)
            preferences.setSingleSpeedConfig(speedUp, speedStep)
            preferences.setMilestonePopupEnabled(milestonePopup)
            val updated = saveStore.clearForPlayerAndMode(playerKey, mode)
            _savedGamesBySlot.value = updated
        }
        engine.startNewGame(
            mode = mode,
            startLevel = level,
            targetLinesPerStage = target,
            bonusModeEnabled = bonus,
            milestonePopup = milestonePopup,
            singleSpeedUp = speedUp,
            singleSpeedStep = speedStep,
        )
        viewModelScope.launch(Dispatchers.IO) {
            audioEngine.restartMusicFromBeginning()
        }
        persistCurrentState()
        pushSnapshotAndAudio()
    }

    /**
     * Clears the current player's interrupted saved game for the active mode and resets configurable settings.
     * Other modes' saves, other players' saves, MP3 playlist entries, and the player roster list are preserved.
     */
    fun resetAllProgressAndSettings() {
        lastSubmittedGame = false
        _saveStatus.value = ScoreSaveStatus()
        val currentPlayer = _settings.value.playerName
        val currentMode = _selectedMode.value
        val nextDefaultPlayer = _settings.value.playerRoster.firstOrNull() ?: "方塊玩家"
        _selectedMode.value = GameMode.STAGE
        _selectedStageTarget.value = 100
        _singleSpeedUpEnabled.value = true
        _singleSpeedStepLines.value = 100
        _bonusModeEnabled.value = false
        _milestonePopupEnabled.value = true
        engine.setMilestonePopupEnabled(true)
        _selectedStartLevel.value = 1
        _customMusicNotice.value = null
        stopHomeMusicSession()
        activeSessionPlayerName = nextDefaultPlayer
        audioEngine.setPreferences(musicOn = true, sfxOn = true)
        audioEngine.setVolumes(0.85f, 0.85f)
        viewModelScope.launch {
            applyPlaylistToEngine(
                tracks = _playlist.value,
                usePlaylist = false,
                resetToFirst = true,
            )
            val updated = saveStore.clearForPlayerAndMode(currentPlayer, currentMode)
            _savedGamesBySlot.value = updated
            preferences.resetToDefaults()
        }
    }

    private suspend fun applyPlaylistToEngine(
        tracks: List<PlaylistTrack>,
        usePlaylist: Boolean,
        resetToFirst: Boolean,
        repeatSingle: Boolean? = null,
        mode: PlaylistPlayMode? = null,
    ) {
        val unavailable = customMusicStore.findUnavailableTrackIds(tracks)
        _unavailableTrackIds.value = unavailable
        val availablePairs = tracks
            .filter { it.id !in unavailable }
            .mapNotNull { track ->
                customMusicStore.sourceForTrack(track)?.let { src -> track.id to src }
            }
        configuredTrackIds = availablePairs.map { it.first }
        val sources = availablePairs.map { it.second }
        withContext(Dispatchers.IO) {
            audioEngine.configurePlaylistSources(
                sources = sources,
                usePlaylist = usePlaylist,
                resetToFirst = resetToFirst,
                repeatSingle = repeatSingle ?: (_settings.value.playMode == PlaylistPlayMode.REPEAT_ONE),
                mode = mode,
            )
        }
    }

    fun refreshPlaylistAvailability() {
        val current = _playlist.value
        if (current.isEmpty()) {
            _unavailableTrackIds.value = emptySet()
            configuredTrackIds = emptyList()
            return
        }
        viewModelScope.launch {
            applyPlaylistToEngine(
                tracks = current,
                usePlaylist = _settings.value.useCustomPlaylist,
                resetToFirst = false,
            )
        }
    }

    fun openPlaylistEditor() {
        _customMusicNotice.value = null
        _showPlaylistEditor.value = true
        refreshPlaylistAvailability()
    }

    fun closePlaylistEditor() {
        _showPlaylistEditor.value = false
    }

    fun reportMissingFilePicker() {
        _customMusicNotice.value = CustomMusicNotice(
            resId = R.string.notice_no_file_picker,
            isError = true,
        )
    }

    fun setUseCustomPlaylist(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUseCustomPlaylist(enabled)
            val tracks = _playlist.value
            val unavailable = customMusicStore.findUnavailableTrackIds(tracks)
            val hasPlayable = tracks.any { it.id !in unavailable }
            if (enabled && !hasPlayable) {
                _customMusicNotice.value = CustomMusicNotice(
                    resId = R.string.notice_playlist_empty_hint,
                    isError = true,
                )
            } else {
                _customMusicNotice.value = null
            }
            applyPlaylistToEngine(
                tracks = tracks,
                usePlaylist = enabled,
                resetToFirst = false,
            )
            if (_homeMusicSessionActive.value) {
                syncMusicNotification()
            }
        }
    }

    fun toggleRepeatSingleTrack() {
        cyclePlaylistPlayMode()
    }

    fun cyclePlaylistPlayMode() {
        cyclePlaylistPlayMode(notifyService = true)
    }

    private fun cyclePlaylistPlayMode(notifyService: Boolean) {
        val next = _settings.value.playMode.next()
        _settings.update {
            it.copy(
                playMode = next,
                repeatSingleTrack = (next == PlaylistPlayMode.REPEAT_ONE),
            )
        }
        if (_homeMusicSessionActive.value) {
            syncMusicNotification(notifyService = notifyService)
        }
        viewModelScope.launch {
            preferences.setPlaylistPlayMode(next)
            withContext(Dispatchers.IO) {
                audioEngine.setPlayMode(next)
            }
        }
    }

    fun selectPlaylistTrack(index: Int) {
        val list = _playlist.value
        if (index !in list.indices) return
        val track = list[index]
        if (track.id in _unavailableTrackIds.value) return
        val engineIdx = configuredTrackIds.indexOf(track.id)
        if (engineIdx < 0) return
        _currentTrackIndex.value = index
        viewModelScope.launch(Dispatchers.IO) {
            audioEngine.selectTrack(engineIdx)
        }
    }

    fun nextPlaylistTrack() {
        if (configuredTrackIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            audioEngine.skipToNextTrack()
        }
    }

    fun prevPlaylistTrack() {
        if (configuredTrackIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            audioEngine.skipToPreviousTrack()
        }
    }

    fun addPlaylistTracks(entries: List<SelectedAudioEntry>) {
        if (entries.isEmpty()) return
        viewModelScope.launch {
            _customMusicNotice.value = CustomMusicNotice(
                resId = R.string.notice_importing,
                isError = false,
            )
            val result = customMusicStore.addFromEntries(
                entries = entries,
                onProgress = { partial -> _playlist.value = partial },
            )
            _playlist.value = result.tracks
            applyPlaylistToEngine(
                tracks = result.tracks,
                usePlaylist = _settings.value.useCustomPlaylist,
                resetToFirst = false,
            )
            val firstError = result.firstError
            _customMusicNotice.value = when {
                result.addedCount > 0 && result.duplicateCount > 0 ->
                    CustomMusicNotice(
                        resId = R.string.notice_added_with_duplicates,
                        args = listOf(result.addedCount, result.duplicateCount),
                        isError = false,
                    )
                result.addedCount > 0 && result.reachedLimit && result.skippedCount > 0 ->
                    CustomMusicNotice(
                        resId = R.string.notice_added_limit,
                        args = listOf(result.addedCount, MAX_PLAYLIST_SIZE, result.skippedCount),
                        isError = false,
                    )
                result.addedCount > 0 && firstError != null -> {
                    val (errRes, errArg) = when (firstError) {
                        is PlaylistImportError.NonMp3 -> R.string.notice_skipped_non_mp3 to firstError.fileName
                        is PlaylistImportError.Failed -> R.string.notice_import_failed to firstError.detail
                    }
                    CustomMusicNotice(
                        resId = R.string.notice_added_with_error,
                        args = listOf(result.addedCount),
                        nestedErrorResId = errRes,
                        nestedErrorArg = errArg,
                        isError = false,
                    )
                }
                result.addedCount > 0 ->
                    CustomMusicNotice(
                        resId = R.string.notice_added_count,
                        args = listOf(result.addedCount),
                        isError = false,
                    )
                result.duplicateCount > 0 ->
                    CustomMusicNotice(
                        resId = R.string.notice_all_duplicates,
                        args = listOf(result.duplicateCount),
                        isError = false,
                    )
                result.reachedLimit ->
                    CustomMusicNotice(
                        resId = R.string.notice_limit_reached,
                        args = listOf(MAX_PLAYLIST_SIZE),
                        isError = true,
                    )
                firstError is PlaylistImportError.NonMp3 ->
                    CustomMusicNotice(
                        resId = R.string.notice_skipped_non_mp3,
                        args = listOf(firstError.fileName),
                        isError = true,
                    )
                firstError is PlaylistImportError.Failed ->
                    CustomMusicNotice(
                        resId = R.string.notice_import_failed,
                        args = listOf(firstError.detail),
                        isError = true,
                    )
                else -> CustomMusicNotice(
                    resId = R.string.notice_none_added,
                    isError = true,
                )
            }
        }
    }

    fun removePlaylistTrack(trackId: String) {
        viewModelScope.launch {
            val removedName = _playlist.value.firstOrNull { it.id == trackId }?.displayName
            val updated = customMusicStore.removeTrack(trackId)
            _playlist.value = updated
            applyPlaylistToEngine(
                tracks = updated,
                usePlaylist = _settings.value.useCustomPlaylist,
                resetToFirst = false,
            )
            if (removedName != null) {
                _customMusicNotice.value = CustomMusicNotice(
                    resId = R.string.notice_removed_track,
                    args = listOf(removedName),
                    isError = false,
                )
            }
        }
    }

    fun removeUnavailableTracks() {
        val ids = _unavailableTrackIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val count = ids.size
            val updated = customMusicStore.removeTracks(ids)
            _playlist.value = updated
            applyPlaylistToEngine(
                tracks = updated,
                usePlaylist = _settings.value.useCustomPlaylist,
                resetToFirst = false,
            )
            _customMusicNotice.value = CustomMusicNotice(
                resId = R.string.notice_cleaned_unavailable,
                args = listOf(count),
                isError = false,
            )
        }
    }

    fun movePlaylistTrackUp(trackId: String) {
        movePlaylistTrack(trackId, -1)
    }

    fun movePlaylistTrackDown(trackId: String) {
        movePlaylistTrack(trackId, 1)
    }

    private fun movePlaylistTrack(trackId: String, offset: Int) {
        viewModelScope.launch {
            val updated = customMusicStore.moveTrack(trackId, offset)
            _playlist.value = updated
            applyPlaylistToEngine(
                tracks = updated,
                usePlaylist = _settings.value.useCustomPlaylist,
                resetToFirst = false,
            )
        }
    }

    fun clearPlaylist() {
        viewModelScope.launch {
            val updated = customMusicStore.clearPlaylist()
            _playlist.value = updated
            _unavailableTrackIds.value = emptySet()
            configuredTrackIds = emptyList()
            withContext(Dispatchers.IO) {
                audioEngine.configurePlaylistSources(
                    sources = emptyList(),
                    usePlaylist = false,
                    resetToFirst = true,
                    repeatSingle = false,
                    mode = PlaylistPlayMode.ORDER,
                )
            }
            _settings.update { it.copy(repeatSingleTrack = false, playMode = PlaylistPlayMode.ORDER) }
            preferences.setUseCustomPlaylist(false)
            preferences.setPlaylistPlayMode(PlaylistPlayMode.ORDER)
            _customMusicNotice.value = CustomMusicNotice(
                resId = R.string.notice_playlist_cleared,
                isError = false,
            )
        }
    }

    fun resumeSavedGame() {
        val currentName = _settings.value.playerName
        val currentMode = _selectedMode.value
        val save = _savedGamesBySlot.value[saveStore.slotKey(currentName, currentMode)] ?: return
        stopHomeMusicSession()
        lastSubmittedGame = false
        _saveStatus.value = ScoreSaveStatus()
        activeSessionPlayerName = currentName
        _selectedMode.value = save.gameMode
        _selectedStageTarget.value = save.stageTargetLines
        _singleSpeedUpEnabled.value = save.singleSpeedUpEnabled
        _singleSpeedStepLines.value = save.singleSpeedStepLines
        _bonusModeEnabled.value = save.bonusMode
        engine.setMilestonePopupEnabled(_milestonePopupEnabled.value)
        engine.restoreFromSave(save)
        pushSnapshotAndAudio()
    }

    fun continueToNextStage() {
        engine.advanceToNextStage()
        persistCurrentState()
        pushSnapshotAndAudio()
    }

    fun continueFromMilestone() {
        engine.continueFromMilestone()
        persistCurrentState()
        pushSnapshotAndAudio()
    }

    fun updatePlayerName(name: String) {
        val cleaned = name.trim().take(20)
        if (cleaned.isEmpty()) return
        _settings.update { it.copy(playerName = cleaned) }
        viewModelScope.launch {
            preferences.setPlayerName(cleaned)
        }
    }

    fun openPlayerRosterEditor() {
        _playerRosterNotice.value = null
        _showPlayerRosterEditor.value = true
    }

    fun closePlayerRosterEditor() {
        _showPlayerRosterEditor.value = false
    }

    fun openKeyBindingsEditor() {
        _showKeyBindingsEditor.value = true
    }

    fun closeKeyBindingsEditor() {
        _showKeyBindingsEditor.value = false
    }

    fun updateKeyBinding(action: GameAction, keyCode: Int) {
        val (updated, _) = _settings.value.keyBindings.withBinding(action, keyCode)
        _settings.update { it.copy(keyBindings = updated) }
        viewModelScope.launch {
            preferences.setKeyBindings(updated)
        }
    }

    fun resetKeyBindings() {
        val defaults = GameKeyBindings.defaults()
        _settings.update { it.copy(keyBindings = defaults) }
        viewModelScope.launch {
            preferences.resetKeyBindings()
        }
    }

    fun addPlayerToRoster(rawName: String) {
        val cleaned = rawName.trim().take(20)
        if (cleaned.isEmpty()) {
            _playerRosterNotice.value = CustomMusicNotice(
                resId = R.string.roster_notice_empty,
                isError = true,
            )
            return
        }
        val current = _settings.value.playerRoster
        if (current.size >= MAX_PLAYER_ROSTER_SIZE) {
            _playerRosterNotice.value = CustomMusicNotice(
                resId = R.string.roster_notice_limit,
                args = listOf(MAX_PLAYER_ROSTER_SIZE),
                isError = true,
            )
            return
        }
        if (current.any { it.equals(cleaned, ignoreCase = true) }) {
            _playerRosterNotice.value = CustomMusicNotice(
                resId = R.string.roster_notice_duplicate,
                args = listOf(cleaned),
                isError = true,
            )
            return
        }
        val updated = current + cleaned
        _settings.update { it.copy(playerRoster = updated, playerName = cleaned) }
        _playerRosterNotice.value = CustomMusicNotice(
            resId = R.string.roster_notice_added,
            args = listOf(cleaned),
            isError = false,
        )
        viewModelScope.launch {
            preferences.setPlayerRoster(updated)
            preferences.setPlayerName(cleaned)
        }
    }

    fun renamePlayerInRoster(oldName: String, rawNewName: String) {
        val cleaned = rawNewName.trim().take(20)
        if (cleaned.isEmpty()) {
            _playerRosterNotice.value = CustomMusicNotice(
                resId = R.string.roster_notice_empty,
                isError = true,
            )
            return
        }
        if (cleaned == oldName) return
        val current = _settings.value.playerRoster
        if (current.any { !it.equals(oldName, ignoreCase = false) && it.equals(cleaned, ignoreCase = true) }) {
            _playerRosterNotice.value = CustomMusicNotice(
                resId = R.string.roster_notice_duplicate,
                args = listOf(cleaned),
                isError = true,
            )
            return
        }
        val updated = current.map { if (it == oldName) cleaned else it }
        val newActive = if (_settings.value.playerName == oldName) cleaned else _settings.value.playerName
        if (activeSessionPlayerName == oldName) {
            activeSessionPlayerName = cleaned
        }
        _settings.update { it.copy(playerRoster = updated, playerName = newActive) }
        _playerRosterNotice.value = CustomMusicNotice(
            resId = R.string.roster_notice_renamed,
            args = listOf(cleaned),
            isError = false,
        )
        viewModelScope.launch {
            preferences.setPlayerRoster(updated)
            preferences.setPlayerName(newActive)
            val updatedSaves = saveStore.renamePlayer(oldName, cleaned)
            _savedGamesBySlot.value = updatedSaves
        }
    }

    fun removePlayerFromRoster(name: String) {
        val current = _settings.value.playerRoster
        val updated = current.filterNot { it == name }
        val effectiveRoster = if (updated.isEmpty()) listOf("方塊玩家") else updated
        val newActive = if (_settings.value.playerName == name) {
            effectiveRoster.first()
        } else {
            _settings.value.playerName
        }
        _settings.update { it.copy(playerRoster = effectiveRoster, playerName = newActive) }
        _playerRosterNotice.value = CustomMusicNotice(
            resId = R.string.roster_notice_removed,
            args = listOf(name),
            isError = false,
        )
        viewModelScope.launch {
            preferences.setPlayerRoster(updated)
            preferences.setPlayerName(newActive)
            val updatedSaves = saveStore.clearAllForPlayer(name)
            _savedGamesBySlot.value = updatedSaves
        }
    }

    fun resetPlayerRoster() {
        val defaultList = listOf("方塊玩家")
        activeSessionPlayerName = "方塊玩家"
        _settings.update { it.copy(playerRoster = defaultList, playerName = "方塊玩家") }
        _playerRosterNotice.value = CustomMusicNotice(
            resId = R.string.roster_notice_reset,
            isError = false,
        )
        viewModelScope.launch {
            preferences.setPlayerRoster(emptyList())
            preferences.setPlayerName("方塊玩家")
            val updatedSaves = saveStore.retainOnly(defaultList)
            _savedGamesBySlot.value = updatedSaves
        }
    }

    fun highestUnlockedLevel(): Int = _settings.value.highestLevel.coerceIn(1, MAX_LEVEL)

    fun togglePause() {
        engine.togglePause()
        persistCurrentState()
        pushSnapshotAndAudio()
    }

    fun pauseGame() {
        engine.pauseGame()
        persistCurrentState()
        pushSnapshotAndAudio()
    }

    fun resumeGame() {
        engine.resumeGame()
        pushSnapshotAndAudio()
    }

    fun returnToTitle() {
        persistCurrentState()
        stopHomeMusicSession()
        lastSubmittedGame = false
        _saveStatus.value = ScoreSaveStatus()
        engine.returnToTitle()
        pushSnapshotAndAudio()
    }

    fun pauseIfPlaying() {
        val current = engine.snapshot()
        if (current.phase == GamePhase.PLAYING) {
            engine.pauseGame()
            persistCurrentState()
            pushSnapshotAndAudio()
        } else if (supportsMediaNotification && current.phase == GamePhase.READY && _homeMusicPreview.value) {
            // Keep background/lock-screen music playback running on phones and tablets when the screen turns off or locks.
            audioEngine.setKeepAwakeInBackground(true)
            audioEngine.setMusicPlaying(true)
            syncMusicNotification()
        } else {
            if (current.phase == GamePhase.PAUSED ||
                current.phase == GamePhase.STAGE_CLEAR ||
                current.phase == GamePhase.MILESTONE_SCORE
            ) {
                persistCurrentState()
            }
            audioEngine.setKeepAwakeInBackground(false)
            audioEngine.setMusicPlaying(false)
        }
    }

    fun onAppResumed() {
        val current = engine.snapshot()
        val keepHomePlaying = current.phase == GamePhase.READY && _homeMusicPreview.value
        audioEngine.setKeepAwakeInBackground(supportsMediaNotification && keepHomePlaying)
        audioEngine.setMusicPlaying(current.phase == GamePhase.PLAYING || keepHomePlaying)
        if (supportsMediaNotification && _homeMusicSessionActive.value && current.phase == GamePhase.READY) {
            syncMusicNotification()
        }
    }

    fun toggleHomeMusicPreview() {
        val next = !_homeMusicPreview.value
        _homeMusicPreview.value = next
        if (next && supportsMediaNotification) {
            _homeMusicSessionActive.value = true
        }
        if (next && !_settings.value.musicEnabled) {
            audioEngine.setPreferences(true, _settings.value.sfxEnabled)
            viewModelScope.launch {
                preferences.setMusicEnabled(true)
            }
        }
        val isReady = engine.snapshot().phase == GamePhase.READY
        if (isReady) {
            audioEngine.setKeepAwakeInBackground(supportsMediaNotification && next)
            audioEngine.setMusicPlaying(next)
            if (supportsMediaNotification) {
                syncMusicNotification()
            }
        }
    }

    private fun stopHomeMusicSession() {
        _homeMusicPreview.value = false
        _homeMusicSessionActive.value = false
        audioEngine.setKeepAwakeInBackground(false)
        if (supportsMediaNotification) {
            MusicPlaybackController.stop(customMusicStore.context)
        }
    }

    private fun syncMusicNotification(notifyService: Boolean = true) {
        if (!supportsMediaNotification) return
        val context = customMusicStore.context
        if (!_homeMusicSessionActive.value || engine.snapshot().phase != GamePhase.READY) {
            MusicPlaybackController.stop(context)
            return
        }
        val currentSettings = _settings.value
        val currentList = _playlist.value
        val idx = _currentTrackIndex.value
        val useCustom = currentSettings.useCustomPlaylist && currentList.isNotEmpty()
        val title = if (useCustom && idx in currentList.indices) {
            currentList[idx].displayName
        } else {
            context.getString(R.string.notif_music_default_title)
        }
        val subtitle = context.getString(R.string.app_name)
        val hasPrevNext = useCustom && configuredTrackIds.size > 1
        val state = MusicNotificationState(
            active = true,
            isPlaying = _homeMusicPreview.value,
            title = title,
            subtitle = subtitle,
            hasPrevNext = hasPrevNext,
            showPlayMode = useCustom,
            playMode = currentSettings.playMode,
        )
        if (notifyService) {
            MusicPlaybackController.startOrUpdate(context = context, state = state)
        } else {
            MusicPlaybackController.updateStateOnly(state)
        }
    }

    fun openLeaderboard() {
        pauseIfPlaying()
        _showLeaderboard.value = true
    }

    fun closeLeaderboard() {
        _showLeaderboard.value = false
    }

    fun clearLeaderboard() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun toggleMusic() {
        val next = !_settings.value.musicEnabled
        if (!next) {
            stopHomeMusicSession()
        }
        audioEngine.setPreferences(next, _settings.value.sfxEnabled)
        viewModelScope.launch {
            preferences.setMusicEnabled(next)
        }
    }

    fun toggleSfx() {
        val next = !_settings.value.sfxEnabled
        audioEngine.setPreferences(_settings.value.musicEnabled, next)
        viewModelScope.launch {
            preferences.setSfxEnabled(next)
        }
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _settings.update { it.copy(musicVolume = clamped) }
        audioEngine.setVolumes(clamped, _settings.value.sfxVolume)
        viewModelScope.launch {
            preferences.setMusicVolume(clamped)
        }
    }

    fun setSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _settings.update { it.copy(sfxVolume = clamped) }
        audioEngine.setVolumes(_settings.value.musicVolume, clamped)
        viewModelScope.launch {
            preferences.setSfxVolume(clamped)
        }
    }

    fun adjustMusicVolume(delta: Float) {
        val stepped = (((_settings.value.musicVolume + delta) * 20f).toInt() / 20f).coerceIn(0f, 1f)
        setMusicVolume(stepped)
    }

    fun adjustSfxVolume(delta: Float) {
        val stepped = (((_settings.value.sfxVolume + delta) * 20f).toInt() / 20f).coerceIn(0f, 1f)
        setSfxVolume(stepped)
    }

    fun setAppLanguageTag(tag: String) {
        _settings.update { it.copy(appLanguageTag = tag) }
        viewModelScope.launch {
            preferences.setAppLanguageTag(tag)
        }
    }

    fun moveLeft() {
        if (engine.moveLeft()) {
            _snapshot.value = engine.snapshot()
        }
    }

    fun moveRight() {
        if (engine.moveRight()) {
            _snapshot.value = engine.snapshot()
        }
    }

    fun softDrop() {
        if (engine.softDrop()) {
            _snapshot.value = engine.snapshot()
        }
    }

    fun hardDrop() {
        if (engine.hardDrop()) {
            pushSnapshotAndAudio()
        }
    }

    fun rotate() {
        if (engine.rotateClockwise()) {
            _snapshot.value = engine.snapshot()
        }
    }

    fun hold() {
        if (engine.holdCurrentPiece()) {
            pushSnapshotAndAudio()
        }
    }

    private fun handleGameEvent(event: GameEvent) {
        audioEngine.playEvent(event)
        when (event) {
            GameEvent.StateChanged -> {
                persistCurrentState()
            }
            is GameEvent.StageClear -> {
                val nextUnlocked = (event.clearedLevel + 1).coerceIn(1, MAX_LEVEL)
                viewModelScope.launch {
                    preferences.saveBestStats(engine.snapshot().score, nextUnlocked)
                }
                persistCurrentState()
            }
            is GameEvent.MilestoneReached -> {
                viewModelScope.launch {
                    preferences.saveBestStats(engine.snapshot().score, engine.snapshot().level)
                }
                persistCurrentState()
            }
            is GameEvent.LevelUp -> {
                viewModelScope.launch {
                    preferences.saveBestStats(engine.snapshot().score, event.level)
                }
            }
            GameEvent.GameOver, GameEvent.Victory -> {
                val snap = engine.snapshot()
                val sessionPlayer = activeSessionPlayerName
                viewModelScope.launch {
                    preferences.saveBestStats(snap.score, snap.level)
                    val updated = saveStore.clearForPlayerAndMode(sessionPlayer, snap.gameMode)
                    _savedGamesBySlot.value = updated
                }
                if (!lastSubmittedGame) {
                    lastSubmittedGame = true
                    saveCompletedRun(snap, sessionPlayer)
                }
            }
            else -> Unit
        }
    }

    private fun persistCurrentState() {
        val state = engine.exportSaveState() ?: return
        val slot = saveStore.slotKey(activeSessionPlayerName, state.gameMode)
        _savedGamesBySlot.update { current -> current + (slot to state) }
        viewModelScope.launch {
            val updated = saveStore.saveForPlayerAndMode(activeSessionPlayerName, state)
            _savedGamesBySlot.value = updated
        }
    }

    private fun saveCompletedRun(snap: GameSnapshot, playerName: String) {
        _saveStatus.update { ScoreSaveStatus(isSaving = true) }
        viewModelScope.launch {
            val result = repository.submitRun(
                rawDisplayName = playerName,
                score = snap.score,
                level = snap.level,
                lines = snap.lines,
                maxCombo = snap.maxCombo,
                gameMode = snap.gameMode,
                targetLines = snap.stageTargetLines,
                bonusMode = snap.bonusMode,
            )
            result.fold(
                onSuccess = { isNewBest ->
                    _saveStatus.value = ScoreSaveStatus(
                        isSaving = false,
                        isNewRecord = isNewBest,
                        savedOk = true,
                    )
                },
                onFailure = {
                    _saveStatus.value = ScoreSaveStatus(
                        isSaving = false,
                        isNewRecord = false,
                        savedOk = false,
                    )
                },
            )
        }
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val isPlaying = _snapshot.value.phase == GamePhase.PLAYING
                delay(if (isPlaying) 16L else 80L)
                val nowNs = System.nanoTime()
                val deltaMs = ((nowNs - lastNs) / 1_000_000L).coerceIn(1L, 100L)
                lastNs = nowNs

                if (engine.tick(deltaMs)) {
                    pushSnapshotAndAudio()
                }
            }
        }
    }

    private fun pushSnapshotAndAudio() {
        val snap = engine.snapshot()
        _snapshot.value = snap
        audioEngine.updateGameState(snap.level, snap.isDanger)
        audioEngine.setMusicPlaying(
            snap.phase == GamePhase.PLAYING ||
                (snap.phase == GamePhase.READY && _homeMusicPreview.value),
        )
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        if (supportsMediaNotification) {
            MusicPlaybackController.clearCallbacks(musicPlaybackCallbacks)
            MusicPlaybackController.stop(customMusicStore.context)
        }
        audioEngine.release()
    }
}
