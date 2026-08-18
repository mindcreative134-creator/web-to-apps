package com.webtoapp.core.extension.agent

import android.content.Context
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.webtoapp.core.ai.AiApiClient
import com.webtoapp.core.ai.AiConfigManager
import com.webtoapp.core.extension.*
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.data.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
/**
 * Agent.
 *
 * Agent .
 * -.
 * - manage.
 * - tool chain use.
 * -.
 * - Supports.
 */
class ModuleAgentEngine(private val context: Context) {
    
    companion object {
        private val JSON_BLOCK_REGEX = Regex("```json\\s*([\\s\\S]*?)\\s*```")
        private val JS_BLOCK_REGEX = Regex("```(?:javascript|js)\\s*([\\s\\S]*?)\\s*```")
        private val CSS_BLOCK_REGEX = Regex("```css\\s*([\\s\\S]*?)\\s*```")
    }
    
    private val gson = com.webtoapp.util.GsonProvider.gson
    private val aiConfigManager = AiConfigManager(context)
    private val aiClient = AiApiClient(context)
    private val toolExecutor = AgentToolExecutor(context)
    
    // before.
    private var currentSession: AgentSession? = null
    
    private val _sessionState = MutableStateFlow<AgentSessionState>(AgentSessionState.IDLE)
    val sessionState: StateFlow<AgentSessionState> = _sessionState.asStateFlow()
    
    private val _thoughtStream = MutableSharedFlow<AgentThought>(replay = 0)
    val thoughtStream: SharedFlow<AgentThought> = _thoughtStream.asSharedFlow()
    
    // Generate.
    private val _moduleStream = MutableSharedFlow<GeneratedModuleData>(replay = 0)
    val moduleStream: SharedFlow<GeneratedModuleData> = _moduleStream.asSharedFlow()
    
    // Error.
    private val _errorStream = MutableSharedFlow<String>(replay = 0)
    val errorStream: SharedFlow<String> = _errorStream.asSharedFlow()

    /**
     */
    fun startSession(config: AgentConfig = AgentConfig()): AgentSession {
        currentSession = AgentSession(maxIterations = config.maxIterations)
        _sessionState.value = AgentSessionState.IDLE
        return currentSession!!
    }
    
    /**
     * Get before.
     */
    fun getCurrentSession(): AgentSession? = currentSession
    
