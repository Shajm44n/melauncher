package io.shah.spaceslauncher.permissions

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionAskTest {
    @Test fun firstTimeAsks() =
        assertEquals(PermissionAsk.Next.ASK, PermissionAsk.next(askedBefore = false, showRationale = false))

    @Test fun afterOneNoAsksAgain() =
        assertEquals(PermissionAsk.Next.ASK, PermissionAsk.next(askedBefore = true, showRationale = true))

    @Test fun afterDontAskAgainOpensAppSettings() =
        assertEquals(PermissionAsk.Next.OPEN_SETTINGS, PermissionAsk.next(askedBefore = true, showRationale = false))
}
