package io.shah.spaceslauncher.analytics

import java.net.HttpURLConnection
import java.net.URL

/** Posts a batch to PostHog's /batch/ endpoint. Blocking: call it off the main thread. */
class HttpTransport(host: String) : (String) -> Boolean {
    private val url = URL(host.trimEnd('/') + "/batch/")

    override fun invoke(body: String): Boolean {
        val c = url.openConnection() as HttpURLConnection
        return try {
            c.requestMethod = "POST"
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray()) }
            c.responseCode in 200..299
        } finally {
            c.disconnect()
        }
    }
}
