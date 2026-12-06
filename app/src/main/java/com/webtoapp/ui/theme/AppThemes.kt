package com.webtoapp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.webtoapp.core.i18n.AppLanguage
import com.webtoapp.core.i18n.Strings

enum class AppThemeType(
    val icon: String,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val previewSurfaceLight: Color,
    val previewSurfaceDark: Color
) {
    AURORA_STUDIO(
        icon = "AutoAwesome",
        previewPrimary = Color(0xFF6334C5),
        previewSecondary = Color(0xFF06B6D4),
        previewSurfaceLight = Color(0xFFF6F5FF),
        previewSurfaceDark = Color(0xFF090814)
    ),
    OBSIDIAN_GLASS(
        icon = "DarkMode",
        previewPrimary = Color(0xFF4F46E5),
        previewSecondary = Color(0xFF38BDF8),
        previewSurfaceLight = Color(0xFFF3F6FC),
        previewSurfaceDark = Color(0xFF0B0E17)
    ),
    EMERALD_PULSE(
        icon = "Spa",
        previewPrimary = Color(0xFF059669),
        previewSecondary = Color(0xFF2563EB),
        previewSurfaceLight = Color(0xFFF2FBF7),
        previewSurfaceDark = Color(0xFF07130F)
    ),
    SUNSET_BENTO(
        icon = "Palette",
        previewPrimary = Color(0xFFEA580C),
        previewSecondary = Color(0xFF7C3AED),
        previewSurfaceLight = Color(0xFFFCF8F4),
        previewSurfaceDark = Color(0xFF130D0A)
    ),
    KIMI_NO_NAWA(
        icon = "Minimize",
        previewPrimary = Color(0xFF111113),
        previewSecondary = Color(0xFF6E6E71),
        previewSurfaceLight = Color(0xFFF7F7F9),
        previewSurfaceDark = Color(0xFF0A0A0C)
    );

    fun getDisplayName(): String = when (this) {
        AURORA_STUDIO -> if (Strings.lang == AppLanguage.HINDI) "ऑरोरा स्टूडियो" else "Aurora Studio"
        OBSIDIAN_GLASS -> if (Strings.lang == AppLanguage.HINDI) "ऑब्सीडियन ग्लास" else "Obsidian Glass"
        EMERALD_PULSE -> if (Strings.lang == AppLanguage.HINDI) "एमरल्ड पल्स" else "Emerald Pulse"
        SUNSET_BENTO -> if (Strings.lang == AppLanguage.HINDI) "सनसेट बेंटो" else "Sunset Bento"
        KIMI_NO_NAWA -> if (Strings.lang == AppLanguage.HINDI) "मोनो क्लासिक" else Strings.themeKimiNoNawa
    }

    fun getDescription(): String = when (this) {
        AURORA_STUDIO -> if (Strings.lang == AppLanguage.HINDI) "सिग्नेचर वॉयलेट और सियान ग्रेडिएंट स्टूडियो" else "Signature Velvet Violet & Cyan Studio"
        OBSIDIAN_GLASS -> if (Strings.lang == AppLanguage.HINDI) "गहरा स्लेट ग्लास और इलेक्ट्रिक ब्लू" else "Deep Obsidian Slate & Electric Sky"
        EMERALD_PULSE -> if (Strings.lang == AppLanguage.HINDI) "ताज़ा एमरल्ड ग्रीन और सफ़ायर ब्लू" else "Fresh Emerald Teal & Sapphire"
        SUNSET_BENTO -> if (Strings.lang == AppLanguage.HINDI) "गर्म कोरल और प्लम बेंटो पैलेट" else "Warm Coral & Plum Editorial Bento"
        KIMI_NO_NAWA -> Strings.themeKimiNoNawaDesc
    }
}

@Stable
data class AppTheme(
    val type: AppThemeType,
    val lightColors: ColorScheme,
    val darkColors: ColorScheme,
    val shapes: ThemeShapes
)

@Stable
data class ThemeShapes(
    val cornerRadius: Dp,
    val buttonRadius: Dp,
    val cardRadius: Dp,
    val dialogRadius: Dp,
    val useRoundedButtons: Boolean,
    val useSoftShadows: Boolean
)

