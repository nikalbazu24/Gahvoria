package io.github.nikalbazu24.gahvoria.core

import java.io.File
import java.text.Normalizer
import java.util.Locale

/** Where a detected game update came from. */
enum class UpdateSource {
    /** A newer .zip/.7z/.rar matching this game was found locally (e.g. Download or Gahvoria/Actualizaciones). */
    LOCAL_ARCHIVE,
    /** A newer version tag was reported by an official URL configured by the player/creator for this game. */
    REMOTE_URL,
}

/** One detected update notification for an installed game. */
data class GameUpdateNotice(
    val gamePath: String,
    val gameTitle: String,
    val currentVersion: String,
    val availableVersion: String,
    val source: UpdateSource,
    /** Absolute archive path (for LOCAL_ARCHIVE) or release/download web URL (for REMOTE_URL). */
    val target: String,
    val displayHint: String,
) {
    val id: String get() = "$gamePath|$availableVersion|${source.name}"
}

/** Minimal game metadata needed by [GameUpdateNotifier] (kept pure JVM without Android types). */
data class GameVersionRef(
    val path: String,
    val title: String,
    val installedVersion: String,
    val folderName: String = File(path).name,
)

/**
 * Pure-JVM game update detection with zero third-party game catalog or store:
 *  1. Scans local folders (Downloads, Gahvoria/Actualizaciones) for newer .zip/.7z/.rar archives matching installed games.
 *  2. Normalizes & parses optional official version URLs (GitHub Releases API, JSON, GAME_VERSION text) added per game.
 */
object GameUpdateNotifier {

