package io.shah.spaceslauncher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LowRamTest {
    @Test fun flaggedLowRamDeviceIsLite() = assertTrue(LowRam.lite(isLowRamDevice = true, memoryClassMb = 512))
    @Test fun smallHeapIsLite() = assertTrue(LowRam.lite(isLowRamDevice = false, memoryClassMb = 128))
    @Test fun normalPhoneIsNotLite() = assertFalse(LowRam.lite(isLowRamDevice = false, memoryClassMb = 256))
    @Test fun iconCacheStaysUnderEightMb() {
        assertEquals(4 * 1024 * 1024, LowRam.iconCacheBytes(lite = true))
        assertEquals(8 * 1024 * 1024, LowRam.iconCacheBytes(lite = false))
    }
}
