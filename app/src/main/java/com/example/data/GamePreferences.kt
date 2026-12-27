package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.GameMode
import com.example.game.MAX_STAGE_TARGET_LINES
import com.example.game.MIN_STAGE_TARGET_LINES
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gamePrefsDataStore by preferencesDataStore(name = "neon_blocks_99_prefs")

data class LocalGameSettings(
    val playerName: String = "方塊玩家",
    val bestScore: Long = 0L,
    val highestLevel: Int = 1,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val lastGameMode: GameMode = GameMode.STAGE,
    val lastStageTargetLines: Int = 100,
    val bonusModeEnabled: Boolean = false,
    val customMusicName: String = "",
    val useCustomPlaylist: Boolean = false,
    val appLanguageTag: String = "",
)

class GamePreferences(private val context: Context) {
    private val keyPlayerName = stringPreferencesKey("player_name")
    private val keyBestScore = longPreferencesKey("best_score")
    private val keyHighestLevel = intPreferencesKey("highest_level")
    private val keyMusicEnabled = booleanPreferencesKey("music_enabled")
    private val keySfxEnabled = booleanPreferencesKey("sfx_enabled")
    private val keyLastGameMode = stringPreferencesKey("last_game_mode")
    private val keyLastStageTargetLines = intPreferencesKey("last_stage_target_lines")
    private val keyBonusModeEnabled = booleanPreferencesKey("bonus_mode_enabled")
    private val keyCustomMusicName = stringPreferencesKey("custom_music_name")
    private val keyUseCustomPlaylist = booleanPreferencesKey("use_custom_playlist")
    private val keyAppLanguageTag = stringPreferencesKey("app_language_tag")

    val settings: Flow<LocalGameSettings> = context.gamePrefsDataStore.data.map { prefs ->
        val rawMode = prefs[keyLastGameMode]
        LocalGameSettings(
            playerName = prefs[keyPlayerName]?.takeIf { it.isNotBlank() } ?: "方塊玩家",
            bestScore = (prefs[keyBestScore] ?: 0L).coerceAtLeast(0L),
            highestLevel = (prefs[keyHighestLevel] ?: 1).coerceIn(1, 99),
            musicEnabled = prefs[keyMusicEnabled] ?: true,
            sfxEnabled = prefs[keySfxEnabled] ?: true,
            lastGameMode = GameMode.entries.firstOrNull { it.name == rawMode } ?: GameMode.STAGE,
            lastStageTargetLines = (prefs[keyLastStageTargetLines] ?: 100)
                .coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES),
            bonusModeEnabled = prefs[keyBonusModeEnabled] ?: false,
            customMusicName = prefs[keyCustomMusicName].orEmpty(),
            useCustomPlaylist = prefs[keyUseCustomPlaylist] ?: false,
            appLanguageTag = prefs[keyAppLanguageTag].orEmpty(),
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

    suspend fun setGameModeConfig(mode: GameMode, targetLines: Int, bonusMode: Boolean) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyLastGameMode] = mode.name
            prefs[keyLastStageTargetLines] = targetLines.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
            prefs[keyBonusModeEnabled] = bonusMode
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

    suspend fun setAppLanguageTag(tag: String) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyAppLanguageTag] = tag.trim()
        }
    }

    /**
     * Resets all configurable settings back to defaults while preserving bestScore
     * and the user's MP3 playlist entries (only switches music mode back to default synth).
     */
    suspend fun resetToDefaults() {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[keyPlayerName] = "方塊玩家"
            prefs[keyMusicEnabled] = true
            prefs[keySfxEnabled] = true
            prefs[keyLastGameMode] = GameMode.STAGE.name
            prefs[keyLastStageTargetLines] = 100
            prefs[keyBonusModeEnabled] = false
            prefs[keyHighestLevel] = 1
            prefs[keyUseCustomPlaylist] = false
            prefs[keyAppLanguageTag] = ""
        }
    }
}
