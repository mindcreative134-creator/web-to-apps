package com.webtoapp.ui.theme

import androidx.compose.animation.core.*
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.webtoapp.core.i18n.AppStringsProvider

/**
 * App theme system (minimal palette).
 */

// ==================== Theme Definitions ====================

enum class AppThemeType(val icon: String) {
    OBSIDIAN_GLASS("Obsidian"),
    MATERIAL_THREE("Material3"),
    CLEAN_BENTO("Bento");

    fun getDisplayName(): String = when (this) {
        OBSIDIAN_GLASS -> "Obsidian Glass Studio"
        MATERIAL_THREE -> "Material 3 Expressive"
        CLEAN_BENTO -> "Clean Bento Minimal"
    }

    fun getDescription(): String = when (this) {
        OBSIDIAN_GLASS -> "Frosted OLED dark glass, indigo & cyan glow"
        MATERIAL_THREE -> "Adaptive Material You tonal surfaces & dynamic colors"
        CLEAN_BENTO -> "Crisp minimalist bento cards & sharp cobalt borders"
    }

    companion object {
        fun fromName(name: String?): AppThemeType = when (name?.uppercase()) {
            "MATERIAL_THREE", "MATERIAL_YOU" -> MATERIAL_THREE
            "CLEAN_BENTO", "BENTO" -> CLEAN_BENTO
            "OBSIDIAN_GLASS", "KIMI_NO_NAWA", null, "" -> OBSIDIAN_GLASS
            else -> runCatching { valueOf(name.uppercase()) }.getOrDefault(OBSIDIAN_GLASS)
        }
    }
}

enum class AnimationStyle {
    SMOOTH, BOUNCY, SNAPPY, ELEGANT, PLAYFUL, DRAMATIC;
    
    fun getDisplayName(): String = when (this) {
        SMOOTH -> AppStringsProvider.current().animSmooth
        BOUNCY -> AppStringsProvider.current().animBouncy
        SNAPPY -> AppStringsProvider.current().animSnappy
        ELEGANT -> AppStringsProvider.current().animElegant
        PLAYFUL -> AppStringsProvider.current().animPlayful
        DRAMATIC -> AppStringsProvider.current().animDramatic
    }
}

enum class InteractionStyle {
    RIPPLE, GLOW, SCALE, SHAKE, MORPH, PARTICLE;
    
    fun getDisplayName(): String = when (this) {
        RIPPLE -> AppStringsProvider.current().interRipple
        GLOW -> AppStringsProvider.current().interGlow
        SCALE -> AppStringsProvider.current().interScale
        SHAKE -> AppStringsProvider.current().interShake
        MORPH -> AppStringsProvider.current().interMorph
        PARTICLE -> AppStringsProvider.current().interParticle
    }
}

@Stable
data class AppTheme(
    val type: AppThemeType,
    val lightColors: ColorScheme,
    val darkColors: ColorScheme,
    val animationStyle: AnimationStyle,
    val interactionStyle: InteractionStyle,
    val gradients: ThemeGradients,
    val effects: ThemeEffects,
    val shapes: ThemeShapes,
    val useDynamicColor: Boolean = false
)

@Stable
data class ThemeGradients(
    val primary: List<Color>,
    val secondary: List<Color>,
    val background: List<Color>,
    val accent: List<Color>,
    val shimmer: List<Color>
) {
    val primaryBrush: Brush get() = Brush.linearGradient(primary)
    val secondaryBrush: Brush get() = Brush.linearGradient(secondary)
    val backgroundBrush: Brush get() = Brush.linearGradient(background)
    val accentBrush: Brush get() = Brush.linearGradient(accent)
}

