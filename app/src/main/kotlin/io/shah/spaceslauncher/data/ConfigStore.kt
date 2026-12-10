package io.shah.spaceslauncher.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import io.shah.spaceslauncher.model.ConfigJson
import io.shah.spaceslauncher.model.LauncherConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** Where the launcher config lives. `null` means first run hasn't finished. */
interface ConfigRepository {
    val config: Flow<LauncherConfig?>
    suspend fun update(transform: (LauncherConfig) -> LauncherConfig)
    suspend fun replace(config: LauncherConfig)
}

/** The whole launcher config as one JSON file. */
class ConfigStore(
    context: Context,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
) : ConfigRepository {
    private val store: DataStore<LauncherConfig?> = DataStoreFactory.create(
        serializer = JsonSerializer,
        // An unreadable file must not crash-loop the home screen: keep a copy, then start over with first run.
        corruptionHandler = ReplaceFileCorruptionHandler {
            runCatching { file(context).copyTo(File(file(context).parentFile, "config.corrupt.json"), overwrite = true) }
            null
        },
        scope = scope,
        produceFile = { file(context) },
    )

    override val config: Flow<LauncherConfig?> = store.data

    override suspend fun update(transform: (LauncherConfig) -> LauncherConfig) {
        store.updateData { current -> current?.let(transform) }
    }

    override suspend fun replace(config: LauncherConfig) {
        store.updateData { config }
    }

    companion object {
        fun file(context: Context) = File(context.filesDir, "datastore/config.json")
    }

    private object JsonSerializer : Serializer<LauncherConfig?> {
        override val defaultValue: LauncherConfig? = null

        override suspend fun readFrom(input: InputStream): LauncherConfig? {
            val text = input.readBytes().decodeToString()
            if (text.isBlank()) return null
            return try {
                io.shah.spaceslauncher.model.Migrations.upgrade(ConfigJson.format.decodeFromString(LauncherConfig.serializer(), text))
            } catch (e: SerializationException) {
                throw CorruptionException("Unreadable config", e)
            }
        }

        override suspend fun writeTo(t: LauncherConfig?, output: OutputStream) {
            val text = t?.let { ConfigJson.format.encodeToString(LauncherConfig.serializer(), it) } ?: ""
            output.write(text.encodeToByteArray())
        }
    }
}