    /**
     *
     * @param requirement use.
     * @param category can.
     * @param existingCode can.
     */
    suspend fun develop(
        requirement: String,
        category: ModuleCategory? = null,
        existingCode: String? = null
    ): Flow<AgentEvent> = flow {
        val session = currentSession ?: startSession()
        session.addUserMessage(requirement)
        
        try {
            // Get AI config.
            val apiKeys = aiConfigManager.apiKeysFlow.first()
            val savedModels = aiConfigManager.savedModelsFlow.first()
            
            if (apiKeys.isEmpty()) {
                emit(AgentEvent.Error(AppStringsProvider.current().aiErrorNoApiKey))
                return@flow
            }
            
            // use Supports.
            val moduleDevModels = savedModels.filter { it.supportsFeature(AiFeature.MODULE_DEVELOPMENT) }
            val defaultModelId = aiConfigManager.defaultModelIdFlow.first()
            
            val savedModel = moduleDevModels.find { it.id == defaultModelId }
                ?: moduleDevModels.firstOrNull()
                ?: savedModels.find { it.id == defaultModelId }
                ?: savedModels.firstOrNull()
            
            if (savedModel == null) {
                emit(AgentEvent.Error(AppStringsProvider.current().aiErrorNoModel))
                return@flow
            }
            
            val apiKey = apiKeys.find { it.id == savedModel.apiKeyId }
            if (apiKey == null) {
                emit(AgentEvent.Error(AppStringsProvider.current().aiErrorNoApiKeyForModel))
                return@flow
            }
            
            // Start.
            emit(AgentEvent.StateChange(AgentSessionState.THINKING))
            _sessionState.value = AgentSessionState.THINKING
            
            // .
            emit(AgentEvent.Thought(AgentThought(1, ThoughtType.ANALYSIS, "${AppStringsProvider.current().agentAnalyzing}: $requirement")))
            
            // Build.
            val systemPrompt = buildSystemPrompt(category, existingCode)
            
            // Step.
            emit(AgentEvent.StateChange(AgentSessionState.PLANNING))
            _sessionState.value = AgentSessionState.PLANNING
            emit(AgentEvent.Thought(AgentThought(2, ThoughtType.PLANNING, AppStringsProvider.current().agentPlanning)))
            
            // use AI.
            // Requirements: 2.5, 3.1, 3.2 - use use.
            emit(AgentEvent.StateChange(AgentSessionState.GENERATING))
            _sessionState.value = AgentSessionState.GENERATING
            emit(AgentEvent.Thought(AgentThought(3, ThoughtType.GENERATION, AppStringsProvider.current().agentCallingAi)))
            
            val messages = buildMessages(systemPrompt, requirement, category, existingCode)
            val aiResponse = aiClient.chat(apiKey, savedModel.model, messages)
            
            if (aiResponse.isFailure) {
                emit(AgentEvent.Error("${AppStringsProvider.current().agentAiCallFailed}: ${aiResponse.exceptionOrNull()?.message}"))
                return@flow
            }
            
            val responseText = aiResponse.getOrNull() ?: ""
            emit(AgentEvent.Thought(AgentThought(4, ThoughtType.GENERATION, AppStringsProvider.current().agentParsing)))
            
            // Parse.
            val generatedModule = parseGeneratedModule(responseText)
            if (generatedModule == null) {
                emit(AgentEvent.Error(AppStringsProvider.current().agentParseFailed))
                return@flow
            }
            
            session.workingModule = generatedModule
            emit(AgentEvent.ModuleGenerated(generatedModule))
            
            // syntax check.
            emit(AgentEvent.StateChange(AgentSessionState.REVIEWING))
            _sessionState.value = AgentSessionState.REVIEWING
            emit(AgentEvent.Thought(AgentThought(5, ThoughtType.REVIEW, AppStringsProvider.current().agentSyntaxChecking)))
            
            val syntaxResult = toolExecutor.execute(ToolCallRequest(
                toolName = "syntax_check",
                arguments = mapOf("code" to generatedModule.jsCode, "language" to "javascript")
            ))
            
            emit(AgentEvent.ToolResult(syntaxResult))
            
            val syntaxCheck = syntaxResult.result as? SyntaxCheckResult
            if (syntaxCheck != null && !syntaxCheck.valid) {
                emit(AgentEvent.Thought(AgentThought(6, ThoughtType.REVIEW, 
                    String.format(AppStringsProvider.current().agentFoundErrors, syntaxCheck.errors.size, syntaxCheck.warnings.size))))
                
                // auto-fix.
                emit(AgentEvent.StateChange(AgentSessionState.FIXING))
                _sessionState.value = AgentSessionState.FIXING
                emit(AgentEvent.Thought(AgentThought(7, ThoughtType.FIX, AppStringsProvider.current().agentAutoFixing)))
                
                val fixedModule = tryFixErrors(generatedModule, syntaxCheck, apiKey, savedModel)
                if (fixedModule != null) {
                    session.workingModule = fixedModule
                    emit(AgentEvent.ModuleGenerated(fixedModule))
                    emit(AgentEvent.Thought(AgentThought(8, ThoughtType.FIX, AppStringsProvider.current().agentErrorsFixed)))
                }
            } else {
                emit(AgentEvent.Thought(AgentThought(6, ThoughtType.REVIEW, AppStringsProvider.current().agentSyntaxPassed)))
            }

            // .
            emit(AgentEvent.Thought(AgentThought(9, ThoughtType.REVIEW, AppStringsProvider.current().agentSecurityScanning)))
            
            val securityResult = toolExecutor.execute(ToolCallRequest(
                toolName = "security_scan",
                arguments = mapOf("code" to (session.workingModule?.jsCode ?: ""))
            ))
            
            emit(AgentEvent.ToolResult(securityResult))
            
            val securityScan = securityResult.result as? SecurityScanResult
            if (securityScan != null) {
                val updatedModule = session.workingModule?.copy(
                    securitySafe = securityScan.safe
                )
                if (updatedModule != null) {
                    session.workingModule = updatedModule
                }
                
                if (!securityScan.safe) {
                    emit(AgentEvent.Thought(AgentThought(10, ThoughtType.REVIEW, 
                        String.format(AppStringsProvider.current().agentSecurityIssues, securityScan.issues.size, securityScan.riskLevel))))
                } else {
                    emit(AgentEvent.Thought(AgentThought(10, ThoughtType.REVIEW, AppStringsProvider.current().agentSecurityPassed)))
                }
            }
            
            // Done
            emit(AgentEvent.StateChange(AgentSessionState.COMPLETED))
            _sessionState.value = AgentSessionState.COMPLETED
            
            val finalModule = session.workingModule
            if (finalModule != null) {
                emit(AgentEvent.Thought(AgentThought(11, ThoughtType.CONCLUSION, 
                    AppStringsProvider.current().agentModuleCompleted.replace("%s", finalModule.name))))
                emit(AgentEvent.Completed(finalModule))
                
                // Save to.
                session.addAssistantMessage(
                    content = AppStringsProvider.current().agentModuleGenerated.replace("%s", finalModule.name),
                    thoughts = session.currentThoughts.toList(),
                    generatedModule = finalModule
                )
            }
            
        } catch (e: Exception) {
            emit(AgentEvent.StateChange(AgentSessionState.ERROR))
            _sessionState.value = AgentSessionState.ERROR
            emit(AgentEvent.Error(e.message ?: AppStringsProvider.current().aiErrorUnknown))
        }
    }.flowOn(Dispatchers.IO)
    
