package io.shah.spaceslauncher.analytics

/** A crash as a code: the exception type and the first class of ours in the trace. Never the message, which can hold names. */
object Crashes {
    private const val OURS = "io.shah.spaceslauncher."

    fun event(e: Throwable): Event {
        val ours = e.stackTrace.firstOrNull { it.className.startsWith(OURS) }
        val where = ours?.className?.substringAfterLast('.')?.substringBefore('$')?.let(Privacy::code) ?: "system"
        return Event("crash", mapOf("type" to Privacy.code(e.javaClass.simpleName), "where" to where))
    }
}
