package io.github.sajeyks.greencost.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The one GreenCost theme. Wrapped stories may set their own colours; nothing else does. */
@Composable
fun GreenCostTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkGcColors else LightGcColors
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.green, onPrimary = colors.onGreen, background = colors.background,
            onBackground = colors.text, surface = colors.surface, onSurface = colors.text,
            surfaceVariant = colors.surface2, onSurfaceVariant = colors.text2, outline = colors.border,
            secondary = colors.fee, error = colors.feeText,
        )
    } else {
        lightColorScheme(
            primary = colors.green, onPrimary = colors.onGreen, background = colors.background,
            onBackground = colors.text, surface = colors.surface, onSurface = colors.text,
            surfaceVariant = colors.surface2, onSurfaceVariant = colors.text2, outline = colors.border,
            secondary = colors.fee, error = colors.feeText,
        )
    }
    CompositionLocalProvider(
        LocalGcColors provides colors,
        LocalGcTypography provides GcTypography(),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

object GcTheme {
    val colors: GcColors
        @Composable @ReadOnlyComposable get() = LocalGcColors.current
    val type: GcTypography
        @Composable @ReadOnlyComposable get() = LocalGcTypography.current
}

/** Spacing and shape scale used across the app. */
object GcDimens {
    val screenPadding: Dp = 24.dp
    val cardPadding: Dp = 16.dp
    val gap: Dp = 12.dp
    val sectionGap: Dp = 24.dp
    val radiusCard: Dp = 20.dp
    val radiusControl: Dp = 16.dp
    val buttonHeight: Dp = 56.dp
    val touchTarget: Dp = 48.dp
}
