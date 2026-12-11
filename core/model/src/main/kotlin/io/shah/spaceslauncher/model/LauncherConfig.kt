package io.shah.spaceslauncher.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class ThemeId { GLASS, BLACK, MONO, ART, NIGHT, FROST, HEARTH }

/** What an app is for. Presets pin roles; the app module resolves each to an installed app. */
@Serializable
enum class Role {
    PHONE, MESSAGES, CAMERA, MAIL, CALENDAR, CHAT, DOCS, PHOTOS, VIDEO_CALL,
    ALARM, TIMER, FITNESS, MUSIC, NEWS, AUDIOBOOK, BROWSER, MAPS, WALLET, TRANSLATE,
}

/** A family of apps (resolved to installed packages by the app module). */
@Serializable
enum class RoleGroup { SOCIAL, WORK_MAIL }

/** One launchable activity for one user profile (personal, work profile, Secure Folder). */
@Serializable
data class AppRef(val pkg: String, val activity: String, val userSerial: Long = 0)

@Serializable
sealed interface Slot {
    @Serializable @SerialName("role")
    data class ForRole(val role: Role) : Slot

    @Serializable @SerialName("app")
    data class Fixed(val app: AppRef) : Slot
}

@Serializable
sealed interface WallpaperSpec {
    @Serializable @SerialName("art")
    data object ThemeArt : WallpaperSpec

    @Serializable @SerialName("photo")
    data class Photo(val fileName: String) : WallpaperSpec
}

/** What the phone does when it rings in a Space. KEEP leaves it as it was. */
@Serializable
enum class SoundMode { KEEP, RING, VIBRATE, SILENT }

/** A Space's sound: ring mode and, optionally, its own ringtone (a content URI). */
@Serializable
data class SoundRule(val mode: SoundMode = SoundMode.KEEP, val ringtone: String? = null)

@Serializable
data class QuietRule(val enabled: Boolean = false, val allow: Allow = Allow.STARRED) {
    @Serializable
    enum class Allow { NONE, STARRED, REPEAT_CALLERS }
}

@Serializable
data class Space(
    val id: String,
    val name: String,
    val theme: ThemeId,
    val wallpaper: WallpaperSpec = WallpaperSpec.ThemeArt,
    val pinned: List<Slot> = emptyList(),
    val dockOverride: List<Slot>? = null,
    val hidden: Set<AppRef> = emptySet(),
    val hiddenRoles: Set<RoleGroup> = emptySet(),
    val hiddenAllExceptPinned: Boolean = false,
    val pauseApps: Set<AppRef> = emptySet(),
    val pauseRoles: Set<RoleGroup> = emptySet(),
    val pauseSeconds: Int = 3,
    val quiet: QuietRule = QuietRule(),
    /** Package name → role glyph name chosen by the user. */
    val iconOverrides: Map<String, String> = emptyMap(),
    val search: SearchStyle = SearchStyle(),
    /** Length of a focus session when this Space is entered; 0 = no timer. */
    val focusMinutes: Int = 0,
    /** This Space's own app for a role (browser, mail, music, maps, camera); others use the phone's usual app. */
    val roleApps: Map<Role, AppRef> = emptyMap(),
    /** Show recent notifications on this Space's home (when notifications on home are on). */
    val feed: Boolean = true,
    val sound: SoundRule = SoundRule(),
    /** A third-party icon pack's package for this Space; null keeps the theme's icons. */
    val iconPack: String? = null,
    /** How this Space opens its app list; null = its default ([access]). */
    val appAccess: AppAccess? = null,
    /** Photos (file names in app storage) the Hearth look shows behind home, in order. */
    val photos: List<String> = emptyList(),
    /** Until there are [photos], the Hearth look shows a real photo for the time of day (else its drawn sky). */
    val timePhotos: Boolean = false,
    /** The Monochrome look draws Home's sky behind home (it follows the hour) instead of its soft colours. */
    val drawnSky: Boolean = false,
    /** Android widgets on this Space's home, top to bottom. */
    val widgets: List<WidgetRef> = emptyList(),
)

/** A widget placed on a Space: its system id, its provider (a flattened ComponentName) and its height. */
@Serializable
data class WidgetRef(val id: Int, val provider: String, val heightDp: Int = 180)

/** Most widgets a Space holds. */
const val MAX_WIDGETS = 4

/** This Space with [ref] added at the bottom, or null when it already has [MAX_WIDGETS]. */
fun Space.plusWidget(ref: WidgetRef): Space? = if (widgets.size >= MAX_WIDGETS) null else copy(widgets = widgets + ref)

