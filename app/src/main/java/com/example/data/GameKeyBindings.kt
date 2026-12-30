package com.example.data

import android.view.KeyEvent
import org.json.JSONObject

enum class GameAction {
    MOVE_LEFT,
    MOVE_RIGHT,
    SOFT_DROP,
    ROTATE,
    HARD_DROP,
    HOLD,
    PAUSE,
}

/**
 * User-customizable hardware key bindings for Android TV remotes, keyboards, and gamepads.
 * Primary bindings are stored per [GameAction]. Built-in secondary aliases remain active
 * unless the user explicitly reassigns that exact key code to a different action.
 */
data class GameKeyBindings(
    val primaryKeys: Map<GameAction, Int> = DEFAULT_PRIMARY_KEYS,
) {
    fun keyFor(action: GameAction): Int =
        primaryKeys[action] ?: DEFAULT_PRIMARY_KEYS.getValue(action)

    /**
     * Resolves a hardware [keyCode] to a [GameAction].
     * Checks explicit primary bindings first (highest priority), then built-in fallback aliases.
     */
    fun resolveAction(keyCode: Int): GameAction? {
        for ((action, boundCode) in primaryKeys) {
            if (boundCode == keyCode) return action
        }
        return FALLBACK_ALIASES[keyCode]
    }

    /**
     * Returns a copy assigning [newKeyCode] to [action].
     * If another action already uses [newKeyCode], swaps the two keys so no action is ever lost.
     */
    fun withBinding(action: GameAction, newKeyCode: Int): Pair<GameKeyBindings, GameAction?> {
        val currentMap = DEFAULT_PRIMARY_KEYS.toMutableMap().apply { putAll(primaryKeys) }
        val previousKey = currentMap[action] ?: DEFAULT_PRIMARY_KEYS.getValue(action)
        val swappedWith = currentMap.entries.firstOrNull { (other, code) ->
            other != action && code == newKeyCode
        }?.key

        currentMap[action] = newKeyCode
        if (swappedWith != null) {
            currentMap[swappedWith] = previousKey
        }
        return Pair(GameKeyBindings(currentMap.toMap()), swappedWith)
    }

    fun isDefault(): Boolean = DEFAULT_PRIMARY_KEYS.all { (action, code) -> keyFor(action) == code }

    fun displayLabel(action: GameAction): String {
        val code = keyFor(action)
        return formatAndroidKeyLabel(code)
    }

    fun encodeJson(): String {
        val obj = JSONObject()
        GameAction.entries.forEach { action ->
            obj.put(action.name, keyFor(action))
        }
        return obj.toString()
    }

    companion object {
        val DEFAULT_PRIMARY_KEYS: Map<GameAction, Int> = mapOf(
            GameAction.MOVE_LEFT to KeyEvent.KEYCODE_DPAD_LEFT,
            GameAction.MOVE_RIGHT to KeyEvent.KEYCODE_DPAD_RIGHT,
            GameAction.SOFT_DROP to KeyEvent.KEYCODE_DPAD_DOWN,
            GameAction.ROTATE to KeyEvent.KEYCODE_DPAD_UP,
            GameAction.HARD_DROP to KeyEvent.KEYCODE_DPAD_CENTER,
            GameAction.HOLD to KeyEvent.KEYCODE_BUTTON_L1,
            GameAction.PAUSE to KeyEvent.KEYCODE_MENU,
        )

        private val FALLBACK_ALIASES: Map<Int, GameAction> = mapOf(
            KeyEvent.KEYCODE_A to GameAction.MOVE_LEFT,
            KeyEvent.KEYCODE_D to GameAction.MOVE_RIGHT,
            KeyEvent.KEYCODE_S to GameAction.SOFT_DROP,
            KeyEvent.KEYCODE_W to GameAction.ROTATE,
            KeyEvent.KEYCODE_BUTTON_Y to GameAction.ROTATE,
            KeyEvent.KEYCODE_ENTER to GameAction.HARD_DROP,
            KeyEvent.KEYCODE_NUMPAD_ENTER to GameAction.HARD_DROP,
            KeyEvent.KEYCODE_SPACE to GameAction.HARD_DROP,
            KeyEvent.KEYCODE_BUTTON_A to GameAction.HARD_DROP,
            KeyEvent.KEYCODE_BUTTON_R1 to GameAction.HOLD,
            KeyEvent.KEYCODE_BUTTON_X to GameAction.HOLD,
            KeyEvent.KEYCODE_MEDIA_REWIND to GameAction.HOLD,
            KeyEvent.KEYCODE_SHIFT_LEFT to GameAction.HOLD,
            KeyEvent.KEYCODE_C to GameAction.HOLD,
            KeyEvent.KEYCODE_BUTTON_START to GameAction.PAUSE,
            KeyEvent.KEYCODE_BUTTON_SELECT to GameAction.PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to GameAction.PAUSE,
            KeyEvent.KEYCODE_P to GameAction.PAUSE,
        )

        val RESERVED_SYSTEM_KEYS: Set<Int> = setOf(
            KeyEvent.KEYCODE_HOME,
            KeyEvent.KEYCODE_POWER,
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE,
            KeyEvent.KEYCODE_MUTE,
            KeyEvent.KEYCODE_SETTINGS,
            KeyEvent.KEYCODE_APP_SWITCH,
            KeyEvent.KEYCODE_SLEEP,
            KeyEvent.KEYCODE_WAKEUP,
        )

        fun defaults(): GameKeyBindings = GameKeyBindings(DEFAULT_PRIMARY_KEYS)

        fun decodeJson(raw: String?): GameKeyBindings {
            if (raw.isNullOrBlank()) return defaults()
            return try {
                val obj = JSONObject(raw)
                val map = DEFAULT_PRIMARY_KEYS.toMutableMap()
                GameAction.entries.forEach { action ->
                    if (obj.has(action.name)) {
                        val code = obj.optInt(action.name, -1)
                        if (code > 0 && code !in RESERVED_SYSTEM_KEYS && code != KeyEvent.KEYCODE_BACK) {
                            map[action] = code
                        }
                    }
                }
                GameKeyBindings(map.toMap())
            } catch (_: Throwable) {
                defaults()
            }
        }
    }
}

