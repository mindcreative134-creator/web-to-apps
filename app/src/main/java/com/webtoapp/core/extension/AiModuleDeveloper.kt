package com.webtoapp.core.extension

import android.content.Context
import com.webtoapp.core.ai.AiApiClient
import com.webtoapp.core.ai.AiConfigManager
import com.webtoapp.core.extension.agent.*
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * AI.
 *
 * use AI extension.
 *
 * use ModuleAgentEngine.
 * @see com.webtoapp.core.extension.agent.ModuleAgentEngine
 */
class AiModuleDeveloper(private val context: Context) {
    
    companion object {
        private val JSON_BLOCK_REGEX = Regex("```json\\s*([\\s\\S]*?)\\s*```")
        private val JS_BLOCK_REGEX = Regex("```(?:javascript|js)\\s*([\\s\\S]*?)\\s*```")
        private val CSS_BLOCK_REGEX = Regex("```css\\s*([\\s\\S]*?)\\s*```")
    }
    
    private val aiConfigManager = AiConfigManager(context)
    private val aiClient = AiApiClient(context)
    private val gson = com.webtoapp.util.GsonProvider.gson
    
    // Agent.
    val agentEngine = ModuleAgentEngine(context)
    
    /**
     * AI.
     *
     * use agentEngine.develop() Agent.
     */
    suspend fun generateModuleCode(
        prompt: String,
        category: ModuleCategory? = null,
        existingCode: String? = null
    ): AiGenerationResult = withContext(Dispatchers.IO) {
        try {
            // Get AI config.
            val apiKeys = aiConfigManager.apiKeysFlow.first()
            val savedModels = aiConfigManager.savedModelsFlow.first()
            
            if (apiKeys.isEmpty()) {
                return@withContext AiGenerationResult.Error(AppStringsProvider.current().aiErrorNoApiKey)
            }
            
            val defaultModelId = aiConfigManager.defaultModelIdFlow.first()
            val savedModel = savedModels.find { it.id == defaultModelId } 
                ?: savedModels.firstOrNull()

            if (savedModel == null) {
                return@withContext AiGenerationResult.Error(AppStringsProvider.current().aiErrorNoModel)
            }
            
            val apiKey = apiKeys.find { it.id == savedModel.apiKeyId }
            if (apiKey == null) {
                return@withContext AiGenerationResult.Error(AppStringsProvider.current().aiErrorNoApiKeyForModel)
            }
            
            val systemPrompt = buildSystemPrompt(category)
            val userPrompt = buildUserPrompt(prompt, existingCode)
            
            val messages = listOf(
                mapOf("role" to "system", "content" to systemPrompt),
                mapOf("role" to "user", "content" to userPrompt)
            )
            
            val response = aiClient.chat(apiKey, savedModel.model, messages)
            
            if (response.isSuccess) {
                val content = response.getOrNull() ?: ""
                val parsed = parseAiResponse(content)
                AiGenerationResult.Success(parsed)
            } else {
                AiGenerationResult.Error(response.exceptionOrNull()?.message ?: "Generation failed")
            }
        } catch (e: Exception) {
            AiGenerationResult.Error(e.message ?: AppStringsProvider.current().aiErrorUnknown)
        }
    }

    /**
     */
    private fun buildSystemPrompt(category: ModuleCategory?): String {
        val categoryHint = category?.let {
            "Create「${it.getDisplayName()}」，${it.getDescription()}。"
        } ?: ""
        
        return """
 JavaScript/CSS ， WebToApp Extension Modules。

## Extension Modules
WebToApp Extension ModulesWeb JavaScript/CSS ，。

## 
- `getConfig(key, defaultValue)` - 
- `__MODULE_INFO__` -  {id, name, version}
- `__MODULE_CONFIG__` - 

## 
1.  IIFE ，None
2.  MutationObserver  DOM 
3. Error
4. 
5. 

$categoryHint

## 
 JSON ：

```json
{
  "name": "Module name",
  "description": "Module description",
  "icon": "emojiIcon",
  "jsCode": "JavaScript",
  "cssCode": "CSS（）",
  "configItems": [
    {
      "key": "",
      "name": "",
      "type": "TEXT|NUMBER|BOOLEAN|SELECT|TEXTAREA",
      "defaultValue": "Default",
      "options": ["1", "2"]
    }
  ]
}
```
        """.trimIndent()
    }
    
    /**
     * use.
     */
    private fun buildUserPrompt(prompt: String, existingCode: String?): String {
        return if (existingCode.isNullOrBlank()) {
            "CreateExtension Modules：\n\n$prompt"
        } else {
            """
/：

：$prompt

：
```javascript
$existingCode
```
            """.trimIndent()
        }
    }
    
    /**
     * AI.
     */
    private fun parseAiResponse(content: String): AiGeneratedModule {
        try {
            // Extract JSON.
            val jsonMatch = JSON_BLOCK_REGEX.find(content)
            
            if (jsonMatch != null) {
                val jsonStr = jsonMatch.groupValues[1]
                return gson.fromJson(jsonStr, AiGeneratedModule::class.java)
            }
            
            return gson.fromJson(content, AiGeneratedModule::class.java)
        } catch (e: Exception) {
            // Parse Extract.
            val jsCode = JS_BLOCK_REGEX.find(content)?.groupValues?.get(1) ?: content
            val cssCode = CSS_BLOCK_REGEX.find(content)?.groupValues?.get(1) ?: ""
            
            return AiGeneratedModule(
                name = AppStringsProvider.current().aiGeneratedModule,
                description = AppStringsProvider.current().aiGeneratedModuleDesc,
                icon = "smart_toy",
                jsCode = jsCode,
                cssCode = cssCode,
                configItems = emptyList()
            )
        }
    }
    
    /**
     */
    suspend fun optimizeCode(code: String): AiGenerationResult {
        return generateModuleCode(
            prompt = "，，",
            existingCode = code
        )
    }
}


/**
 * AI.
 */
sealed class AiGenerationResult {
    data class Success(val module: AiGeneratedModule) : AiGenerationResult()
    data class Error(val message: String) : AiGenerationResult()
}

/**
 * AI.
 */
data class AiGeneratedModule(
    val name: String,
    val description: String,
    val icon: String,
    val jsCode: String,
    val cssCode: String,
    val configItems: List<AiConfigItem>
) {
    /**
     * as ExtensionModule.
     */
    fun toExtensionModule(): ExtensionModule {
        return ExtensionModule(
            name = name.ifBlank { AppStringsProvider.current().aiGeneratedModule },
            description = description,
            icon = icon.ifBlank { "🤖" },
            category = ModuleCategory.OTHER,
            code = jsCode,
            cssCode = cssCode,
            configItems = configItems.map { it.toModuleConfigItem() },
            configValues = configItems.associate { it.key to it.defaultValue },
            runAt = ModuleRunTime.DOCUMENT_END,
            permissions = listOf(ModulePermission.DOM_ACCESS),
            runMode = ModuleRunMode.INTERACTIVE
        )
    }
}

/**
 * AI config.
 */
data class AiConfigItem(
    val key: String,
    val name: String,
    val type: String = "TEXT",
    val defaultValue: String = "",
    val options: List<String> = emptyList()
) {
    fun toModuleConfigItem(): ModuleConfigItem {
        val configType = try {
            ConfigItemType.valueOf(type.uppercase())
        } catch (e: Exception) {
            ConfigItemType.TEXT
        }
        
        return ModuleConfigItem(
            key = key,
            name = name,
            type = configType,
            defaultValue = defaultValue,
            options = options
        )
    }
}



