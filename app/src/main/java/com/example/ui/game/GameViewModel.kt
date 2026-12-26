package com.example.ui.game

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.DynamicAudioEngine
import com.example.data.CustomMusicStore
import com.example.data.GamePreferences
import com.example.data.GameSaveStore
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.LocalGameSettings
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
    val message: String,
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

    private val _bonusModeEnabled = MutableStateFlow(false)
    val bonusModeEnabled: StateFlow<Boolean> = _bonusModeEnabled.asStateFlow()

    private val _selectedStartLevel = MutableStateFlow(1)
    val selectedStartLevel: StateFlow<Int> = _selectedStartLevel.asStateFlow()

    private val _savedGame = MutableStateFlow<SavedGameState?>(null)
    val savedGame: StateFlow<SavedGameState?> = _savedGame.asStateFlow()

    private val _showLeaderboard = MutableStateFlow(false)
    val showLeaderboard: StateFlow<Boolean> = _showLeaderboard.asStateFlow()

    private val _saveStatus = MutableStateFlow(ScoreSaveStatus())
    val saveStatus: StateFlow<ScoreSaveStatus> = _saveStatus.asStateFlow()

    private val _customMusicNotice = MutableStateFlow<CustomMusicNotice?>(null)
    val customMusicNotice: StateFlow<CustomMusicNotice?> = _customMusicNotice.asStateFlow()

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeTopScores()
            .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error("無法讀取本機排行榜。"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    private var gameLoopJob: Job? = null
    private var lastSubmittedGame = false
    private var initializedModeFromPrefs = false

    init {
        audioEngine.start()

        viewModelScope.launch {
            _savedGame.value = saveStore.load()
        }

        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { customMusicStore.getFileIfExists() }
            if (file != null) {
                val ok = withContext(Dispatchers.IO) { audioEngine.setCustomMusicFile(file) }
                if (!ok) {
                    customMusicStore.clear()
                    preferences.setCustomMusicName("")
                }
            }
        }

        viewModelScope.launch {
            preferences.settings.collect { local ->
                _settings.value = local
                engine.setBestScore(local.bestScore)
                audioEngine.setPreferences(local.musicEnabled, local.sfxEnabled)
                if (!initializedModeFromPrefs) {
                    initializedModeFromPrefs = true
                    _selectedMode.value = local.lastGameMode
                    _selectedStageTarget.value = local.lastStageTargetLines
                    _bonusModeEnabled.value = local.bonusModeEnabled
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

    fun selectStartLevel(level: Int) {
        _selectedStartLevel.value = level.coerceIn(1, MAX_LEVEL)
    }

    fun startNewGame() {
        lastSubmittedGame = false
        _saveStatus.value = ScoreSaveStatus()
        val mode = _selectedMode.value
        val target = _selectedStageTarget.value.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        val bonus = _bonusModeEnabled.value
        val level = _selectedStartLevel.value.coerceIn(1, MAX_LEVEL)

        viewModelScope.launch {
            preferences.setGameModeConfig(mode, target, bonus)
            saveStore.clear()
        }
        engine.startNewGame(
            mode = mode,
            startLevel = level,
            targetLinesPerStage = target,
            bonusModeEnabled = bonus,
        )
        audioEngine.restartMusicFromBeginning()
        _savedGame.value = engine.exportSaveState()
        pushSnapshotAndAudio()
    }

    /**
     * Clears any interrupted saved game and resets all settings back to default values.
     */
    fun resetAllProgressAndSettings() {
        lastSubmittedGame = false
        _saveStatus.value = ScoreSaveStatus()
        _savedGame.value = null
        _selectedMode.value = GameMode.STAGE
        _selectedStageTarget.value = 100
        _bonusModeEnabled.value = false
        _selectedStartLevel.value = 1
        _customMusicNotice.value = null
        audioEngine.setPreferences(musicOn = true, sfxOn = true)
        viewModelScope.launch {
            withContext(Dispatchers.IO) { audioEngine.setCustomMusicFile(null) }
            customMusicStore.clear()
            saveStore.clear()
            preferences.resetToDefaults()
        }
    }

    fun importCustomMusic(uri: Uri) {
        viewModelScope.launch {
            _customMusicNotice.value = CustomMusicNotice("正在載入 MP3…", isError = false)
            val result = customMusicStore.importFromUri(uri)
            result.fold(
                onSuccess = { info ->
                    val ok = withContext(Dispatchers.IO) {
                        audioEngine.setCustomMusicFile(info.file)
                    }
                    if (ok) {
                        preferences.setCustomMusicName(info.displayName)
                        _customMusicNotice.value = CustomMusicNotice("已套用：${info.displayName}", isError = false)
                    } else {
                        customMusicStore.clear()
                        preferences.setCustomMusicName("")
                        _customMusicNotice.value = CustomMusicNotice("無法播放此檔案，已維持內建動態配樂", isError = true)
                    }
                },
                onFailure = { err ->
                    _customMusicNotice.value = CustomMusicNotice(
                        err.message ?: "匯入 MP3 失敗",
                        isError = true,
                    )
                },
            )
        }
    }

    fun clearCustomMusic() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { audioEngine.setCustomMusicFile(null) }
            customMusicStore.clear()
            preferences.setCustomMusicName("")
            _customMusicNotice.value = CustomMusicNotice("已恢復內建動態配樂", isError = false)
        }
    }

    fun resumeSavedGame() {
        val save = _savedGame.value ?: return
        lastSubmittedGame = false
        _saveStatus.value = ScoreSaveStatus()
        _selectedMode.value = save.gameMode
        _selectedStageTarget.value = save.stageTargetLines
        _bonusModeEnabled.value = save.bonusMode
        engine.restoreFromSave(save)
        pushSnapshotAndAudio()
    }

    fun continueToNextStage() {
        engine.advanceToNextStage()
        persistCurrentState()
        pushSnapshotAndAudio()
    }

    fun updatePlayerName(name: String) {
        viewModelScope.launch {
            preferences.setPlayerName(name)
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
        } else {
            if (current.phase == GamePhase.PAUSED || current.phase == GamePhase.STAGE_CLEAR) {
                persistCurrentState()
            }
            audioEngine.setMusicPlaying(false)
        }
    }

    fun onAppResumed() {
        val current = engine.snapshot()
        audioEngine.setMusicPlaying(current.phase == GamePhase.PLAYING)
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
            is GameEvent.LevelUp -> {
                viewModelScope.launch {
                    preferences.saveBestStats(engine.snapshot().score, event.level)
                }
            }
            GameEvent.GameOver, GameEvent.Victory -> {
                val snap = engine.snapshot()
                viewModelScope.launch {
                    preferences.saveBestStats(snap.score, snap.level)
                    saveStore.clear()
                }
                _savedGame.value = null
                if (!lastSubmittedGame) {
                    lastSubmittedGame = true
                    saveCompletedRun(snap)
                }
            }
            else -> Unit
        }
    }

    private fun persistCurrentState() {
        val state = engine.exportSaveState() ?: return
        _savedGame.value = state
        viewModelScope.launch {
            saveStore.save(state)
        }
    }

    private fun saveCompletedRun(snap: GameSnapshot) {
        _saveStatus.update { ScoreSaveStatus(isSaving = true) }
        viewModelScope.launch {
            val result = repository.submitRun(
                rawDisplayName = _settings.value.playerName,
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
                delay(16L)
                val nowNs = System.nanoTime()
                val deltaMs = ((nowNs - lastNs) / 1_000_000L).coerceIn(1L, 64L)
                lastNs = nowNs

                engine.tick(deltaMs)
                pushSnapshotAndAudio()
            }
        }
    }

    private fun pushSnapshotAndAudio() {
        val snap = engine.snapshot()
        _snapshot.value = snap
        audioEngine.updateGameState(snap.level, snap.isDanger)
        audioEngine.setMusicPlaying(snap.phase == GamePhase.PLAYING)
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        audioEngine.release()
    }
}
