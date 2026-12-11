package io.github.shhhapp.shhh.widget

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.shhhapp.shhh.MainActivity
import io.github.shhhapp.shhh.R
import io.github.shhhapp.shhh.ToggleActivity
import io.github.shhhapp.shhh.core.HushManager
import io.github.shhhapp.shhh.core.QuietModeController
import io.github.shhhapp.shhh.core.TimeFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Snapshot-backed mirror of the phone's sound state, the only thing the
 * widget composition reads.
 */
internal object WidgetUiState {
    var quiet by mutableStateOf(false)
        private set
    var canChangeSound by mutableStateOf(true)
        private set
    var timerEndMillis by mutableLongStateOf(0L)
        private set

    /**
     * Whether the home wallpaper is light enough for dark content — the same
     * [WallpaperColors.HINT_SUPPORTS_DARK_TEXT] signal SystemUI reads to color
     * the lockscreen clock. Null when the wallpaper engine publishes no colors
     * (some live wallpapers) or the read fails; the theme decides then.
     */
    var wallpaperPrefersDarkText by mutableStateOf<Boolean?>(null)
        private set

    /** Re-reads reality; the composition recomposes when a value changes. */
    fun refreshFrom(context: Context) {
        val controller = QuietModeController(context)
        quiet = controller.isQuiet
        canChangeSound = controller.canChangeSound
        timerEndMillis = if (quiet) HushManager(context).activeTimerEnd else 0L
        wallpaperPrefersDarkText = readWallpaperDarkTextHint(context)
    }

    /**
     * Shows the state a transition is EXPECTED to end in, before it has run.
     */
    fun showExpected(expectedQuiet: Boolean) {
        quiet = expectedQuiet
        if (!expectedQuiet) timerEndMillis = 0L
    }
}

/**
 * Recolors the widgets the moment the wallpaper service finishes recomputing
 * a new wallpaper's colors.
 */
fun registerWallpaperColorsListener(context: Context) {
    val appContext = context.applicationContext
    try {
        WallpaperManager.getInstance(appContext).addOnColorsChangedListener(
            { _, which ->
                // Only the home screen wallpaper sits behind widgets.
                if (which and WallpaperManager.FLAG_SYSTEM != 0) {
                    ShhhWidget.requestRefresh(appContext)
                }
            },
            Handler(Looper.getMainLooper())
        )
    } catch (_: Exception) {
        // No wallpaper service (or a broken one) must never block app start.
    }
}

private fun readWallpaperDarkTextHint(context: Context): Boolean? = try {
    val colors = WallpaperManager.getInstance(context)
        .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
    if (colors == null) {
        null
    } else {
        colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
    }
} catch (_: Exception) {
    // A misbehaving wallpaper service must never take the widget down.
    null
}

/**
 * Seeds [WidgetUiState] and composes the shared content. Both widget styles
 * render from the same state and behavior; only the surface paint differs.
 */
private suspend fun GlanceAppWidget.provideHushContent(context: Context, transparent: Boolean) {
    WidgetUiState.refreshFrom(context)
    provideContent {
        GlanceTheme {
            WidgetContent(
                quiet = WidgetUiState.quiet,
                canChangeSound = WidgetUiState.canChangeSound,
                transparent = transparent,
                wallpaperPrefersDarkText = WidgetUiState.wallpaperPrefersDarkText,
                timerEndMillis = WidgetUiState.timerEndMillis
            )
        }
    }
}

class ShhhWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideHushContent(context, transparent = false)

    companion object {
        private val refreshScope =
            CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))

        private val publishLock = Mutex()

        /** Fire-and-forget refresh of every placed widget (safe from any surface). */
        fun requestRefresh(context: Context) =
            publish(context) { WidgetUiState.refreshFrom(it) }

        /** Optimistic flip before audio writes settle. */
        fun showExpected(context: Context, quiet: Boolean) =
            publish(context) { WidgetUiState.showExpected(quiet) }

        private fun publish(context: Context, seed: (Context) -> Unit) {
            val appContext = context.applicationContext
            refreshScope.launch {
                publishLock.withLock {
                    // Always seed state so tests and active sessions stay current.
                    seed(appContext)
                    val widgetManager = AppWidgetManager.getInstance(appContext)
                    if (hasPlacedWidgets(widgetManager, appContext, ShhhWidgetReceiver::class.java)) {
                        ShhhWidget().updateAll(appContext)
                    }
                    if (hasPlacedWidgets(
                            widgetManager,
                            appContext,
                            ShhhTransparentWidgetReceiver::class.java
                        )
                    ) {
                        ShhhTransparentWidget().updateAll(appContext)
                    }
                }
            }
        }

        private fun hasPlacedWidgets(
            manager: AppWidgetManager?,
            context: Context,
            receiver: Class<*>
        ): Boolean = try {
            manager?.getAppWidgetIds(ComponentName(context, receiver))?.isNotEmpty() == true
        } catch (_: Exception) {
            false
        }
    }
}

/** The same toggle without the colored card behind it, for see-through setups. */
class ShhhTransparentWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideHushContent(context, transparent = true)
}

class ShhhWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShhhWidget()
}

class ShhhTransparentWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShhhTransparentWidget()
}

/** M3 ink for content sitting directly on a light wallpaper. */
internal val WALLPAPER_INK = Color(0xFF1C1B1F)

@Composable
internal fun WidgetContent(
    quiet: Boolean,
    canChangeSound: Boolean,
    transparent: Boolean,
    wallpaperPrefersDarkText: Boolean?,
    timerEndMillis: Long = 0L
) {
    val context = LocalContext.current

    val content = if (!transparent) {
        if (quiet) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurface
    } else if (wallpaperPrefersDarkText == null) {
        if (quiet) GlanceTheme.colors.primary else GlanceTheme.colors.onSurface
    } else if (quiet) {
        ColorProvider(
            Color(
                context.getColor(
                    if (wallpaperPrefersDarkText) {
                        android.R.color.system_accent1_600
                    } else {
                        android.R.color.system_accent1_200
                    }
                )
            )
        )
    } else {
        ColorProvider(if (wallpaperPrefersDarkText) WALLPAPER_INK else Color.White)
    }

    val clickAction = if (canChangeSound) {
        actionStartActivity<ToggleActivity>()
    } else {
        actionStartActivity<MainActivity>()
    }

    var surface = GlanceModifier
        .fillMaxSize()
        .cornerRadius(28.dp)
        .clickable(clickAction)
    if (!transparent) {
        surface = surface.background(
            if (quiet) GlanceTheme.colors.primary else GlanceTheme.colors.widgetBackground
        )
    }

    val label = if (quiet && timerEndMillis > 0L) {
        TimeFormat.epochMillis(context, timerEndMillis)
    } else {
        context.getString(if (quiet) R.string.widget_label_on else R.string.widget_label_off)
    }

    Box(
        modifier = surface,
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                provider = ImageProvider(
                    if (quiet) R.drawable.ic_vibration else R.drawable.ic_volume_up
                ),
                contentDescription = context.getString(R.string.tile_content_description),
                colorFilter = ColorFilter.tint(content),
                modifier = GlanceModifier.size(30.dp)
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = label,
                style = TextStyle(
                    color = content,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}
