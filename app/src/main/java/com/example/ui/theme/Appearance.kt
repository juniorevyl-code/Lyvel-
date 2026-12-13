package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppBackgroundPreset(
    val label: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val elevated: Color,
    val outline: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color
) {
    MIDNIGHT_SLATE(
        label = "Midnight",
        isDark = true,
        background = Color(0xFF0A0B10),
        surface = Color(0xFF13141F),
        surfaceVariant = Color(0xFF1B1D2C),
        elevated = Color(0xFF24273A),
        outline = Color(0xFF2C2F45),
        onSurface = Color(0xFFF9FAFB),
        onSurfaceVariant = Color(0xFF9CA3AF)
    ),
    DEEP_OCEAN(
        label = "Deep Ocean",
        isDark = true,
        background = Color(0xFF06131F),
        surface = Color(0xFF0C1E30),
        surfaceVariant = Color(0xFF132A40),
        elevated = Color(0xFF1A3754),
        outline = Color(0xFF25476B),
        onSurface = Color(0xFFF0F9FF),
        onSurfaceVariant = Color(0xFF93C5FD)
    ),
    FOREST_NIGHT(
        label = "Forest Night",
        isDark = true,
        background = Color(0xFF061611),
        surface = Color(0xFF0D221B),
        surfaceVariant = Color(0xFF143026),
        elevated = Color(0xFF1C3F32),
        outline = Color(0xFF275443),
        onSurface = Color(0xFFECFDF5),
        onSurfaceVariant = Color(0xFF86EFAC)
    ),
    VELVET_PLUM(
        label = "Velvet Plum",
        isDark = true,
        background = Color(0xFF13091C),
        surface = Color(0xFF1E102C),
        surfaceVariant = Color(0xFF29173C),
        elevated = Color(0xFF36204E),
        outline = Color(0xFF472C66),
        onSurface = Color(0xFFFAF5FF),
        onSurfaceVariant = Color(0xFFD8B4FE)
    ),
    CRISP_DAYLIGHT(
        label = "Daylight",
        isDark = false,
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFF9FAFB),
        surfaceVariant = Color(0xFFF3F4F6),
        elevated = Color(0xFFE5E7EB),
        outline = Color(0xFFD1D5DB),
        onSurface = Color(0xFF111827),
        onSurfaceVariant = Color(0xFF4B5563)
    ),
    WARM_CREAM(
        label = "Warm Sand",
        isDark = false,
        background = Color(0xFFFAF6F0),
        surface = Color(0xFFF4EDE3),
        surfaceVariant = Color(0xFFEBE1D3),
        elevated = Color(0xFFE0D2BE),
        outline = Color(0xFFD1C0A8),
        onSurface = Color(0xFF1F1A14),
        onSurfaceVariant = Color(0xFF6B5E4F)
    )
}

enum class AccentColorPreset(
    val label: String,
    val primary: Color,
    val secondary: Color
) {
    SUNSET_CORAL("Coral", Color(0xFFE94057), Color(0xFF9D4EDD)),
    ELECTRIC_VIOLET("Violet", Color(0xFF9D4EDD), Color(0xFFE94057)),
    OCEAN_CYAN("Ocean", Color(0xFF0EA5E9), Color(0xFF06B6D4)),
    EMERALD_JADE("Emerald", Color(0xFF10B981), Color(0xFF059669)),
    SOLAR_AMBER("Amber", Color(0xFFF59E0B), Color(0xFFEA580C))
}

enum class TextBackgroundPreset(
    val label: String,
    val baseColor: Color,
    val forcedTextColor: Color?
) {
    NONE("None", Color.Transparent, null),
    FROSTED_GLASS("Soft Glass", Color(0xFF64748B), null),
    CHARCOAL_SLATE("Charcoal", Color(0xFF111827), Color.White),
    CORAL_PILL("Coral", Color(0xFFE94057), Color.White),
    VIOLET_PILL("Violet", Color(0xFF7C3AED), Color.White),
    FOREST_PILL("Forest", Color(0xFF059669), Color.White),
    OCEAN_PILL("Ocean", Color(0xFF0284C7), Color.White),
    AMBER_PILL("Amber", Color(0xFFD97706), Color.White),
    WARM_PAPER("Cream Paper", Color(0xFFFEF3C7), Color(0xFF1F2937))
}

enum class LyvelFontPreset(
    val label: String,
    val fontFamily: androidx.compose.ui.text.font.FontFamily
) {
    MODERN("Modern Sans", androidx.compose.ui.text.font.FontFamily.SansSerif),
    SERIF("Classic Serif", androidx.compose.ui.text.font.FontFamily.Serif),
    MONO("Clean Mono", androidx.compose.ui.text.font.FontFamily.Monospace),
    CURSIVE("Creative", androidx.compose.ui.text.font.FontFamily.Cursive);

    companion object {
        fun fromName(name: String?): LyvelFontPreset {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.label.equals(name, ignoreCase = true) }
                ?: MODERN
        }
    }
}