/** The Hearth look (Home) sits on a real photo for the time of day until you add your own. */
val Space.showsTimePhotos: Boolean
    get() = timePhotos && photos.isEmpty() && theme == ThemeId.HEARTH

/** The Monochrome look (Work) draws Home's sky, which follows the hour. */
val Space.showsDrawnSky: Boolean
    get() = drawnSky && theme == ThemeId.MONO

/** Black text and Night are about fewer distractions, so they show no widgets. */
val Space.showsWidgets: Boolean get() = theme != ThemeId.BLACK && theme != ThemeId.NIGHT

/** Ways of opening a Space's app list. */
@Serializable
enum class AppAccess { LIST, DRAWER, SPIRAL, SEARCH, WHEEL, TILES, GLASS }

/** The Space's way of opening apps: its own choice, else the default for its kind, else for its look. */
val Space.access: AppAccess
    get() = appAccess ?: when (id) {
        "work" -> AppAccess.LIST
        "family" -> AppAccess.DRAWER
        "travel" -> AppAccess.GLASS
        "routine" -> AppAccess.SPIRAL
        "focus", "detox" -> AppAccess.SEARCH
        "sleep", "workout" -> AppAccess.WHEEL
        "drive" -> AppAccess.TILES
        else -> when (theme) {
            ThemeId.GLASS, ThemeId.FROST -> AppAccess.GLASS
            ThemeId.HEARTH -> AppAccess.DRAWER
            ThemeId.ART -> AppAccess.SPIRAL
            ThemeId.NIGHT -> AppAccess.WHEEL
            ThemeId.BLACK, ThemeId.MONO -> AppAccess.LIST
        }
    }

/** Where a Space shows its search bar on the home screen. HIDDEN: no bar, swipe up still searches. */
@Serializable
enum class SearchBar { TOP, BOTTOM, HIDDEN }

/** A Space's own search: where the bar sits, the words in it, and whether it offers a web search. */
@Serializable
data class SearchStyle(
    val bar: SearchBar = SearchBar.BOTTOM,
    /** Placeholder text; blank means "Search". */
    val hint: String = "",
    val web: Boolean = true,
) {
    val hintText: String get() = hint.ifBlank { "Search" }
}

/** The user switched to [spaceId] at [atMs]. */
@Serializable
data class SpaceVisit(val spaceId: String, val atMs: Long)

@Serializable
data class LauncherConfig(
    val schema: Int = SCHEMA,
    val spaces: List<Space>,
    val currentId: String,
    val homeSpaceId: String,
    val dock: List<Slot>,
    val dockEnabled: Boolean = true,
    val threeFingerSwipe: Boolean = true,
    /** How many fingers the Space swipe takes: 2 (default) or 3. */
    val swipeFingers: Int = 2,
    /** Double-tap on empty home locks the phone (through the Accessibility service). */
    val doubleTapLock: Boolean = false,
    /** Theme backgrounds drift and follow the phone's tilt while home is on screen. */
    val liveBackgrounds: Boolean = true,
    val firstRunDone: Boolean = false,
    val gestureHintShown: Boolean = false,
    /** When the current Space was entered (epoch ms; 0 = unknown), so "time in Space" survives a restart. */
    val enteredAtMs: Long = 0,
    /** The Space left on the last switch, for "end focus early". */
    val previousId: String? = null,
    /** Recent Space switches, oldest first, so app use can be counted for the Space on screen. */
    val visits: List<SpaceVisit> = emptyList(),
    /** Suggestions the user said no to (by [Suggestion.id]); they never come back. */
    val dismissedTips: Set<String> = emptySet(),
    /** Notifications on home (feed and badges); needs notification access. */
    val notesOnHome: Boolean = false,
    /** Automatic switching rules, highest priority first. */
    val rules: List<Rule> = emptyList(),
    val ruleState: RuleState = RuleState(),
    /** Minutes of warning before a scheduled switch; 0 = none. */
    val headsUpMinutes: Int = 5,
    val skips: List<RuleSkip> = emptyList(),
    val lastAuto: AutoSwitch? = null,
) {
    companion object { const val SCHEMA = 5 }
}

/** The Space's dock: its override or the shared dock, with Phone always in slot 1. */
fun Space.effectiveDock(config: LauncherConfig): List<Slot> {
    val phone = Slot.ForRole(Role.PHONE)
    return listOf(phone) + (dockOverride ?: config.dock).filter { it != phone }
}

object ConfigJson {
    val format: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "kind"
    }
}