@Stable
data class ThemeEffects(
    val glowColor: Color,
    val glowRadius: Dp,
    val shadowColor: Color,
    val shadowElevation: Dp,
    val blurRadius: Dp,
    val particleColor: Color,
    val enableParticles: Boolean,
    val enableGlow: Boolean,
    val enableGlassmorphism: Boolean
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

// ==================== Theme Definitions ====================

object AppThemes {

    // ========== 1. Obsidian Glass Studio (Default) ==========
    val ObsidianGlass = AppTheme(
        type = AppThemeType.OBSIDIAN_GLASS,
        lightColors = lightColorScheme(
            primary = Color(0xFF6366F1),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEEF2FF),
            onPrimaryContainer = Color(0xFF312E81),
            inversePrimary = Color(0xFFC7D2FE),

            secondary = Color(0xFF06B6D4),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCFFAFE),
            onSecondaryContainer = Color(0xFF164E63),

            tertiary = Color(0xFF8B5CF6),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF3E8FF),
            onTertiaryContainer = Color(0xFF4C1D95),

            error = Color(0xFFEF4444),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),

            background = Color(0xFFF4F7FC),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFEFF3FA),
            onSurfaceVariant = Color(0xFF475569),

            surfaceTint = Color(0xFF6366F1),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE2E8F0),
            surfaceContainer = Color(0xFFF1F5F9),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFE8EEF7),
            surfaceContainerHighest = Color(0xFFDCE4F0),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),

            inverseSurface = Color(0xFF1E293B),
            inverseOnSurface = Color(0xFFF8FAFC),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF818CF8),
            onPrimary = Color(0xFF0B1021),
            primaryContainer = Color(0xFF282B59),
            onPrimaryContainer = Color(0xFFE0E7FF),
            inversePrimary = Color(0xFF4F46E5),

            secondary = Color(0xFF22D3EE),
            onSecondary = Color(0xFF04242C),
            secondaryContainer = Color(0xFF13414F),
            onSecondaryContainer = Color(0xFFCFFAFE),

            tertiary = Color(0xFFA78BFA),
            onTertiary = Color(0xFF170B33),
            tertiaryContainer = Color(0xFF3B1E70),
            onTertiaryContainer = Color(0xFFEDE9FE),

            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF991B1B),
            onErrorContainer = Color(0xFFFEE2E2),

            background = Color(0xFF070B14),
            onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF0F1626),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF192338),
            onSurfaceVariant = Color(0xFF94A3B8),

            surfaceTint = Color(0xFF818CF8),
            surfaceBright = Color(0xFF26334D),
            surfaceDim = Color(0xFF060911),
            surfaceContainer = Color(0xFF121B2E),
            surfaceContainerLow = Color(0xFF0C1322),
            surfaceContainerHigh = Color(0xFF19243B),
            surfaceContainerHighest = Color(0xFF23314F),
            surfaceContainerLowest = Color(0xFF05080F),

            outline = Color(0xFF2C3A57),
            outlineVariant = Color(0xFF1D273D),

            inverseSurface = Color(0xFFF1F5F9),
            inverseOnSurface = Color(0xFF0F172A),
            scrim = Color(0xFF000000)
        ),
        animationStyle = AnimationStyle.SMOOTH,
        interactionStyle = InteractionStyle.GLOW,
        gradients = ThemeGradients(
            primary = listOf(Color(0xFF6366F1), Color(0xFF22D3EE)),
            secondary = listOf(Color(0xFF4F46E5), Color(0xFF7C3AED)),
            background = listOf(Color(0xFF070B14), Color(0xFF0F172A)),
            accent = listOf(Color(0xFF22D3EE), Color(0xFF6366F1)),
            shimmer = listOf(Color(0x186366F1), Color(0x3822D3EE), Color(0x186366F1))
        ),
        effects = ThemeEffects(
            glowColor = Color(0x456366F1),
            glowRadius = 14.dp,
            shadowColor = Color(0x35000000),
            shadowElevation = 8.dp,
            blurRadius = 20.dp,
            particleColor = Color(0x4022D3EE),
            enableParticles = true,
            enableGlow = true,
            enableGlassmorphism = true
        ),
        shapes = ThemeShapes(
            cornerRadius = 18.dp,
            buttonRadius = 14.dp,
            cardRadius = 20.dp,
            dialogRadius = 26.dp,
            useRoundedButtons = true,
            useSoftShadows = true
        )
    )

    // ========== 2. Material 3 Expressive (Android 15 Tonal + Dynamic Color) ==========
    val MaterialThree = AppTheme(
        type = AppThemeType.MATERIAL_THREE,
        useDynamicColor = true,
        lightColors = lightColorScheme(
            primary = Color(0xFF0F766E),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCCFBF1),
            onPrimaryContainer = Color(0xFF042F2E),
            inversePrimary = Color(0xFF5EEAD4),

            secondary = Color(0xFF2563EB),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFDBEAFE),
            onSecondaryContainer = Color(0xFF1E3A8A),

            tertiary = Color(0xFFD97706),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFEF3C7),
            onTertiaryContainer = Color(0xFF78350F),

            error = Color(0xFFDC2626),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),

            background = Color(0xFFF2F6F3),
            onBackground = Color(0xFF102A24),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF102A24),
            surfaceVariant = Color(0xFFE4EFE7),
            onSurfaceVariant = Color(0xFF42625B),

            surfaceTint = Color(0xFF0F766E),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFD5E3DC),
            surfaceContainer = Color(0xFFEBF2ED),
            surfaceContainerLow = Color(0xFFF6FAF7),
            surfaceContainerHigh = Color(0xFFE1ECE5),
            surfaceContainerHighest = Color(0xFFD5E3DC),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFFB5CBC1),
            outlineVariant = Color(0xFFD5E3DC),

            inverseSurface = Color(0xFF1E3630),
            inverseOnSurface = Color(0xFFF2F6F3),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF5EEAD4),
            onPrimary = Color(0xFF042F2E),
            primaryContainer = Color(0xFF115E59),
            onPrimaryContainer = Color(0xFFCCFBF1),
            inversePrimary = Color(0xFF0F766E),

            secondary = Color(0xFF93C5FD),
            onSecondary = Color(0xFF0F2954),
            secondaryContainer = Color(0xFF1E40AF),
            onSecondaryContainer = Color(0xFFDBEAFE),

            tertiary = Color(0xFFFCD34D),
            onTertiary = Color(0xFF451A03),
            tertiaryContainer = Color(0xFF92400E),
            onTertiaryContainer = Color(0xFFFEF3C7),

            error = Color(0xFFFCA5A5),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF991B1B),
            onErrorContainer = Color(0xFFFEE2E2),

            background = Color(0xFF0C1513),
            onBackground = Color(0xFFEAF2EE),
            surface = Color(0xFF13201D),
            onSurface = Color(0xFFEAF2EE),
            surfaceVariant = Color(0xFF1D2F2A),
            onSurfaceVariant = Color(0xFF9AB8B0),

            surfaceTint = Color(0xFF5EEAD4),
            surfaceBright = Color(0xFF283D37),
            surfaceDim = Color(0xFF080F0E),
            surfaceContainer = Color(0xFF172622),
            surfaceContainerLow = Color(0xFF111D1A),
            surfaceContainerHigh = Color(0xFF20322D),
            surfaceContainerHighest = Color(0xFF2A3E38),
            surfaceContainerLowest = Color(0xFF070C0B),

            outline = Color(0xFF39524B),
            outlineVariant = Color(0xFF243732),

            inverseSurface = Color(0xFFEAF2EE),
            inverseOnSurface = Color(0xFF102A24),
            scrim = Color(0xFF000000)
        ),
        animationStyle = AnimationStyle.ELEGANT,
        interactionStyle = InteractionStyle.RIPPLE,
        gradients = ThemeGradients(
            primary = listOf(Color(0xFF0F766E), Color(0xFF14B8A6)),
            secondary = listOf(Color(0xFF0D9488), Color(0xFF2563EB)),
            background = listOf(Color(0xFF0C1513), Color(0xFF13201D)),
            accent = listOf(Color(0xFF14B8A6), Color(0xFFD97706)),
            shimmer = listOf(Color(0x1514B8A6), Color(0x305EEAD4), Color(0x1514B8A6))
        ),
        effects = ThemeEffects(
            glowColor = Color(0x2814B8A6),
            glowRadius = 8.dp,
            shadowColor = Color(0x1F000000),
            shadowElevation = 4.dp,
            blurRadius = 12.dp,
            particleColor = Color(0x255EEAD4),
            enableParticles = false,
            enableGlow = false,
            enableGlassmorphism = false
        ),
        shapes = ThemeShapes(
            cornerRadius = 22.dp,
            buttonRadius = 18.dp,
            cardRadius = 24.dp,
            dialogRadius = 28.dp,
            useRoundedButtons = true,
            useSoftShadows = false
        )
    )

    // ========== 3. Clean Bento Minimal ==========
    val CleanBento = AppTheme(
        type = AppThemeType.CLEAN_BENTO,
        lightColors = lightColorScheme(
            primary = Color(0xFF2563EB),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = Color(0xFF1E3A8A),
            inversePrimary = Color(0xFF93C5FD),

            secondary = Color(0xFF10B981),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD1FAE5),
            onSecondaryContainer = Color(0xFF064E3B),

            tertiary = Color(0xFF4F46E5),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFE0E7FF),
            onTertiaryContainer = Color(0xFF312E81),

            error = Color(0xFFEF4444),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),

            background = Color(0xFFF6F7FB),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF64748B),

            surfaceTint = Color(0xFF2563EB),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE2E8F0),
            surfaceContainer = Color(0xFFF8FAFC),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFEFF3F8),
            surfaceContainerHighest = Color(0xFFE2E8F0),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFFE2E8F0),
            outlineVariant = Color(0xFFCBD5E1),

            inverseSurface = Color(0xFF0F172A),
            inverseOnSurface = Color(0xFFF8FAFC),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF60A5FA),
            onPrimary = Color(0xFF0A192F),
            primaryContainer = Color(0xFF1E3A8A),
            onPrimaryContainer = Color(0xFFDBEAFE),
            inversePrimary = Color(0xFF2563EB),

            secondary = Color(0xFF34D399),
            onSecondary = Color(0xFF052E16),
            secondaryContainer = Color(0xFF065F46),
            onSecondaryContainer = Color(0xFFD1FAE5),

            tertiary = Color(0xFF818CF8),
            onTertiary = Color(0xFF1E1B4B),
            tertiaryContainer = Color(0xFF312E81),
            onTertiaryContainer = Color(0xFFE0E7FF),

            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF991B1B),
            onErrorContainer = Color(0xFFFEE2E2),

            background = Color(0xFF0D1117),
            onBackground = Color(0xFFF0F6FC),
            surface = Color(0xFF161B22),
            onSurface = Color(0xFFF0F6FC),
            surfaceVariant = Color(0xFF21262D),
            onSurfaceVariant = Color(0xFF8B949E),

            surfaceTint = Color(0xFF60A5FA),
            surfaceBright = Color(0xFF30363D),
            surfaceDim = Color(0xFF090C10),
            surfaceContainer = Color(0xFF1C2128),
            surfaceContainerLow = Color(0xFF161B22),
            surfaceContainerHigh = Color(0xFF262C36),
            surfaceContainerHighest = Color(0xFF30363D),
            surfaceContainerLowest = Color(0xFF090C10),

            outline = Color(0xFF30363D),
            outlineVariant = Color(0xFF21262D),

            inverseSurface = Color(0xFFF0F6FC),
            inverseOnSurface = Color(0xFF0D1117),
            scrim = Color(0xFF000000)
        ),
        animationStyle = AnimationStyle.SNAPPY,
        interactionStyle = InteractionStyle.SCALE,
        gradients = ThemeGradients(
            primary = listOf(Color(0xFF2563EB), Color(0xFF1D4ED8)),
            secondary = listOf(Color(0xFF2563EB), Color(0xFF10B981)),
            background = listOf(Color(0xFF0D1117), Color(0xFF161B22)),
            accent = listOf(Color(0xFF10B981), Color(0xFF2563EB)),
            shimmer = listOf(Color(0x122563EB), Color(0x2860A5FA), Color(0x122563EB))
        ),
        effects = ThemeEffects(
            glowColor = Color(0x252563EB),
            glowRadius = 6.dp,
            shadowColor = Color(0x18000000),
            shadowElevation = 3.dp,
            blurRadius = 8.dp,
            particleColor = Color(0x2060A5FA),
            enableParticles = false,
            enableGlow = false,
            enableGlassmorphism = false
        ),
        shapes = ThemeShapes(
            cornerRadius = 14.dp,
            buttonRadius = 12.dp,
            cardRadius = 16.dp,
            dialogRadius = 20.dp,
            useRoundedButtons = true,
            useSoftShadows = true
        )
    )

    val allThemes = listOf(ObsidianGlass, MaterialThree, CleanBento)

    fun getTheme(type: AppThemeType): AppTheme = when (type) {
        AppThemeType.OBSIDIAN_GLASS -> ObsidianGlass
        AppThemeType.MATERIAL_THREE -> MaterialThree
        AppThemeType.CLEAN_BENTO -> CleanBento
    }

    val Default = ObsidianGlass
}

