package io.shah.spaceslauncher.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentsTest {
    private fun r(n: String) = AppRef("pkg.$n", "Main")
    private val a = r("a"); private val b = r("b"); private val c = r("c")

    @Test fun theLatestComesFirst() = assertEquals(listOf(c, b, a), Recents.push(Recents.push(Recents.push(emptyList(), a), b), c))

    @Test fun anAppOpenedAgainMovesUpInsteadOfRepeating() = assertEquals(listOf(a, c, b), Recents.push(listOf(c, b, a), a))

    @Test fun onlyTheLatestAreKept() {
        val many = (1..30).map { r("app$it") }
        val list = many.fold(emptyList<AppRef>()) { acc, x -> Recents.push(acc, x) }
        assertEquals(Recents.KEEP, list.size)
        assertEquals(many.last(), list.first())
    }

    /** Only apps this Space shows count, so a hidden or paused-away app never appears among the recent ones. */
    @Test fun shownAreTheRecentOnesThisSpaceStillHas() {
        val visible = listOf(a, c)
        assertEquals(listOf(c, a), Recents.shown(listOf(c, b, a), visible, { it }))
    }

    @Test fun atMostSixAreShown() {
        val apps = (1..10).map { r("x$it") }
        assertEquals(Recents.SHOWN, Recents.shown(apps, apps, { it }).size)
        assertEquals(6, Recents.SHOWN)
    }

    @Test fun nothingRecentShowsNothing() = assertEquals(emptyList<AppRef>(), Recents.shown(emptyList(), listOf(a), { it }))

    @Test fun anAppNoLongerInstalledIsSkipped() = assertEquals(listOf(a), Recents.shown(listOf(b, a), listOf(a), { it }))
}
