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
    KIMI_NO_NAWA("Minimize");
    
    fun getDisplayName(): String = AppStringsProvider.current().themeKimiNoNawa
    fun getDescription(): String = AppStringsProvider.current().themeKimiNoNawaDesc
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
    val shapes: ThemeShapes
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
    
    // ========== Minimalism ==========
    val KimiNoNawa = AppTheme(
        type = AppThemeType.KIMI_NO_NAWA,
        lightColors = lightColorScheme(
            primary = Color(0xFF6366F1),            // Electric Indigo
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEEF2FF),   // Soft Indigo Tint
            onPrimaryContainer = Color(0xFF312E81),
            inversePrimary = Color(0xFFC7D2FE),

            secondary = Color(0xFF8B5CF6),          // Vibrant Violet
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF3E8FF),
            onSecondaryContainer = Color(0xFF581C87),

            tertiary = Color(0xFF06B6D4),           // Cyber Cyan
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCFFAFE),
            onTertiaryContainer = Color(0xFF164E63),

            error = Color(0xFFEF4444),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D),

            background = Color(0xFFF8FAFC),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF64748B),

            surfaceTint = Color(0xFF6366F1),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE2E8F0),
            surfaceContainer = Color(0xFFF8FAFC),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFEDF2F7),
            surfaceContainerHighest = Color(0xFFE2E8F0),
            surfaceContainerLowest = Color(0xFFFFFFFF),

            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),

            inverseSurface = Color(0xFF1E293B),
            inverseOnSurface = Color(0xFFF8FAFC),
            scrim = Color(0xFF000000)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF818CF8),             // Vibrant Indigo
            onPrimary = Color(0xFF0F172A),
            primaryContainer = Color(0xFF312E81),
            onPrimaryContainer = Color(0xFFE0E7FF),
            inversePrimary = Color(0xFF4338CA),

            secondary = Color(0xFFA78BFA),           // Soft Violet
            onSecondary = Color(0xFF0F172A),
            secondaryContainer = Color(0xFF4C1D95),
            onSecondaryContainer = Color(0xFFEDE9FE),

            tertiary = Color(0xFF22D3EE),
            onTertiary = Color(0xFF0F172A),
            tertiaryContainer = Color(0xFF155E75),
            onTertiaryContainer = Color(0xFFCFFAFE),

            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF991B1B),
            onErrorContainer = Color(0xFFFEE2E2),

            background = Color(0xFF0B0F19),          // Deep OLED Slate
            onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF111827),              // Elevated Dark Surface
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF1F2937),
            onSurfaceVariant = Color(0xFF94A3B8),

            surfaceTint = Color(0xFF818CF8),
            surfaceBright = Color(0xFF374151),
            surfaceDim = Color(0xFF0B0F19),
            surfaceContainer = Color(0xFF161F30),
            surfaceContainerLow = Color(0xFF0F172A),
            surfaceContainerHigh = Color(0xFF1E293B),
            surfaceContainerHighest = Color(0xFF334155),
            surfaceContainerLowest = Color(0xFF070B12),

            outline = Color(0xFF334155),
            outlineVariant = Color(0xFF1E293B),

            inverseSurface = Color(0xFFF1F5F9),
            inverseOnSurface = Color(0xFF0F172A),
            scrim = Color(0xFF000000)
        ),
        animationStyle = AnimationStyle.SMOOTH,
        interactionStyle = InteractionStyle.GLOW,
        gradients = ThemeGradients(
            primary = listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)),
            secondary = listOf(Color(0xFF8B5CF6), Color(0xFFEC4899)),
            background = listOf(Color(0xFF0B0F19), Color(0xFF111827)),
            accent = listOf(Color(0xFF06B6D4), Color(0xFF6366F1)),
            shimmer = listOf(Color(0x156366F1), Color(0x358B5CF6), Color(0x156366F1))
        ),
        effects = ThemeEffects(
            glowColor = Color(0x406366F1),
            glowRadius = 12.dp,
            shadowColor = Color(0x25000000),
            shadowElevation = 8.dp,
            blurRadius = 16.dp,
            particleColor = Color(0x408B5CF6),
            enableParticles = true,
            enableGlow = true,
            enableGlassmorphism = true
        ),
        shapes = ThemeShapes(
            cornerRadius = 16.dp,
            buttonRadius = 12.dp,
            cardRadius = 16.dp,
            dialogRadius = 24.dp,
            useRoundedButtons = true,
            useSoftShadows = true
        )
    )
    
    val allThemes = listOf(KimiNoNawa)
    fun getTheme(type: AppThemeType): AppTheme = KimiNoNawa
    val Default = KimiNoNawa
}

fun AppThemeType.getLocalizedDisplayName(): String {
    return com.webtoapp.core.i18n.AppStringsProvider.current().themeKimiNoNawa
}

fun AppThemeType.getLocalizedDescription(): String {
    return com.webtoapp.core.i18n.AppStringsProvider.current().themeKimiNoNawaDesc
}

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


