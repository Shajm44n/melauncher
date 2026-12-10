package io.shah.spaceslauncher.learn

import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.Suggestion
import io.shah.spaceslauncher.model.TipKind
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SuggestionsTest {
    private val config = Presets.initialConfig(setOf("work"))
    private val tip = Suggestion(TipKind.PIN, "work", AppRef("com.slack", "a"), "Pin Slack to Work", "Opened 8 times here this week", 8)
    private var now = 0L
    private var computed = 0
    private val suggestions = Suggestions(clock = { now }) { computed++; Tips(access = true, list = listOf(tip)) }

    @Test fun refreshComputesOnceInSixHours() = runTest {
        suggestions.refresh(config)
        now += 60 * 60_000L
        suggestions.refresh(config)
        assertEquals(1, computed)
        now += 6 * 60 * 60_000L
        suggestions.refresh(config)
        assertEquals(2, computed)
    }

    @Test fun forcedRefreshAlwaysComputes() = runTest {
        suggestions.refresh(config)
        suggestions.refresh(config, force = true)
        assertEquals(2, computed)
    }

    @Test fun checksAgainWhileAccessIsMissing() = runTest {
        var access = false
        val s = Suggestions(clock = { now }) { computed++; Tips(access, emptyList()) }
        s.refresh(config)
        access = true
        s.refresh(config)
        assertEquals(true, s.state.value!!.access)
    }

    @Test fun dropRemovesTip() = runTest {
        suggestions.refresh(config)
        suggestions.drop(tip.id)
        assertEquals(emptyList<Suggestion>(), suggestions.state.value!!.list)
    }
}
