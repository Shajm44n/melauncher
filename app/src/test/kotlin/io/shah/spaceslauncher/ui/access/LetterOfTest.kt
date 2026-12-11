package io.shah.spaceslauncher.ui.access

import io.shah.spaceslauncher.ui.Sample
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LetterOfTest {
    @Test fun accentedLabelGroupsUnderItsBaseLetter() {
        assertEquals("E", letterOf(Sample.app("Épices")))
        assertEquals("A", letterOf(Sample.app("Åland")))
    }
    @Test fun lowercaseAndDigitsAndEmpty() {
        assertEquals("G", letterOf(Sample.app("gmail")))
        assertEquals("#", letterOf(Sample.app("1Password")))
        assertEquals("#", letterOf(Sample.app("")))
    }
}
