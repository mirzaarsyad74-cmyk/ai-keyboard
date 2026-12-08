package com.supakeyboard.neuralkey.ime.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class KeyboardTheme(
    val id: String,
    val name: String,
    val description: String,
    val emoji: String,
    val backgroundBrush: Brush,
    val surfaceColor: Color,
    val keyBgColor: Color,
    val keyFunctionalBgColor: Color,
    val keyPressedBgColor: Color,
    val keyTextColor: Color,
    val keySecondaryTextColor: Color,
    val keyFunctionalTextColor: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val commandBarBg: Color,
    val previewCardBg: Color,
    val isDark: Boolean = true,
    val keyBorderColor: Color = Color.Transparent
)

object KeyboardThemes {

    val GBOARD_LIGHT = KeyboardTheme(
        id = "GBOARD_LIGHT",
        name = "Google Clean Light",
        description = "Crisp Material You daylight keys just like stock Google Keyboard",
        emoji = "🤍",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFEDF1F7), Color(0xFFE6EBF2))
        ),
        surfaceColor = Color(0xFFE6EBF2),
        keyBgColor = Color(0xFFFFFFFF),
        keyFunctionalBgColor = Color(0xFFD3DCE8),
        keyPressedBgColor = Color(0xFFDCE4EF),
        keyTextColor = Color(0xFF1F1F1F),
        keySecondaryTextColor = Color(0xFF5F6368),
        keyFunctionalTextColor = Color(0xFF3C4043),
        accentPrimary = Color(0xFF1A73E8),
        accentSecondary = Color(0xFF0B57D0),
        commandBarBg = Color(0xFFEDF1F7),
        previewCardBg = Color(0xFFF6F8FC),
        isDark = false,
        keyBorderColor = Color(0x18000000)
    )

    val GBOARD_DARK = KeyboardTheme(
        id = "GBOARD_DARK",
        name = "Google Clean Dark",
        description = "Smooth charcoal Material dark keys just like dark Google Keyboard",
        emoji = "🖤",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1B1C1E), Color(0xFF18191B))
        ),
        surfaceColor = Color(0xFF18191B),
        keyBgColor = Color(0xFF303236),
        keyFunctionalBgColor = Color(0xFF25272A),
        keyPressedBgColor = Color(0xFF42454A),
        keyTextColor = Color(0xFFF1F3F4),
        keySecondaryTextColor = Color(0xFF9AA0A6),
        keyFunctionalTextColor = Color(0xFFDADCE0),
        accentPrimary = Color(0xFFA8C7FA),
        accentSecondary = Color(0xFF7CACF8),
        commandBarBg = Color(0xFF1B1C1E),
        previewCardBg = Color(0xFF212225),
        isDark = true,
        keyBorderColor = Color(0x14FFFFFF)
    )

    val IOS_LIGHT = KeyboardTheme(
        id = "IOS_LIGHT",
        name = "iPhone iOS Light",
        description = "Classic Apple iOS light keyboard palette with crisp white keys & blue Return",
        emoji = "🍏",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFD1D5DB), Color(0xFFCDD2D9))
        ),
        surfaceColor = Color(0xFFCDD2D9),
        keyBgColor = Color(0xFFFFFFFF),
        keyFunctionalBgColor = Color(0xFFACB3BF),
        keyPressedBgColor = Color(0xFFE5E7EB),
        keyTextColor = Color(0xFF000000),
        keySecondaryTextColor = Color(0xFF6B7280),
        keyFunctionalTextColor = Color(0xFF111827),
        accentPrimary = Color(0xFF007AFF),
        accentSecondary = Color(0xFF0A84FF),
        commandBarBg = Color(0xFFD1D5DB),
        previewCardBg = Color(0xFFE5E7EB),
        isDark = false,
        keyBorderColor = Color(0x30000000)
    )

    val IOS_DARK = KeyboardTheme(
        id = "IOS_DARK",
        name = "iPhone iOS Dark",
        description = "Sleek Apple iOS dark mode keyboard with charcoal keys & iOS blue accents",
        emoji = "📱",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1C1C1E), Color(0xFF161618))
        ),
        surfaceColor = Color(0xFF161618),
        keyBgColor = Color(0xFF434346),
        keyFunctionalBgColor = Color(0xFF2C2C2E),
        keyPressedBgColor = Color(0xFF636366),
        keyTextColor = Color(0xFFFFFFFF),
        keySecondaryTextColor = Color(0xFFAEAEB2),
        keyFunctionalTextColor = Color(0xFFFFFFFF),
        accentPrimary = Color(0xFF0A84FF),
        accentSecondary = Color(0xFF64D2FF),
        commandBarBg = Color(0xFF1C1C1E),
        previewCardBg = Color(0xFF232326),
        isDark = true,
        keyBorderColor = Color(0x20000000)
    )

    val SYSTEM_DYNAMIC = KeyboardTheme(
        id = "SYSTEM_DYNAMIC", name = "Dynamic (Material You)",
        description = "Adapts to your phone wallpaper colors automatically like Gboard", emoji = "🎨",
        backgroundBrush = GBOARD_DARK.backgroundBrush,
        surfaceColor = GBOARD_DARK.surfaceColor, keyBgColor = GBOARD_DARK.keyBgColor,
        keyFunctionalBgColor = GBOARD_DARK.keyFunctionalBgColor, keyPressedBgColor = GBOARD_DARK.keyPressedBgColor,
        keyTextColor = GBOARD_DARK.keyTextColor, keySecondaryTextColor = GBOARD_DARK.keySecondaryTextColor,
        keyFunctionalTextColor = GBOARD_DARK.keyFunctionalTextColor,
        accentPrimary = GBOARD_DARK.accentPrimary, accentSecondary = GBOARD_DARK.accentSecondary,
        commandBarBg = GBOARD_DARK.commandBarBg, previewCardBg = GBOARD_DARK.previewCardBg, isDark = true
    )

    val CYBERPUNK_NEON = KeyboardTheme(
        id = "CYBERPUNK_NEON",
        name = "Cyberpunk Neon",
        description = "High-voltage electric cyan & neon fuchsia with glowing accents",
        emoji = "⚡",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0F0C20), Color(0xFF07060D))
        ),
        surfaceColor = Color(0xFF0D0A1A),
        keyBgColor = Color(0xFF1A162B),
        keyFunctionalBgColor = Color(0xFF141122),
        keyPressedBgColor = Color(0xFF2C2448),
        keyTextColor = Color(0xFFF8FAFC),
        keySecondaryTextColor = Color(0xFF00E5FF),
        keyFunctionalTextColor = Color(0xFFE2E8F0),
        accentPrimary = Color(0xFF00E5FF),
        accentSecondary = Color(0xFFF43F5E),
        commandBarBg = Color(0xFF120E24),
        previewCardBg = Color(0xFF100C22),
        isDark = true
    )

    val MIDNIGHT_OLED = KeyboardTheme(
        id = "MIDNIGHT_OLED",
        name = "Midnight OLED",
        description = "Pure pitch-black OLED power saver with crisp white typography",
        emoji = "🖤",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF000000), Color(0xFF000000))
        ),
        surfaceColor = Color(0xFF000000),
        keyBgColor = Color(0xFF121214),
        keyFunctionalBgColor = Color(0xFF0A0A0C),
        keyPressedBgColor = Color(0xFF242428),
        keyTextColor = Color(0xFFFFFFFF),
        keySecondaryTextColor = Color(0xFF71717A),
        keyFunctionalTextColor = Color(0xFFA1A1AA),
        accentPrimary = Color(0xFF38BDF8),
        accentSecondary = Color(0xFF818CF8),
        commandBarBg = Color(0xFF050507),
        previewCardBg = Color(0xFF0A0A0C),
        isDark = true
    )

    val AURORA_GLASS = KeyboardTheme(
        id = "AURORA_GLASS",
        name = "Aurora Glass",
        description = "Luminous northern lights emerald & sapphire frosted glass",
        emoji = "✨",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0B192C), Color(0xFF051120))
        ),
        surfaceColor = Color(0xFF081526),
        keyBgColor = Color(0xFF112642),
        keyFunctionalBgColor = Color(0xFF0C1B30),
        keyPressedBgColor = Color(0xFF1A3860),
        keyTextColor = Color(0xFFE6FFFA),
        keySecondaryTextColor = Color(0xFF2DD4BF),
        keyFunctionalTextColor = Color(0xFF99F6E4),
        accentPrimary = Color(0xFF2DD4BF),
        accentSecondary = Color(0xFF60A5FA),
        commandBarBg = Color(0xFF07182E),
        previewCardBg = Color(0xFF061426),
        isDark = true
    )

    val TOKYO_NIGHT = KeyboardTheme(
        id = "TOKYO_NIGHT",
        name = "Tokyo Night",
        description = "Iconic Japanese synth aesthetics with pastel blues & sakura pink",
        emoji = "🌸",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1A1B26), Color(0xFF13141C))
        ),
        surfaceColor = Color(0xFF161620),
        keyBgColor = Color(0xFF24283B),
        keyFunctionalBgColor = Color(0xFF1F2335),
        keyPressedBgColor = Color(0xFF3B4261),
        keyTextColor = Color(0xFFC0CAF5),
        keySecondaryTextColor = Color(0xFF7AA2F7),
        keyFunctionalTextColor = Color(0xFFA9B1D6),
        accentPrimary = Color(0xFF7AA2F7),
        accentSecondary = Color(0xFFF7768E),
        commandBarBg = Color(0xFF191A24),
        previewCardBg = Color(0xFF171722),
        isDark = true
    )

    val SUNSET_HORIZON = KeyboardTheme(
        id = "SUNSET_HORIZON",
        name = "Sunset Horizon",
        description = "Warm twilight dusk fading into coral pink & golden amber",
        emoji = "🌅",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1C1326), Color(0xFF110A1A))
        ),
        surfaceColor = Color(0xFF160E20),
        keyBgColor = Color(0xFF281C38),
        keyFunctionalBgColor = Color(0xFF1E142B),
        keyPressedBgColor = Color(0xFF402D59),
        keyTextColor = Color(0xFFFFF1F2),
        keySecondaryTextColor = Color(0xFFFB7185),
        keyFunctionalTextColor = Color(0xFFFDA4AF),
        accentPrimary = Color(0xFFFB7185),
        accentSecondary = Color(0xFFFBBF24),
        commandBarBg = Color(0xFF1B1126),
        previewCardBg = Color(0xFF180F22),
        isDark = true
    )

    val EMERALD_MATRIX = KeyboardTheme(
        id = "EMERALD_MATRIX",
        name = "Emerald Matrix",
        description = "Futuristic terminal obsidian with glowing radioactive green",
        emoji = "💚",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF08140E), Color(0xFF030A06))
        ),
        surfaceColor = Color(0xFF05100B),
        keyBgColor = Color(0xFF0E2419),
        keyFunctionalBgColor = Color(0xFF091A11),
        keyPressedBgColor = Color(0xFF173D2A),
        keyTextColor = Color(0xFFECFDF5),
        keySecondaryTextColor = Color(0xFF10B981),
        keyFunctionalTextColor = Color(0xFF6EE7B7),
        accentPrimary = Color(0xFF10B981),
        accentSecondary = Color(0xFF34D399),
        commandBarBg = Color(0xFF06140D),
        previewCardBg = Color(0xFF041009),
        isDark = true
    )

    val DEEP_SPACE = KeyboardTheme(
        id = "DEEP_SPACE",
        name = "Deep Space",
        description = "Cosmic nebula dark navy with royal ultraviolet & pulsar cyan",
        emoji = "🌌",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0F172A), Color(0xFF090D1A))
        ),
        surfaceColor = Color(0xFF0B1120),
        keyBgColor = Color(0xFF1E293B),
        keyFunctionalBgColor = Color(0xFF172033),
        keyPressedBgColor = Color(0xFF334155),
        keyTextColor = Color(0xFFF8FAFC),
        keySecondaryTextColor = Color(0xFF818CF8),
        keyFunctionalTextColor = Color(0xFFCBD5E1),
        accentPrimary = Color(0xFF7C4DFF),
        accentSecondary = Color(0xFF00E5FF),
        commandBarBg = Color(0xFF0E1626),
        previewCardBg = Color(0xFF0C1322),
        isDark = true
    )

    val DRACULA_PRO = KeyboardTheme(
        id = "DRACULA_PRO",
        name = "Dracula Pro",
        description = "Gothic midnight slate with electric vampire purple & neon pink",
        emoji = "🧛",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF282A36), Color(0xFF191A21))
        ),
        surfaceColor = Color(0xFF1E1F29),
        keyBgColor = Color(0xFF343746),
        keyFunctionalBgColor = Color(0xFF262833),
        keyPressedBgColor = Color(0xFF44475A),
        keyTextColor = Color(0xFFF8F8F2),
        keySecondaryTextColor = Color(0xFFBD93F9),
        keyFunctionalTextColor = Color(0xFF8BE9FD),
        accentPrimary = Color(0xFFBD93F9),
        accentSecondary = Color(0xFFFF79C6),
        commandBarBg = Color(0xFF21222C),
        previewCardBg = Color(0xFF1E1F29),
        isDark = true
    )

    val NORDIC_FROST = KeyboardTheme(
        id = "NORDIC_FROST",
        name = "Nordic Frost",
        description = "Arctic polar night slate with glacial ice cyan & frost blue",
        emoji = "❄️",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2E3440), Color(0xFF242933))
        ),
        surfaceColor = Color(0xFF242933),
        keyBgColor = Color(0xFF3B4252),
        keyFunctionalBgColor = Color(0xFF2E3440),
        keyPressedBgColor = Color(0xFF4C566A),
        keyTextColor = Color(0xFFECEFF4),
        keySecondaryTextColor = Color(0xFF88C0D0),
        keyFunctionalTextColor = Color(0xFFD8DEE9),
        accentPrimary = Color(0xFF88C0D0),
        accentSecondary = Color(0xFF81A1C1),
        commandBarBg = Color(0xFF292E39),
        previewCardBg = Color(0xFF242933),
        isDark = true
    )

    val MOCHA_ESPRESSO = KeyboardTheme(
        id = "MOCHA_ESPRESSO",
        name = "Mocha Espresso",
        description = "Cozy dark-roast espresso with warm caramel peach & soft lavender",
        emoji = "☕",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1E1E2E), Color(0xFF11111B))
        ),
        surfaceColor = Color(0xFF181825),
        keyBgColor = Color(0xFF313244),
        keyFunctionalBgColor = Color(0xFF242536),
        keyPressedBgColor = Color(0xFF45475A),
        keyTextColor = Color(0xFFCDD6F4),
        keySecondaryTextColor = Color(0xFFFAB387),
        keyFunctionalTextColor = Color(0xFFBAC2DE),
        accentPrimary = Color(0xFFFAB387),
        accentSecondary = Color(0xFFCBA6F7),
        commandBarBg = Color(0xFF181825),
        previewCardBg = Color(0xFF141420),
        isDark = true
    )

    val CARBON_TITANIUM = KeyboardTheme(
        id = "CARBON_TITANIUM",
        name = "Carbon Titanium",
        description = "Brushed stealth gunmetal carbon with hyper-orange mechanical legends",
        emoji = "🏎️",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF181A1D), Color(0xFF0E1012))
        ),
        surfaceColor = Color(0xFF111315),
        keyBgColor = Color(0xFF23262A),
        keyFunctionalBgColor = Color(0xFF1A1C1F),
        keyPressedBgColor = Color(0xFF363A40),
        keyTextColor = Color(0xFFF3F4F6),
        keySecondaryTextColor = Color(0xFFFF6B00),
        keyFunctionalTextColor = Color(0xFF9CA3AF),
        accentPrimary = Color(0xFFFF6B00),
        accentSecondary = Color(0xFFF59E0B),
        commandBarBg = Color(0xFF141619),
        previewCardBg = Color(0xFF111315),
        isDark = true
    )

    val ABYSSAL_BIOLUME = KeyboardTheme(
        id = "ABYSSAL_BIOLUME",
        name = "Abyssal Biolume",
        description = "Deep ocean trench midnight teal with bioluminescent aqua & coral",
        emoji = "🌊",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF061E29), Color(0xFF031017))
        ),
        surfaceColor = Color(0xFF04151F),
        keyBgColor = Color(0xFF0C2D3D),
        keyFunctionalBgColor = Color(0xFF08202C),
        keyPressedBgColor = Color(0xFF14455C),
        keyTextColor = Color(0xFFE0FBFC),
        keySecondaryTextColor = Color(0xFF00F5D4),
        keyFunctionalTextColor = Color(0xFF98C1D9),
        accentPrimary = Color(0xFF00F5D4),
        accentSecondary = Color(0xFFFF5E7E),
        commandBarBg = Color(0xFF051924),
        previewCardBg = Color(0xFF04151F),
        isDark = true
    )

    val ROSE_QUARTZ = KeyboardTheme(
        id = "ROSE_QUARTZ",
        name = "Rose Quartz",
        description = "Soft luxury daylight blush studio with crimson rose accents",
        emoji = "🌹",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF1F2), Color(0xFFFFE4E6))
        ),
        surfaceColor = Color(0xFFFFF5F6),
        keyBgColor = Color(0xFFFFFFFF),
        keyFunctionalBgColor = Color(0xFFFECDD3),
        keyPressedBgColor = Color(0xFFFDA4AF),
        keyTextColor = Color(0xFF4C0519),
        keySecondaryTextColor = Color(0xFFE11D48),
        keyFunctionalTextColor = Color(0xFF881337),
        accentPrimary = Color(0xFFE11D48),
        accentSecondary = Color(0xFFFB7185),
        commandBarBg = Color(0xFFFFE4E6),
        previewCardBg = Color(0xFFFFFFFF),
        isDark = false
    )

    val CHALK_STUDIO = KeyboardTheme(
        id = "CHALK_STUDIO",
        name = "Chalk Studio",
        description = "Clean Scandinavian studio light theme with royal blue accents",
        emoji = "☀️",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0))
        ),
        surfaceColor = Color(0xFFF8FAFC),
        keyBgColor = Color(0xFFFFFFFF),
        keyFunctionalBgColor = Color(0xFFE2E8F0),
        keyPressedBgColor = Color(0xFFCBD5E1),
        keyTextColor = Color(0xFF0F172A),
        keySecondaryTextColor = Color(0xFF64748B),
        keyFunctionalTextColor = Color(0xFF334155),
        accentPrimary = Color(0xFF2563EB),
        accentSecondary = Color(0xFF0EA5E9),
        commandBarBg = Color(0xFFF1F5F9),
        previewCardBg = Color(0xFFFFFFFF),
        isDark = false
    )

    val SAKURA_BLOSSOM = KeyboardTheme(
        id = "SAKURA_BLOSSOM",
        name = "Sakura Blossom",
        description = "Soft cherry blossom pink daylight keys with rose accents",
        emoji = "🌸",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFDF2F8), Color(0xFFFCE7F3))
        ),
        surfaceColor = Color(0xFFFCE7F3),
        keyBgColor = Color(0xFFFFFFFF),
        keyFunctionalBgColor = Color(0xFFFBCFE8),
        keyPressedBgColor = Color(0xFFF9A8D4),
        keyTextColor = Color(0xFF4A1525),
        keySecondaryTextColor = Color(0xFF9D4E6C),
        keyFunctionalTextColor = Color(0xFF831843),
        accentPrimary = Color(0xFFEC4899),
        accentSecondary = Color(0xFFF43F5E),
        commandBarBg = Color(0xFFFDF2F8),
        previewCardBg = Color(0xFFFFFFFF),
        isDark = false,
        keyBorderColor = Color(0x1AEC4899)
    )

    val RETRO_SYNTHWAVE = KeyboardTheme(
        id = "RETRO_SYNTHWAVE",
        name = "Retro Synthwave",
        description = "80s outrun violet & electric magenta neon",
        emoji = "🌆",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1A0B2E), Color(0xFF2D114D))
        ),
        surfaceColor = Color(0xFF1A0B2E),
        keyBgColor = Color(0xFF2B144A),
        keyFunctionalBgColor = Color(0xFF3E1C6B),
        keyPressedBgColor = Color(0xFF5B21B6),
        keyTextColor = Color(0xFFFDF4FF),
        keySecondaryTextColor = Color(0xFFE879F9),
        keyFunctionalTextColor = Color(0xFF22D3EE),
        accentPrimary = Color(0xFFF43F5E),
        accentSecondary = Color(0xFF22D3EE),
        commandBarBg = Color(0xFF150826),
        previewCardBg = Color(0xFF240F40),
        isDark = true,
        keyBorderColor = Color(0x33E879F9)
    )

    val FOREST_MOSS = KeyboardTheme(
        id = "FOREST_MOSS",
        name = "Forest Moss",
        description = "Deep woodland pine with warm amber highlights",
        emoji = "🌲",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0B1914), Color(0xFF11241D))
        ),
        surfaceColor = Color(0xFF0E1F19),
        keyBgColor = Color(0xFF183329),
        keyFunctionalBgColor = Color(0xFF122820),
        keyPressedBgColor = Color(0xFF254D3E),
        keyTextColor = Color(0xFFECFDF5),
        keySecondaryTextColor = Color(0xFF6EE7B7),
        keyFunctionalTextColor = Color(0xFFA7F3D0),
        accentPrimary = Color(0xFFF59E0B),
        accentSecondary = Color(0xFF10B981),
        commandBarBg = Color(0xFF091410),
        previewCardBg = Color(0xFF132921),
        isDark = true,
        keyBorderColor = Color(0x226EE7B7)
    )

    val GOLD_LUXURY = KeyboardTheme(
        id = "GOLD_LUXURY",
        name = "Obsidian Gold",
        description = "Matte obsidian keys with champagne gold accents",
        emoji = "✨",
        backgroundBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A0A0A), Color(0xFF14120F))
        ),
        surfaceColor = Color(0xFF0F0F0F),
        keyBgColor = Color(0xFF1C1A17),
        keyFunctionalBgColor = Color(0xFF141311),
        keyPressedBgColor = Color(0xFF2E2922),
        keyTextColor = Color(0xFFFAF6EE),
        keySecondaryTextColor = Color(0xFFD4AF37),
        keyFunctionalTextColor = Color(0xFFE5C158),
        accentPrimary = Color(0xFFD4AF37),
        accentSecondary = Color(0xFFF59E0B),
        commandBarBg = Color(0xFF090909),
        previewCardBg = Color(0xFF171512),
        isDark = true,
        keyBorderColor = Color(0x33D4AF37)
    )

    val allThemes: List<KeyboardTheme> = listOf(
        SYSTEM_DYNAMIC,
        GBOARD_LIGHT,
        GBOARD_DARK,
        IOS_LIGHT,
        IOS_DARK,
        CYBERPUNK_NEON,
        MIDNIGHT_OLED,
        AURORA_GLASS,
        TOKYO_NIGHT,
        SUNSET_HORIZON,
        EMERALD_MATRIX,
        DEEP_SPACE,
        DRACULA_PRO,
        NORDIC_FROST,
        MOCHA_ESPRESSO,
        CARBON_TITANIUM,
        ABYSSAL_BIOLUME,
        ROSE_QUARTZ,
        CHALK_STUDIO,
        SAKURA_BLOSSOM,
        RETRO_SYNTHWAVE,
        FOREST_MOSS,
        GOLD_LUXURY
    )

    fun getTheme(id: String): KeyboardTheme {
        if (id.equals("SYSTEM", ignoreCase = true)) return SYSTEM_DYNAMIC
        return allThemes.find { it.id.equals(id, ignoreCase = true) } ?: SYSTEM_DYNAMIC
    }
}
