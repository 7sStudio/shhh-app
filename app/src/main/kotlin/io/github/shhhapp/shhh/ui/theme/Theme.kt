package io.github.shhhapp.shhh.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

/**
 * Material 3 Expressive theme with Material You dynamic color and expressive
 * spring-based motion physics.
 * minSdk is 34, so dynamic color derived from the wallpaper is always available.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShhhTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme =
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}

/**
 * Layered Pixel Settings canvas color: subtle tonal backdrop in Light mode
 * (`surfaceContainerLow`) and deep base surface in Dark mode (`surface`) so
 * [expressiveCardColor] containers always read as cleanly lifted above it.
 */
@Composable
fun expressiveCanvasColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.surface.luminance() < 0.5f) scheme.surface else scheme.surfaceContainerLow
}

/**
 * Layered Pixel Settings card / segmented list item surface: crisp
 * `surfaceContainerLowest` in Light mode and lifted `surfaceContainer` in Dark
 * mode.
 */
@Composable
fun expressiveCardColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.surface.luminance() < 0.5f) {
        scheme.surfaceContainer
    } else {
        scheme.surfaceContainerLowest
    }
}