    private val ARCHIVE_EXTS = setOf("zip", "7z", "rar")
    private val VERSION_IN_NAME = Regex(
        """(?:^|[\s._\-\[(])(?:v(?:er(?:sion)?)?[\s._\-]*)?(\d+(?:\.\d+){1,3}[a-z]?)(?=$|[\s._\-\])(])""",
        RegexOption.IGNORE_CASE,
    )
    private val GITHUB_REPO = Regex(
        """^https?://(?:www\.)?github\.com/([A-Za-z0-9_.\-]+)/([A-Za-z0-9_.\-]+?)(?:\.git)?(?:/(?:releases(?:/.*)?)?)?/?$""",
        RegexOption.IGNORE_CASE,
    )
    private val JSON_TAG = Regex(""""(?:tag_name|version|latest|game_version)"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val JSON_HTML_URL = Regex(""""html_url"\s*:\s*"(https://[^"]+)"""", RegexOption.IGNORE_CASE)
    private val RUBY_GAME_VERSION = Regex("""\bGAME_VERSION\s*=\s*["']([^"']+)["']""")
    private val PLAIN_VERSION = Regex("""^\s*v?(\d+(?:\.\d+){1,3}[a-z]?)\s*$""", RegexOption.IGNORE_CASE)

    private fun stripArchiveExt(text: String): String {
        val dot = text.lastIndexOf('.')
        if (dot > 0 && text.substring(dot + 1).lowercase(Locale.ROOT) in ARCHIVE_EXTS) {
            return text.substring(0, dot)
        }
        return text
    }

    /** Extracts a version like "2.1.3" or "1.4b" from a filename or tag, or null when none is present. */
    fun extractVersion(text: String): String? {
        val base = stripArchiveExt(text)
        // Prefer the last version-like token so titles with numbers (e.g. "Gen 9 v2.1") pick "2.1".
        val matches = VERSION_IN_NAME.findAll(base).toList()
        val chosen = matches.lastOrNull { m ->
            val v = m.groupValues[1]
            // Avoid mistaking standalone years like 2024 or 2025 for version numbers unless dotted (e.g. 2024.1).
            val firstNum = v.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            !(firstNum in 1990..2099 && !v.contains('.'))
        } ?: return null
        return cleanVersion(chosen.groupValues[1])
    }

    /** Strips leading "v"/"ver" and surrounding spaces from a version string. */
    fun cleanVersion(raw: String): String {
        val trimmed = raw.trim().removePrefix("ver").removePrefix("Ver").removePrefix("VER")
            .removePrefix("v").removePrefix("V").trimStart('.', '-', '_', ' ')
        return trimmed.trim()
    }

    /**
     * Compares two version strings numerically segment-by-segment (e.g., "2.10" > "2.2", "1.4b" > "1.4a").
     * Returns > 0 if [a] is newer than [b], 0 if equal, < 0 if older.
     */
    fun compareVersions(a: String, b: String): Int {
        val pa = parseParts(cleanVersion(a))
        val pb = parseParts(cleanVersion(b))
        val max = maxOf(pa.size, pb.size)
        for (i in 0 until max) {
            val sa = pa.getOrElse(i) { Part(0, "") }
            val sb = pb.getOrElse(i) { Part(0, "") }
            if (sa.num != sb.num) return sa.num.compareTo(sb.num)
            if (sa.suffix != sb.suffix) return sa.suffix.compareTo(sb.suffix)
        }
        return 0
    }

    /** True when [candidate] is strictly newer than [installed] (or when installed version is empty and candidate is valid). */
    fun isNewer(candidate: String, installed: String): Boolean {
        val cand = cleanVersion(candidate)
        if (cand.isEmpty() || !cand.first().isDigit()) return false
        val inst = cleanVersion(installed)
        if (inst.isEmpty()) return true
        return compareVersions(cand, inst) > 0
    }

    /**
     * Normalizes a game title or archive basename for resilient matching:
     * strips archive extensions, version suffixes, accents, punctuation, and optional "pokemon"/"pkmn" prefixes.
     */
    fun normalizeKey(raw: String): String {
        var s = stripArchiveExt(raw)
        s = VERSION_IN_NAME.replace(s, " ")
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        s = s.lowercase(Locale.ROOT)
        s = s.replace(Regex("""\b(?:pokemon|pkmn|pokémon|update|patch|parche|hotfix|final|full|android|pc|esp|eng|es|en)\b"""), " ")
        s = s.replace(Regex("[^a-z0-9]+"), " ").trim()
        return s
    }

    /** Scans [folders] for .zip/.7z/.rar files whose name matches an installed game and carries a newer version. */
    fun scanLocalArchives(games: List<GameVersionRef>, folders: List<File>): List<GameUpdateNotice> {
        if (games.isEmpty() || folders.isEmpty()) return emptyList()
        val archives = folders
            .filter { it.isDirectory }
            .flatMap { dir ->
                dir.listFiles { f ->
                    f.isFile && f.extension.lowercase(Locale.ROOT) in ARCHIVE_EXTS
                }.orEmpty().asList()
            }
        if (archives.isEmpty()) return emptyList()

        val bestByGame = LinkedHashMap<String, GameUpdateNotice>()
        for (g in games) {
            val titleKey = normalizeKey(g.title)
            val folderKey = normalizeKey(g.folderName)
            val keys = listOf(titleKey, folderKey).filter { it.length >= 3 }.distinct()
            if (keys.isEmpty()) continue

            for (file in archives) {
                val ver = extractVersion(file.name) ?: continue
                if (!isNewer(ver, g.installedVersion)) continue
                val fileKey = normalizeKey(file.name)
                if (fileKey.length < 3) continue
                val matched = keys.any { k ->
                    fileKey == k || fileKey.startsWith("$k ") || fileKey.endsWith(" $k") || fileKey.contains(" $k ") ||
                        (k.length >= 5 && fileKey.contains(k))
                }
                if (!matched) continue

                val prev = bestByGame[g.path]
                if (prev == null || compareVersions(ver, prev.availableVersion) > 0) {
                    val parentLabel = file.parentFile?.name ?: "Descargas"
                    bestByGame[g.path] = GameUpdateNotice(
                        gamePath = g.path,
                        gameTitle = g.title,
                        currentVersion = cleanVersion(g.installedVersion),
                        availableVersion = ver,
                        source = UpdateSource.LOCAL_ARCHIVE,
                        target = file.absolutePath,
                        displayHint = "${file.name} (en $parentLabel)",
                    )
                }
            }
        }
        return bestByGame.values.toList()
    }

    /**
     * Converts a user-entered official update URL into a safe fetch endpoint:
     *  - GitHub repo / releases URL -> GitHub public Releases API (`api.github.com/repos/o/r/releases/latest`).
     *  - Any other `https://` URL -> kept as-is (e.g., creator's `version.txt` or `latest.json`).
     *  - Rejects non-https or blank URLs.
     */
    fun normalizeCheckUrl(raw: String): String? {
        val u = raw.trim()
        if (u.isEmpty()) return null
        val gh = GITHUB_REPO.matchEntire(u)
        if (gh != null) {
            return "https://api.github.com/repos/${gh.groupValues[1]}/${gh.groupValues[2]}/releases/latest"
        }
        if (!u.startsWith("https://", ignoreCase = true)) return null
        return u
    }

    /** Returns the human-friendly web page to open when the user taps a remote update notification. */
    fun browserUrlFor(rawConfigured: String, parsedHtmlUrl: String?): String {
        if (!parsedHtmlUrl.isNullOrBlank() && parsedHtmlUrl.startsWith("https://", ignoreCase = true)) return parsedHtmlUrl
        val u = rawConfigured.trim()
        val gh = GITHUB_REPO.matchEntire(u)
        if (gh != null) return "https://github.com/${gh.groupValues[1]}/${gh.groupValues[2]}/releases"
        return u
    }

    /**
     * Parses a remote response (GitHub release JSON, generic JSON, Ruby Settings script, or plain text)
     * into (cleanVersion, optionalHtmlUrl), or null if no version is found.
     */
    fun parseRemoteVersion(body: String): Pair<String, String?>? {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return null

        val plain = PLAIN_VERSION.matchEntire(trimmed)
        if (plain != null) return cleanVersion(plain.groupValues[1]) to null

        val jsonTag = JSON_TAG.find(trimmed)
        if (jsonTag != null) {
            val ver = extractVersion(jsonTag.groupValues[1]) ?: cleanVersion(jsonTag.groupValues[1])
            if (ver.isNotEmpty() && ver.first().isDigit()) {
                val url = JSON_HTML_URL.find(trimmed)?.groupValues?.getOrNull(1)
                return ver to url
            }
        }

        val ruby = RUBY_GAME_VERSION.find(trimmed)
        if (ruby != null) {
            val ver = cleanVersion(ruby.groupValues[1])
            if (ver.isNotEmpty() && ver.first().isDigit()) return ver to null
        }

        return null
    }

    private data class Part(val num: Int, val suffix: String)

    private fun parseParts(v: String): List<Part> =
        v.split('.', '-', '_').mapNotNull { seg ->
            val clean = seg.trim()
            if (clean.isEmpty()) return@mapNotNull null
            val digits = clean.takeWhile { it.isDigit() }
            val num = digits.toIntOrNull() ?: return@mapNotNull null
            val suffix = clean.drop(digits.length).lowercase(Locale.ROOT)
            Part(num, suffix)
        }
}
