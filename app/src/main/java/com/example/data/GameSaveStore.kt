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
 * Atomic JSON file persistence for per-player mid-game save/resume across STAGE and SINGLE_STAGE modes.
 */
class GameSaveStore(context: Context) {
    private val mapFile = File(context.applicationContext.filesDir, "saved_games_by_player_v1.json")
    private val tempFile = File(context.applicationContext.filesDir, "saved_games_by_player_v1.json.tmp")
    private val legacySaveFile = File(context.applicationContext.filesDir, "saved_game_v1.json")
    private val lock = Any()

    fun playerKey(rawName: String): String = rawName.trim().ifEmpty { "方塊玩家" }

    suspend fun loadAll(legacyOwnerName: String = "方塊玩家"): Map<String, SavedGameState> =
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                migrateLegacyIfNeededLocked(legacyOwnerName)
                readMapLocked()
            }
        }

    suspend fun saveForPlayer(playerName: String, state: SavedGameState): Map<String, SavedGameState> =
        withContext(Dispatchers.IO) {
            val key = playerKey(playerName)
            synchronized(lock) {
                val map = readMapLocked().toMutableMap()
                map[key] = state
                writeMapLocked(map)
                map.toMap()
            }
        }

    suspend fun clearForPlayer(playerName: String): Map<String, SavedGameState> =
        withContext(Dispatchers.IO) {
            val key = playerKey(playerName)
            synchronized(lock) {
                val map = readMapLocked().toMutableMap()
                if (map.remove(key) != null) {
                    writeMapLocked(map)
                }
                map.toMap()
            }
        }

    suspend fun renamePlayer(oldName: String, newName: String): Map<String, SavedGameState> =
        withContext(Dispatchers.IO) {
            val oldKey = playerKey(oldName)
            val newKey = playerKey(newName)
            synchronized(lock) {
                val map = readMapLocked().toMutableMap()
                if (oldKey != newKey && map.containsKey(oldKey)) {
                    val moved = map.remove(oldKey)
                    if (moved != null) {
                        map[newKey] = moved
                        writeMapLocked(map)
                    }
                }
                map.toMap()
            }
        }

    suspend fun retainOnly(allowedNames: Collection<String>): Map<String, SavedGameState> =
        withContext(Dispatchers.IO) {
            val allowedKeys = allowedNames.map { playerKey(it) }.toSet()
            synchronized(lock) {
                val map = readMapLocked().toMutableMap()
                val removed = map.keys.removeAll { it !in allowedKeys }
                if (removed) {
                    writeMapLocked(map)
                }
                map.toMap()
            }
        }

    private fun migrateLegacyIfNeededLocked(legacyOwnerName: String) {
        if (mapFile.exists() || !legacySaveFile.exists()) return
        try {
            val legacyState = decode(JSONObject(legacySaveFile.readText(Charsets.UTF_8)))
            val migrated = mapOf(playerKey(legacyOwnerName) to legacyState)
            writeMapLocked(migrated)
            legacySaveFile.delete()
        } catch (_: Throwable) {
            legacySaveFile.delete()
        }
    }

    private fun readMapLocked(): Map<String, SavedGameState> {
        if (!mapFile.exists()) return emptyMap()
        return try {
            val root = JSONObject(mapFile.readText(Charsets.UTF_8))
            val result = linkedMapOf<String, SavedGameState>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                result[key] = decode(obj)
            }
            result
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun writeMapLocked(map: Map<String, SavedGameState>) {
        val root = JSONObject()
        map.forEach { (key, state) ->
            root.put(key, encodeObject(state))
        }
        val raw = root.toString()
        try {
            tempFile.writeText(raw, Charsets.UTF_8)
            if (mapFile.exists()) mapFile.delete()
            if (!tempFile.renameTo(mapFile)) {
                mapFile.writeText(raw, Charsets.UTF_8)
                tempFile.delete()
            }
        } catch (_: Throwable) {
            tempFile.delete()
        }
    }

    private fun encodeObject(state: SavedGameState): JSONObject {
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
        root.put("lastMilestoneThousand", state.lastMilestoneThousand)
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

        return root
    }

    private fun decode(root: JSONObject): SavedGameState {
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
        val lastMilestoneThousand = root.optInt("lastMilestoneThousand", lines / 1000).coerceAtLeast(0)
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
            lastMilestoneThousand = lastMilestoneThousand,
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
