package io.shah.spaceslauncher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.apps.FakeAppSource.Companion.app
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.RoleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class RoleResolverTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun handles(intent: Intent, pkg: String) {
        val ri = ResolveInfo().apply { activityInfo = ActivityInfo().apply { packageName = pkg; name = "$pkg.Main" } }
        shadowOf(context.packageManager).addResolveInfoForIntent(intent, ri)
    }

    @Test fun roleResolvesToInstalledHandler() {
        val dial = Intent(Intent.ACTION_DIAL)
        handles(dial, "com.not.installed")
        handles(dial, "com.samsung.android.dialer")
        val dialer = app("Phone", pkg = "com.samsung.android.dialer")
        val resolver = RoleResolver(context, AppCatalog(FakeAppSource(listOf(dialer, app("Camera")))))
        assertEquals(dialer, resolver.appFor(Role.PHONE))
    }

    @Test fun mailResolvesViaMailtoIntent() {
        handles(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), "com.google.android.gm")
        val gmail = app("Gmail", pkg = "com.google.android.gm")
        assertEquals(gmail, RoleResolver(context, AppCatalog(FakeAppSource(listOf(gmail)))).appFor(Role.MAIL))
    }

    @Test fun listRoleTakesFirstInstalledFromItsList() {
        val telegram = app("Telegram", pkg = "org.telegram.messenger")
        val whatsapp = app("WhatsApp", pkg = "com.whatsapp")
        val resolver = RoleResolver(context, AppCatalog(FakeAppSource(listOf(telegram, whatsapp))))
        assertEquals(whatsapp, resolver.appFor(Role.CHAT))
    }

    @Test fun roleWithNoAppReturnsNull() {
        val resolver = RoleResolver(context, AppCatalog(FakeAppSource(listOf(app("Camera")))))
        assertNull(resolver.appFor(Role.AUDIOBOOK))
    }

    @Test fun socialGroupContainsOnlyInstalled() {
        val catalog = AppCatalog(FakeAppSource(listOf(
            app("Instagram", pkg = "com.instagram.android"), app("YouTube", pkg = "com.google.android.youtube"), app("Camera"),
        )))
        assertEquals(setOf("com.instagram.android", "com.google.android.youtube"), RoleResolver(context, catalog).packagesFor(RoleGroup.SOCIAL))
    }

    @Test fun workMailIsTheMailAppNotChosenForMailRole() {
        handles(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), "com.google.android.gm")
        val catalog = AppCatalog(FakeAppSource(listOf(
            app("Gmail", pkg = "com.google.android.gm"), app("Outlook", pkg = "com.microsoft.office.outlook"),
        )))
        assertEquals(setOf("com.microsoft.office.outlook"), RoleResolver(context, catalog).packagesFor(RoleGroup.WORK_MAIL))
    }

    @Test fun lookupsAreCachedUntilAppsChange() {
        val dial = Intent(Intent.ACTION_DIAL)
        handles(dial, "com.samsung.android.dialer")
        val dialer = app("Phone", pkg = "com.samsung.android.dialer")
        val other = app("Dialer", pkg = "com.other.dialer")
        val source = FakeAppSource(listOf(dialer, other))
        val catalog = AppCatalog(source)
        val resolver = RoleResolver(context, catalog)
        assertEquals(dialer, resolver.appFor(Role.PHONE))
        shadowOf(context.packageManager).removeResolveInfosForIntent(dial, "com.samsung.android.dialer")
        handles(dial, "com.other.dialer")
        assertEquals(dialer, resolver.appFor(Role.PHONE)) // same apps: no new PackageManager query
        source.apps = listOf(other); catalog.refresh()
        assertEquals(other, resolver.appFor(Role.PHONE))
    }
}
