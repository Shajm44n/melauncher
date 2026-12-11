package io.shah.spaceslauncher.data

import android.content.Context
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.Recents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The apps you opened last, kept on the phone only (never in backups or analytics): one small line of text in
 * private storage, read once at start and written when you open an app.
 */
class RecentsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("recents", Context.MODE_PRIVATE)
    private val _recent = MutableStateFlow(read())
    val recent: StateFlow<List<AppRef>> = _recent

    @Synchronized fun record(ref: AppRef) {
        val next = Recents.push(_recent.value, ref)
        if (next == _recent.value) return
        _recent.value = next
        prefs.edit().putString(KEY, next.joinToString("\n") { encode(it) }).apply()
    }

    @Synchronized fun clear() {
        _recent.value = emptyList()
        prefs.edit().remove(KEY).apply()
    }

    private fun read(): List<AppRef> =
        prefs.getString(KEY, null).orEmpty().lineSequence().mapNotNull(::decode).take(Recents.KEEP).toList()

    private companion object {
        const val KEY = "list"
        // pkg, activity and profile number, separated by a tab (neither a package nor a class name can hold one).
        fun encode(r: AppRef) = "${r.pkg}\t${r.activity}\t${r.userSerial}"
        fun decode(line: String): AppRef? {
            val p = line.split('\t')
            if (p.size != 3 || p[0].isBlank() || p[1].isBlank()) return null
            return AppRef(p[0], p[1], p[2].toLongOrNull() ?: return null)
        }
    }
}
