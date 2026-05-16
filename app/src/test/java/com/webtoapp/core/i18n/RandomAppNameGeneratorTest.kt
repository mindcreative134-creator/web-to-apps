package com.webtoapp.core.i18n

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RandomAppNameGeneratorTest {

    @Test
    fun `generate language overload returns non blank names`() {
        val hi = RandomAppNameGenerator.generate(AppLanguage.HINDI)
        val en = RandomAppNameGenerator.generate(AppLanguage.ENGLISH)

        assertThat(hi).isNotEmpty()
        assertThat(en).isNotEmpty()
    }

    @Test
    fun `generate uses current language from app strings provider state`() {
        val original = AppStringsProvider.currentLanguage
        try {
            AppStringsProvider.setRuntimeLanguage(AppLanguage.ENGLISH)
            val english = RandomAppNameGenerator.generate()

            AppStringsProvider.setRuntimeLanguage(AppLanguage.HINDI)
            val hindi = RandomAppNameGenerator.generate()

            assertThat(english).isNotEqualTo(hindi)
        } finally {
            AppStringsProvider.setRuntimeLanguage(original)
        }
    }
}
