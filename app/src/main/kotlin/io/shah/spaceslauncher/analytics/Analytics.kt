package io.shah.spaceslauncher.analytics

import io.shah.spaceslauncher.model.LauncherConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

/**
 * Opt-in usage stats. Nothing is kept until [consent] is on; turning it off deletes what's waiting. Events wait in a
 * small file and go to PostHog ([host]/batch/) in batches, under a random install id with no person profile.
 * With no [key] (as in builds made without one) nothing leaves the phone, and what was kept can still be viewed.
 * [send] posts a JSON body and says whether it was accepted; it is called on the caller's thread.
 */
class Analytics(
    dir: File,
    private val key: String,
    private val host: String,
    private val appVersion: String,
    private val sdk: Int,
    private val clock: () -> Long = System::currentTimeMillis,
    private val send: (String) -> Boolean,
) {
    private val root = File(dir, "analytics").apply { mkdirs() }
    private val queueFile = File(root, "queue.jsonl")
    private val consentFile = File(root, "consent")
    private val idFile = File(root, "id")
    private val dayFile = File(root, "setup-day")
    private val queue = ArrayDeque<Pair<Event, Long>>()

    init { load() }

    /** Sending is set up in this build. */
    val configured: Boolean get() = key.isNotBlank()

    var consent: Boolean
        @Synchronized get() = consentFile.exists()
        @Synchronized set(on) {
            if (on) consentFile.writeText("yes") else { consentFile.delete(); clear() }
        }

    val installId: String
        @Synchronized get() = idFile.takeIf { it.exists() }?.readText()?.trim()?.takeIf { it.isNotEmpty() }
            ?: UUID.randomUUID().toString().also { idFile.writeText(it) }

    @Synchronized
    fun track(e: Event) {
        if (!consent || !Privacy.allows(e)) return
        queue.addLast(e to clock())
        while (queue.size > MAX_QUEUE) queue.removeFirst()
        save()
    }

    /** What's waiting to be sent, oldest first. */
    @Synchronized
    fun pending(): List<Event> = queue.map { it.first }

    /** The setup summary, at most once a calendar day. */
    @Synchronized
    fun snapshot(c: LauncherConfig) {
        if (!consent) return
        val day = Instant.ofEpochMilli(clock()).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        if (dayFile.exists() && dayFile.readText() == day) return
        track(ConfigEvents.setup(c))
        dayFile.writeText(day)
    }

    /** Sends what's waiting once there's a batch ([BATCH] events or one [MAX_WAIT_MS] old), or now if [force]. */
    @Synchronized
    fun flush(force: Boolean = false): Boolean {
        if (!consent || !configured || queue.isEmpty()) return false
        if (!force && queue.size < BATCH && clock() - queue.first().second < MAX_WAIT_MS) return false
        val batch = queue.toList()
        val ok = runCatching { send(body(batch)) }.getOrDefault(false)
        if (ok) { repeat(batch.size) { queue.removeFirst() }; save() }
        return ok
    }

    /** A new random id; what's waiting is deleted. */
    @Synchronized
    fun resetId() {
        idFile.writeText(UUID.randomUUID().toString())
        clear()
    }

    private fun clear() { queue.clear(); save() }

    private fun body(batch: List<Pair<Event, Long>>): String = buildJsonObject {
        put("api_key", key)
        put("batch", buildJsonArray {
            batch.forEach { (e, at) ->
                add(buildJsonObject {
                    put("event", e.name)
                    put("distinct_id", installId)
                    put("timestamp", Instant.ofEpochMilli(at).toString())
                    put("properties", buildJsonObject {
                        e.props.forEach { (k, v) -> put(k, v.json()) }
                        put("app_version", appVersion)
                        put("android_sdk", sdk)
                        put("\$process_person_profile", false)
                    })
                })
            }
        })
    }.toString()

    private fun Any.json(): JsonPrimitive = when (this) { is Boolean -> JsonPrimitive(this); is Number -> JsonPrimitive(this); else -> JsonPrimitive(toString()) }

    private fun save() {
        queueFile.writeText(queue.joinToString("") { (e, at) ->
            buildJsonObject {
                put("n", e.name); put("t", at)
                put("p", JsonObject(e.props.mapValues { it.value.json() }))
            }.toString() + "\n"
        })
    }

    private fun load() {
        if (!queueFile.exists()) return
        queueFile.readLines().filter { it.isNotBlank() }.forEach { line ->
            runCatching {
                val o = Json.parseToJsonElement(line).jsonObject
                val props = o["p"]!!.jsonObject.mapValues { (_, v) ->
                    val p = v.jsonPrimitive
                    if (p.isString) p.content else p.booleanOrNull ?: p.longOrNull?.let { if (it in Int.MIN_VALUE..Int.MAX_VALUE) it.toInt() else it } ?: p.content
                }
                queue.addLast(Event(o["n"]!!.jsonPrimitive.content, props) to o["t"]!!.jsonPrimitive.longOrNull!!)
            }
        }
    }

    companion object {
        const val MAX_QUEUE = 500
        const val BATCH = 20
        const val MAX_WAIT_MS = 6 * 3_600_000L
    }
}
