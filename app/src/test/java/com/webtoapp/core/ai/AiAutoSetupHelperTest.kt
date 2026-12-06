package com.webtoapp.core.ai

import com.google.common.truth.Truth.assertThat
import com.webtoapp.data.model.AiFeature
import com.webtoapp.data.model.AiModel
import com.webtoapp.data.model.AiProvider
import com.webtoapp.data.model.ModelCapability
import org.junit.Test

class AiAutoSetupHelperTest {

    @Test
    fun `selectStarterModels for OpenRouter includes auto, curated coding, and free models`() {
        val fetched = listOf(
            AiModel("openai/text-embedding-3-small", "Embedding", AiProvider.OPENROUTER, listOf(ModelCapability.TEXT)),
            AiModel("openai/gpt-4o", "GPT-4o", AiProvider.OPENROUTER, listOf(ModelCapability.MULTIMODAL)),
            AiModel("anthropic/claude-sonnet-4", "Claude Sonnet 4", AiProvider.OPENROUTER, listOf(ModelCapability.MULTIMODAL)),
            AiModel("deepseek/deepseek-chat:free", "DeepSeek V3 (free)", AiProvider.OPENROUTER, listOf(ModelCapability.TEXT)),
            AiModel("google/gemini-2.0-flash-exp:free", "Gemini 2.0 Flash (free)", AiProvider.OPENROUTER, listOf(ModelCapability.MULTIMODAL)),
            AiModel("black-forest-labs/flux-1-schnell", "FLUX.1", AiProvider.OPENROUTER, listOf(ModelCapability.IMAGE_GENERATION)),
            AiModel("openrouter/auto", "Auto Router", AiProvider.OPENROUTER, listOf(ModelCapability.MULTIMODAL))
        )

        val starters = AiAutoSetupHelper.selectStarterModels(AiProvider.OPENROUTER, fetched)
        val ids = starters.map { it.id }

        assertThat(ids).isNotEmpty()
        assertThat(ids.first()).isEqualTo("openrouter/auto")
        assertThat(ids).contains("deepseek/deepseek-chat:free")
        assertThat(ids).contains("anthropic/claude-sonnet-4")
        assertThat(ids).doesNotContain("openai/text-embedding-3-small")
        assertThat(ids).doesNotContain("black-forest-labs/flux-1-schnell")
    }

    @Test
    fun `selectStarterModels for OpenRouter provides offline fallback when catalog fetch is empty`() {
        val starters = AiAutoSetupHelper.selectStarterModels(AiProvider.OPENROUTER, emptyList())
        assertThat(starters).isNotEmpty()
        assertThat(starters.map { it.id }).contains("openrouter/auto")
    }

    @Test
    fun `toSavedModel enables HTML coding agent feature automatically`() {
        val model = AiModel(
            id = "openrouter/auto",
            name = "OpenRouter Auto",
            provider = AiProvider.OPENROUTER,
            capabilities = emptyList()
        )
        val saved = AiAutoSetupHelper.toSavedModel(model, apiKeyId = "key-1", isDefault = true)

        assertThat(saved.isDefault).isTrue()
        assertThat(saved.apiKeyId).isEqualTo("key-1")
        assertThat(saved.supportsFeature(AiFeature.AGENT)).isTrue()
        assertThat(saved.supportsFeature(AiFeature.GENERAL)).isTrue()
    }

    @Test
    fun `selectStarterModels for standard provider keeps text and one image model`() {
        val fetched = listOf(
            AiModel("gpt-4o-mini-tts", "TTS", AiProvider.OPENAI, listOf(ModelCapability.TEXT)),
            AiModel("gpt-4o", "GPT-4o", AiProvider.OPENAI, listOf(ModelCapability.MULTIMODAL)),
            AiModel("gpt-4.1", "GPT-4.1", AiProvider.OPENAI, listOf(ModelCapability.TEXT)),
            AiModel("dall-e-3", "DALL-E 3", AiProvider.OPENAI, listOf(ModelCapability.IMAGE_GENERATION)),
            AiModel("gpt-image-1", "GPT Image 1", AiProvider.OPENAI, listOf(ModelCapability.IMAGE_GENERATION))
        )

        val starters = AiAutoSetupHelper.selectStarterModels(AiProvider.OPENAI, fetched)
        val ids = starters.map { it.id }

        assertThat(ids).containsExactly("gpt-4o", "gpt-4.1", "dall-e-3")
        assertThat(ids).doesNotContain("gpt-4o-mini-tts")
    }
}
