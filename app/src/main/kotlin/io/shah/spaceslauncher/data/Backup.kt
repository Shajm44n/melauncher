package io.shah.spaceslauncher.data

import io.shah.spaceslauncher.model.ConfigJson
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.WallpaperSpec
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

sealed class BackupError(message: String) : Exception(message) {
    class NotABackup : BackupError("That file isn't a Spaces backup.")
    class NewerVersion : BackupError("This backup was made by a newer version of Spaces. Update the app first.")
    class Invalid(why: String) : BackupError("This backup is damaged: $why.")
}

/** A backup is a zip: `config.json` plus `photos/<name>` for every photo wallpaper. */
object Backup {
    const val MAX_ENTRY = 40 * 1024 * 1024
    private const val CONFIG = "config.json"
    private const val PHOTOS = "photos/"

    fun export(config: LauncherConfig, photos: File, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(CONFIG))
            // The switch log stays on the phone: it is a record of when you changed Space.
            zip.write(ConfigJson.format.encodeToString(LauncherConfig.serializer(), config.copy(visits = emptyList())).encodeToByteArray())
            zip.closeEntry()
            photoNames(config).map { File(photos, it) }.filter { it.isFile }.forEach { f ->
                zip.putNextEntry(ZipEntry(PHOTOS + f.name))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** Validates fully before touching [photos]; on failure nothing is written. */
    fun import(input: InputStream, photos: File, maxEntryBytes: Int = MAX_ENTRY): Result<LauncherConfig> = runCatching {
        var configText: String? = null
        val staged = mutableMapOf<String, ByteArray>()
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    when {
                        e.name == CONFIG -> configText = zip.readLimited(maxEntryBytes).decodeToString()
                        e.name.startsWith(PHOTOS) && !e.isDirectory -> {
                            val name = e.name.removePrefix(PHOTOS)
                            if (safeName(name)) staged[name] = zip.readLimited(maxEntryBytes)
                        }
                    }
                }
            }
        } catch (e: java.io.IOException) { // ZipException, a cut-off file (EOF)…
            throw BackupError.NotABackup()
        }
        val text = configText ?: throw BackupError.NotABackup()
        val schema = Regex("\"schema\"\\s*:\\s*(\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull()
        if (schema != null && schema > LauncherConfig.SCHEMA) throw BackupError.NewerVersion()
        val config = try {
            ConfigJson.format.decodeFromString(LauncherConfig.serializer(), text)
        } catch (e: Exception) {
            throw BackupError.NotABackup()
        }.let { io.shah.spaceslauncher.model.Migrations.upgrade(it) }
            // Switching state belongs to the phone it was saved on, not to this one.
            .copy(ruleState = io.shah.spaceslauncher.model.RuleState(), skips = emptyList(), lastAuto = null)
        validate(config)
        photos.mkdirs()
        photoNames(config).forEach { name -> staged[name]?.let { File(photos, name).writeBytes(it) } }
        config
    }

    /** Reads one zip entry, refusing more than [max] bytes (a zip bomb or a huge file). */
    private fun ZipInputStream.readLimited(max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = read(buf)
            if (n < 0) break
            if (out.size() + n > max) throw BackupError.Invalid("a file in it is too large")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun validate(c: LauncherConfig) {
        if (c.spaces.isEmpty()) throw BackupError.Invalid("it has no Spaces")
        if (c.spaces.any { it.id.isBlank() || it.id.length > 64 }) throw BackupError.Invalid("a Space has no id")
        if (c.spaces.any { it.name.isBlank() || it.name.length > 60 }) throw BackupError.Invalid("a Space has no name")
        val ids = c.spaces.map { it.id }
        if (ids.toSet().size != ids.size) throw BackupError.Invalid("two Spaces share an id")
        if (c.currentId !in ids) throw BackupError.Invalid("the current Space is missing")
        if (c.homeSpaceId !in ids) throw BackupError.Invalid("the home Space is missing")
    }

    private fun safeName(name: String) =
        name.isNotEmpty() && !name.contains('/') && !name.contains('\\') && name != "." && name != ".."

    private fun photoNames(c: LauncherConfig) =
        (c.spaces.mapNotNull { (it.wallpaper as? WallpaperSpec.Photo)?.fileName } + c.spaces.flatMap { it.photos }).filter(::safeName).toSet()
}
