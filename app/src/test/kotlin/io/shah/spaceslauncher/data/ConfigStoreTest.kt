package io.shah.spaceslauncher.data

import org.junit.Assert.assertTrue
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConfigStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun emptyStoreEmitsNull() = runBlocking {
        val job = SupervisorJob()
        assertNull(ConfigStore(context, CoroutineScope(Dispatchers.IO + job)).config.first())
        job.cancelAndJoin()
    }

    @Test fun updatePersistsAcrossStoreInstances() = runBlocking {
        val job1 = SupervisorJob()
        val first = ConfigStore(context, CoroutineScope(Dispatchers.IO + job1))
        first.replace(Presets.initialConfig(setOf("work", "focus"), ThemeId.MONO))
        first.update { it.copy(currentId = "focus") }
        job1.cancelAndJoin()

        val job2 = SupervisorJob()
        val second = ConfigStore(context, CoroutineScope(Dispatchers.IO + job2))
        val c = second.config.first()!!
        assertEquals("focus", c.currentId)
        assertEquals(listOf("work", "focus"), c.spaces.map { it.id })
        job2.cancelAndJoin()
    }

    @Test fun corruptFileReadsAsFirstRunInsteadOfCrashing() = runBlocking {
        ConfigStore.file(context).apply { parentFile!!.mkdirs(); writeText("{ not json") }
        val job = SupervisorJob()
        assertNull(ConfigStore(context, CoroutineScope(Dispatchers.IO + job)).config.first())
        job.cancelAndJoin()
        assertTrue(java.io.File(ConfigStore.file(context).parentFile, "config.corrupt.json").exists())
    }
}