    /**
     */
    private fun buildSystemPrompt(category: ModuleCategory?, existingCode: String?): String {
        val categoryHint = category?.let {
            """
## 
Create「${it.getDisplayName()}」。
：${it.getDescription()}
            """.trimIndent()
        } ?: ""
        
        val existingCodeHint = existingCode?.let {
            """
## 
，：
```javascript
$it
```
            """.trimIndent()
        } ?: ""
        
        return """
 WebToApp Extension Modules。Extension Modules。

## Extension Modules
WebToApp Extension ModulesWeb JavaScript/CSS ，。
 WebView Web。

##  API
```javascript
// Get use config.
getConfig(key: string, defaultValue: any): any

// Module.
__MODULE_INFO__ = { id: string, name: string, version: string }

// Userconfig.
__MODULE_CONFIG__ = { [key: string]: any }
```

## 
1.  'use strict' 
2.  IIFE ，None
3.  const/let  var
4.  ===  ==
5. Error try-catch
6.  MutationObserver 
7.  eval、document.write 
8. 

## 
：CONTENT_FILTER(), CONTENT_ENHANCE(), STYLE_MODIFIER(), 
THEME(), FUNCTION_ENHANCE(), AUTOMATION(), NAVIGATION(),
DATA_EXTRACT(), MEDIA(), VIDEO(), IMAGE(), 
SECURITY(), DEVELOPER(), OTHER()

## 
- DOCUMENT_START: DOM ，
- DOCUMENT_END: DOM （）
- DOCUMENT_IDLE: 

$categoryHint

$existingCodeHint

## 
 JSON ，：

```json
{
  "name": "（）",
  "description": "（）",
  "icon": "emojiIcon",
  "category": "（ CONTENT_FILTER）",
  "run_at": "（ DOCUMENT_END）",
  "js_code": "JavaScript（）",
  "css_code": "CSS（，）",
  "config_items": [
    {
      "key": "",
      "name": "",
      "description": "",
      "type": "TEXT|NUMBER|BOOLEAN|SELECT|TEXTAREA",
      "defaultValue": "Default",
      "options": ["1", "2"]
    }
  ],
  "url_matches": ["URL， *://*.example.com/*"]
}
```

## Notice
1. js_code ， IIFE 
2. 
3.  URL ，url_matches Website
4. config_items Custom，
        """.trimIndent()
    }

    /**
     */
    private fun buildMessages(
        systemPrompt: String,
        requirement: String,
        category: ModuleCategory?,
        existingCode: String?
    ): List<Map<String, String>> {
        val messages = mutableListOf<Map<String, String>>()
        
        // System.
        messages.add(mapOf("role" to "system", "content" to systemPrompt))
        
        // User.
        val userMessage = buildString {
            append("Extension Modules：\n\n")
            append("****：$requirement\n")
            
            if (category != null) {
                append("\n****：${category.getDisplayName()}\n")
            }
            
            if (!existingCode.isNullOrBlank()) {
                append("\n****（）：\n```javascript\n$existingCode\n```\n")
            }
            
            append("\n，。")
        }
        
        messages.add(mapOf("role" to "user", "content" to userMessage))
        
        return messages
    }
    
