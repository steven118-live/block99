package com.example.data

import com.example.game.GameMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

class LeaderboardRepository(
    private val scoreDao: ScoreDao,
) {
    /**
     * Keeps only the highest-score record for each (mode, player nickname) pair.
     * Existing rows are already sorted by score DESC, level DESC, createdAtMillis DESC.
     */
    fun observeTopScores(): Flow<List<LeaderboardEntry>> =
        scoreDao.observeTopScores().map { entries ->
            val seen = HashSet<String>()
            val deduped = ArrayList<LeaderboardEntry>(minOf(entries.size, 50))
            for (entry in entries) {
                val key = "${entry.mode}::${entry.displayName.trim().lowercase(Locale.ROOT)}"
                if (seen.add(key)) {
                    deduped.add(entry)
                    if (deduped.size >= 50) break
                }
            }
            deduped
        }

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
            val existing = scoreDao.getEntriesForPlayerAndMode(gameMode.name, safeName)
            val topExisting = existing.firstOrNull()
            val shouldReplace = topExisting == null ||
                safeScore > topExisting.score ||
                (safeScore == topExisting.score && safeLevel >= topExisting.level)

            if (shouldReplace) {
                if (existing.isNotEmpty()) {
                    scoreDao.deleteByIds(existing.map { it.id })
                }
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
            } else if (existing.size > 1) {
                // Clean up any legacy duplicate lower scores for this (mode, player)
                scoreDao.deleteByIds(existing.drop(1).map { it.id })
            }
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
