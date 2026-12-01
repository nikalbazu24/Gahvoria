package io.github.nikalbazu24.gahvoria.core

import java.io.File
import java.util.Locale

/**
 * Safely updates an already-installed RPG Maker game from a newer .zip, .7z or .rar archive.
 *
 * Unlike [ZipInstaller.extract] (which requires a brand-new folder), this unpacks the new version into a temporary
 * staging directory first and then replaces files inside [dest] while strictly preserving saves and user-generated
 * files (Game.rxdata, Save*.rxdata, *.rvdata*, LastSave.dat, backups, Screenshots/, Saves/).
 */
object GameUpdater {

    data class Result(val updatedFiles: Int, val preservedFiles: Int)

    private const val MAX_ENTRIES = 200_000
    private const val MAX_BYTES = 12L * 1024 * 1024 * 1024

    private fun clean(name: String) = name.replace('\\', '/').trimStart('/')
    private fun unsafe(name: String) = name.split('/').any { it == ".." }

    /**
     * Files that belong to the player or are generated while playing. Never overwritten during an update if they
     * already exist, and never copied over from an archive if the archive accidentally shipped save files.
     */
    fun isProtectedUserFile(relPath: String): Boolean {
        val norm = clean(relPath)
        val lower = norm.lowercase(Locale.ROOT)
        val fileName = norm.substringAfterLast('/')
        val lowerName = fileName.lowercase(Locale.ROOT)
        if (Saves.looksLikeSave(fileName)) return true
        if (lowerName == "lastsave.dat" || lowerName.endsWith(".antes") || lowerName.endsWith(".bak")) return true
        if (lower.startsWith("saves/") || lower.startsWith("save/") || lower.startsWith("screenshots/")) return true
        return false
    }

    /**
     * Unpacks [source] according to [plan] into a sibling staging folder, then copies non-protected files into [dest].
     * Any existing files in [dest] not present in the archive (saves, user screenshots, configs) stay untouched.
     */
    fun apply(source: ArchiveSource, plan: ZipInstaller.Plan, dest: File, onProgress: (Int) -> Unit = {}): Result {
        require(dest.isDirectory) { "La carpeta del juego no existe" }
        val parent = dest.parentFile ?: error("Carpeta padre inválida")
        val stage = File(parent, dest.name + ".update.part")
        stage.deleteRecursively()
        check(stage.mkdirs()) { "No pude preparar la carpeta temporal de actualización" }
        val stageCanon = stage.canonicalPath + File.separator
        val destCanon = dest.canonicalPath + File.separator
        var extracted = 0
        var preserved = 0
        var bytes = 0L
        try {
            source.walk { rawName, isDir, content ->
                val name = clean(rawName)
                if (isDir || name.isEmpty() || unsafe(name) || name.startsWith("__MACOSX/") || !name.startsWith(plan.root)) return@walk
                val rel = name.removePrefix(plan.root)
                if (rel.isEmpty()) return@walk
                if (isProtectedUserFile(rel)) {
                    preserved++
                    return@walk
                }
                val target = File(stage, rel)
                if (!target.canonicalPath.startsWith(stageCanon)) return@walk
                check(++extracted <= MAX_ENTRIES) { "El archivo tiene demasiados archivos" }
                target.parentFile?.mkdirs()
                target.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = content.read(buf)
                        if (n < 0) break
                        bytes += n
                        check(bytes <= MAX_BYTES) { "El archivo pesa demasiado" }
                        out.write(buf, 0, n)
                    }
                }
                if (extracted % 50 == 0) onProgress(extracted)
            }

            var updated = 0
            stage.walkTopDown().filter { it.isFile }.forEach { src ->
                val rel = src.relativeTo(stage).path.replace('\\', '/')
                val out = File(dest, rel)
                if (!out.canonicalPath.startsWith(destCanon)) return@forEach
                if (out.exists() && isProtectedUserFile(rel)) {
                    preserved++
                    return@forEach
                }
                out.parentFile?.mkdirs()
                val tmp = File(out.parentFile, out.name + ".gahvtmp")
                src.inputStream().use { input -> tmp.outputStream().use { output -> input.copyTo(output) } }
                if (!tmp.renameTo(out)) {
                    out.delete()
                    check(tmp.renameTo(out)) { "No pude actualizar $rel" }
                }
                updated++
            }
            return Result(updatedFiles = updated, preservedFiles = preserved)
        } finally {
            stage.deleteRecursively()
        }
    }
}