data class LyvelAppearanceConfig(
    val backgroundPreset: AppBackgroundPreset = AppBackgroundPreset.MIDNIGHT_SLATE,
    val accentPreset: AccentColorPreset = AccentColorPreset.SUNSET_CORAL,
    val textBackgroundPreset: TextBackgroundPreset = TextBackgroundPreset.NONE,
    val textBackgroundOpacity: Float = 0.82f,
    val fontPreset: LyvelFontPreset = LyvelFontPreset.MODERN
) {
    val resolvedTextBackgroundColor: Color
        get() = when (textBackgroundPreset) {
            TextBackgroundPreset.NONE -> Color.Transparent
            TextBackgroundPreset.FROSTED_GLASS -> textBackgroundPreset.baseColor.copy(alpha = (textBackgroundOpacity * 0.28f).coerceIn(0.12f, 0.45f))
            else -> textBackgroundPreset.baseColor.copy(alpha = textBackgroundOpacity.coerceIn(0.25f, 1f))
        }

    fun resolveTextColor(fallback: Color): Color {
        return textBackgroundPreset.forcedTextColor ?: fallback
    }
}

@Stable
class LyvelAppearanceController(context: Context? = null) {
    private val prefs = context?.getSharedPreferences("lyvel_appearance_prefs", Context.MODE_PRIVATE)

    var config by mutableStateOf(loadInitial())
        private set

    private fun loadInitial(): LyvelAppearanceConfig {
        val bgName = prefs?.getString("bg_preset", AppBackgroundPreset.MIDNIGHT_SLATE.name)
        val accentName = prefs?.getString("accent_preset", AccentColorPreset.SUNSET_CORAL.name)
        val textBgName = prefs?.getString("text_bg_preset", TextBackgroundPreset.NONE.name)
        val opacity = prefs?.getFloat("text_bg_opacity", 0.82f) ?: 0.82f

        val bg = AppBackgroundPreset.entries.firstOrNull { it.name == bgName } ?: AppBackgroundPreset.MIDNIGHT_SLATE
        val accent = AccentColorPreset.entries.firstOrNull { it.name == accentName } ?: AccentColorPreset.SUNSET_CORAL
        val textBg = TextBackgroundPreset.entries.firstOrNull { it.name == textBgName } ?: TextBackgroundPreset.NONE

        val fontName = prefs?.getString("font_preset", LyvelFontPreset.MODERN.name)
        val font = LyvelFontPreset.entries.firstOrNull { it.name == fontName } ?: LyvelFontPreset.MODERN

        return LyvelAppearanceConfig(
            backgroundPreset = bg,
            accentPreset = accent,
            textBackgroundPreset = textBg,
            textBackgroundOpacity = opacity,
            fontPreset = font
        )
    }

    fun setFontPreset(preset: LyvelFontPreset) {
        config = config.copy(fontPreset = preset)
        prefs?.edit()?.putString("font_preset", preset.name)?.apply()
    }

    fun setBackgroundPreset(preset: AppBackgroundPreset) {
        config = config.copy(backgroundPreset = preset)
        prefs?.edit()?.putString("bg_preset", preset.name)?.apply()
    }

    fun setDarkMode(dark: Boolean) {
        val target = if (dark) {
            if (config.backgroundPreset.isDark) config.backgroundPreset else AppBackgroundPreset.MIDNIGHT_SLATE
        } else {
            if (!config.backgroundPreset.isDark) config.backgroundPreset else AppBackgroundPreset.CRISP_DAYLIGHT
        }
        setBackgroundPreset(target)
    }

    fun setAccentPreset(preset: AccentColorPreset) {
        config = config.copy(accentPreset = preset)
        prefs?.edit()?.putString("accent_preset", preset.name)?.apply()
    }

    fun setTextBackgroundPreset(preset: TextBackgroundPreset) {
        config = config.copy(textBackgroundPreset = preset)
        prefs?.edit()?.putString("text_bg_preset", preset.name)?.apply()
    }

    fun setTextBackgroundOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.25f, 1f)
        config = config.copy(textBackgroundOpacity = clamped)
        prefs?.edit()?.putFloat("text_bg_opacity", clamped)?.apply()
    }

    fun resetDefaults() {
        val defaults = LyvelAppearanceConfig()
        config = defaults
        prefs?.edit()?.clear()?.apply()
    }
}

val LocalLyvelAppearance = compositionLocalOf { LyvelAppearanceConfig() }
val LocalLyvelAppearanceController = compositionLocalOf<LyvelAppearanceController?> { null }

@Composable
fun Modifier.lyvelTextBackground(
    overrideColor: Color? = null,
    horizontalPaddingDp: Int = 10,
    verticalPaddingDp: Int = 6,
    cornerRadiusDp: Int = 10
): Modifier {
    val appearance = LocalLyvelAppearance.current
    val bg = overrideColor ?: appearance.resolvedTextBackgroundColor
    return if (bg == Color.Transparent) {
        this
    } else {
        this
            .clip(RoundedCornerShape(cornerRadiusDp.dp))
            .background(bg)
            .padding(horizontal = horizontalPaddingDp.dp, vertical = verticalPaddingDp.dp)
    }
}
