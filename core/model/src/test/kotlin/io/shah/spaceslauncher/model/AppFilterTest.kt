package io.shah.spaceslauncher.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppFilterTest {
    data class App(val ref: AppRef, val label: String)

    private fun app(label: String, user: Long = 0) =
        App(AppRef("pkg.${label.lowercase()}", "Main", user), label)

    private val insta = app("Instagram")
    private val calendar = app("Calendar")
    private val calculator = app("Calculator")
    private val camera = app("Camera")
    private val all = listOf(insta, calendar, calculator, camera)
    private val base = Presets.builtIn().first { it.id == "work" }

    private fun search(space: Space, q: String, hiddenPkgs: Set<String> = emptySet()) =
        AppFilter.search(all, space, q, hiddenPkgs, { it.label }, { it.ref })

    @Test fun searchFindsHiddenOnlyOnExactLabel() {
        val space = base.copy(hidden = setOf(insta.ref))
        assertEquals(emptyList<App>(), search(space, "insta"))
        assertEquals(listOf(insta), search(space, "  instagram "))
    }

    @Test fun searchFindsRoleHiddenOnlyOnExactLabel() {
        assertEquals(emptyList<App>(), search(base, "insta", setOf("pkg.instagram")))
        assertEquals(listOf(insta), search(base, "Instagram", setOf("pkg.instagram")))
    }

    @Test fun searchMatchesVisibleBySubstring() {
        assertEquals(listOf(calculator, calendar), search(base, "cal"))
    }

    @Test fun blankSearchReturnsNothing() {
        assertEquals(emptyList<App>(), search(base, "  "))
    }

    @Test fun visibleExcludesHiddenAndHonoursHiddenAllExceptPinned() {
        val hidden = base.copy(hidden = setOf(insta.ref))
        // visible keeps the caller's (catalogue) order
        assertEquals(
            listOf(calendar, calculator, camera),
            AppFilter.visible(all, hidden, emptySet(), emptySet()) { it.ref },
        )
        val focus = base.copy(hiddenAllExceptPinned = true)
        assertEquals(listOf(camera), AppFilter.visible(all, focus, setOf(camera.ref), emptySet()) { it.ref })
        assertEquals(
            listOf(calendar, calculator, camera),
            AppFilter.visible(all, base, emptySet(), setOf("pkg.instagram")) { it.ref },
        )
    }

    @Test fun filterKeepsBothAppsWithSameLabel() {
        val personal = app("Gmail", 0)
        val work = app("Gmail", 10)
        val list = AppFilter.visible(listOf(personal, work), base, emptySet(), emptySet()) { it.ref }
        assertEquals(2, list.size)
        assertEquals(2, AppFilter.search(listOf(personal, work), base, "gma", emptySet(), { it.label }, { it.ref }).size)
    }
}
