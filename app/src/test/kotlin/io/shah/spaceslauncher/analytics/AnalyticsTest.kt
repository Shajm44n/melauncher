package io.shah.spaceslauncher.analytics

import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AnalyticsTest {
    @get:Rule val tmp = TemporaryFolder()
    private var now = 1_796_899_320_000L
    private val sent = mutableListOf<String>()
    private var up = true
    private fun analytics(key: String = "phc_test") =
        Analytics(tmp.root, key, "https://eu.i.posthog.com", appVersion = "0.1.0", sdk = 34, clock = { now }) { body -> sent += body; up }

    private val open = Event("app_list_opened", mapOf("style" to "spiral"))

    @Test fun nothingIsKeptWithoutConsent() {
        val a = analytics()
        a.track(open)
        assertEquals(emptyList<Event>(), a.pending())
    }

    @Test fun eventsAreKeptAcrossRestarts() {
        analytics().apply { consent = true; track(open) }
        assertEquals(listOf("app_list_opened"), analytics().pending().map { it.name })
    }

    @Test fun privacyGateRejectsAppNamesFreeTextAndUnknownEvents() {
        assertFalse(Privacy.allows(Event("app_opened", mapOf("surface" to "com.whatsapp"))))
        assertFalse(Privacy.allows(Event("app_opened", mapOf("surface" to "Mum's chat"))))
        assertFalse(Privacy.allows(Event("app_opened", mapOf("package" to "home"))))
        assertFalse(Privacy.allows(Event("typed_query", mapOf())))
        assertTrue(Privacy.allows(Event("app_opened", mapOf("surface" to "home", "style" to "list"))))
        val a = analytics().apply { consent = true }
        a.track(Event("app_opened", mapOf("surface" to "com.whatsapp")))
        assertEquals(emptyList<Event>(), a.pending())
    }

    @Test fun flushSendsAnAnonymousPostHogBatchAndClears() {
        val a = analytics().apply { consent = true }
        repeat(3) { a.track(open) }
        assertTrue(a.flush(force = true))
        val body = Json.parseToJsonElement(sent.single()).jsonObject
        assertEquals("phc_test", body["api_key"]!!.jsonPrimitive.content)
        val batch = body["batch"]!!.jsonArray
        assertEquals(3, batch.size)
        val first = batch[0].jsonObject
        assertEquals("app_list_opened", first["event"]!!.jsonPrimitive.content)
        assertEquals(a.installId, first["distinct_id"]!!.jsonPrimitive.content)
        val props = first["properties"] as JsonObject
        assertEquals(false, props["\$process_person_profile"]!!.jsonPrimitive.boolean)
        assertEquals("spiral", props["style"]!!.jsonPrimitive.content)
        assertEquals("0.1.0", props["app_version"]!!.jsonPrimitive.content)
        assertTrue(first.containsKey("timestamp"))
        assertEquals(emptyList<Event>(), a.pending())
    }

    @Test fun failedSendKeepsEvents() {
        up = false
        val a = analytics().apply { consent = true; track(open) }
        assertFalse(a.flush(force = true))
        assertEquals(1, a.pending().size)
    }

    @Test fun waitsForABatchUnlessForced() {
        val a = analytics().apply { consent = true; track(open) }
        assertFalse(a.flush())
        assertEquals(emptyList<String>(), sent)
        now += 7 * 3_600_000L
        assertTrue(a.flush())
    }

    @Test fun noKeyMeansNothingLeavesThePhone() {
        val a = analytics(key = "").apply { consent = true; track(open) }
        assertFalse(a.flush(force = true))
        assertEquals(emptyList<String>(), sent)
        assertEquals(1, a.pending().size) // still visible under "See what's collected"
    }

    @Test fun turningOffClearsAndResetGivesANewId() {
        val a = analytics().apply { consent = true; track(open) }
        val id = a.installId
        a.resetId()
        assertNotEquals(id, a.installId)
        assertEquals(emptyList<Event>(), a.pending())
        a.track(open); a.consent = false
        assertEquals(emptyList<Event>(), a.pending())
    }

    @Test fun queueIsCapped() {
        val a = analytics().apply { consent = true }
        repeat(Analytics.MAX_QUEUE + 20) { a.track(open) }
        assertEquals(Analytics.MAX_QUEUE, a.pending().size)
    }

    @Test fun snapshotOncePerDay() {
        val c = Presets.initialConfig(setOf("work", "family", "focus"), ThemeId.MONO)
        val a = analytics().apply { consent = true }
        a.snapshot(c); a.snapshot(c)
        val snaps = a.pending().filter { it.name == "daily_setup" }
        assertEquals(1, snaps.size)
        assertEquals(3, snaps[0].props["spaces"])
        assertEquals(0, snaps[0].props["custom_spaces"])
        now += 24 * 3_600_000L
        a.snapshot(c)
        assertEquals(2, a.pending().count { it.name == "daily_setup" })
    }
}
