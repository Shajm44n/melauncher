package io.shah.spaceslauncher.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** What the keyboard's Search key does: open the app you meant, or search the web for what you typed. */
class SearchSubmitTest {
    private val apps = listOf("Gmail", "Google Maps", "Maps", "Chrome")
    private fun go(q: String, web: Boolean = true, found: List<String> = apps.filter { q.trim().lowercase() in it.lowercase() }) =
        SearchSubmit.decide(q, found, { it }, web)

    @Test fun anExactNameOpensThatApp() = assertEquals(SearchSubmit.Open("Maps"), go("maps", found = listOf("Google Maps", "Maps")))

    @Test fun oneWordOpensTheTopMatch() = assertEquals(SearchSubmit.Open("Gmail"), go("gma"))

    @Test fun noMatchSearchesTheWeb() = assertEquals(SearchSubmit.Web("weather today"), go("weather today"))

    @Test fun severalWordsSearchTheWeb() = assertEquals(SearchSubmit.Web("maps of india"), go("maps of india", found = listOf("Maps")))

    @Test fun aMultiWordAppNameStillOpens() = assertEquals(SearchSubmit.Open("Google Maps"), go("google maps", found = listOf("Google Maps")))

    @Test fun theQueryIsTrimmedForTheWeb() = assertEquals(SearchSubmit.Web("pizza near me"), go("  pizza near me "))

    @Test fun withWebSearchOffNoMatchDoesNothing() = assertEquals(SearchSubmit.Skip, go("weather today", web = false))

    @Test fun withWebSearchOffManyWordsStillOpenTheTopMatch() = assertEquals(SearchSubmit.Open("Maps"), go("maps of india", web = false, found = listOf("Maps")))

    @Test fun anEmptyQueryDoesNothing() = assertEquals(SearchSubmit.Skip, go("   ", found = apps))
}
