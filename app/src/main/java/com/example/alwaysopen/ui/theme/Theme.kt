package com.example.alwaysopen.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = LogoGreen,
    onPrimary = LogoBlue,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color.White,
    secondary = LogoGreen,
    onSecondary = LogoBlue,
    tertiary = LogoYellow,
    background = DarkBackground,
    surface = Color(0xFF163355), // Un azul un poco más claro para superficies
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LogoBlue,
    onPrimary = BackgroundWhite,
    primaryContainer = LogoBlue.copy(alpha = 0.1f),
    onPrimaryContainer = LogoBlue,
    secondary = LogoGreen,
    onSecondary = BackgroundWhite,
    secondaryContainer = LogoGreen.copy(alpha = 0.1f),
    onSecondaryContainer = LogoGreen,
    tertiary = LogoYellow,
    onTertiary = LogoBlue,
    background = BackgroundWhite,
    surface = BackgroundWhite,
    onBackground = DarkText,
    onSurface = DarkText,
    error = Color(0xFFB00020),
    onError = BackgroundWhite
)

@Composable
fun AlwaysOpenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
