package io.github.nikalbazu24.gahvoria.core

import java.io.File
import java.util.Locale

/** The kind of game a folder holds, read from its files. Nothing is modified. */
enum class EngineKind(val label: String) {
    RPG_MAKER_XP("RPG Maker XP"),
    RPG_MAKER_VX("RPG Maker VX"),
    RPG_MAKER_VXACE("RPG Maker VX Ace"),
    GODOT("Godot"),
    UNITY("Unity"),
    UNKNOWN("Desconocido");

    val isRpgMaker get() = this == RPG_MAKER_XP || this == RPG_MAKER_VX || this == RPG_MAKER_VXACE
}

/** Can Gahvoria open it today? */
enum class Support { PLAYABLE, NEXT_PHASE, RESEARCH, NOT_A_GAME }

data class Inspection(
    val kind: EngineKind,
    /** Pokémon Essentials on top of RPG Maker (a guess from its typical files). */
    val essentials: Boolean,
    /** Title from Game.ini (RPG Maker) or project.godot, or the folder name. */
    val title: String,
) {
    val support: Support get() = when {
        kind.isRpgMaker -> Support.PLAYABLE
        kind == EngineKind.GODOT -> Support.NEXT_PHASE
        kind == EngineKind.UNITY -> Support.RESEARCH
        else -> Support.NOT_A_GAME
    }

    /** "RPG Maker XP + Essentials", "Godot"... */
    val engineLabel: String get() = if (essentials) kind.label + " + Essentials" else kind.label
}

data class DiscoveredGame(
    val dir: File,
    val title: String,
    val inspection: Inspection,
)

/**
 * Reads a game folder: RPG Maker (Game.ini, Game.rgss*a, .rxdata, .rvdata or .rvdata2 files in Data,
 * or a game .exe next to Game.ini/Data), Godot (project.godot or a .pck), Unity (a folder ending in
 * _Data with Unity's files). Also supports recursive discovery from any chosen game folder or parent
 * library folder, deriving the title cleanly from the folder name.
 */
object GameInspector {

    private val SKIP_DIRS = setOf(
        "__macosx", "android", "data", "graphics", "audio", "fonts", "pbs", "plugins",
        "saves", "screenshots", "translations", "patch", "patches", "backup", "backups",
        "node_modules", ".git",
    )

    private val CONTAINER_NAMES = setOf(
        "juegos", "games", "roms", "rom", "download", "downloads", "descargas",
        "essentia", "gahvoria", "rpgmaker", "rpg maker", "fangames", "fan games",
        "pokemon", "pokémon", "0", "emulated", "storage", "sdcard",
    )

    private val GENERIC_LEAF_NAMES = setOf(
        "game", "juego", "windows", "win", "win32", "win64", "pc", "build",
        "release", "bin", "dist", "app", "files", "archivos", "main", "base",
    )

    fun inspect(dir: File): Inspection {
        val names = dir.list()?.toList().orEmpty()
        val lower = names.associateBy { it.lowercase(Locale.ROOT) }
        val kind = rpgMakerKind(dir, lower, names) ?: when {
            "project.godot" in lower || names.any { it.lowercase(Locale.ROOT).endsWith(".pck") } -> EngineKind.GODOT
            isUnity(dir, names) -> EngineKind.UNITY
            else -> EngineKind.UNKNOWN
        }
        val essentials = kind.isRpgMaker && looksLikeEssentials(dir, lower)
        val title = when {
            kind.isRpgMaker -> lower["game.ini"]?.let { iniTitle(File(dir, it)) }
            kind == EngineKind.GODOT -> lower["project.godot"]?.let { godotTitle(File(dir, it)) }
            else -> null
        }?.takeIf { it.isNotBlank() } ?: dir.name
        return Inspection(kind, essentials, title.trim())
    }