fun formatAndroidKeyLabel(keyCode: Int): String = when (keyCode) {
    KeyEvent.KEYCODE_DPAD_LEFT -> "←"
    KeyEvent.KEYCODE_DPAD_RIGHT -> "→"
    KeyEvent.KEYCODE_DPAD_UP -> "↑"
    KeyEvent.KEYCODE_DPAD_DOWN -> "↓"
    KeyEvent.KEYCODE_DPAD_CENTER -> "OK"
    KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "ENTER"
    KeyEvent.KEYCODE_SPACE -> "SPACE"
    KeyEvent.KEYCODE_MENU -> "MENU"
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "PLAY/PAUSE"
    KeyEvent.KEYCODE_MEDIA_REWIND -> "REW"
    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> "FF"
    KeyEvent.KEYCODE_MEDIA_NEXT -> "NEXT"
    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "PREV"
    KeyEvent.KEYCODE_MEDIA_STOP -> "STOP"
    KeyEvent.KEYCODE_CHANNEL_UP -> "CH+"
    KeyEvent.KEYCODE_CHANNEL_DOWN -> "CH-"
    KeyEvent.KEYCODE_PROG_RED -> "RED"
    KeyEvent.KEYCODE_PROG_GREEN -> "GREEN"
    KeyEvent.KEYCODE_PROG_YELLOW -> "YELLOW"
    KeyEvent.KEYCODE_PROG_BLUE -> "BLUE"
    KeyEvent.KEYCODE_BUTTON_A -> "A"
    KeyEvent.KEYCODE_BUTTON_B -> "B"
    KeyEvent.KEYCODE_BUTTON_X -> "X"
    KeyEvent.KEYCODE_BUTTON_Y -> "Y"
    KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
    KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
    KeyEvent.KEYCODE_BUTTON_L2 -> "L2"
    KeyEvent.KEYCODE_BUTTON_R2 -> "R2"
    KeyEvent.KEYCODE_BUTTON_START -> "START"
    KeyEvent.KEYCODE_BUTTON_SELECT -> "SELECT"
    KeyEvent.KEYCODE_INFO -> "INFO"
    KeyEvent.KEYCODE_GUIDE -> "GUIDE"
    KeyEvent.KEYCODE_BOOKMARK -> "BOOKMARK"
    KeyEvent.KEYCODE_SEARCH -> "SEARCH"
    else -> KeyEvent.keyCodeToString(keyCode)
        .removePrefix("KEYCODE_")
        .replace('_', ' ')
        .take(12)
}