    /**
     */
    private fun parseGeneratedModule(response: String): GeneratedModuleData? {
        return try {
            // Extract JSON.
            val jsonMatch = JSON_BLOCK_REGEX.find(response)
            
            val jsonStr = if (jsonMatch != null) {
                jsonMatch.groupValues[1]
            } else {
                response.trim()
            }
            
            val json = JsonParser.parseString(jsonStr).asJsonObject
            
            GeneratedModuleData(
                name = json.get("name")?.asString ?: "AI ",
                description = json.get("description")?.asString ?: "",
                icon = json.get("icon")?.asString ?: "🤖",
                category = json.get("category")?.asString ?: "OTHER",
                jsCode = json.get("js_code")?.asString ?: json.get("jsCode")?.asString ?: "",
                cssCode = json.get("css_code")?.asString ?: json.get("cssCode")?.asString ?: "",
                configItems = parseConfigItems(json),
                urlMatches = json.getAsJsonArray("url_matches")?.map { it.asString } ?: emptyList(),
                runAt = json.get("run_at")?.asString ?: json.get("runAt")?.asString ?: "DOCUMENT_END"
            )
        } catch (e: Exception) {
            // from in Extract.
            extractCodeFromResponse(response)
        }
    }
    
    /**
     * config.
     */
    private fun parseConfigItems(json: JsonObject): List<Map<String, Any>> {
        val items = json.getAsJsonArray("config_items") ?: json.getAsJsonArray("configItems")
        return items?.mapNotNull { item ->
            try {
                val obj = item.asJsonObject
                mapOf(
                    "key" to (obj.get("key")?.asString ?: ""),
                    "name" to (obj.get("name")?.asString ?: ""),
                    "description" to (obj.get("description")?.asString ?: ""),
                    "type" to (obj.get("type")?.asString ?: "TEXT"),
                    "defaultValue" to (obj.get("defaultValue")?.asString ?: obj.get("default_value")?.asString ?: ""),
                    "options" to (obj.getAsJsonArray("options")?.map { it.asString } ?: emptyList<String>())
                )
            } catch (e: Exception) {
                null
            }
        } ?: emptyList()
    }
    
    /**
     * from in Extract.
     */
    private fun extractCodeFromResponse(response: String): GeneratedModuleData? {
        val jsCode = JS_BLOCK_REGEX.find(response)?.groupValues?.get(1)
        val cssCode = CSS_BLOCK_REGEX.find(response)?.groupValues?.get(1) ?: ""
        
        if (jsCode.isNullOrBlank()) {
            return null
        }
        
        return GeneratedModuleData(
            name = AppStringsProvider.current().aiGeneratedModule,
            description = AppStringsProvider.current().aiGeneratedModuleDesc,
            icon = "smart_toy",
            category = "OTHER",
            jsCode = jsCode,
            cssCode = cssCode
        )
    }
    
    /**
     * fix.
     */
    private suspend fun tryFixErrors(
        module: GeneratedModuleData,
        syntaxResult: SyntaxCheckResult,
        apiKey: ApiKeyConfig,
        savedModel: SavedModel
    ): GeneratedModuleData? {
        // Buildfix.
        val errorMessages = syntaxResult.errors.joinToString("\n") { error ->
            "-  ${error.line} : ${error.message}"
        }
        
        val fixPrompt = """
 JavaScript Error：

* * **.
$errorMessages

* * **.
```javascript
${module.jsCode}
```

， ```javascript 。
        """.trimIndent()
        
        val messages = listOf(
            mapOf("role" to "system", "content" to " JavaScript 。Error，。"),
            mapOf("role" to "user", "content" to fixPrompt)
        )
        
        val response = aiClient.chat(apiKey, savedModel.model, messages)
        
        if (response.isSuccess) {
            val fixedCode = response.getOrNull() ?: return null
            val code = JS_BLOCK_REGEX.find(fixedCode)?.groupValues?.get(1) ?: fixedCode
            
            return module.copy(jsCode = code.trim())
        }
        
        return null
    }
}

/**
 * Agent.
 */
sealed class AgentEvent {
    data class StateChange(val state: AgentSessionState) : AgentEvent()
    data class Thought(val thought: AgentThought) : AgentEvent()
    data class ToolResult(val result: ToolCallResult) : AgentEvent()
    data class ModuleGenerated(val module: GeneratedModuleData) : AgentEvent()
    data class Completed(val module: GeneratedModuleData) : AgentEvent()
    data class Error(val message: String) : AgentEvent()
}



