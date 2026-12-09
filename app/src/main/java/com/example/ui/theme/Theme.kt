package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun LyvelTheme(
    darkTheme: Boolean = true,
    appearanceController: LyvelAppearanceController? = null,
    content: @Composable () -> Unit
) {
    val config = appearanceController?.config ?: LyvelAppearanceConfig(
        backgroundPreset = if (darkTheme) AppBackgroundPreset.MIDNIGHT_SLATE else AppBackgroundPreset.CRISP_DAYLIGHT
    )
    val bg = config.backgroundPreset
    val accent = config.accentPreset

    val colorScheme = if (bg.isDark) {
        darkColorScheme(
            primary = accent.primary,
            onPrimary = Color.White,
            primaryContainer = accent.secondary,
            onPrimaryContainer = Color.White,
            secondary = accent.secondary,
            onSecondary = Color.White,
            secondaryContainer = bg.elevated,
            onSecondaryContainer = bg.onSurface,
            tertiary = LyvelCyan,
            onTertiary = Color.Black,
            background = bg.background,
            onBackground = bg.onSurface,
            surface = bg.surface,
            onSurface = bg.onSurface,
            surfaceVariant = bg.surfaceVariant,
            onSurfaceVariant = bg.onSurfaceVariant,
            outline = bg.outline,
            outlineVariant = bg.elevated,
            error = Color(0xFFEF4444),
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = Color.White,
            primaryContainer = accent.primary.copy(alpha = 0.14f),
            onPrimaryContainer = accent.primary,
            secondary = accent.secondary,
            onSecondary = Color.White,
            secondaryContainer = accent.secondary.copy(alpha = 0.14f),
            onSecondaryContainer = accent.secondary,
            tertiary = LyvelCyan,
            onTertiary = Color.Black,
            background = bg.background,
            onBackground = bg.onSurface,
            surface = bg.surface,
            onSurface = bg.onSurface,
            surfaceVariant = bg.surfaceVariant,
            onSurfaceVariant = bg.onSurfaceVariant,
            outline = bg.outline,
            outlineVariant = bg.elevated,
            error = Color(0xFFDC2626),
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.background.toArgb()
                val windowInsetsController = WindowCompat.getInsetsController(window, view)
                windowInsetsController.isAppearanceLightStatusBars = !bg.isDark
                windowInsetsController.isAppearanceLightNavigationBars = !bg.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLyvelAppearance provides config,
        LocalLyvelAppearanceController provides appearanceController
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

// Backward-compatible alias
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    LyvelTheme(darkTheme = darkTheme, content = content)
}
