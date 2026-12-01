package io.github.nikalbazu24.gahvoria.core

import java.io.File
import java.util.Locale

/**
 * Discovers save folders from other RPG Maker / Pokémon Essentials Android emulators (JoiPlay, Kirin, Navia XP,
 * Essentia) on shared storage so players can migrate saves into Gahvoria without hunting through file managers.
 */
object EmulatorSaves {

    data class FoundSource(val emulator: String, val folder: File, val saveCount: Int)

    private val ROOTS = listOf(
        "JoiPlay" to listOf("JoiPlay/games", "JoiPlay", "Games"),
        "Kirin" to listOf("Kirin/saves", "Kirin/Saves", "Kirin/games", "Kirin"),
        "Navia XP" to listOf("NaviaXP/saves", "NaviaXP/Saves", "NaviaXP/games", "NaviaXP", "Navia XP"),
        "Essentia" to listOf("Essentia/Partidas"),
    )

    private fun norm(s: String) = s.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "")

    /** Finds folders belonging to other emulators that hold saves matching [gameTitle] or [gameFolderName]. */
    fun discover(storageRoot: File, gameTitle: String, gameFolderName: String, excludeDir: File? = null): List<FoundSource> {
        val wanted = setOf(norm(gameTitle), norm(gameFolderName)).filter { it.length >= 3 }.toSet()
        if (wanted.isEmpty()) return emptyList()
        val excludePath = excludeDir?.let { runCatching { it.canonicalPath }.getOrNull() }
        val found = ArrayList<FoundSource>()
        val seen = HashSet<String>()

        for ((emu, rels) in ROOTS) {
            for (rel in rels) {
                val base = File(storageRoot, rel)
                if (!base.isDirectory) continue
                val candidates = (base.listFiles()?.filter { it.isDirectory }.orEmpty()) + base
                for (dir in candidates) {
                    val canon = runCatching { dir.canonicalPath }.getOrNull() ?: continue
                    if (canon == excludePath || !seen.add(canon)) continue
                    val dn = norm(dir.name)
                    val matches = dir != base && wanted.any { w -> dn == w || dn.contains(w) || w.contains(dn) }
                    if (!matches) continue
                    val count = Saves.list(dir).size
                    if (count > 0) found += FoundSource(emu, dir, count)
                }
            }
        }
        return found.sortedByDescending { it.saveCount }
    }
}
