package io.shah.spaceslauncher.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.ConfigJson
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.WallpaperSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class BackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val photos = File(context.filesDir, "wallpapers").apply { mkdirs() }
    private val config = Presets.initialConfig(setOf("work", "family"), ThemeId.GLASS).let { c ->
        c.copy(spaces = c.spaces.map { if (it.id == "family") it.copy(wallpaper = WallpaperSpec.Photo("kids.jpg")) else it })
    }

    private fun zipOf(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> entries.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
        return out.toByteArray()
    }

    @Test fun exportImportRoundTrip() {
        val bytes = byteArrayOf(1, 2, 3, 4)
        File(photos, "kids.jpg").writeBytes(bytes)
        val out = ByteArrayOutputStream()
        Backup.export(config, photos, out)

        File(photos, "kids.jpg").delete()
        val result = Backup.import(ByteArrayInputStream(out.toByteArray()), photos)
        assertEquals(config, result.getOrThrow())
        assertArrayEquals(bytes, File(photos, "kids.jpg").readBytes())
    }

    @Test fun backupCarriesHomePhotos() {
        val bytes = byteArrayOf(9, 8, 7)
        File(photos, "gran.jpg").writeBytes(bytes)
        val withPhotos = config.copy(spaces = config.spaces.map { if (it.id == "family") it.copy(photos = listOf("gran.jpg")) else it })
        val out = ByteArrayOutputStream()
        Backup.export(withPhotos, photos, out)
        File(photos, "gran.jpg").delete()
        Backup.import(ByteArrayInputStream(out.toByteArray()), photos).getOrThrow()
        assertArrayEquals(bytes, File(photos, "gran.jpg").readBytes())
    }

    @Test fun exportLeavesOutSwitchLog() {
        val config = config.copy(visits = listOf(io.shah.spaceslauncher.model.SpaceVisit("work", 5L)))
        val out = ByteArrayOutputStream()
        Backup.export(config, photos, out)
        assertEquals(emptyList<Any>(), Backup.import(ByteArrayInputStream(out.toByteArray()), photos).getOrThrow().visits)
    }

    @Test fun importRejectsGarbageAndKeepsConfig() = runBlocking {
        val job = SupervisorJob()
        val store = ConfigStore(context, CoroutineScope(Dispatchers.IO + job))
        store.replace(config)
        val result = Backup.import(ByteArrayInputStream(ByteArray(64) { it.toByte() }), photos)
        assertTrue(result.exceptionOrNull() is BackupError.NotABackup)
        assertEquals(config, store.config.first())
        job.cancelAndJoin()
    }

    @Test fun importRejectsNewerSchema() {
        val json = ConfigJson.format.encodeToString(LauncherConfig.serializer(), config.copy(schema = 99))
        val result = Backup.import(ByteArrayInputStream(zipOf("config.json" to json.toByteArray())), photos)
        assertTrue(result.exceptionOrNull() is BackupError.NewerVersion)
    }

    @Test fun importUpgradesAnOldBackupAndClearsAutoState() {
        val old = config.copy(schema = 1, rules = emptyList(),
            ruleState = io.shah.spaceslauncher.model.RuleState(listOf("x"), "work"),
            skips = listOf(io.shah.spaceslauncher.model.RuleSkip("x", 5L)),
            lastAuto = io.shah.spaceslauncher.model.AutoSwitch("work", "family", "r", 5L))
        val json = ConfigJson.format.encodeToString(LauncherConfig.serializer(), old)
        val got = Backup.import(ByteArrayInputStream(zipOf("config.json" to json.toByteArray())), photos).getOrThrow()
        assertEquals(LauncherConfig.SCHEMA, got.schema)
        assertTrue(got.rules.any { it.id == "work-weekdays" })
        assertEquals(io.shah.spaceslauncher.model.RuleState(), got.ruleState)
        assertEquals(emptyList<Any>(), got.skips)
        assertEquals(null, got.lastAuto)
    }

    @Test fun importRejectsInvalidConfig() {
        val bad = config.copy(currentId = "nope")
        val json = ConfigJson.format.encodeToString(LauncherConfig.serializer(), bad)
        val result = Backup.import(ByteArrayInputStream(zipOf("config.json" to json.toByteArray())), photos)
        assertTrue(result.exceptionOrNull() is BackupError.Invalid)
    }

    @Test fun importIgnoresPathTraversalEntries() {
        val json = ConfigJson.format.encodeToString(LauncherConfig.serializer(), config)
        val zip = zipOf("config.json" to json.toByteArray(), "photos/../../evil.txt" to byteArrayOf(9))
        assertTrue(Backup.import(ByteArrayInputStream(zip), photos).isSuccess)
        assertTrue(!File(context.filesDir, "evil.txt").exists() && !File(photos.parentFile!!.parentFile, "evil.txt").exists())
    }

    @Test fun importRejectsBlankIdOrName() {
        listOf(config.copy(spaces = config.spaces.map { if (it.id == "work") it.copy(name = "  ") else it }),
            config.copy(spaces = config.spaces.map { if (it.id == "family") it.copy(id = "") else it })).forEach { bad ->
            val json = io.shah.spaceslauncher.model.ConfigJson.format.encodeToString(io.shah.spaceslauncher.model.LauncherConfig.serializer(), bad)
            val result = Backup.import(ByteArrayInputStream(zipOf("config.json" to json.toByteArray())), photos)
            assertTrue(result.exceptionOrNull() is BackupError.Invalid)
        }
    }

    @Test fun truncatedZipSaysNotABackup() {
        val out = java.io.ByteArrayOutputStream()
        Backup.export(config, photos, out)
        val cut = out.toByteArray().copyOf(out.size() / 2)
        val error = Backup.import(ByteArrayInputStream(cut), photos).exceptionOrNull()
        assertTrue(error.toString(), error is BackupError)
    }

    @Test fun oversizedEntryIsRejected() {
        val big = ByteArray(5_000)
        val result = Backup.import(ByteArrayInputStream(zipOf("photos/a.jpg" to big)), photos, maxEntryBytes = 1_000)
        assertTrue(result.exceptionOrNull() is BackupError.Invalid)
    }
}
