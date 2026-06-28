package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = SportVolt,
    onPrimary = ObsidianBlack,
    secondary = ActiveTeal,
    onSecondary = ObsidianBlack,
    tertiary = RingBlue,
    background = ObsidianBlack,
    onBackground = TextPrimaryDark,
    surface = SlateCharcoal,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateVariant,
    onSurfaceVariant = TextSecondaryDark,
    error = RingRed
)

private val LightColorScheme = lightColorScheme(
    primary = SportVoltDark,
    onPrimary = PureWhite,
    secondary = ActiveTeal,
    onSecondary = TextPrimaryLight,
    tertiary = RingBlue,
    background = IceSlateBackground,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightBorder,
    onSurfaceVariant = TextSecondaryLight,
    error = RingRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            val isLight = !darkTheme
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = isLight
                isAppearanceLightNavigationBars = isLight
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
