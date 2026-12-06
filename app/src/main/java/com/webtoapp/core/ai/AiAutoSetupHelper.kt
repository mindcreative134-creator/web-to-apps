package com.webtoapp.core.ai

import com.webtoapp.data.model.AiFeature
import com.webtoapp.data.model.AiModel
import com.webtoapp.data.model.AiProvider
import com.webtoapp.data.model.ApiKeyConfig
import com.webtoapp.data.model.ModelCapability
import com.webtoapp.data.model.SavedModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Result of automatically configuring starter models when a user adds or uses an API key.
 */
data class AutoSetupSummary(
    val addedModelsCount: Int = 0,
    val defaultModelId: String? = null,
    val hasCodingModel: Boolean = false
)

/**
 * Automatically populates curated, ready-to-use models and sets the default coding model
 * as soon as an API key is saved (or when Agent/HTML coding detects keys without saved models).
 */
object AiAutoSetupHelper {

    private val setupMutex = Mutex()

    private val OPENROUTER_CURATED_IDS = listOf(
        "openrouter/auto",
        "anthropic/claude-sonnet-4",
        "anthropic/claude-3.7-sonnet",
        "anthropic/claude-3.5-sonnet",
        "google/gemini-2.5-flash",
        "google/gemini-2.5-pro",
        "google/gemini-2.0-flash-exp:free",
        "google/gemini-2.0-flash-001",
        "deepseek/deepseek-chat",
        "deepseek/deepseek-r1",
        "deepseek/deepseek-chat:free",
        "deepseek/deepseek-r1:free",
        "openai/gpt-4o",
        "openai/gpt-4.1",
        "openai/gpt-4o-mini",
        "qwen/qwen-2.5-coder-32b-instruct",
        "qwen/qwen-2.5-coder-32b-instruct:free",
        "meta-llama/llama-3.3-70b-instruct:free",
        "meta-llama/llama-3.3-70b-instruct"
    )

    private val OPENROUTER_OFFLINE_FALLBACKS = listOf(
        AiModel(
            id = "openrouter/auto",
            name = "OpenRouter Auto",
            provider = AiProvider.OPENROUTER,
            capabilities = listOf(ModelCapability.MULTIMODAL, ModelCapability.TEXT),
            contextLength = 128000
        ),
        AiModel(
            id = "deepseek/deepseek-chat:free",
            name = "DeepSeek Chat (Free)",
            provider = AiProvider.OPENROUTER,
            capabilities = listOf(ModelCapability.TEXT),
            contextLength = 64000
        ),
        AiModel(
            id = "google/gemini-2.0-flash-exp:free",
            name = "Gemini 2.0 Flash (Free)",
            provider = AiProvider.OPENROUTER,
            capabilities = listOf(ModelCapability.MULTIMODAL, ModelCapability.TEXT),
            contextLength = 1000000
        ),
        AiModel(
            id = "meta-llama/llama-3.3-70b-instruct:free",
            name = "Llama 3.3 70B (Free)",
            provider = AiProvider.OPENROUTER,
            capabilities = listOf(ModelCapability.TEXT),
            contextLength = 128000
        )
    )

    private val NON_CHAT_MODEL_HINTS = listOf(
        "embedding", "embed", "whisper", "tts", "moderation", "rerank", "transcribe", "speech"
    )

    /**
     * Picks a balanced starter set of models from the provider's fetched list so the user can
     * start chatting/coding immediately without drowning Saved Models in hundreds of entries.
     */
    fun selectStarterModels(
        provider: AiProvider,
        fetchedModels: List<AiModel>,
        maxTextModels: Int = 6
    ): List<AiModel> {
        if (provider == AiProvider.OPENROUTER) {
            return selectOpenRouterStarters(fetchedModels, maxTextModels)
        }

        val chatCandidates = fetchedModels.filter { model ->
            val lower = model.id.lowercase()
            !model.capabilities.contains(ModelCapability.IMAGE_GENERATION) &&
                NON_CHAT_MODEL_HINTS.none { hint -> lower.contains(hint) }
        }
        val imageCandidate = fetchedModels.firstOrNull {
            it.capabilities.contains(ModelCapability.IMAGE_GENERATION)
        }

        val selected = LinkedHashMap<String, AiModel>()
        val preferred = chatCandidates.filter { model ->
            val lower = model.id.lowercase()
            !lower.contains("preview") && !lower.contains("experimental") && !lower.startsWith("ft:")
        }
        val pool = preferred.ifEmpty { chatCandidates }
        pool.take(maxTextModels.coerceAtMost(4)).forEach { selected[it.id] = it }

        if (selected.isEmpty() && fetchedModels.isNotEmpty()) {
            fetchedModels.take(maxTextModels.coerceAtMost(4)).forEach { selected[it.id] = it }
        }
        if (imageCandidate != null) {
            selected[imageCandidate.id] = imageCandidate
        }
        return selected.values.toList()
    }