    /**
     * Investigates [root] automatically:
     *  - If [root] itself holds a game (.exe + Game.ini/Data, RGSS archive, Godot, Unity), returns it
     *    using the folder name as title.
     *  - Otherwise searches subfolders recursively (up to [maxDepth]) to find the real game root(s)
     *    containing the executable / Game.ini / Data, deriving each title from its folder name.
     */
    fun discover(root: File, maxDepth: Int = 4): List<DiscoveredGame> {
        if (!root.isDirectory) return emptyList()
        val direct = inspect(root)
        if (direct.support != Support.NOT_A_GAME) {
            val title = cleanFolderName(root.name).ifEmpty { direct.title }
            return listOf(DiscoveredGame(root, title, direct.copy(title = title)))
        }

        val hits = ArrayList<Pair<File, Inspection>>()
        val seen = HashSet<String>()
        scan(root, depth = 0, maxDepth = maxDepth, hits = hits, seen = seen)
        if (hits.isEmpty()) return emptyList()

        val single = hits.size == 1
        return hits.map { (dir, insp) ->
            val title = titleFromFolders(root, dir, single, insp)
            DiscoveredGame(dir, title, insp.copy(title = title))
        }.sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    private fun scan(
        dir: File,
        depth: Int,
        maxDepth: Int,
        hits: MutableList<Pair<File, Inspection>>,
        seen: MutableSet<String>,
    ) {
        if (depth > maxDepth) return
        val children = dir.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.sortedBy { it.name.lowercase(Locale.ROOT) }
            ?: return
        for (child in children) {
            val low = child.name.lowercase(Locale.ROOT)
            if (low in SKIP_DIRS) continue
            val canon = runCatching { child.canonicalPath }.getOrDefault(child.absolutePath)
            if (!seen.add(canon)) continue
            val insp = inspect(child)
            if (insp.support != Support.NOT_A_GAME) {
                hits.add(child to insp)
                // Do not descend into an already-detected game root.
                continue
            }
            if (depth < maxDepth) {
                scan(child, depth + 1, maxDepth, hits, seen)
            }
        }
    }

    private fun titleFromFolders(root: File, gameDir: File, single: Boolean, insp: Inspection): String {
        val rootClean = cleanFolderName(root.name)
        val rootIsContainer = rootClean.lowercase(Locale.ROOT) in CONTAINER_NAMES

        // Build chain from gameDir up to (not including) root.
        val chain = ArrayList<File>()
        var cur: File? = gameDir
        val rootPath = runCatching { root.canonicalPath }.getOrDefault(root.absolutePath)
        while (cur != null) {
            val cp = runCatching { cur.canonicalPath }.getOrDefault(cur.absolutePath)
            if (cp == rootPath) break
            chain.add(cur)
            cur = cur.parentFile
        }

        // If the user picked a single game's outer folder (e.g. "Pokemon Opalo/v2.1/Game.exe"),
        // honor the chosen folder's name unless it is a generic container like "Juegos".
        if (single && !rootIsContainer && rootClean.isNotEmpty()) {
            return rootClean
        }

        // Otherwise pick the most descriptive folder in the game's own chain (closest to root first if leaf is generic).
        val leafClean = cleanFolderName(gameDir.name)
        if (leafClean.isNotEmpty() && leafClean.lowercase(Locale.ROOT) !in GENERIC_LEAF_NAMES) {
            // When nested like Juegos/Pokemon Opalo/Pokemon Opalo v2.1, prefer the top game folder under root if leaf looks like a version/build subfolder.
            val topUnderRoot = chain.lastOrNull()?.let { cleanFolderName(it.name) }.orEmpty()
            if (topUnderRoot.isNotEmpty() && topUnderRoot.lowercase(Locale.ROOT) !in CONTAINER_NAMES &&
                topUnderRoot.lowercase(Locale.ROOT) !in GENERIC_LEAF_NAMES &&
                (leafClean.length <= 8 || leafClean.matches(Regex("(?i)^v?\\d+(?:[._-]\\d+)*.*$")))
            ) {
                return topUnderRoot
            }
            return leafClean
        }

        for (f in chain) {
            val name = cleanFolderName(f.name)
            if (name.isNotEmpty() && name.lowercase(Locale.ROOT) !in GENERIC_LEAF_NAMES &&
                name.lowercase(Locale.ROOT) !in CONTAINER_NAMES
            ) {
                return name
            }
        }
        return rootClean.ifEmpty { insp.title.ifBlank { gameDir.name } }
    }

    private fun cleanFolderName(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ")

    private fun hasGameExe(names: List<String>): Boolean = names.any { n ->
        val low = n.lowercase(Locale.ROOT)
        low.endsWith(".exe") && !low.startsWith("unins") && !low.contains("updater") && !low.contains("config")
    }

    private fun rpgMakerKind(dir: File, lower: Map<String, String>, names: List<String>): EngineKind? {
        if ("game.rgss3a" in lower) return EngineKind.RPG_MAKER_VXACE
        if ("game.rgss2a" in lower) return EngineKind.RPG_MAKER_VX
        if ("game.rgssad" in lower) return EngineKind.RPG_MAKER_XP
        val data = lower["data"]?.let { File(dir, it) }
        val files = data?.list()?.map { it.lowercase(Locale.ROOT) }.orEmpty()
        return when {
            files.any { it.endsWith(".rvdata2") } -> EngineKind.RPG_MAKER_VXACE
            files.any { it.endsWith(".rvdata") } -> EngineKind.RPG_MAKER_VX
            files.any { it.endsWith(".rxdata") } -> EngineKind.RPG_MAKER_XP
            "game.ini" in lower && ("mkxp.json" in lower || hasGameExe(names) || (data != null && data.isDirectory)) -> EngineKind.RPG_MAKER_XP
            else -> null
        }
    }

    private fun looksLikeEssentials(dir: File, lower: Map<String, String>): Boolean {
        if ("pbs" in lower) return true
        val data = lower["data"]?.let { File(dir, it) } ?: return false
        val files = data.list()?.map { it.lowercase(Locale.ROOT) }.orEmpty()
        return files.any { it == "species.dat" || it == "messages.dat" || it == "pluginscripts.rxdata" || it == "pkmnanimations.rxdata" }
    }

    private fun isUnity(dir: File, names: List<String>): Boolean = names.any { name ->
        val f = File(dir, name)
        name.endsWith("_Data") && f.isDirectory &&
            (File(f, "globalgamemanagers").exists() || File(f, "data.unity3d").exists() || File(f, "Managed").isDirectory)
    } || names.any { it.equals("UnityPlayer.dll", ignoreCase = true) }

    internal fun iniTitle(ini: File): String? = runCatching {
        ini.readLines(charsetOf(ini)).firstNotNullOfOrNull { line ->
            val t = line.trim()
            if (t.startsWith("Title=", ignoreCase = true)) t.substringAfter('=').trim() else null
        }
    }.getOrNull()

    internal fun godotTitle(project: File): String? = runCatching {
        project.readLines().firstNotNullOfOrNull { line ->
            val t = line.trim()
            if (t.startsWith("config/name")) t.substringAfter('=').trim().trim('"') else null
        }
    }.getOrNull()

    /** Game.ini is UTF-8 in most fan games; old Windows games may use Windows-1252. */
    private fun charsetOf(f: File) = runCatching {
        val bytes = f.readBytes()
        java.nio.charset.StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes))
        Charsets.UTF_8
    }.getOrDefault(charset("windows-1252"))
}
