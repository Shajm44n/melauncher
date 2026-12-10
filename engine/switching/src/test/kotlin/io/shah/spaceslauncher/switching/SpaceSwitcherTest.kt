package io.shah.spaceslauncher.switching

import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SpaceSwitcherTest {
    private fun cfg(vararg ids: String, current: String = ids.first(), home: String = ids.first()) =
        LauncherConfig(
            spaces = ids.map { Space(it, it.uppercase(), ThemeId.GLASS) },
            currentId = current, homeSpaceId = home, dock = emptyList(),
        )

    @Test fun selectUnknownIdIsNoOp() {
        val c = cfg("a", "b")
        assertSame(c, SpaceSwitcher.select(c, "zzz"))
        assertEquals("b", SpaceSwitcher.select(c, "b").currentId)
    }

    @Test fun nextWrapsAround() {
        assertEquals("a", SpaceSwitcher.next(cfg("a", "b", "c", current = "c")).currentId)
        assertEquals("b", SpaceSwitcher.next(cfg("a", "b", "c", current = "a")).currentId)
        assertEquals("c", SpaceSwitcher.previous(cfg("a", "b", "c", current = "a")).currentId)
    }

    @Test fun nextWithOneSpaceIsNoOp() {
        val c = cfg("a")
        assertEquals("a", SpaceSwitcher.next(c).currentId)
        assertEquals("a", SpaceSwitcher.previous(c).currentId)
    }

    @Test fun deleteCurrentMovesToHomeSpace() {
        val c = SpaceSwitcher.delete(cfg("a", "b", "c", current = "b", home = "c"), "b")
        assertEquals(listOf("a", "c"), c.spaces.map { it.id })
        assertEquals("c", c.currentId)
    }

    @Test fun deleteHomeSpaceMakesFirstRemainingHome() {
        val c = SpaceSwitcher.delete(cfg("a", "b", "c", current = "a", home = "a"), "a")
        assertEquals("b", c.homeSpaceId)
        assertEquals("b", c.currentId)
    }

    @Test fun deleteOtherKeepsCurrent() {
        val c = SpaceSwitcher.delete(cfg("a", "b", "c", current = "a"), "c")
        assertEquals("a", c.currentId)
    }

    @Test(expected = LastSpaceException::class)
    fun deleteLastSpaceThrows() {
        SpaceSwitcher.delete(cfg("a"), "a")
    }

    @Test fun currentFallsBackWhenIdMissing() {
        assertEquals("b", SpaceSwitcher.current(cfg("a", "b", current = "gone", home = "b")).id)
        assertEquals("a", SpaceSwitcher.current(cfg("a", "b", current = "gone", home = "gone")).id)
    }

    @Test fun nextFromStaleCurrentStartsAfterFallback() {
        assertEquals("b", SpaceSwitcher.next(cfg("a", "b", current = "gone", home = "a")).currentId)
    }

    @Test fun deleteSpaceDropsRules() {
        val r = io.shah.spaceslauncher.model.Rule("r1", "b", io.shah.spaceslauncher.model.Trigger.Wifi("Home"))
        val c = cfg("a", "b").copy(rules = listOf(r))
        assertEquals(emptyList<io.shah.spaceslauncher.model.Rule>(), SpaceSwitcher.delete(c, "b").rules)
    }
}