fun AppThemeType.getLocalizedDisplayName(): String = getDisplayName()

fun AppThemeType.getLocalizedDescription(): String = getDescription()

fun AnimationStyle.getLocalizedDisplayName(): String {
    return when (this) {
        AnimationStyle.SMOOTH -> com.webtoapp.core.i18n.AppStringsProvider.current().animSmooth
        AnimationStyle.BOUNCY -> com.webtoapp.core.i18n.AppStringsProvider.current().animBouncy
        AnimationStyle.SNAPPY -> com.webtoapp.core.i18n.AppStringsProvider.current().animSnappy
        AnimationStyle.ELEGANT -> com.webtoapp.core.i18n.AppStringsProvider.current().animElegant
        AnimationStyle.PLAYFUL -> com.webtoapp.core.i18n.AppStringsProvider.current().animPlayful
        AnimationStyle.DRAMATIC -> com.webtoapp.core.i18n.AppStringsProvider.current().animDramatic
    }
}

fun InteractionStyle.getLocalizedDisplayName(): String {
    return when (this) {
        InteractionStyle.RIPPLE -> com.webtoapp.core.i18n.AppStringsProvider.current().interRipple
        InteractionStyle.GLOW -> com.webtoapp.core.i18n.AppStringsProvider.current().interGlow
        InteractionStyle.SCALE -> com.webtoapp.core.i18n.AppStringsProvider.current().interScale
        InteractionStyle.SHAKE -> com.webtoapp.core.i18n.AppStringsProvider.current().interShake
        InteractionStyle.MORPH -> com.webtoapp.core.i18n.AppStringsProvider.current().interMorph
        InteractionStyle.PARTICLE -> com.webtoapp.core.i18n.AppStringsProvider.current().interParticle
    }
}


