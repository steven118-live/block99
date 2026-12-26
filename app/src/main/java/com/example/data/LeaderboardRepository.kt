package com.example.data

import com.example.game.GameMode
import kotlinx.coroutines.flow.Flow

class LeaderboardRepository(
    private val scoreDao: ScoreDao,
) {
    fun observeTopScores(): Flow<List<LeaderboardEntry>> = scoreDao.observeTopScores()

    suspend fun submitRun(
        rawDisplayName: String?,
        score: Long,
        level: Int,
        lines: Int,
        maxCombo: Int,
        gameMode: GameMode,
        targetLines: Int,
        bonusMode: Boolean = false,
    ): Result<Boolean> = runCatching {
        val safeName = sanitizeDisplayName(rawDisplayName)
        val safeScore = score.coerceIn(0L, 99_999_999L)
        val safeLevel = level.coerceIn(1, 99)
        val safeLines = lines.coerceIn(0, 99_999)
        val safeCombo = maxCombo.coerceIn(0, 999)

        val prevBest = scoreDao.getBestScore() ?: 0L
        if (safeScore > 0L) {
            scoreDao.insertScore(
                LeaderboardEntry(
                    displayName = safeName,
                    score = safeScore,
                    level = safeLevel,
                    lines = safeLines,
                    maxCombo = safeCombo,
                    mode = gameMode.name,
                    targetLines = if (gameMode == GameMode.STAGE) targetLines else 0,
                    bonusMode = bonusMode,
                ),
            )
        }
        safeScore > prevBest && safeScore > 0L
    }

    suspend fun clearAll() {
        scoreDao.clearAll()
    }

    private fun sanitizeDisplayName(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        return when {
            cleaned.isEmpty() -> "方塊玩家"
            cleaned.length > 20 -> cleaned.take(20)
            else -> cleaned
        }
    }
}
