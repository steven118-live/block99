package com.example.game

import kotlin.math.max
import kotlin.random.Random

/**
 * Pure Kotlin classic Tetris engine supporting:
 * - Stage Clear Mode (unified user-selected target lines per stage: 100 / 200 / 300 / custom)
 * - Single Stage Mode (fixed level endurance challenge)
 * - Optional Bonus Mode (4-line clear = x5 lines, uninterrupted combo streak total lines = x2)
 * - Full state export & restore for reliable mid-game save/resume
 * - 7-bag randomizer, SRS wall kicks, hold piece, ghost piece, particles, and 99 levels.
 */
class TetrisEngine(
    private val onEvent: (GameEvent) -> Unit = {},
) {
    private val board: Array<IntArray> = Array(BOARD_HEIGHT) { IntArray(BOARD_WIDTH) }
    private val bag = ArrayDeque<Tetromino>()
    private val nextQueue = ArrayDeque<Tetromino>()
    private val rng = Random(System.currentTimeMillis())

    private var phase: GamePhase = GamePhase.READY
    private var gameMode: GameMode = GameMode.STAGE
    private var stageTargetLines: Int = 100
    private var singleSpeedUpEnabled: Boolean = true
    private var singleSpeedStepLines: Int = 100
    private var bonusMode: Boolean = false
    private var milestonePopupEnabled: Boolean = true

    private var activePiece: ActivePiece? = null
    private var holdPiece: Tetromino? = null
    private var canHold: Boolean = true

    private var score: Long = 0L
    private var bestScore: Long = 0L
    private var level: Int = 1
    private var lines: Int = 0
    private var linesInCurrentLevel: Int = 0
    private var combo: Int = 0
    private var maxCombo: Int = 0
    private var streakBaseLines: Int = 0
    private var streakAwardedLines: Int = 0
    private var pendingLineDelta: Int = 0
    private var lastMilestoneThousand: Int = 0
    private var activeMilestoneLines: Int = 0
    private var backToBack: Boolean = false

    private var dropAccumulatorMs: Long = 0L
    private var lockTimerMs: Long = 0L
    private var lockMoveResets: Int = 0

    private var clearingRows: List<Int> = emptyList()
    private var clearTimerMs: Long = 0L
    private val clearDurationMs = 240L

    private val particles = mutableListOf<Particle>()
    private val floatingTexts = mutableListOf<FloatingText>()
    private var nextTextId = 1L
    private var dropTrailAlpha = 0f
    private var levelUpPulse = 0f
    private var screenShake = 0f
    private var sparkleTimerMs = 0L

    init {
        refillQueue()
        seedAmbientDemo()
    }

    fun setBestScore(best: Long) {
        if (best > bestScore) bestScore = best
    }

    fun setMilestonePopupEnabled(enabled: Boolean) {
        milestonePopupEnabled = enabled
    }

    fun startNewGame(
        mode: GameMode = GameMode.STAGE,
        startLevel: Int = 1,
        targetLinesPerStage: Int = 100,
        bonusModeEnabled: Boolean = false,
        milestonePopup: Boolean = true,
        singleSpeedUp: Boolean = true,
        singleSpeedStep: Int = 100,
    ) {
        for (r in 0 until BOARD_HEIGHT) {
            board[r].fill(0)
        }
        bag.clear()
        nextQueue.clear()
        particles.clear()
        floatingTexts.clear()
        refillQueue()

        gameMode = mode
        stageTargetLines = targetLinesPerStage.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        singleSpeedUpEnabled = singleSpeedUp
        singleSpeedStepLines = singleSpeedStep.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        bonusMode = bonusModeEnabled
        milestonePopupEnabled = milestonePopup
        phase = GamePhase.PLAYING
        holdPiece = null
        canHold = true
        score = 0L
        level = startLevel.coerceIn(1, MAX_LEVEL)
        lines = 0
        linesInCurrentLevel = 0
        combo = 0
        maxCombo = 0
        streakBaseLines = 0
        streakAwardedLines = 0
        pendingLineDelta = 0
        lastMilestoneThousand = 0
        activeMilestoneLines = 0
        backToBack = false
        clearingRows = emptyList()
        clearTimerMs = 0L
        dropAccumulatorMs = 0L
        lockTimerMs = 0L
        lockMoveResets = 0
        dropTrailAlpha = 0.85f
        levelUpPulse = 0f
        screenShake = 0f

        spawnNextPiece()
        onEvent(GameEvent.StateChanged)
    }

    fun advanceToNextStage() {
        if (phase != GamePhase.STAGE_CLEAR) return
        for (r in 0 until BOARD_HEIGHT) {
            board[r].fill(0)
        }
        particles.clear()
        floatingTexts.clear()
        clearingRows = emptyList()
        clearTimerMs = 0L
        holdPiece = null
        canHold = true
        combo = 0
        streakBaseLines = 0
        streakAwardedLines = 0
        pendingLineDelta = 0
        backToBack = false

        level = (level + 1).coerceAtMost(MAX_LEVEL)
        linesInCurrentLevel = 0
        levelUpPulse = 1f
        phase = GamePhase.PLAYING

        spawnNextPiece()
        floatingTexts.add(
            FloatingText(
                id = nextTextId++,
                text = "LV $level!",
                subText = LevelCurve.tierLabel(LevelCurve.musicTier(level)),
                x = BOARD_WIDTH / 2f,
                y = BOARD_HEIGHT * 0.35f,
                life = 1f,
                colorId = 5,
                scale = 1.45f,
            ),
        )
        onEvent(GameEvent.LevelUp(level))
        onEvent(GameEvent.StateChanged)
    }

    fun continueFromMilestone() {
        if (phase != GamePhase.MILESTONE_SCORE) return
        activeMilestoneLines = 0
        phase = GamePhase.PLAYING
        spawnNextPiece()
        onEvent(GameEvent.StateChanged)
    }

    fun exportSaveState(): SavedGameState? {
        if (phase != GamePhase.PLAYING &&
            phase != GamePhase.PAUSED &&
            phase != GamePhase.STAGE_CLEAR &&
            phase != GamePhase.MILESTONE_SCORE
        ) {
            return null
        }
        val boardCopy = Array(BOARD_HEIGHT) { r -> board[r].copyOf() }
        return SavedGameState(
            gameMode = gameMode,
            stageTargetLines = stageTargetLines,
            singleSpeedUpEnabled = singleSpeedUpEnabled,
            singleSpeedStepLines = singleSpeedStepLines,
            bonusMode = bonusMode,
            level = level,
            score = score,
            lines = lines,
            linesInCurrentLevel = linesInCurrentLevel,
            combo = combo,
            maxCombo = maxCombo,
            streakBaseLines = streakBaseLines,
            streakAwardedLines = streakAwardedLines,
            lastMilestoneThousand = lastMilestoneThousand,
            backToBack = backToBack,
            board = boardCopy,
            activePiece = activePiece,
            holdPiece = holdPiece,
            canHold = canHold,
            nextQueue = nextQueue.toList(),
            bag = bag.toList(),
            savedAtMillis = System.currentTimeMillis(),
        )
    }

    fun restoreFromSave(save: SavedGameState) {
        for (r in 0 until BOARD_HEIGHT) {
            val srcRow = save.board.getOrNull(r)
            if (srcRow != null && srcRow.size == BOARD_WIDTH) {
                srcRow.copyInto(board[r])
            } else {
                board[r].fill(0)
            }
        }
        bag.clear()
        bag.addAll(save.bag)
        nextQueue.clear()
        nextQueue.addAll(save.nextQueue)
        refillQueue()

        particles.clear()
        floatingTexts.clear()
        clearingRows = emptyList()
        clearTimerMs = 0L

        gameMode = save.gameMode
        stageTargetLines = save.stageTargetLines.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        singleSpeedUpEnabled = save.singleSpeedUpEnabled
        singleSpeedStepLines = save.singleSpeedStepLines.coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        bonusMode = save.bonusMode
        level = save.level.coerceIn(1, MAX_LEVEL)
        score = save.score.coerceIn(0L, 99_999_999L)
        if (score > bestScore) bestScore = score
        lines = save.lines.coerceAtLeast(0)
        linesInCurrentLevel = save.linesInCurrentLevel.coerceAtLeast(0)
        combo = save.combo.coerceAtLeast(0)
        maxCombo = save.maxCombo.coerceAtLeast(0)
        streakBaseLines = save.streakBaseLines.coerceAtLeast(0)
        streakAwardedLines = save.streakAwardedLines.coerceAtLeast(0)
        lastMilestoneThousand = save.lastMilestoneThousand.coerceAtLeast(lines / 1000)
        activeMilestoneLines = 0
        pendingLineDelta = 0
        backToBack = save.backToBack
        holdPiece = save.holdPiece
        canHold = save.canHold
        dropAccumulatorMs = 0L
        lockTimerMs = 0L
        lockMoveResets = 0
        dropTrailAlpha = 0.72f
        levelUpPulse = 0f
        screenShake = 0f

        val savedPiece = save.activePiece
        if (savedPiece != null && isValidPosition(savedPiece)) {
            activePiece = savedPiece
        } else {
            spawnNextPiece()
        }

        // If player saved right after clearing a stage, show STAGE_CLEAR (or advance immediately if popup is off)
        phase = if (gameMode == GameMode.STAGE && linesInCurrentLevel >= stageTargetLines) {
            when {
                level >= MAX_LEVEL -> GamePhase.VICTORY
                milestonePopupEnabled -> GamePhase.STAGE_CLEAR
                else -> {
                    advanceToNextStageImmediate()
                    GamePhase.PLAYING
                }
            }
        } else {
            GamePhase.PLAYING
        }
    }

    fun pauseGame() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
        }
    }

    fun resumeGame() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun togglePause() {
        when (phase) {
            GamePhase.PLAYING -> phase = GamePhase.PAUSED
            GamePhase.PAUSED -> phase = GamePhase.PLAYING
            else -> Unit
        }
    }

    fun returnToTitle() {
        for (r in 0 until BOARD_HEIGHT) {
            board[r].fill(0)
        }
        particles.clear()
        floatingTexts.clear()
        clearingRows = emptyList()
        clearTimerMs = 0L
        phase = GamePhase.READY
        seedAmbientDemo()
    }

    fun moveLeft(): Boolean = tryMove(-1, 0, isPlayerAction = true)

    fun moveRight(): Boolean = tryMove(1, 0, isPlayerAction = true)

    fun softDrop(): Boolean {
        if (phase != GamePhase.PLAYING || clearingRows.isNotEmpty()) return false
        val moved = tryMove(0, 1, isPlayerAction = false)
        if (moved) {
            addScore(1L)
            dropAccumulatorMs = 0L
            dropTrailAlpha = 0.9f
            onEvent(GameEvent.SoftDrop)
        }
        return moved
    }

    fun hardDrop(): Boolean {
        if (phase != GamePhase.PLAYING || clearingRows.isNotEmpty()) return false
        val piece = activePiece ?: return false
        val targetY = computeGhostY(piece)
        val distance = (targetY - piece.y).coerceAtLeast(0)
        if (distance > 0) {
            addScore(distance * 2L)
        }
        activePiece = piece.copy(y = targetY)
        spawnDropTrailBurst(piece, targetY)
        dropTrailAlpha = 1f
        screenShake = max(screenShake, if (distance >= 4) 0.45f else 0.25f)
        onEvent(GameEvent.HardDrop)
        lockCurrentPiece()
        return true
    }

    fun rotateClockwise(): Boolean {
        if (phase != GamePhase.PLAYING || clearingRows.isNotEmpty()) return false
        val piece = activePiece ?: return false
        val nextRot = (piece.rotation + 1) % 4
        val kicks = SrsWallKicks.kicksFor(piece.type, piece.rotation)
        for (kick in kicks) {
            val candidate = piece.copy(
                x = piece.x + kick.x,
                y = piece.y + kick.y,
                rotation = nextRot,
            )
            if (isValidPosition(candidate)) {
                activePiece = candidate
                resetLockDelayIfGrounded()
                onEvent(GameEvent.Rotate)
                return true
            }
        }
        return false
    }

    fun holdCurrentPiece(): Boolean {
        if (phase != GamePhase.PLAYING || clearingRows.isNotEmpty() || !canHold) return false
        val current = activePiece ?: return false
        val previousHold = holdPiece
        holdPiece = current.type
        canHold = false
        lockTimerMs = 0L
        lockMoveResets = 0
        dropAccumulatorMs = 0L
        if (previousHold == null) {
            spawnNextPiece()
        } else {
            val spawned = ActivePiece(previousHold, previousHold.spawnX, previousHold.spawnY, 0)
            if (!isValidPosition(spawned)) {
                triggerGameOver()
                return false
            }
            activePiece = spawned
        }
        onEvent(GameEvent.Hold)
        onEvent(GameEvent.StateChanged)
        return true
    }

    fun tick(deltaMs: Long): Boolean {
        val dt = deltaMs.coerceIn(0L, 100L)
        val dtSec = dt / 1000f

        var changed = updateEffects(dtSec)

        if (phase != GamePhase.PLAYING) return changed

        if (clearingRows.isNotEmpty()) {
            clearTimerMs += dt
            changed = true
            if (clearTimerMs >= clearDurationMs) {
                finalizeLineClear()
                clearTimerMs = 0L
                if (phase == GamePhase.PLAYING) {
                    spawnNextPiece()
                }
                onEvent(GameEvent.StateChanged)
            }
            return changed
        }

        val piece = activePiece ?: return changed
        sparkleTimerMs += dt
        if (sparkleTimerMs >= 110L) {
            sparkleTimerMs = 0L
            val before = particles.size
            spawnTrailSparkle(piece)
            if (particles.size != before) changed = true
        }

        val dropInterval = LevelCurve.dropIntervalMs(level)
        dropAccumulatorMs += dt

        while (dropAccumulatorMs >= dropInterval && clearingRows.isEmpty() && phase == GamePhase.PLAYING) {
            dropAccumulatorMs -= dropInterval
            val moved = tryMove(0, 1, isPlayerAction = false)
            if (moved) {
                changed = true
            } else {
                dropAccumulatorMs = 0L
                break
            }
        }

        val current = activePiece ?: return changed
        if (isGrounded(current)) {
            lockTimerMs += dt
            if (lockTimerMs >= LevelCurve.lockDelayMs(level)) {
                lockCurrentPiece()
                changed = true
            }
        } else {
            lockTimerMs = 0L
        }
        return changed
    }

    fun snapshot(): GameSnapshot {
        val boardCopy = Array(BOARD_HEIGHT) { r -> board[r].copyOf() }
        val piece = activePiece
        val ghostY = if (piece != null) computeGhostY(piece) else 0
        val danger = computeDangerState()
        val tier = LevelCurve.musicTier(level)
        val bpm = LevelCurve.musicBpm(level, danger)

        return GameSnapshot(
            phase = phase,
            gameMode = gameMode,
            stageTargetLines = stageTargetLines,
            singleSpeedUpEnabled = singleSpeedUpEnabled,
            singleSpeedStepLines = singleSpeedStepLines,
            bonusMode = bonusMode,
            board = boardCopy,
            activePiece = piece,
            ghostY = ghostY,
            nextQueue = nextQueue.take(4),
            holdPiece = holdPiece,
            canHold = canHold,
            score = score,
            bestScore = bestScore,
            level = level,
            lines = lines,
            linesForNextLevel = when {
                gameMode == GameMode.STAGE -> stageTargetLines
                singleSpeedUpEnabled -> singleSpeedStepLines
                else -> 0
            },
            linesInCurrentLevel = linesInCurrentLevel,
            combo = combo,
            maxCombo = maxCombo,
            streakBaseLines = streakBaseLines,
            streakAwardedLines = streakAwardedLines,
            milestoneLines = activeMilestoneLines,
            clearingRows = clearingRows,
            clearFlashProgress = if (clearingRows.isNotEmpty()) {
                (clearTimerMs.toFloat() / clearDurationMs).coerceIn(0f, 1f)
            } else {
                0f
            },
            isDanger = danger,
            musicTier = tier,
            musicBpm = bpm,
            particles = particles.toList(),
            floatingTexts = floatingTexts.toList(),
            dropTrailAlpha = dropTrailAlpha,
            levelUpPulse = levelUpPulse,
            screenShake = screenShake,
        )
    }

    private fun tryMove(dx: Int, dy: Int, isPlayerAction: Boolean): Boolean {
        if (phase != GamePhase.PLAYING || clearingRows.isNotEmpty()) return false
        val piece = activePiece ?: return false
        val candidate = piece.copy(x = piece.x + dx, y = piece.y + dy)
        if (!isValidPosition(candidate)) return false
        activePiece = candidate
        if (isPlayerAction) {
            resetLockDelayIfGrounded()
            onEvent(GameEvent.Move)
        }
        return true
    }

    private fun resetLockDelayIfGrounded() {
        val piece = activePiece ?: return
        if (isGrounded(piece) && lockMoveResets < 12) {
            lockTimerMs = 0L
            lockMoveResets++
        }
    }

    private fun isGrounded(piece: ActivePiece): Boolean =
        !isValidPosition(piece.copy(y = piece.y + 1))

    private fun computeGhostY(piece: ActivePiece): Int {
        var gy = piece.y
        while (isValidPosition(piece.copy(y = gy + 1))) {
            gy++
        }
        return gy
    }

    private fun isValidPosition(piece: ActivePiece): Boolean {
        for (cell in piece.cells()) {
            if (cell.x < 0 || cell.x >= BOARD_WIDTH || cell.y >= BOARD_HEIGHT) return false
            if (cell.y >= 0 && board[cell.y][cell.x] != 0) return false
        }
        return true
    }

    private fun lockCurrentPiece() {
        val piece = activePiece ?: return
        var overflowed = false
        for (cell in piece.cells()) {
            if (cell.y < 0) {
                overflowed = true
            } else if (cell.y in 0 until BOARD_HEIGHT && cell.x in 0 until BOARD_WIDTH) {
                board[cell.y][cell.x] = piece.type.colorId
                spawnLockSpark(cell.x, cell.y, piece.type.colorId)
            }
        }
        activePiece = null
        lockTimerMs = 0L
        lockMoveResets = 0
        canHold = true

        if (overflowed) {
            triggerGameOver()
            return
        }

        val fullRows = (0 until BOARD_HEIGHT).filter { r ->
            board[r].all { it != 0 }
        }

        if (fullRows.isNotEmpty()) {
            clearingRows = fullRows
            clearTimerMs = 0L
            combo++
            if (combo > maxCombo) maxCombo = combo
            val fullRowSet = fullRows.toSet()
            val isPerfectClear = (0 until BOARD_HEIGHT).all { r ->
                r in fullRowSet || board[r].all { it == 0 }
            }
            val perfectClearBonus = if (bonusMode && isPerfectClear) 30 else 0
            pendingLineDelta = computeBonusLineDelta(fullRows.size) + perfectClearBonus
            spawnLineClearParticles(fullRows)
            awardLineClearScore(fullRows.size, pendingLineDelta, perfectClearBonus > 0)
            screenShake = max(
                screenShake,
                if (perfectClearBonus > 0) 0.72f else 0.25f + fullRows.size * 0.16f,
            )
            onEvent(GameEvent.LineClear(fullRows.size, combo))
        } else {
            combo = 0
            streakBaseLines = 0
            streakAwardedLines = 0
            pendingLineDelta = 0
            onEvent(GameEvent.Lock)
            spawnNextPiece()
            onEvent(GameEvent.StateChanged)
        }
    }

    /**
     * Computes how many lines to credit for this clear.
     * In Bonus Mode:
     * - Clearing 4 lines at once counts as 4 * 5 = 20 base lines.
     * - When clearing continuously (combo >= 2), the cumulative uninterrupted streak total is doubled (x2),
     *   applied incrementally so lines are credited immediately toward stage clear.
     * - A Perfect Clear (entire board empty after clearing) adds a flat +30 lines directly.
     */
    private fun computeBonusLineDelta(clearedCount: Int): Int {
        if (!bonusMode) {
            return clearedCount
        }
        val singleClearBase = if (clearedCount == 4) clearedCount * 5 else clearedCount
        streakBaseLines += singleClearBase
        val streakTargetTotal = if (combo >= 2) streakBaseLines * 2 else streakBaseLines
        val delta = (streakTargetTotal - streakAwardedLines).coerceAtLeast(singleClearBase)
        streakAwardedLines = streakTargetTotal
        return delta
    }

    private fun awardLineClearScore(count: Int, creditedLines: Int, bonusPerfectClear: Boolean) {
        val isTetris = count == 4
        val base = when (count) {
            1 -> 100L
            2 -> 300L
            3 -> 500L
            4 -> 800L
            else -> 0L
        }
        val b2bMultiplier = if (isTetris && backToBack) 1.5 else 1.0
        backToBack = isTetris
        val comboBonus = if (combo > 1) (combo - 1) * 50L * level else 0L
        val total = ((base * level * b2bMultiplier).toLong()) + comboBonus
        addScore(total)

        val midY = clearingRows.average().toFloat()
        val label = when {
            bonusPerfectClear && count == 4 -> "ALL CLEAR +30! ×5"
            bonusPerfectClear -> "ALL CLEAR +30L!"
            bonusMode && count == 4 && combo >= 2 -> "TETRIS×5  ×2!"
            bonusMode && count == 4 -> "TETRIS 4×5!"
            bonusMode && combo >= 2 -> "COMBO ×2!"
            count == 4 -> if (b2bMultiplier > 1.0) "BACK-TO-BACK!" else "TETRIS!"
            count == 3 -> "TRIPLE!"
            count == 2 -> "DOUBLE!"
            else -> "+$total"
        }
        val sub = when {
            bonusPerfectClear && combo >= 2 -> "+${creditedLines}L (${streakBaseLines}×2 +30)"
            bonusPerfectClear -> "+${creditedLines}L (+$total)"
            bonusMode && combo >= 2 -> "+${creditedLines}L (${streakBaseLines}×2=${streakAwardedLines})"
            bonusMode && count == 4 -> "+${creditedLines}L (+$total)"
            count >= 2 && combo > 1 -> "+$total  x$combo"
            count >= 2 -> "+$total"
            combo > 1 -> "COMBO x$combo"
            else -> ""
        }
        val colorId = when {
            bonusPerfectClear -> 2
            bonusMode && (count == 4 || combo >= 2) -> 5
            count == 4 -> 2
            count == 3 -> 5
            count == 2 -> 3
            else -> 1
        }
        floatingTexts.add(
            FloatingText(
                id = nextTextId++,
                text = label,
                subText = sub,
                x = BOARD_WIDTH / 2f,
                y = midY,
                life = 1f,
                colorId = colorId,
                scale = if (bonusPerfectClear) 1.4f else if (count == 4 || (bonusMode && combo >= 2)) 1.3f else 1.05f,
            ),
        )
    }

    private fun finalizeLineClear() {
        val rowsToRemove = clearingRows.toSet()
        if (rowsToRemove.isEmpty()) return

        var writeRow = BOARD_HEIGHT - 1
        for (readRow in BOARD_HEIGHT - 1 downTo 0) {
            if (readRow !in rowsToRemove) {
                if (writeRow != readRow) {
                    board[readRow].copyInto(board[writeRow])
                }
                writeRow--
            }
        }
        while (writeRow >= 0) {
            board[writeRow].fill(0)
            writeRow--
        }

        val creditedLines = if (pendingLineDelta > 0) pendingLineDelta else rowsToRemove.size
        pendingLineDelta = 0
        clearingRows = emptyList()
        lines += creditedLines
        linesInCurrentLevel += creditedLines

        val newThousand = lines / 1000
        val crossedThousand = newThousand > lastMilestoneThousand
        if (crossedThousand) {
            lastMilestoneThousand = newThousand
        }

        val reachedStageClear = gameMode == GameMode.STAGE && linesInCurrentLevel >= stageTargetLines
        if (reachedStageClear) {
            if (level >= MAX_LEVEL) {
                addScore(99000L)
                phase = GamePhase.VICTORY
                onEvent(GameEvent.Victory)
            } else if (milestonePopupEnabled) {
                addScore(1000L * level)
                levelUpPulse = 1f
                phase = GamePhase.STAGE_CLEAR
                onEvent(GameEvent.StageClear(level))
            } else {
                addScore(1000L * level)
                advanceToNextStageImmediate()
            }
        } else {
            // In SINGLE_STAGE speed-up mode, escalate level every singleSpeedStepLines without clearing/pausing
            if (gameMode == GameMode.SINGLE_STAGE && singleSpeedUpEnabled && level < MAX_LEVEL) {
                var leveledUp = false
                while (linesInCurrentLevel >= singleSpeedStepLines && level < MAX_LEVEL) {
                    linesInCurrentLevel -= singleSpeedStepLines
                    level = (level + 1).coerceAtMost(MAX_LEVEL)
                    leveledUp = true
                }
                if (leveledUp) {
                    levelUpPulse = 1f
                    floatingTexts.add(
                        FloatingText(
                            id = nextTextId++,
                            text = "SPEED LV $level!",
                            subText = LevelCurve.tierLabel(LevelCurve.musicTier(level)),
                            x = BOARD_WIDTH / 2f,
                            y = BOARD_HEIGHT * 0.35f,
                            life = 1f,
                            colorId = 5,
                            scale = 1.35f,
                        ),
                    )
                    onEvent(GameEvent.LevelUp(level))
                }
            }
            if (crossedThousand && milestonePopupEnabled) {
                activeMilestoneLines = newThousand * 1000
                levelUpPulse = 1f
                phase = GamePhase.MILESTONE_SCORE
                onEvent(GameEvent.MilestoneReached(activeMilestoneLines))
            }
        }
    }

    private fun advanceToNextStageImmediate() {
        for (r in 0 until BOARD_HEIGHT) {
            board[r].fill(0)
        }
        particles.clear()
        clearingRows = emptyList()
        clearTimerMs = 0L
        holdPiece = null
        canHold = true
        combo = 0
        streakBaseLines = 0
        streakAwardedLines = 0
        pendingLineDelta = 0
        backToBack = false
        level = (level + 1).coerceAtMost(MAX_LEVEL)
        linesInCurrentLevel = 0
        levelUpPulse = 1f
        phase = GamePhase.PLAYING
        floatingTexts.add(
            FloatingText(
                id = nextTextId++,
                text = "LV $level!",
                subText = LevelCurve.tierLabel(LevelCurve.musicTier(level)),
                x = BOARD_WIDTH / 2f,
                y = BOARD_HEIGHT * 0.35f,
                life = 1f,
                colorId = 5,
                scale = 1.45f,
            ),
        )
        onEvent(GameEvent.LevelUp(level))
    }

    private fun spawnNextPiece() {
        refillQueue()
        val next = nextQueue.removeFirst()
        val spawned = ActivePiece(next, next.spawnX, next.spawnY, 0)
        if (!isValidPosition(spawned)) {
            activePiece = spawned
            triggerGameOver()
        } else {
            activePiece = spawned
            dropAccumulatorMs = 0L
            lockTimerMs = 0L
            lockMoveResets = 0
            dropTrailAlpha = 0.72f
        }
    }

    private fun refillQueue() {
        while (nextQueue.size < 6) {
            if (bag.isEmpty()) {
                val shuffled = Tetromino.entries.shuffled(rng)
                bag.addAll(shuffled)
            }
            nextQueue.addLast(bag.removeFirst())
        }
    }

    private fun triggerGameOver() {
        phase = GamePhase.GAME_OVER
        screenShake = 0.65f
        onEvent(GameEvent.GameOver)
    }

    private fun addScore(points: Long) {
        score = (score + points).coerceAtMost(99_999_999L)
        if (score > bestScore) bestScore = score
    }

    private fun computeDangerState(): Boolean {
        if (phase != GamePhase.PLAYING) return false
        for (r in 0..4) {
            if (board[r].any { it != 0 }) return true
        }
        return false
    }

    private fun updateEffects(dtSec: Float): Boolean {
        var changed = false
        if (dropTrailAlpha > 0f) {
            val next = (dropTrailAlpha - dtSec * 0.5f).coerceAtLeast(0.42f)
            if (next != dropTrailAlpha) {
                dropTrailAlpha = next
                changed = true
            }
        }
        if (levelUpPulse > 0f) {
            val next = (levelUpPulse - dtSec * 1.15f).coerceAtLeast(0f)
            if (next != levelUpPulse) {
                levelUpPulse = next
                changed = true
            }
        }
        if (screenShake > 0f) {
            val next = (screenShake - dtSec * 2.8f).coerceAtLeast(0f)
            if (next != screenShake) {
                screenShake = next
                changed = true
            }
        }

        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            changed = true
            val p = pIter.next()
            val nextLife = p.life - dtSec * (if (p.isSparkle) 1.7f else 2.2f)
            if (nextLife <= 0f) {
                pIter.remove()
            } else {
                pIter.set(
                    p.copy(
                        x = p.x + p.vx * dtSec,
                        y = p.y + p.vy * dtSec,
                        vy = if (p.isSparkle) p.vy - 0.8f * dtSec else p.vy + 9.5f * dtSec,
                        life = nextLife,
                    ),
                )
            }
        }

        val tIter = floatingTexts.listIterator()
        while (tIter.hasNext()) {
            changed = true
            val ft = tIter.next()
            val nextLife = ft.life - dtSec * 0.95f
            if (nextLife <= 0f) {
                tIter.remove()
            } else {
                tIter.set(
                    ft.copy(
                        y = ft.y - dtSec * 1.8f,
                        life = nextLife,
                    ),
                )
            }
        }
        return changed
    }

    private fun spawnTrailSparkle(piece: ActivePiece) {
        if (particles.size > 90) return
        val cells = piece.cells()
        if (cells.isEmpty()) return
        val minX = cells.minOf { it.x }.toFloat()
        val maxX = cells.maxOf { it.x }.toFloat() + 1f
        val minY = cells.minOf { it.y }.toFloat()
        if (minY <= 0.5f) return
        val sx = minX + rng.nextFloat() * (maxX - minX)
        val sy = minY - rng.nextFloat() * 1.8f
        particles.add(
            Particle(
                x = sx,
                y = sy,
                vx = (rng.nextFloat() - 0.5f) * 0.5f,
                vy = -0.6f - rng.nextFloat() * 1.1f,
                life = 0.7f + rng.nextFloat() * 0.3f,
                colorId = if (rng.nextBoolean()) 4 else 5,
                size = 2.5f + rng.nextFloat() * 3.5f,
                isSparkle = true,
            ),
        )
    }

    private fun spawnDropTrailBurst(piece: ActivePiece, targetY: Int) {
        val cells = piece.type.cells(piece.rotation)
        val steps = (targetY - piece.y).coerceAtLeast(1)
        val burstCount = (steps * 2).coerceAtMost(24)
        for (i in 0 until burstCount) {
            if (particles.size > 110) break
            val cell = cells[i % cells.size]
            val rx = piece.x + cell.x + rng.nextFloat()
            val ry = piece.y + cell.y + rng.nextFloat() * steps
            particles.add(
                Particle(
                    x = rx,
                    y = ry,
                    vx = (rng.nextFloat() - 0.5f) * 2.2f,
                    vy = -1.2f - rng.nextFloat() * 2.5f,
                    life = 0.55f + rng.nextFloat() * 0.35f,
                    colorId = piece.type.colorId,
                    size = 3f + rng.nextFloat() * 4f,
                    isSparkle = true,
                ),
            )
        }
    }

    private fun spawnLockSpark(cx: Int, cy: Int, colorId: Int) {
        if (particles.size > 100) return
        particles.add(
            Particle(
                x = cx + 0.5f,
                y = cy + 0.5f,
                vx = (rng.nextFloat() - 0.5f) * 2.6f,
                vy = -1.8f - rng.nextFloat() * 1.5f,
                life = 0.45f,
                colorId = colorId,
                size = 3f + rng.nextFloat() * 2f,
            ),
        )
    }

    private fun spawnLineClearParticles(rows: List<Int>) {
        for (row in rows) {
            val rowColors = board[row].copyOf()
            for (col in 0 until BOARD_WIDTH) {
                if (particles.size > 130) return
                val colorId = rowColors[col].takeIf { it != 0 } ?: 2
                val count = if (rows.size >= 4) 3 else 2
                repeat(count) {
                    particles.add(
                        Particle(
                            x = col + rng.nextFloat(),
                            y = row + rng.nextFloat(),
                            vx = (rng.nextFloat() - 0.5f) * 7.5f,
                            vy = -3.0f - rng.nextFloat() * 5.0f,
                            life = 0.75f + rng.nextFloat() * 0.35f,
                            colorId = colorId,
                            size = 3.5f + rng.nextFloat() * 4.5f,
                        ),
                    )
                }
            }
        }
    }

    private fun seedAmbientDemo() {
        val sampleRows = listOf(
            intArrayOf(2, 7, 7, 7, 0, 0, 3, 3, 8, 1),
            intArrayOf(2, 2, 6, 7, 0, 0, 3, 8, 8, 1),
            intArrayOf(2, 6, 6, 6, 0, 0, 3, 8, 4, 4),
            intArrayOf(5, 5, 5, 0, 0, 0, 0, 2, 2, 4),
            intArrayOf(3, 3, 3, 0, 0, 0, 0, 0, 2, 2),
            intArrayOf(3, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        )
        sampleRows.forEachIndexed { idx, data ->
            val targetRow = BOARD_HEIGHT - 1 - idx
            data.copyInto(board[targetRow])
        }
        activePiece = ActivePiece(Tetromino.O, x = 4, y = 10, rotation = 0)
        dropTrailAlpha = 1f
        level = 1
        score = 14680L
    }
}
