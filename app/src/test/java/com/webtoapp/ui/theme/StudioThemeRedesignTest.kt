package com.webtoapp.ui.theme

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class StudioThemeRedesignTest {

    @Test
    fun `default studio theme is AuroraStudio with vibrant violet primary`() {
        assertThat(AppThemes.Default.type).isEqualTo(AppThemeType.AURORA_STUDIO)
        assertThat(AppThemes.Default.lightColors.primary).isNotEqualTo(AppThemes.KimiNoNawa.lightColors.primary)
        assertThat(AppThemes.Default.darkColors.background).isNotEqualTo(AppThemes.Default.lightColors.background)
    }

    @Test
    fun `every AppThemeType maps to a distinct light and dark palette`() {
        val primaries = AppThemeType.entries.map { AppThemes.getTheme(it).lightColors.primary }
        assertThat(primaries.toSet()).hasSize(AppThemeType.entries.size)
        AppThemeType.entries.forEach { preset ->
            val theme = AppThemes.getTheme(preset)
            assertThat(theme.type).isEqualTo(preset)
            assertThat(theme.lightColors.surface).isNotEqualTo(theme.darkColors.surface)
        }
    }

    @Test
    fun `theme native accent is available alongside custom palettes`() {
        assertThat(AppAccent.entries).contains(AppAccent.THEME_DEFAULT)
        assertThat(AppAccentPalettes.scheme(AppAccent.THEME_DEFAULT, darkTheme = false)).isNotNull()
        assertThat(AppAccentPalettes.scheme(AppAccent.THEME_DEFAULT, darkTheme = true)).isNotNull()
    }
}