object AppThemes {

    private val StudioShapes = ThemeShapes(
        cornerRadius = 18.dp,
        buttonRadius = 14.dp,
        cardRadius = 18.dp,
        dialogRadius = 24.dp,
        useRoundedButtons = true,
        useSoftShadows = true
    )

    val AuroraStudio = AppTheme(
        type = AppThemeType.AURORA_STUDIO,
        lightColors = lightColorScheme(
            primary = Color(0xFF6334C5),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEBE4FF),
            onPrimaryContainer = Color(0xFF230861),
            inversePrimary = Color(0xFFCBB8FF),

            secondary = Color(0xFF0891B2),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD6F5FC),
            onSecondaryContainer = Color(0xFF043240),

            tertiary = Color(0xFFDB2777),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFE2EF),
            onTertiaryContainer = Color(0xFF4C0526),

            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),

            background = Color(0xFFF6F5FF),
            onBackground = Color(0xFF151226),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF151226),
            surfaceVariant = Color(0xFFEBE8F7),
            onSurfaceVariant = Color(0xFF534E6B),

            surfaceTint = Color(0xFF6334C5),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE6E2F5),
            surfaceContainer = Color(0xFFF1EFFB),
            surfaceContainerLow = Color(0xFFF8F7FF),
            surfaceContainerHigh = Color(0xFFEAE7F7),
            surfaceContainerHighest = Color(0xFFE2DEF2),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFFB9B3D1),
            outlineVariant = Color(0xFFDDD8EE),

            inverseSurface = Color(0xFF211C38),
            inverseOnSurface = Color(0xFFF3F0FF),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFA78BFA),
            onPrimary = Color(0xFF1B0748),
            primaryContainer = Color(0xFF392077),
            onPrimaryContainer = Color(0xFFEDE6FF),
            inversePrimary = Color(0xFF6334C5),

            secondary = Color(0xFF22D3EE),
            onSecondary = Color(0xFF032D38),
            secondaryContainer = Color(0xFF0C4150),
            onSecondaryContainer = Color(0xFFCFFAFE),

            tertiary = Color(0xFFF472B6),
            onTertiary = Color(0xFF460825),
            tertiaryContainer = Color(0xFF64153D),
            onTertiaryContainer = Color(0xFFFCE7F3),

            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),

            background = Color(0xFF090814),
            onBackground = Color(0xFFF1EFFF),
            surface = Color(0xFF110F21),
            onSurface = Color(0xFFF1EFFF),
            surfaceVariant = Color(0xFF1D1A33),
            onSurfaceVariant = Color(0xFFB4AED0),

            surfaceTint = Color(0xFFA78BFA),
            surfaceBright = Color(0xFF2B2748),
            surfaceDim = Color(0xFF070610),
            surfaceContainer = Color(0xFF161329),
            surfaceContainerLow = Color(0xFF121023),
            surfaceContainerHigh = Color(0xFF1E1B36),
            surfaceContainerHighest = Color(0xFF262342),
            surfaceContainerLowest = Color(0xFF090814),

            outline = Color(0xFF4E496E),
            outlineVariant = Color(0xFF2D2847),

            inverseSurface = Color(0xFFF1EFFF),
            inverseOnSurface = Color(0xFF151226),
            scrim = Color(0xFF000000)
        ),
        shapes = StudioShapes
    )

    val ObsidianGlass = AppTheme(
        type = AppThemeType.OBSIDIAN_GLASS,
        lightColors = lightColorScheme(
            primary = Color(0xFF4F46E5),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE0E7FF),
            onPrimaryContainer = Color(0xFF1E1B4B),
            inversePrimary = Color(0xFFA5B4FC),

            secondary = Color(0xFF0284C7),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE0F2FE),
            onSecondaryContainer = Color(0xFF082F49),

            tertiary = Color(0xFFD97706),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFEF3C7),
            onTertiaryContainer = Color(0xFF451A03),

            error = Color(0xFFDC2626),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF450A0A),

            background = Color(0xFFF3F6FC),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE6ECF7),
            onSurfaceVariant = Color(0xFF475569),

            surfaceTint = Color(0xFF4F46E5),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE2E8F0),
            surfaceContainer = Color(0xFFEEF2FA),
            surfaceContainerLow = Color(0xFFF7F9FE),
            surfaceContainerHigh = Color(0xFFE6ECF6),
            surfaceContainerHighest = Color(0xFFDCE4F2),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFF94A3B8),
            outlineVariant = Color(0xFFCBD5E1),

            inverseSurface = Color(0xFF1E293B),
            inverseOnSurface = Color(0xFFF8FAFC),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF818CF8),
            onPrimary = Color(0xFF0F1240),
            primaryContainer = Color(0xFF282D78),
            onPrimaryContainer = Color(0xFFE0E7FF),
            inversePrimary = Color(0xFF4F46E5),

            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF06293F),
            secondaryContainer = Color(0xFF0F3D5C),
            onSecondaryContainer = Color(0xFFE0F2FE),

            tertiary = Color(0xFFFBBF24),
            onTertiary = Color(0xFF3E2400),
            tertiaryContainer = Color(0xFF5A3905),
            onTertiaryContainer = Color(0xFFFEF3C7),

            error = Color(0xFFFCA5A5),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFEE2E2),

            background = Color(0xFF0B0E17),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF111624),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF1C2337),
            onSurfaceVariant = Color(0xFF94A3B8),

            surfaceTint = Color(0xFF818CF8),
            surfaceBright = Color(0xFF28324D),
            surfaceDim = Color(0xFF080A11),
            surfaceContainer = Color(0xFF151C2D),
            surfaceContainerLow = Color(0xFF111726),
            surfaceContainerHigh = Color(0xFF1D253B),
            surfaceContainerHighest = Color(0xFF252F4A),
            surfaceContainerLowest = Color(0xFF0B0E17),

            outline = Color(0xFF475569),
            outlineVariant = Color(0xFF252F47),

            inverseSurface = Color(0xFFF1F5F9),
            inverseOnSurface = Color(0xFF0F172A),
            scrim = Color(0xFF000000)
        ),
        shapes = StudioShapes
    )

    val EmeraldPulse = AppTheme(
        type = AppThemeType.EMERALD_PULSE,
        lightColors = lightColorScheme(
            primary = Color(0xFF059669),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD1FAE5),
            onPrimaryContainer = Color(0xFF022C22),
            inversePrimary = Color(0xFF6EE7B7),

            secondary = Color(0xFF2563EB),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFDBEAFE),
            onSecondaryContainer = Color(0xFF172554),

            tertiary = Color(0xFFD97706),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFEF3C7),
            onTertiaryContainer = Color(0xFF451A03),

            error = Color(0xFFDC2626),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF450A0A),

            background = Color(0xFFF2FBF7),
            onBackground = Color(0xFF0B1F17),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0B1F17),
            surfaceVariant = Color(0xFFE2F3EB),
            onSurfaceVariant = Color(0xFF3F5E51),

            surfaceTint = Color(0xFF059669),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFDCEEE5),
            surfaceContainer = Color(0xFFECF8F2),
            surfaceContainerLow = Color(0xFFF5FCF8),
            surfaceContainerHigh = Color(0xFFE3F4EB),
            surfaceContainerHighest = Color(0xFFD8EDE2),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFF9CC5B2),
            outlineVariant = Color(0xFFCAE3D7),

            inverseSurface = Color(0xFF123024),
            inverseOnSurface = Color(0xFFECFDF5),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF34D399),
            onPrimary = Color(0xFF022C22),
            primaryContainer = Color(0xFF065F46),
            onPrimaryContainer = Color(0xFFD1FAE5),
            inversePrimary = Color(0xFF059669),

            secondary = Color(0xFF60A5FA),
            onSecondary = Color(0xFF0A2454),
            secondaryContainer = Color(0xFF1E3A8A),
            onSecondaryContainer = Color(0xFFDBEAFE),

            tertiary = Color(0xFFFCD34D),
            onTertiary = Color(0xFF3D2700),
            tertiaryContainer = Color(0xFF5C3E00),
            onTertiaryContainer = Color(0xFFFEF3C7),

            error = Color(0xFFFCA5A5),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFEE2E2),

            background = Color(0xFF07130F),
            onBackground = Color(0xFFECFDF5),
            surface = Color(0xFF0D1D17),
            onSurface = Color(0xFFECFDF5),
            surfaceVariant = Color(0xFF162C23),
            onSurfaceVariant = Color(0xFF9AC2B0),

            surfaceTint = Color(0xFF34D399),
            surfaceBright = Color(0xFF213F32),
            surfaceDim = Color(0xFF050E0B),
            surfaceContainer = Color(0xFF12251E),
            surfaceContainerLow = Color(0xFF0E1F19),
            surfaceContainerHigh = Color(0xFF193027),
            surfaceContainerHighest = Color(0xFF203C31),
            surfaceContainerLowest = Color(0xFF07130F),

            outline = Color(0xFF3A5D4D),
            outlineVariant = Color(0xFF203B2F),

            inverseSurface = Color(0xFFECFDF5),
            inverseOnSurface = Color(0xFF0B1F17),
            scrim = Color(0xFF000000)
        ),
        shapes = StudioShapes
    )

    val SunsetBento = AppTheme(
        type = AppThemeType.SUNSET_BENTO,
        lightColors = lightColorScheme(
            primary = Color(0xFFEA580C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFEDD5),
            onPrimaryContainer = Color(0xFF431407),
            inversePrimary = Color(0xFFFDBA74),

            secondary = Color(0xFF7C3AED),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = Color(0xFF2E1065),

            tertiary = Color(0xFF0D9488),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCCFBF1),
            onTertiaryContainer = Color(0xFF042F2E),

            error = Color(0xFFDC2626),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF450A0A),

            background = Color(0xFFFCF8F4),
            onBackground = Color(0xFF231710),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF231710),
            surfaceVariant = Color(0xFFF5ECE4),
            onSurfaceVariant = Color(0xFF6B5445),

            surfaceTint = Color(0xFFEA580C),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFEFE4DA),
            surfaceContainer = Color(0xFFF8F1EA),
            surfaceContainerLow = Color(0xFFFDF9F6),
            surfaceContainerHigh = Color(0xFFF3EAE1),
            surfaceContainerHighest = Color(0xFFECE0D5),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFFD0BFB0),
            outlineVariant = Color(0xFFE9DDD1),

            inverseSurface = Color(0xFF332219),
            inverseOnSurface = Color(0xFFFFF7ED),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFFB923C),
            onPrimary = Color(0xFF431407),
            primaryContainer = Color(0xFF7C2D12),
            onPrimaryContainer = Color(0xFFFFEDD5),
            inversePrimary = Color(0xFFEA580C),

            secondary = Color(0xFFC084FC),
            onSecondary = Color(0xFF3B0764),
            secondaryContainer = Color(0xFF581C87),
            onSecondaryContainer = Color(0xFFF3E8FF),

            tertiary = Color(0xFF2DD4BF),
            onTertiary = Color(0xFF042F2E),
            tertiaryContainer = Color(0xFF115E59),
            onTertiaryContainer = Color(0xFFCCFBF1),

            error = Color(0xFFFCA5A5),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFEE2E2),

            background = Color(0xFF130D0A),
            onBackground = Color(0xFFFFF7ED),
            surface = Color(0xFF1D1410),
            onSurface = Color(0xFFFFF7ED),
            surfaceVariant = Color(0xFF2B1E18),
            onSurfaceVariant = Color(0xFFCBB2A0),

            surfaceTint = Color(0xFFFB923C),
            surfaceBright = Color(0xFF3C2B23),
            surfaceDim = Color(0xFF0D0806),
            surfaceContainer = Color(0xFF241A15),
            surfaceContainerLow = Color(0xFF1E1510),
            surfaceContainerHigh = Color(0xFF2E211A),
            surfaceContainerHighest = Color(0xFF382820),
            surfaceContainerLowest = Color(0xFF130D0A),

            outline = Color(0xFF634C3E),
            outlineVariant = Color(0xFF3A2B22),

            inverseSurface = Color(0xFFFFF7ED),
            inverseOnSurface = Color(0xFF231710),
            scrim = Color(0xFF000000)
        ),
        shapes = StudioShapes
    )

    val KimiNoNawa = AppTheme(
        type = AppThemeType.KIMI_NO_NAWA,
        lightColors = lightColorScheme(
            primary = Color(0xFF111113),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE8E8EB),
            onPrimaryContainer = Color(0xFF111113),
            inversePrimary = Color(0xFFD5D5D8),

            secondary = Color(0xFF3E3E40),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEEEEF1),
            onSecondaryContainer = Color(0xFF1A1A1D),

            tertiary = Color(0xFF6E6E71),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFEFEFF2),
            onTertiaryContainer = Color(0xFF1A1A1D),

            error = Color(0xFF8A1D1D),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9E4E4),
            onErrorContainer = Color(0xFF3B0F0F),

            background = Color(0xFFF7F7F9),
            onBackground = Color(0xFF111113),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF111113),
            surfaceVariant = Color(0xFFEEEEF1),
            onSurfaceVariant = Color(0xFF5A5A5F),

            surfaceTint = Color(0xFF111113),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFEAEAEE),
            surfaceContainer = Color(0xFFF3F3F5),
            surfaceContainerLow = Color(0xFFF7F7F9),
            surfaceContainerHigh = Color(0xFFEDEDF0),
            surfaceContainerHighest = Color(0xFFE5E5E9),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFFBEBEC3),
            outlineVariant = Color(0xFFDFDFE3),

            inverseSurface = Color(0xFF29292C),
            inverseOnSurface = Color(0xFFF2F2F4),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFF2F2F4),
            onPrimary = Color(0xFF111113),
            primaryContainer = Color(0xFF2A2A2E),
            onPrimaryContainer = Color(0xFFE4E4E7),
            inversePrimary = Color(0xFF5A5A5E),

            secondary = Color(0xFFBDBDC1),
            onSecondary = Color(0xFF111113),
            secondaryContainer = Color(0xFF242428),
            onSecondaryContainer = Color(0xFFDCDCE0),

            tertiary = Color(0xFF8A8A8E),
            onTertiary = Color(0xFF111113),
            tertiaryContainer = Color(0xFF232327),
            onTertiaryContainer = Color(0xFFD4D4D8),

            error = Color(0xFFE7A3A3),
            onError = Color(0xFF1A0808),
            errorContainer = Color(0xFF3B1515),
            onErrorContainer = Color(0xFFF4D4D4),

            background = Color(0xFF0A0A0C),
            onBackground = Color(0xFFEBEBEE),
            surface = Color(0xFF121215),
            onSurface = Color(0xFFEBEBEE),
            surfaceVariant = Color(0xFF1E1E22),
            onSurfaceVariant = Color(0xFFB2B2B7),

            surfaceTint = Color(0xFFF2F2F4),
            surfaceBright = Color(0xFF2F2F33),
            surfaceDim = Color(0xFF0A0A0C),
            surfaceContainer = Color(0xFF17171B),
            surfaceContainerLow = Color(0xFF131317),
            surfaceContainerHigh = Color(0xFF1D1D21),
            surfaceContainerHighest = Color(0xFF26262B),
            surfaceContainerLowest = Color(0xFF08080A),

            outline = Color(0xFF45454A),
            outlineVariant = Color(0xFF2A2A2E),

            inverseSurface = Color(0xFFE6E6EA),
            inverseOnSurface = Color(0xFF141416),
            scrim = Color(0xFF000000)
        ),
        shapes = ThemeShapes(
            cornerRadius = 14.dp,
            buttonRadius = 10.dp,
            cardRadius = 14.dp,
            dialogRadius = 20.dp,
            useRoundedButtons = true,
            useSoftShadows = false
        )
    )

    val Default: AppTheme = AuroraStudio

    fun getTheme(type: AppThemeType): AppTheme = when (type) {
        AppThemeType.AURORA_STUDIO -> AuroraStudio
        AppThemeType.OBSIDIAN_GLASS -> ObsidianGlass
        AppThemeType.EMERALD_PULSE -> EmeraldPulse
        AppThemeType.SUNSET_BENTO -> SunsetBento
        AppThemeType.KIMI_NO_NAWA -> KimiNoNawa
    }
}

fun AppThemeType.getLocalizedDisplayName(): String = getDisplayName()

fun AppThemeType.getLocalizedDescription(): String = getDescription()
