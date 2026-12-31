package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.GameMode
import com.example.game.MAX_STAGE_TARGET_LINES
import com.example.game.MIN_STAGE_TARGET_LINES
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.gamePrefsDataStore by preferencesDataStore(name = "neon_blocks_99_prefs")
const val MAX_PLAYER_ROSTER_SIZE = 20

enum class PlaylistPlayMode {
    ORDER,
    REPEAT_ONE,
    SHUFFLE;

    fun next(): PlaylistPlayMode = when (this) {
        ORDER -> REPEAT_ONE
        REPEAT_ONE -> SHUFFLE
        SHUFFLE -> ORDER
    }
}

data class LocalGameSettings(
    val playerName: String = "方塊玩家",
    val playerRoster: List<String> = emptyList(),
    val bestScore: Long = 0L,
    val highestLevel: Int = 1,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.85f,
    val sfxVolume: Float = 0.85f,
    val lastGameMode: GameMode = GameMode.STAGE,
    val lastStageTargetLines: Int = 100,
    val singleSpeedUpEnabled: Boolean = true,
    val singleSpeedStepLines: Int = 100,
    val bonusModeEnabled: Boolean = false,
    val milestonePopupEnabled: Boolean = true,
    val customMusicName: String = "",
    val useCustomPlaylist: Boolean = false,
    val repeatSingleTrack: Boolean = false,
    val playMode: PlaylistPlayMode = PlaylistPlayMode.ORDER,
    val appLanguageTag: String = "",
    val keyBindings: GameKeyBindings = GameKeyBindings.defaults(),
)

class GamePreferences(private val context: Context) {
    private val keyPlayerName = stringPreferencesKey("player_name")
    private val keyPlayerRoster = stringPreferencesKey("player_roster_json")
    private val keyBestScore = longPreferencesKey("best_score")
    private val keyHighestLevel = intPreferencesKey("highest_level")
    private val keyMusicEnabled = booleanPreferencesKey("music_enabled")
    private val keySfxEnabled = booleanPreferencesKey("sfx_enabled")
    private val keyMusicVolume = floatPreferencesKey("music_volume")
    private val keySfxVolume = floatPreferencesKey("sfx_volume")
    private val keyLastGameMode = stringPreferencesKey("last_game_mode")
    private val keyLastStageTargetLines = intPreferencesKey("last_stage_target_lines")
    private val keySingleSpeedUpEnabled = booleanPreferencesKey("single_speed_up_enabled")
    private val keySingleSpeedStepLines = intPreferencesKey("single_speed_step_lines")
    private val keyBonusModeEnabled = booleanPreferencesKey("bonus_mode_enabled")
    private val keyMilestonePopupEnabled = booleanPreferencesKey("milestone_popup_enabled")
    private val keyCustomMusicName = stringPreferencesKey("custom_music_name")
    private val keyUseCustomPlaylist = booleanPreferencesKey("use_custom_playlist")
    private val keyRepeatSingleTrack = booleanPreferencesKey("repeat_single_track")
    private val keyPlaylistPlayMode = stringPreferencesKey("playlist_play_mode")
    private val keyAppLanguageTag = stringPreferencesKey("app_language_tag")
    private val keyCustomKeyBindings = stringPreferencesKey("custom_key_bindings")