    private fun selectOpenRouterStarters(
        fetchedModels: List<AiModel>,
        maxTextModels: Int
    ): List<AiModel> {
        if (fetchedModels.isEmpty()) {
            return OPENROUTER_OFFLINE_FALLBACKS.take(maxTextModels.coerceAtLeast(1))
        }

        val byId = fetchedModels.associateBy { it.id.lowercase() }
        val nonImageModels = fetchedModels.filter { model ->
            val lower = model.id.lowercase()
            !model.capabilities.contains(ModelCapability.IMAGE_GENERATION) &&
                NON_CHAT_MODEL_HINTS.none { hint -> lower.contains(hint) }
        }
        val selected = LinkedHashMap<String, AiModel>()

        // Always keep openrouter/auto first so any active OpenRouter key works out of the box
        val autoModel = byId["openrouter/auto"] ?: OPENROUTER_OFFLINE_FALLBACKS.first()
        selected[autoModel.id.lowercase()] = autoModel

        // Add free tier models from fetched catalog so zero-credit OpenRouter accounts also work immediately
        val freeModels = nonImageModels.filter { it.id.endsWith(":free", ignoreCase = true) }
        val curatedFreeOrder = listOf("deepseek", "gemini", "qwen", "llama", "mistral")
        curatedFreeOrder.forEach { keyword ->
            if (selected.size >= maxTextModels) return@forEach
            val match = freeModels.firstOrNull { it.id.contains(keyword, ignoreCase = true) }
            if (match != null) selected.putIfAbsent(match.id.lowercase(), match)
        }

        // Fill with top curated OpenRouter coding / flagship models present in the live catalog
        OPENROUTER_CURATED_IDS.forEach { curatedId ->
            if (selected.size >= maxTextModels) return@forEach
            val match = byId[curatedId.lowercase()]
            if (match != null) selected.putIfAbsent(match.id.lowercase(), match)
        }

        // Fill remaining slots with top free or general chat models
        (freeModels + nonImageModels).forEach { model ->
            if (selected.size >= maxTextModels) return@forEach
            selected.putIfAbsent(model.id.lowercase(), model)
        }

        return selected.values.toList()
    }

    /**
     * Converts an [AiModel] into a [SavedModel] with explicit feature mappings so it is
     * immediately eligible for HTML Coding (AiFeature.AGENT) and general AI features.
     */
    fun toSavedModel(
        model: AiModel,
        apiKeyId: String,
        isDefault: Boolean = false
    ): SavedModel {
        val normalizedCapabilities = model.capabilities.ifEmpty { listOf(ModelCapability.TEXT) }
        val mappings = normalizedCapabilities.associateWith { cap ->
            AiFeature.entries.filter { feature -> feature.defaultCapabilities.contains(cap) }.toSet()
        }
        return SavedModel(
            model = model.copy(capabilities = normalizedCapabilities),
            apiKeyId = apiKeyId,
            alias = null,
            capabilities = normalizedCapabilities,
            featureMappings = mappings,
            isDefault = isDefault
        )
    }

