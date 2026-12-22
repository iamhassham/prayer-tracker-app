package com.salahtracker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.salahtracker.domain.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = Palette.Teal40,
    onPrimary = Color.White,
    primaryContainer = Palette.Teal90,
    onPrimaryContainer = Palette.Teal10,
    secondary = Palette.Gold40,
    onSecondary = Color.White,
    secondaryContainer = Palette.Gold90,
    onSecondaryContainer = Palette.Gold20,
    tertiary = Palette.Indigo40,
    onTertiary = Color.White,
    tertiaryContainer = Palette.Indigo90,
    onTertiaryContainer = Palette.Indigo20,
    background = Palette.Neutral98,
    onBackground = Color(0xFF141A18),
    surface = Palette.Neutral98,
    onSurface = Color(0xFF141A18),
    surfaceVariant = Palette.Neutral94,
    onSurfaceVariant = Color(0xFF4A5551),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Palette.Neutral98,
    surfaceContainer = Palette.Neutral96,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = Palette.Neutral50,
    outlineVariant = Color(0xFFD3DBD8),
    error = Palette.ErrorLight,
    onError = Color.White,
    errorContainer = Palette.ErrorContainerLight,
    onErrorContainer = Color(0xFF3F1211),
    scrim = Color.Black,
)

private val DarkColors = darkColorScheme(
    primary = Palette.Teal80,
    onPrimary = Palette.Teal10,
    primaryContainer = Palette.Teal30,
    onPrimaryContainer = Palette.Teal90,
    secondary = Palette.Gold80,
    onSecondary = Palette.Gold20,
    secondaryContainer = Palette.Gold30,
    onSecondaryContainer = Palette.Gold90,
    tertiary = Palette.Indigo80,
    onTertiary = Palette.Indigo20,
    tertiaryContainer = Palette.Indigo30,
    onTertiaryContainer = Palette.Indigo90,
    background = Palette.Neutral04,
    onBackground = Palette.Neutral90,
    surface = Palette.Neutral04,
    onSurface = Palette.Neutral90,
    surfaceVariant = Palette.Neutral16,
    onSurfaceVariant = Palette.Neutral80,
    surfaceContainerLowest = Palette.Neutral04,
    surfaceContainerLow = Palette.Neutral08,
    surfaceContainer = Palette.Neutral08,
    surfaceContainerHigh = Palette.Neutral12,
    surfaceContainerHighest = Palette.Neutral16,
    outline = Palette.Neutral60,
    outlineVariant = Palette.Neutral22,
    error = Palette.ErrorDark,
    onError = Color(0xFF3F1211),
    errorContainer = Palette.ErrorContainerDark,
    onErrorContainer = Color(0xFFF7E0DF),
    scrim = Color.Black,
)

private val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
private val LocalGradients = staticCompositionLocalOf { LightGradients }
private val LocalIsDark = staticCompositionLocalOf { false }

@Composable
fun SalahTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> DarkColors
        else -> LightColors
    }

    // The gradient backdrop is drawn edge to edge, so the status and navigation
    // bar icons have to be tinted for the gradient rather than for a solid bar.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalStatusColors provides if (darkTheme) DarkStatusColors else LightStatusColors,
        LocalGradients provides if (darkTheme) DarkGradients else LightGradients,
        LocalIsDark provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SalahTypography,
            shapes = SalahShapes,
            content = content,
        )
    }
}

/** Theme extensions that Material 3 has no slot for. */
object SalahTheme {
    val statusColors: StatusColors
        @Composable get() = LocalStatusColors.current

    val gradients: SalahGradients
        @Composable get() = LocalGradients.current

    val isDark: Boolean
        @Composable get() = LocalIsDark.current
}
