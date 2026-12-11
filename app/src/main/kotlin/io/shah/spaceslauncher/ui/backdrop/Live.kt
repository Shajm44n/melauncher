package io.shah.spaceslauncher.ui.backdrop

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.shah.spaceslauncher.ui.common.rememberNow
import java.util.Calendar

/** Tests pin the scene's clock; null means it runs. */
val LocalSceneTime = compositionLocalOf<Float?> { null }

/** Frames are drawn about 30 times a second: smooth for slow drift, half the work of 60. */
private const val FRAME_NS = 33_000_000L

/** Moving backgrounds are on and Android's "Remove animations" is off. */
@Composable
fun liveAllowed(on: Boolean): Boolean {
    val context = LocalContext.current
    return on && !io.shah.spaceslauncher.LowRam.isLite(context) && remember(context) {
        android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}

/** Seconds of scene time; advances only while the screen is resumed (on screen and unlocked). */
@Composable
fun rememberSceneTime(live: Boolean): State<Float> {
    val fixed = LocalSceneTime.current
    val time = remember { mutableFloatStateOf(fixed ?: 0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    if (fixed == null && live) LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var origin = -1L
            var last = 0L
            while (true) {
                withInfiniteAnimationFrameNanos { now ->
                    if (origin < 0) origin = now - (time.floatValue * 1e9f).toLong()
                    if (now - last >= FRAME_NS) { last = now; time.floatValue = (now - origin) / 1e9f }
                }
            }
        }
    }
    return time
}

/**
 * How the phone is tilted away from how it's usually held, -1..1 on each axis. The resting angle is learnt slowly,
 * so lying in bed or sitting at a desk both start level; only movement shifts the scene.
 */
@Composable
fun rememberTilt(live: Boolean): State<Offset> {
    val tilt = remember { mutableStateOf(Offset.Zero) }
    if (!live || LocalSceneTime.current != null) return tilt
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(context, lifecycle) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var base: Offset? = null
        var smooth = Offset.Zero
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val raw = Offset(-e.values[0] / SensorManager.GRAVITY_EARTH, e.values[1] / SensorManager.GRAVITY_EARTH)
                val b = base?.let { it + (raw - it) * 0.01f } ?: raw
                base = b
                smooth += ((raw - b) * 3f - smooth) * 0.15f
                tilt.value = Offset(smooth.x.coerceIn(-1f, 1f), smooth.y.coerceIn(-1f, 1f))
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        fun start() { if (sensor != null) sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI) }
        fun stop() { sm?.unregisterListener(listener) }
        val observer = LifecycleEventObserver { _, ev ->
            when (ev) { Lifecycle.Event.ON_RESUME -> start(); Lifecycle.Event.ON_PAUSE -> stop(); else -> {} }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); stop() }
    }
    return tilt
}

/** The scene as a draw call that reads the clock and tilt when it draws, so only drawing repeats each frame. */
@Composable
fun rememberSceneDrawer(scene: Scene, live: Boolean): DrawScope.() -> Unit {
    val on = liveAllowed(live)
    val time = rememberSceneTime(on)
    val tilt = rememberTilt(on)
    val now = rememberNow()
    val hour = remember(now) { Calendar.getInstance().apply { timeInMillis = now }.let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f } }
    return remember(scene, hour) { { drawScene(scene, time.value, tilt.value, hour) } }
}

@Composable
fun LiveScene(scene: Scene, live: Boolean, modifier: Modifier = Modifier) {
    val draw = rememberSceneDrawer(scene, live)
    Canvas(modifier) { draw() }
}
