package io.github.nikalbazu24.gahvoria.core

/**
 * Per-game gameplay, orientation and compatibility switches.
 * Stored as a compact key=value string so new switches can be added cleanly without breaking old preferences.
 */
data class GameCompat(
    /** "landscape", "portrait" or "auto". */
    val orientation: String = ORIENT_LANDSCAPE,
    /** 8-way diagonal movement on D-Pad and Game_Player. */
    val diagonal: Boolean = false,
    /** Short vibration on touch controls. */
    val haptics: Boolean = true,
    /** Touching the game screen sends a left-click (useful for mouse-driven menus/puzzles). */
    val touchMouse: Boolean = true,
    /** mkxp-z case-insensitive path cache (enabled by default; disable if a game creates/renames assets on the fly). */
    val pathCache: Boolean = true,
    /** Opportunistic Ruby 1.8 GC while idle on the map to reduce long pauses during map transfers. */
    val idleGc: Boolean = true,
    /** Skip Pokémon Essentials-specific preload hooks for pure RPG Maker XP games. */
    val pureRmxp: Boolean = false,
    /** Disable mkxp-z glyph text cache when a game shows overlapping or corrupted text lines. */
    val textPatch: Boolean = false,
    /** Safe OpenGL ES flags (subImageFix=1, enableBlitting=0) for Adreno mobile GPUs (Snapdragon / AYN Thor). */
    val adrenoSafe: Boolean = false,
    /** Show FPS counter overlay inside the game. */
    val showFps: Boolean = false,
) {
    fun encode(): String = listOf(
        "o=$orientation",
        "d=${b(diagonal)}",
        "h=${b(haptics)}",
        "tm=${b(touchMouse)}",
        "pc=${b(pathCache)}",
        "gc=${b(idleGc)}",
        "rm=${b(pureRmxp)}",
        "tp=${b(textPatch)}",
        "ad=${b(adrenoSafe)}",
        "fps=${b(showFps)}",
    ).joinToString(";")

    companion object {
        const val ORIENT_LANDSCAPE = "landscape"
        const val ORIENT_PORTRAIT = "portrait"
        const val ORIENT_AUTO = "auto"

        private fun b(v: Boolean) = if (v) "1" else "0"

        fun decode(spec: String?, defaultPureRmxp: Boolean = false): GameCompat {
            var c = GameCompat(pureRmxp = defaultPureRmxp)
            if (spec.isNullOrBlank()) return c
            for (part in spec.split(';')) {
                val kv = part.split('=')
                if (kv.size != 2) continue
                val k = kv[0].trim()
                val v = kv[1].trim()
                when (k) {
                    "o" -> if (v in setOf(ORIENT_LANDSCAPE, ORIENT_PORTRAIT, ORIENT_AUTO)) c = c.copy(orientation = v)
                    "d" -> c = c.copy(diagonal = v == "1")
                    "h" -> c = c.copy(haptics = v == "1")
                    "tm" -> c = c.copy(touchMouse = v == "1")
                    "pc" -> c = c.copy(pathCache = v == "1")
                    "gc" -> c = c.copy(idleGc = v == "1")
                    "rm" -> c = c.copy(pureRmxp = v == "1")
                    "tp" -> c = c.copy(textPatch = v == "1")
                    "ad" -> c = c.copy(adrenoSafe = v == "1")
                    "fps" -> c = c.copy(showFps = v == "1")
                }
            }
            return c
        }
    }
}
