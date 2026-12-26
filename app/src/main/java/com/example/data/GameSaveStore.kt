package com.example.data

import android.content.Context
import com.example.game.ActivePiece
import com.example.game.BOARD_HEIGHT
import com.example.game.BOARD_WIDTH
import com.example.game.GameMode
import com.example.game.MAX_LEVEL
import com.example.game.MAX_STAGE_TARGET_LINES
import com.example.game.MIN_STAGE_TARGET_LINES
import com.example.game.SavedGameState
import com.example.game.Tetromino
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Atomic JSON file persistence for mid-game save/resume across both STAGE and SINGLE_STAGE modes.
 */
class GameSaveStore(context: Context) {
    private val saveFile = File(context.applicationContext.filesDir, "saved_game_v1.json")
    private val tempFile = File(context.applicationContext.filesDir, "saved_game_v1.json.tmp")
    private val lock = Any()

    suspend fun save(state: SavedGameState) = withContext(Dispatchers.IO) {
        val json = encode(state)
        synchronized(lock) {
            try {
                tempFile.writeText(json, Charsets.UTF_8)
                if (saveFile.exists()) saveFile.delete()
                if (!tempFile.renameTo(saveFile)) {
                    saveFile.writeText(json, Charsets.UTF_8)
                    tempFile.delete()
                }
            } catch (_: Throwable) {
                tempFile.delete()
            }
        }
    }

    suspend fun load(): SavedGameState? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (!saveFile.exists()) return@withContext null
            try {
                val raw = saveFile.readText(Charsets.UTF_8)
                decode(raw)
            } catch (_: Throwable) {
                null
            }
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        synchronized(lock) {
            saveFile.delete()
            tempFile.delete()
        }
    }

    private fun encode(state: SavedGameState): String {
        val root = JSONObject()
        root.put("gameMode", state.gameMode.name)
        root.put("stageTargetLines", state.stageTargetLines)
        root.put("bonusMode", state.bonusMode)
        root.put("level", state.level)
        root.put("score", state.score)
        root.put("lines", state.lines)
        root.put("linesInCurrentLevel", state.linesInCurrentLevel)
        root.put("combo", state.combo)
        root.put("maxCombo", state.maxCombo)
        root.put("streakBaseLines", state.streakBaseLines)
        root.put("streakAwardedLines", state.streakAwardedLines)
        root.put("backToBack", state.backToBack)
        root.put("canHold", state.canHold)
        root.put("savedAtMillis", state.savedAtMillis)

        state.holdPiece?.let { root.put("holdPiece", it.name) }

        state.activePiece?.let { p ->
            val pObj = JSONObject()
            pObj.put("type", p.type.name)
            pObj.put("x", p.x)
            pObj.put("y", p.y)
            pObj.put("rotation", p.rotation)
            root.put("activePiece", pObj)
        }

        val boardArr = JSONArray()
        for (r in 0 until BOARD_HEIGHT) {
            for (c in 0 until BOARD_WIDTH) {
                boardArr.put(state.board[r][c])
            }
        }
        root.put("board", boardArr)

        val nextArr = JSONArray()
        state.nextQueue.forEach { nextArr.put(it.name) }
        root.put("nextQueue", nextArr)

        val bagArr = JSONArray()
        state.bag.forEach { bagArr.put(it.name) }
        root.put("bag", bagArr)

        return root.toString()
    }

    private fun decode(raw: String): SavedGameState {
        val root = JSONObject(raw)
        val mode = parseMode(root.optString("gameMode"))
        val target = root.optInt("stageTargetLines", 100)
            .coerceIn(MIN_STAGE_TARGET_LINES, MAX_STAGE_TARGET_LINES)
        val bonusMode = root.optBoolean("bonusMode", false)
        val level = root.optInt("level", 1).coerceIn(1, MAX_LEVEL)
        val score = root.optLong("score", 0L).coerceIn(0L, 99_999_999L)
        val lines = root.optInt("lines", 0).coerceAtLeast(0)
        val linesInCurrent = root.optInt("linesInCurrentLevel", 0).coerceAtLeast(0)
        val combo = root.optInt("combo", 0).coerceAtLeast(0)
        val maxCombo = root.optInt("maxCombo", 0).coerceAtLeast(0)
        val streakBaseLines = root.optInt("streakBaseLines", 0).coerceAtLeast(0)
        val streakAwardedLines = root.optInt("streakAwardedLines", 0).coerceAtLeast(0)
        val backToBack = root.optBoolean("backToBack", false)
        val canHold = root.optBoolean("canHold", true)
        val savedAtMillis = root.optLong("savedAtMillis", System.currentTimeMillis())

        val holdPiece = if (root.has("holdPiece")) parseTetromino(root.optString("holdPiece")) else null

        val activePiece = root.optJSONObject("activePiece")?.let { pObj ->
            val type = parseTetromino(pObj.optString("type")) ?: return@let null
            ActivePiece(
                type = type,
                x = pObj.optInt("x", type.spawnX),
                y = pObj.optInt("y", type.spawnY),
                rotation = pObj.optInt("rotation", 0).mod(4),
            )
        }

        val board = Array(BOARD_HEIGHT) { IntArray(BOARD_WIDTH) }
        val boardArr = root.optJSONArray("board")
        if (boardArr != null && boardArr.length() == BOARD_WIDTH * BOARD_HEIGHT) {
            var idx = 0
            for (r in 0 until BOARD_HEIGHT) {
                for (c in 0 until BOARD_WIDTH) {
                    board[r][c] = boardArr.optInt(idx++, 0).coerceIn(0, 8)
                }
            }
        }

        val nextQueue = mutableListOf<Tetromino>()
        root.optJSONArray("nextQueue")?.let { arr ->
            for (i in 0 until arr.length()) {
                parseTetromino(arr.optString(i))?.let { nextQueue.add(it) }
            }
        }

        val bag = mutableListOf<Tetromino>()
        root.optJSONArray("bag")?.let { arr ->
            for (i in 0 until arr.length()) {
                parseTetromino(arr.optString(i))?.let { bag.add(it) }
            }
        }

        return SavedGameState(
            gameMode = mode,
            stageTargetLines = target,
            bonusMode = bonusMode,
            level = level,
            score = score,
            lines = lines,
            linesInCurrentLevel = linesInCurrent,
            combo = combo,
            maxCombo = maxCombo,
            streakBaseLines = streakBaseLines,
            streakAwardedLines = streakAwardedLines,
            backToBack = backToBack,
            board = board,
            activePiece = activePiece,
            holdPiece = holdPiece,
            canHold = canHold,
            nextQueue = nextQueue,
            bag = bag,
            savedAtMillis = savedAtMillis,
        )
    }

    private fun parseMode(raw: String?): GameMode =
        GameMode.entries.firstOrNull { it.name == raw } ?: GameMode.STAGE

    private fun parseTetromino(raw: String?): Tetromino? =
        Tetromino.entries.firstOrNull { it.name == raw }
}
