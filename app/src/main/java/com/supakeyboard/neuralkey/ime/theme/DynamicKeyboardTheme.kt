package com.supakeyboard.neuralkey.ime.theme

import android.content.Context
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Creates a Gboard-style Material You KeyboardTheme derived from the device's wallpaper colors.
 * Falls back cleanly to Google Clean Light / Dark on Android < 12.
 */
fun createDynamicKeyboardTheme(context: Context, isDark: Boolean = true): KeyboardTheme {
    val fallback = if (isDark) KeyboardThemes.GBOARD_DARK else KeyboardThemes.GBOARD_LIGHT
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return fallback

    return try {
        val cs = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        val accent = cs.primary
        val accent2 = cs.tertiary

        val surfaceBg = if (isDark) {
            lerp(cs.surface, Color.Black, 0.22f)
        } else {
            lerp(cs.surfaceVariant, cs.primaryContainer, 0.16f)
        }
        val keyBg = if (isDark) {
            lerp(cs.surfaceVariant, cs.surface, 0.28f)
        } else {
            Color.White
        }
        val functionalBg = if (isDark) {
            lerp(cs.surface, cs.secondaryContainer, 0.28f)
        } else {
            lerp(cs.secondaryContainer, surfaceBg, 0.35f)
        }
        val pressedBg = lerp(keyBg, accent, if (isDark) 0.28f else 0.18f)
        val previewBg = if (isDark) lerp(surfaceBg, cs.surface, 0.45f) else lerp(surfaceBg, Color.White, 0.55f)

        KeyboardTheme(
            id = "SYSTEM_DYNAMIC",
            name = "Dynamic (Material You)",
            description = "Adapts to your phone wallpaper colors automatically like Gboard",
            emoji = "🎨",
            backgroundBrush = Brush.verticalGradient(listOf(surfaceBg, surfaceBg)),
            surfaceColor = surfaceBg,
            keyBgColor = keyBg,
            keyFunctionalBgColor = functionalBg,
            keyPressedBgColor = pressedBg,
            keyTextColor = cs.onSurface,
            keySecondaryTextColor = cs.onSurfaceVariant.copy(alpha = 0.78f),
            keyFunctionalTextColor = cs.onSecondaryContainer,
            accentPrimary = accent,
            accentSecondary = accent2,
            commandBarBg = surfaceBg,
            previewCardBg = previewBg,
            isDark = isDark,
            keyBorderColor = if (isDark) Color(0x14FFFFFF) else Color(0x16000000)
        )
    } catch (_: Exception) {
        fallback
    }
}
