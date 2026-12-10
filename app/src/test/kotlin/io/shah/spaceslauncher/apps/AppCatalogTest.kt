package io.shah.spaceslauncher.apps

import android.os.UserHandle
import io.shah.spaceslauncher.apps.FakeAppSource.Companion.app
import io.shah.spaceslauncher.model.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppCatalogTest {
    @Test fun appsAreSortedByLabel() {
        val catalog = AppCatalog(FakeAppSource(listOf(app("maps"), app("Camera"), app("alarm"))))
        assertEquals(listOf("alarm", "Camera", "maps"), catalog.apps.value.map { it.label })
    }

    @Test fun catalogDropsUninstalledAppFromResolvedSlots() {
        val insta = app("Instagram")
        val source = FakeAppSource(listOf(insta, app("Camera")))
        val catalog = AppCatalog(source)
        assertEquals(insta, catalog.find(insta.ref))
        source.apps = listOf(app("Camera"))
        source.changed()
        assertNull(catalog.find(insta.ref))
        assertNull(catalog.resolve(Slot.Fixed(insta.ref)) { null })
    }

    @Test fun refsDistinguishSameComponentAcrossUsers() {
        val personal = app("Gmail")
        val work = app("Gmail", user = UserHandle.getUserHandleForUid(10 * 100000), serial = 10)
        val catalog = AppCatalog(FakeAppSource(listOf(personal, work)))
        assertEquals(2, catalog.apps.value.size)
        assertEquals(work, catalog.resolve(Slot.Fixed(work.ref)) { null })
        assertEquals(personal, catalog.resolve(Slot.Fixed(personal.ref)) { null })
    }

    @Test fun launchGoesThroughSource() {
        val cam = app("Camera")
        val source = FakeAppSource(listOf(cam))
        AppCatalog(source).launch(cam)
        assertEquals(listOf(cam.ref), source.launched)
    }
}
