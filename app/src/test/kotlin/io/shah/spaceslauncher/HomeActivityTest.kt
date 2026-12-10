package io.shah.spaceslauncher

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeActivityTest {
    @Test
    fun homeActivityIsResolvedAsHome() {
        val pm = ApplicationProvider.getApplicationContext<Context>().packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val matches = pm.queryIntentActivities(intent, 0)
        assertTrue(
            "HomeActivity should handle HOME, got ${matches.map { it.activityInfo.name }}",
            matches.any { it.activityInfo.name.endsWith("HomeActivity") },
        )
    }
}
