package io.shah.spaceslauncher.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.ui.common.WidgetRenderer
import io.shah.spaceslauncher.ui.widgets.WidgetChoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The launcher's widget host: lists the phone's widgets, holds the ids of the ones placed on Spaces,
 * and draws them. Widgets update only while the host is listening (home on screen).
 */
class WidgetHost(context: Context) {
    private val app = context.applicationContext
    val manager: AppWidgetManager = AppWidgetManager.getInstance(app)
    val host = AppWidgetHost(app, HOST_ID)

    fun start() = runCatching { host.startListening() }
    fun stop() = runCatching { host.stopListening() }

    fun info(id: Int): AppWidgetProviderInfo? = runCatching { manager.getAppWidgetInfo(id) }.getOrNull()

    /** The provider's label, or the last part of its class name when it's gone. */
    fun label(provider: String): String {
        val cn = ComponentName.unflattenFromString(provider)
        val info = cn?.let { c -> manager.installedProviders.firstOrNull { it.provider == c } }
        return info?.loadLabel(app.packageManager) ?: provider.substringAfterLast('.')
    }

    /** Every widget on the phone (this profile and any work profile), for the picker. */
    fun choices(): List<WidgetChoice> {
        val pm = app.packageManager
        val dm = app.resources.displayMetrics
        val profiles = runCatching { app.getSystemService(android.os.UserManager::class.java).userProfiles }.getOrDefault(emptyList())
        val infos = (if (profiles.isEmpty()) manager.installedProviders else profiles.flatMap { manager.getInstalledProvidersForProfile(it) })
            .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
        return infos.map { info ->
            val wDp = (info.minWidth / dm.density).toInt(); val hDp = (info.minHeight / dm.density).toInt()
            val appLabel = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString() }.getOrDefault(info.provider.packageName)
            WidgetChoice(
                provider = info.provider.flattenToString(), label = info.loadLabel(pm), app = appLabel,
                cells = WidgetSizes.cells(wDp, hDp), startHeightDp = WidgetSizes.startHeight(hDp),
                preview = {
                    withContext(Dispatchers.IO) {
                        runCatching { (info.loadPreviewImage(app, dm.densityDpi) ?: info.loadIcon(app, dm.densityDpi))?.toBitmap()?.asImageBitmap() }.getOrNull()
                    }
                },
            )
        }
    }

    fun providerInfo(provider: String): AppWidgetProviderInfo? {
        val cn = ComponentName.unflattenFromString(provider) ?: return null
        val profiles = runCatching { app.getSystemService(android.os.UserManager::class.java).userProfiles }.getOrDefault(emptyList())
        return profiles.flatMap { manager.getInstalledProvidersForProfile(it) }.firstOrNull { it.provider == cn }
            ?: manager.installedProviders.firstOrNull { it.provider == cn }
    }

    fun allocate(): Int = host.allocateAppWidgetId()

    /** Binds without asking when Android allows it; otherwise the caller shows [bindIntent]. */
    fun bind(id: Int, info: AppWidgetProviderInfo): Boolean =
        runCatching { manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null) }.getOrDefault(false)

    fun bindIntent(id: Int, info: AppWidgetProviderInfo): Intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)

    fun free(id: Int) { runCatching { host.deleteAppWidgetId(id) } }

    /** Frees ids no Space uses any more (a deleted Space, an add that was abandoned). */
    fun prune(config: LauncherConfig) {
        val used = config.spaces.flatMap { s -> s.widgets.map { it.id } }.toSet()
        runCatching { host.appWidgetIds }.getOrNull()?.filter { it !in used }?.forEach(::free)
    }

    /** Draws placed widgets through this host; a widget whose app is gone says so. */
    val renderer = WidgetRenderer { ref, modifier ->
        val info = info(ref.id)
        if (info == null) {
            Box(modifier.background(Color(0x66000000)), contentAlignment = Alignment.Center) {
                Text("This widget's app was removed", color = Color.White, fontSize = 14.sp)
            }
        } else {
            val density = LocalDensity.current.density
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply { addView(host.createView(ctx, ref.id, info).apply { setPadding(0, 0, 0, 0) }) }
                },
                update = { frame ->
                    val view = frame.getChildAt(0) as? android.appwidget.AppWidgetHostView ?: return@AndroidView
                    val wDp = (frame.width / density).toInt().takeIf { it > 0 } ?: return@AndroidView
                    resize(view, wDp, ref.heightDp)
                },
                modifier = modifier,
                onReset = { },
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun resize(view: android.appwidget.AppWidgetHostView, wDp: Int, hDp: Int) {
        if (android.os.Build.VERSION.SDK_INT >= 31) view.updateAppWidgetSize(Bundle(), listOf(SizeF(wDp.toFloat(), hDp.toFloat())))
        else view.updateAppWidgetSize(null, wDp, hDp, wDp, hDp)
        view.visibility = View.VISIBLE
    }

    companion object {
        const val HOST_ID = 0x5ACE
    }
}
