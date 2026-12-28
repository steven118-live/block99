package com.example.game

import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class GameMode(val label: String) {
    STAGE("過關模式"),
    SINGLE_STAGE("單一關卡"),
}

val STAGE_LINE_PRESETS = listOf(100, 200, 300)

enum class GamePhase {
    READY,
    PLAYING,
    PAUSED,
    STAGE_CLEAR,
    MILESTONE_SCORE,
    GAME_OVER,
    VICTORY,
}

data class ActivePiece(
    val type: Tetromino,
    val x: Int,
    val y: Int,
    val rotation: Int = 0,
) {
    fun cells(): List<GridPoint> = type.cells(rotation).map { GridPoint(x + it.x, y + it.y) }
}

data class Particle(
    val x: Float,      // board coordinate (0..10)
    val y: Float,      // board coordinate (0..20)
    val vx: Float,
    val vy: Float,
    val life: Float,   // 0..1 remaining
    val colorId: Int,
    val size: Float,
    val isSparkle: Boolean = false,
)

data class FloatingText(
    val id: Long,
    val text: String,
    val subText: String = "",
    val x: Float,
    val y: Float,
    val life: Float,   // 0..1 remaining
    val colorId: Int,
    val scale: Float = 1f,
)

data class SavedGameState(
    val gameMode: GameMode,
    val stageTargetLines: Int,
    val singleSpeedUpEnabled: Boolean = true,
    val singleSpeedStepLines: Int = 100,
    val bonusMode: Boolean = false,
    val level: Int,
    val score: Long,
    val lines: Int,
    val linesInCurrentLevel: Int,
    val combo: Int,
    val maxCombo: Int,
    val streakBaseLines: Int = 0,
    val streakAwardedLines: Int = 0,
    val lastMilestoneThousand: Int = 0,
    val backToBack: Boolean,
    val board: Array<IntArray>,
    val activePiece: ActivePiece?,
    val holdPiece: Tetromino?,
    val canHold: Boolean,
    val nextQueue: List<Tetromino>,
    val bag: List<Tetromino>,
    val savedAtMillis: Long = System.currentTimeMillis(),
) {
    override fun equals(other: Any?): Boolean = false
    override fun hashCode(): Int = savedAtMillis.hashCode() * 31 + score.hashCode()
}

sealed interface GameEvent {
    data object Move : GameEvent
    data object Rotate : GameEvent
    data object SoftDrop : GameEvent
    data object HardDrop : GameEvent
    data object Hold : GameEvent
    data object Lock : GameEvent
    data class LineClear(val count: Int, val combo: Int) : GameEvent
    data class LevelUp(val level: Int) : GameEvent
    data class StageClear(val clearedLevel: Int) : GameEvent
    data class MilestoneReached(val linesMilestone: Int) : GameEvent
    data object StateChanged : GameEvent
    data object GameOver : GameEvent
    data object Victory : GameEvent
}

data class GameSnapshot(
    val phase: GamePhase = GamePhase.READY,
    val gameMode: GameMode = GameMode.STAGE,
    val stageTargetLines: Int = 100,
    val singleSpeedUpEnabled: Boolean = true,
    val singleSpeedStepLines: Int = 100,
    val bonusMode: Boolean = false,
    val board: Array<IntArray> = Array(BOARD_HEIGHT) { IntArray(BOARD_WIDTH) },
    val activePiece: ActivePiece? = null,
    val ghostY: Int = 0,
    val nextQueue: List<Tetromino> = emptyList(),
    val holdPiece: Tetromino? = null,
    val canHold: Boolean = true,
    val score: Long = 0L,
    val bestScore: Long = 0L,
    val level: Int = 1,
    val lines: Int = 0,
    val linesForNextLevel: Int = 100,
    val linesInCurrentLevel: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val streakBaseLines: Int = 0,
    val streakAwardedLines: Int = 0,
    val milestoneLines: Int = 0,
    val clearingRows: List<Int> = emptyList(),
    val clearFlashProgress: Float = 0f,
    val isDanger: Boolean = false,
    val musicTier: Int = 1,
    val musicBpm: Int = 112,
    val particles: List<Particle> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val dropTrailAlpha: Float = 0f,
    val levelUpPulse: Float = 0f,
    val screenShake: Float = 0f,
) {
    override fun equals(other: Any?): Boolean = false
    override fun hashCode(): Int = score.hashCode() * 31 + level * 17 + lines
}

const val BOARD_WIDTH = 10
const val BOARD_HEIGHT = 20
const val MAX_LEVEL = 99
const val MIN_STAGE_TARGET_LINES = 1
const val MAX_STAGE_TARGET_LINES = 99999

/**
 * 99-level gravity and music escalation curve:
 * - Gravity smoothly accelerates from 860ms (Level 1) down to 48ms (Level 99).
 * - Music intensity tiers escalate across 6 stages (LV 1..99).
 * - Tempo climbs smoothly from 112 BPM (calm) to 188 BPM (adrenaline overdrive).
 */
object LevelCurve {
    fun dropIntervalMs(level: Int): Long {
        val clamped = level.coerceIn(1, MAX_LEVEL)
        val t = (clamped - 1) / (MAX_LEVEL - 1).toDouble()
        val ms = 860.0 * (0.056).pow(t.pow(0.88))
        return ms.roundToInt().coerceIn(48, 860).toLong()
    }

    fun lockDelayMs(level: Int): Long {
        val clamped = level.coerceIn(1, MAX_LEVEL)
        val t = (clamped - 1) / (MAX_LEVEL - 1).toDouble()
        return (500.0 - 210.0 * t).roundToLong().coerceIn(290L, 500L)
    }

    fun musicTier(level: Int): Int = when (level.coerceIn(1, MAX_LEVEL)) {
        in 1..14 -> 1
        in 15..29 -> 2
        in 30..49 -> 3
        in 50..69 -> 4
        in 70..84 -> 5
        else -> 6
    }

    fun musicBpm(level: Int, isDanger: Boolean): Int {
        val clamped = level.coerceIn(1, MAX_LEVEL)
        val base = 112 + ((clamped - 1) * 76) / (MAX_LEVEL - 1)
        return (if (isDanger) base + 8 else base).coerceIn(112, 196)
    }

    fun tierLabel(tier: Int): String = when (tier) {
        1 -> "CHILL"
        2 -> "PULSE"
        3 -> "DRIVE"
        4 -> "SURGE"
        5 -> "HYPER"
        else -> "APEX"
    }
}
