package io.shah.spaceslauncher

import android.app.ActivityManager
import android.content.Context

/** Decides when the launcher runs in "lite" mode: no moving backgrounds, smaller photos and icon cache. */
object LowRam {
    fun lite(isLowRamDevice: Boolean, memoryClassMb: Int): Boolean = isLowRamDevice || memoryClassMb < 192

    fun iconCacheBytes(lite: Boolean): Int = (if (lite) 4 else 8) * 1024 * 1024

    @Volatile private var cached: Boolean? = null

    fun isLite(context: Context): Boolean = cached ?: run {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        lite(am.isLowRamDevice, am.memoryClass).also { cached = it }
    }
}
