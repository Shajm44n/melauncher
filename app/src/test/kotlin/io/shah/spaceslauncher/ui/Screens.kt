package io.shah.spaceslauncher.ui

import android.os.Process
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.apps.IconLoader
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow

/** S23 Ultra-sized screenshots (412×884 dp, xxhdpi) with sample data. */
const val S23 = "w412dp-h884dp-xxhdpi"

object Sample {
    fun app(label: String) = InstalledApp(AppRef("pkg.${label.lowercase()}", "Main"), label, Process.myUserHandle())
    val phone = app("Phone"); val messages = app("Messages"); val camera = app("Camera")
    val mail = app("Mail"); val calendar = app("Calendar"); val chat = app("Chat")
    val photos = app("Photos"); val music = app("Music"); val maps = app("Maps")
    val insta = app("Instagram"); val alarm = app("Alarm"); val news = app("News"); val fitness = app("Fitness")
    val audiobook = app("Audiobook"); val timer = app("Timer"); val calc = app("Calculator"); val chrome = app("Chrome")
    val gmail = app("Gmail"); val youtube = app("YouTube"); val whatsapp = app("WhatsApp"); val video = app("Video call")
    val all = listOf(alarm, audiobook, calc, calendar, camera, chat, chrome, fitness, gmail, insta, mail, maps,
        messages, music, news, phone, photos, timer, video, whatsapp, youtube).sortedBy { it.label.lowercase() }

    private val roleOf = mapOf(
        phone to Role.PHONE, messages to Role.MESSAGES, camera to Role.CAMERA, mail to Role.MAIL,
        calendar to Role.CALENDAR, chat to Role.CHAT, photos to Role.PHOTOS, music to Role.MUSIC, maps to Role.MAPS,
        alarm to Role.ALARM, news to Role.NEWS, fitness to Role.FITNESS, audiobook to Role.AUDIOBOOK, timer to Role.TIMER,
        video to Role.VIDEO_CALL,
    )
    val icons = IconLoader(drawables = { null }, roleOf = { roleOf[it] })

    fun state(spaceId: String, theme: ThemeId? = null): HomeUiState {
        val spaces = Presets.builtIn().map { if (theme != null) it.copy(theme = theme) else it }
        val space = spaces.first { it.id == spaceId }
        val pinned = when (spaceId) {
            "work" -> listOf(mail, calendar, chat, null)
            "family" -> listOf(messages, photos, video)
            "routine" -> listOf(alarm, fitness, music, news)
            "sleep" -> listOf(alarm, audiobook)
            else -> emptyList()
        }
        val dock = when (spaceId) {
            "sleep" -> listOf(phone, alarm, audiobook)
            "focus" -> listOf(phone, timer)
            else -> listOf(phone, messages, camera, maps)
        }
        val visible = if (spaceId == "focus") emptyList() else all
        return HomeUiState(
            space = space, spaces = spaces, pinned = pinned, dock = dock, allApps = visible,
            showChooseApps = pinned.isEmpty(),
            pauseApps = if (spaceId in setOf("work", "sleep")) setOf(insta.ref, youtube.ref) else emptySet(),
        )
    }
}

object NoActions : HomeActions {
    override fun onAppTap(app: InstalledApp) {}
    override fun onPauseCancel() {}
    override fun onPauseOpenNow() {}
    override fun onQuery(q: String) {}
    override fun onSelectSpace(id: String) {}
    override fun onNextSpace() {}
    override fun onPreviousSpace() {}
    override fun onOpenPicker() {}
    override fun onOpenDrawer() {}
    override fun onClosePicker() {}
    override fun onDismissHeld() {}
    override fun onDismissHint() {}
    override fun onHome() {}
    override fun onChooseApps() {}
    override fun onEditSpace(id: String) {}
    override fun onOpenSettings() {}
    override fun onWebSearch(query: String) {}
}

/** 10:42 on Thursday 10 December 2026, so screenshots are stable. */
const val FIXED_NOW = 1796899320000L

fun snap(name: String, content: @Composable () -> Unit) =
    captureRoboImage("build/outputs/roborazzi/$name.png") {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { content() }
    }
