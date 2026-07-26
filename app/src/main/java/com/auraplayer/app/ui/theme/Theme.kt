package com.auraplayer.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val AuraPurple = Color(0xFF7C4DFF)
private val AuraPurpleLight = Color(0xFFB47AFF)
private val AuraTeal = Color(0xFF00BFA5)
private val DarkBackground = Color(0xFF0D0D0F)
private val DarkSurface = Color(0xFF1A1A1F)
private val DarkContainer = Color(0xFF252530)

private val DarkColorScheme = darkColorScheme(
    primary = AuraPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3D1F8C),
    onPrimaryContainer = AuraPurpleLight,
    secondary = AuraTeal,
    onSecondary = Color.Black,
    background = DarkBackground,
    onBackground = Color(0xFFEEEEF5),
    surface = DarkSurface,
    onSurface = Color(0xFFEEEEF5),
    surfaceVariant = DarkContainer,
    onSurfaceVariant = Color(0xFFAAAAAF),
    surfaceContainer = Color(0xFF16161B),
    surfaceContainerHigh = Color(0xFF1E1E25)
)

private val LightColorScheme = lightColorScheme(
    primary = AuraPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8D5FF),
    onPrimaryContainer = Color(0xFF3D1F8C),
    secondary = AuraTeal,
    background = Color(0xFFF5F5FA),
    surface = Color.White
)

@Composable
fun AuraPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}