    val settings: Flow<LocalGameSettings> = context.gamePrefsDataStore.data.map { prefs ->
        val rawMode = prefs[keyLastGameMode]
        val currentName = prefs[keyPlayerName]?.takeIf { it.isNotBlank() } ?: "方塊玩家"
        val parsedRoster = decodeRoster(prefs[keyPlayerRoster])
        val effectiveRoster = if (parsedRoster.isNotEmpty()) {
            parsedRoster
        } else {
            listOf(currentName)
        }
        LocalGameSettings(
            playerName = currentName,
            playerRoster = effectiveRoster,
            bestScore = (prefs[keyBestScore] ?: 0L).coerceAtLeast(0L),
            highestLevel = (prefs[keyHighestLevel] ?: 1).coerceIn(1, 99),
            musicEnabled = prefs[keyMusicEnabled] ?: true,
            sfxEnabled = prefs[keySfxEnabled] ?: true,
            musicVolume = (prefs[keyMusicVolume] ?: 0.85f).coerceIn(0f, 1f),
            sfxVolume = (prefs[keySfxVolume] ?: 0.85f).coerceIn(0f, 1f),
            lastGameMode = GameMode.entries.firstOrNull { it.name == rawMode } ?: GameMode.STAGE,
            lastStageTargetLines = (prefs[keyLastStageTargetLines] ?: 100)
                .coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES),
            singleSpeedUpEnabled = prefs[keySingleSpeedUpEnabled] ?: true,
            singleSpeedStepLines = (prefs[keySingleSpeedStepLines] ?: 100)
                .coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES),
            bonusModeEnabled = prefs[keyBonusModeEnabled] ?: false,
            milestonePopupEnabled = prefs[keyMilestonePopupEnabled] ?: true,
            customMusicName = prefs[keyCustomMusicName].orEmpty(),
            useCustomPlaylist = prefs[keyUseCustomPlaylist] ?: false,
            repeatSingleTrack = (prefs[keyPlaylistPlayMode]?.let { raw ->
                PlaylistPlayMode.entries.firstOrNull { it.name == raw }
            } ?: if (prefs[keyRepeatSingleTrack] == true) PlaylistPlayMode.REPEAT_ONE else PlaylistPlayMode.ORDER) == PlaylistPlayMode.REPEAT_ONE,
            playMode = prefs[keyPlaylistPlayMode]?.let { raw ->
                PlaylistPlayMode.entries.firstOrNull { it.name == raw }
            } ?: if (prefs[keyRepeatSingleTrack] == true) PlaylistPlayMode.REPEAT_ONE else PlaylistPlayMode.ORDER,
            appLanguageTag = prefs[keyAppLanguageTag].orEmpty(),
            keyBindings = GameKeyBindings.decodeJson(prefs[keyCustomKeyBindings]),
        )
    }

    suspend fun saveBestStats(score: Long, level: Int) {
        context.gamePrefsDataStore.edit { prefs ->
            val currentBest = prefs[keyBestScore] ?: 0L
            if (score > currentBest) prefs[keyBestScore] = score
            val currentLv = prefs[keyHighestLevel] ?: 1
            if (level > currentLv) prefs[keyHighestLevel] = level.coerceIn(1, 99)
        }
    }

    suspend fun setPlayerName(name: String) {
        val cleaned = name.trim().take(20).ifEmpty { "方塊玩家" }
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyPlayerName] = cleaned
        }
    }

    suspend fun setPlayerRoster(roster: List<String>) {
        val cleaned = roster
            .map { it.trim().take(20) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_PLAYER_ROSTER_SIZE)
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyPlayerRoster] = encodeRoster(cleaned)
        }
    }

    suspend fun setGameModeConfig(mode: GameMode, targetLines: Int, bonusMode: Boolean) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyLastGameMode] = mode.name
            prefs[keyLastStageTargetLines] = targetLines.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
            prefs[keyBonusModeEnabled] = bonusMode
        }
    }

    suspend fun setMilestonePopupEnabled(enabled: Boolean) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyMilestonePopupEnabled] = enabled
        }
    }

    suspend fun setSingleSpeedConfig(speedUpEnabled: Boolean, stepLines: Int) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keySingleSpeedUpEnabled] = speedUpEnabled
            prefs[keySingleSpeedStepLines] = stepLines.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyMusicEnabled] = enabled
        }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keySfxEnabled] = enabled
        }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyMusicVolume] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun setSfxVolume(volume: Float) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keySfxVolume] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun setCustomMusicName(name: String) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyCustomMusicName] = name.trim().take(80)
        }
    }

    suspend fun setUseCustomPlaylist(enabled: Boolean) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyUseCustomPlaylist] = enabled
        }
    }

    suspend fun setRepeatSingleTrack(enabled: Boolean) {
        setPlaylistPlayMode(if (enabled) PlaylistPlayMode.REPEAT_ONE else PlaylistPlayMode.ORDER)
    }

    suspend fun setPlaylistPlayMode(mode: PlaylistPlayMode) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyPlaylistPlayMode] = mode.name
            prefs[keyRepeatSingleTrack] = (mode == PlaylistPlayMode.REPEAT_ONE)
        }
    }

    suspend fun setAppLanguageTag(tag: String) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyAppLanguageTag] = tag.trim()
        }
    }

    suspend fun setKeyBindings(bindings: GameKeyBindings) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyCustomKeyBindings] = bindings.encodeJson()
        }
    }

    suspend fun resetKeyBindings() {
        context.gamePrefsDataStore.edit { prefs ->
            prefs.remove(keyCustomKeyBindings)
        }
    }

    /**
     * Resets all configurable settings back to defaults while preserving bestScore,
     * the user's MP3 playlist entries, saved player roster list, and custom key bindings.
     */
    suspend fun resetToDefaults() {
        context.gamePrefsDataStore.edit { prefs ->
            val currentRoster = decodeRoster(prefs[keyPlayerRoster])
            prefs[keyPlayerName] = currentRoster.firstOrNull() ?: "方塊玩家"
            prefs[keyMusicEnabled] = true
            prefs[keySfxEnabled] = true
            prefs[keyMusicVolume] = 0.85f
            prefs[keySfxVolume] = 0.85f
            prefs[keyLastGameMode] = GameMode.STAGE.name
            prefs[keyLastStageTargetLines] = 100
            prefs[keySingleSpeedUpEnabled] = true
            prefs[keySingleSpeedStepLines] = 100
            prefs[keyBonusModeEnabled] = false
            prefs[keyMilestonePopupEnabled] = true
            prefs[keyHighestLevel] = 1
            prefs[keyUseCustomPlaylist] = false
            prefs[keyAppLanguageTag] = ""
        }
    }

    private fun encodeRoster(names: List<String>): String {
        val arr = JSONArray()
        names.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeRoster(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim().take(20)
                if (item.isNotEmpty() && item !in result) {
                    result.add(item)
                }
            }
            result.take(MAX_PLAYER_ROSTER_SIZE)
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