    /**
     * Fetches models for [apiKey], registers starter models if none are saved yet for this key,
     * and ensures a valid default coding model ID is stored.
     */
    suspend fun autoSetupForApiKey(
        apiKey: ApiKeyConfig,
        configManager: AiConfigManager,
        apiClient: AiApiClient
    ): AutoSetupSummary = setupMutex.withLock {
        val existingModels = configManager.savedModelsFlow.first()
        val existingDefaultId = configManager.defaultModelIdFlow.first()
        val existingCodingModel = existingModels.firstOrNull {
            it.id == existingDefaultId && it.supportsFeature(AiFeature.AGENT)
        } ?: existingModels.firstOrNull { it.supportsFeature(AiFeature.AGENT) }

        val keyAlreadyHasModels = existingModels.any { it.apiKeyId == apiKey.id }
        if (keyAlreadyHasModels) {
            if (existingCodingModel != null && existingDefaultId != existingCodingModel.id && existingDefaultId == null) {
                configManager.setDefaultModel(existingCodingModel.id)
            }
            return@withLock AutoSetupSummary(
                addedModelsCount = 0,
                defaultModelId = existingDefaultId ?: existingCodingModel?.id,
                hasCodingModel = existingCodingModel != null
            )
        }

        val fetched = apiClient.fetchModels(apiKey).getOrNull().orEmpty()
        val starters = selectStarterModels(apiKey.provider, fetched)
        if (starters.isEmpty()) {
            return@withLock AutoSetupSummary(
                addedModelsCount = 0,
                defaultModelId = existingDefaultId,
                hasCodingModel = existingCodingModel != null
            )
        }

        val shouldPickDefault = existingCodingModel == null
        var firstCodingSavedId: String? = null
        var addedCount = 0

        starters.forEach { candidate ->
            val probeSaved = toSavedModel(candidate, apiKey.id, isDefault = false)
            val markDefault = shouldPickDefault && firstCodingSavedId == null && probeSaved.supportsFeature(AiFeature.AGENT)
            val savedModel = if (markDefault) probeSaved.copy(isDefault = true) else probeSaved
            if (configManager.saveModel(savedModel)) {
                addedCount++
                if (markDefault) {
                    firstCodingSavedId = savedModel.id
                }
            }
        }

        val resolvedDefaultId = firstCodingSavedId ?: existingDefaultId ?: existingCodingModel?.id
        if (firstCodingSavedId != null) {
            configManager.setDefaultModel(firstCodingSavedId)
        }

        AutoSetupSummary(
            addedModelsCount = addedCount,
            defaultModelId = resolvedDefaultId,
            hasCodingModel = firstCodingSavedId != null || existingCodingModel != null
        )
    }

    /**
     * Self-healing bootstrap called when entering Agent/HTML Coding: if the user already saved
     * one or more API keys but still has no coding-capable saved model, configures starter models
     * automatically without sending the user back to AI Settings.
     */
    suspend fun ensureModelsConfigured(
        configManager: AiConfigManager,
        apiClient: AiApiClient
    ): AutoSetupSummary {
        val currentModels = configManager.savedModelsFlow.first()
        val currentCoding = currentModels.firstOrNull { it.supportsFeature(AiFeature.AGENT) }
        val currentDefaultId = configManager.defaultModelIdFlow.first()
        if (currentCoding != null) {
            if (currentDefaultId.isNullOrBlank()) {
                val preferred = currentModels.firstOrNull { it.isDefault && it.supportsFeature(AiFeature.AGENT) } ?: currentCoding
                configManager.setDefaultModel(preferred.id)
                return AutoSetupSummary(addedModelsCount = 0, defaultModelId = preferred.id, hasCodingModel = true)
            }
            return AutoSetupSummary(addedModelsCount = 0, defaultModelId = currentDefaultId, hasCodingModel = true)
        }

        val apiKeys = configManager.apiKeysFlow.first()
            .sortedByDescending { it.isActive }
        var totalAdded = 0
        var resolvedDefault: String? = null
        var hasCoding = false

        for (key in apiKeys) {
            val summary = autoSetupForApiKey(key, configManager, apiClient)
            totalAdded += summary.addedModelsCount
            if (resolvedDefault == null) resolvedDefault = summary.defaultModelId
            if (summary.hasCodingModel) {
                hasCoding = true
                break
            }
        }

        return AutoSetupSummary(
            addedModelsCount = totalAdded,
            defaultModelId = resolvedDefault,
            hasCodingModel = hasCoding
        )
    }
}
