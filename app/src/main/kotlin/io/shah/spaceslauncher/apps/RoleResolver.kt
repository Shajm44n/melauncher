package io.shah.spaceslauncher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.RoleGroup

interface RoleLookup {
    fun appFor(role: Role): InstalledApp?
    fun packagesFor(group: RoleGroup): Set<String>
}

/** Maps a [Role] to an installed app, and a [RoleGroup] to installed package names. */
class RoleResolver(context: Context, private val catalog: AppCatalog) : RoleLookup {
    private val pm = context.packageManager

    // Lookups ask PackageManager (binder calls); cache them until the installed apps change.
    private var cachedFor: List<InstalledApp>? = null
    private val roleCache = mutableMapOf<Role, InstalledApp?>()
    private val groupCache = mutableMapOf<RoleGroup, Set<String>>()

    @Synchronized private fun fresh() {
        val apps = catalog.apps.value
        if (cachedFor !== apps) { cachedFor = apps; roleCache.clear(); groupCache.clear() }
    }

    override fun appFor(role: Role): InstalledApp? = synchronized(this) {
        fresh()
        if (role in roleCache) roleCache[role] else lookup(role).also { roleCache[role] = it }
    }

    override fun packagesFor(group: RoleGroup): Set<String> = synchronized(this) {
        fresh()
        groupCache.getOrPut(group) { lookupGroup(group) }
    }

    private fun lookup(role: Role): InstalledApp? {
        intentFor(role)?.let { intent -> fromIntent(intent)?.let { return it } }
        return listFor(role).firstNotNullOfOrNull { catalog.findPackage(it) }
    }

    private fun lookupGroup(group: RoleGroup): Set<String> = when (group) {
        RoleGroup.SOCIAL -> SOCIAL.filterTo(mutableSetOf()) { catalog.findPackage(it) != null }
        RoleGroup.WORK_MAIL -> {
            val installed = MAIL_APPS.filter { catalog.findPackage(it) != null }
            // Only with two or more mail apps: the one not used for "mail" counts as work mail.
            if (installed.size < 2) emptySet() else (installed - setOfNotNull(appFor(Role.MAIL)?.ref?.pkg)).toSet()
        }
    }

    /** The system's default handler if it's installed, else the first installed handler. */
    private fun fromIntent(intent: Intent): InstalledApp? {
        val default = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        default?.let { catalog.findPackage(it) }?.let { return it }
        return pm.queryIntentActivities(intent, 0)
            .firstNotNullOfOrNull { catalog.findPackage(it.activityInfo.packageName) }
    }

    private fun intentFor(role: Role): Intent? = when (role) {
        Role.PHONE -> Intent(Intent.ACTION_DIAL)
        Role.MESSAGES -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
        Role.CAMERA -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        Role.MAIL -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        Role.CALENDAR -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
        Role.BROWSER -> Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
        Role.MAPS -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0"))
        Role.ALARM -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
        Role.TIMER -> Intent(AlarmClock.ACTION_SET_TIMER)
        Role.MUSIC -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
        Role.PHOTOS -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)
        else -> null
    }

    private fun listFor(role: Role): List<String> = when (role) {
        Role.CHAT -> listOf("com.whatsapp", "org.telegram.messenger", "org.thoughtcrime.securesms", "com.google.android.apps.messaging")
        Role.DOCS -> listOf("com.google.android.apps.docs", "com.microsoft.office.officehubrow", "com.google.android.apps.docs.editors.docs")
        Role.VIDEO_CALL -> listOf("com.google.android.apps.tachyon", "com.whatsapp", "us.zoom.videomeetings", "com.microsoft.teams")
        Role.FITNESS -> listOf("com.sec.android.app.shealth", "com.google.android.apps.fitness", "com.strava")
        Role.NEWS -> listOf("com.google.android.apps.magazines", "flipboard.app", "com.microsoft.amp.apps.bingnews")
        Role.WALLET -> listOf("com.google.android.apps.walletnfcrel", "com.samsung.android.spay", "com.samsung.android.samsungpay.gear")
        Role.TRANSLATE -> listOf("com.google.android.apps.translate", "com.microsoft.translator", "com.deepl.mobiletranslator")
        Role.AUDIOBOOK -> listOf("com.audible.application", "com.google.android.apps.podcasts", "com.spotify.music", "com.storytel")
        Role.MUSIC -> listOf("com.spotify.music", "com.google.android.apps.youtube.music")
        Role.TIMER, Role.ALARM -> listOf("com.sec.android.app.clockpackage", "com.google.android.deskclock")
        Role.PHOTOS -> listOf("com.sec.android.gallery3d", "com.google.android.apps.photos")
        Role.CALENDAR -> listOf("com.samsung.android.calendar", "com.google.android.calendar")
        else -> emptyList()
    }

    companion object {
        val SOCIAL = listOf(
            "com.instagram.android", "com.facebook.katana", "com.zhiliaoapp.musically", "com.twitter.android",
            "com.snapchat.android", "com.google.android.youtube", "com.reddit.frontpage",
        )
        val MESSENGERS = setOf("com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thoughtcrime.securesms", "com.facebook.orca")
        val MAIL_APPS = listOf("com.microsoft.office.outlook", "com.google.android.gm", "com.samsung.android.email.provider")
    }
}
