package com.webtoapp.core.ai.coding

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.google.gson.JsonParser
import com.webtoapp.core.ai.AiApiClient
import com.webtoapp.core.ai.AiConfigManager
import com.webtoapp.core.ai.ToolStreamEvent as ApiToolStreamEvent
import com.webtoapp.data.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.UUID

/**
 * HTML AI.
 * 
 * Agent.
 * Note.
 * Note.
 * Note.
 * 4. ReAct -> ->.
 * Note.
 * 
 * Note.
 * Note.
 * - ReAct.
 * Note.
 */
class AiCodingToolSystem(private val context: Context) {
    
    private val gson = com.webtoapp.util.GsonProvider.gson
    private val aiConfigManager = AiConfigManager(context)
    private val aiClient = AiApiClient(context)
    
    companion object {
        private const val TAG = "AiCodingToolSystem"
        private const val MAX_TOOL_ITERATIONS = 5  // Max.
        private const val STREAM_TIMEOUT_MS = 90_000L  // Note.
        private val TAG_PATTERN_REGEX = Regex("<(/?)([a-zA-Z][a-zA-Z0-9]*)([^>]*)>")
        private val TOOL_CALL_BLOCK_REGEX = Regex("""```tool_call\s*([\s\S]*?)```""")
        
        // extractSection Regex.
        private val SECTION_REGEX_MAP: Map<String, Regex> = listOf("head", "body", "style", "script")
            .associateWith { tag -> Regex("<$tag[^>]*>([\\s\\S]*?)</$tag>", RegexOption.IGNORE_CASE) }
        
        // checkSyntax.
        private val SELF_CLOSING_TAGS = setOf(
            "br", "hr", "img", "input", "meta", "link",
            "area", "base", "col", "embed", "param", "source", "track", "wbr"
        )
    }
    
    // ==================== ====================
    
    /**
     * Note.
     */
    private val tools = listOf(
        ToolDefinition(
            name = "write_html",
            description = "Create HTML 。 HTML ， DOCTYPE、head、body。Create。",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "content" to mapOf(
                        "type" to "string",
                        "description" to " HTML "
                    ),
                    "description" to mapOf(
                        "type" to "string",
                        "description" to ""
                    )
                ),
                "required" to listOf("content")
            )
        ),
        ToolDefinition(
            name = "edit_html",
            description = "Edit HTML 。、、Delete。。",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "operation" to mapOf(
                        "type" to "string",
                        "enum" to listOf("replace", "insert_before", "insert_after", "delete"),
                        "description" to ""
                    ),
                    "target" to mapOf(
                        "type" to "string",
                        "description" to "（）"
                    ),
                    "content" to mapOf(
                        "type" to "string",
                        "description" to "（delete ）"
                    ),
                    "description" to mapOf(
                        "type" to "string",
                        "description" to ""
                    )
                ),
                "required" to listOf("operation", "target")
            )
        ),
        ToolDefinition(
            name = "read_current_code",
            description = "Current HTML 。Current。",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "section" to mapOf(
                        "type" to "string",
                        "enum" to listOf("all", "head", "body", "style", "script"),
                        "description" to "，Default all"
                    )
                ),
                "required" to emptyList<String>()
            )
        ),
        ToolDefinition(
            name = "check_syntax",
            description = "Error。BackError。",
            parameters = mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "language" to mapOf(
                        "type" to "string",
                        "enum" to listOf("html", "css", "javascript", "auto"),
                        "description" to "，auto "
                    )
                ),
                "required" to emptyList<String>()
            )
        ),
        ToolDefinition(
            name = "preview",
            description = "Current HTML 。Back。",
            parameters = mapOf(
                "type" to "object",
                "properties" to emptyMap<String, Any>(),
                "required" to emptyList<String>()
            )
        )
    )
    
    // ==================== ====================
    
    /**
     * Agent.
     */
    data class AgentContext(
        var currentHtml: String = "",
        val conversationHistory: MutableList<ConversationMessage> = mutableListOf(),
        val toolCallHistory: MutableList<ToolCallRecord> = mutableListOf(),
        var lastError: String? = null,
        var iterationCount: Int = 0
    ) {
        fun addUserMessage(content: String) {
            conversationHistory.add(ConversationMessage("user", content))
        }
        
        fun addAssistantMessage(content: String, toolCalls: List<ToolCall>? = null) {
            conversationHistory.add(ConversationMessage("assistant", content, toolCalls))
        }
        
        fun addToolResult(toolCallId: String, result: String) {
            conversationHistory.add(ConversationMessage("tool", result, toolCallId = toolCallId))
        }
        
        fun recordToolCall(call: ToolCall, result: ToolExecutionResult) {
            toolCallHistory.add(ToolCallRecord(call, result))
        }
        
        fun reset() {
            currentHtml = ""
            conversationHistory.clear()
            toolCallHistory.clear()
            lastError = null
            iterationCount = 0
        }
    }
    
    data class ConversationMessage(
        val role: String,
        val content: String,
        val toolCalls: List<ToolCall>? = null,
        val toolCallId: String? = null
    )
    
    data class ToolCall(
        val id: String = UUID.randomUUID().toString(),
        val name: String,
        val arguments: String
    )
    
    data class ToolCallRecord(
        val call: ToolCall,
        val result: ToolExecutionResult,
        val timestamp: Long = System.currentTimeMillis()
    )
    
    // ==================== ====================
    
    /**
     * Note.
     */
    private fun buildSystemPrompt(config: SessionConfig): String {
        val toolsDescription = tools.joinToString("\n\n") { tool ->
            """
### ${tool.name}
${tool.description}

：
```json
${gson.toJson(tool.parameters)}
```
            """.trimIndent()
        }
        
        return """
# 

 HTML  Agent。Create HTML 。

---

# 

 ReAct（--）：

1. ** (Reasoning)**：，
2. ** (Action)**：
3. ** (Observation)**：
4. **Loop**：

---

# 

$toolsDescription

---

# 

， JSON ：

```tool_call
{
  "name": "",
  "arguments": {
    "": ""
  }
}
```

， ```tool_call``` 。

---

# 

## 
1.  HTML  WebView
2.  viewport meta 
3. （vw, vh, %, rem）
4.  44x44px
5. （）

## 
1. **Create**： `write_html` 
2. ****： `edit_html` 
3. ****： `write_html` 
4. ****： `read_current_code` Current
5. ****： `check_syntax` 

## 
1. 
2. 
3. 
4. 

---

# Custom

${config.getEffectiveRules().joinToString("\n") { "- $it" }.ifEmpty { "（None）" }}
        """.trimIndent()
    }
    
    /**
     * Note.
     */
    private fun buildMessages(
        agentContext: AgentContext,
        config: SessionConfig
    ): List<Map<String, Any>> {
        val messages = mutableListOf<Map<String, Any>>()
        
        // System.
        messages.add(mapOf("role" to "system", "content" to buildSystemPrompt(config)))
        
        // Note.
        if (agentContext.currentHtml.isNotBlank()) {
            messages.add(mapOf(
                "role" to "system",
                "content" to """
Current HTML ：
```html
${agentContext.currentHtml}
```
                """.trimIndent()
            ))
        }
        
        // Note.
        agentContext.conversationHistory.forEach { msg ->
            when (msg.role) {
                "user" -> messages.add(mapOf("role" to "user", "content" to msg.content))
                "assistant" -> {
                    if (msg.toolCalls != null && msg.toolCalls.isNotEmpty()) {
                        // Note.
                        messages.add(mapOf(
                            "role" to "assistant",
                            "content" to msg.content,
                            "tool_calls" to msg.toolCalls.map { call ->
                                mapOf(
                                    "id" to call.id,
                                    "type" to "function",
                                    "function" to mapOf(
                                        "name" to call.name,
                                        "arguments" to call.arguments
                                    )
                                )
                            }
                        ))
                    } else {
                        messages.add(mapOf("role" to "assistant", "content" to msg.content))
                    }
                }
                "tool" -> {
                    messages.add(mapOf(
                        "role" to "tool",
                        "tool_call_id" to (msg.toolCallId ?: ""),
                        "content" to msg.content
                    ))
                }
            }
        }
        
        return messages
    }
    
    // ==================== ====================
    
    /**
     * Note.
     * AiCodingAgent ToolExecutionResult.
     */
    fun executeToolCall(
        toolName: String,
        arguments: Map<String, Any?>,
        agentContext: AgentContext
    ): ToolExecutionResult {
        return try {
            when (toolName) {
                "write_html" -> {
                    val content = arguments["content"] as? String ?: ""
                    @Suppress("UNUSED_VARIABLE")
                    val description = arguments["description"] as? String ?: "Create HTML"
                    ToolExecutionResult(
                        success = true,
                        toolName = toolName,
                        result = content,
                        isHtml = true
                    )
                }
                
                "edit_html" -> {
                    val operation = arguments["operation"] as? String ?: "replace"
                    val target = arguments["target"] as? String ?: ""
                    val content = arguments["content"] as? String ?: ""
                    
                    if (agentContext.currentHtml.isBlank()) {
                        return ToolExecutionResult(
                            success = false,
                            toolName = toolName,
                            result = "❌ Current HTML ， write_html Create"
                        )
                    }
                    
                    if (!agentContext.currentHtml.contains(target)) {
                        return ToolExecutionResult(
                            success = false,
                            toolName = toolName,
                            result = "❌ ， target "
                        )
                    }
                    
                    val newHtml = when (operation) {
                        "replace" -> agentContext.currentHtml.replace(target, content)
                        "insert_before" -> agentContext.currentHtml.replace(target, content + target)
                        "insert_after" -> agentContext.currentHtml.replace(target, target + content)
                        "delete" -> agentContext.currentHtml.replace(target, "")
                        else -> return ToolExecutionResult(
                            success = false,
                            toolName = toolName,
                            result = "❌ Unknown: $operation"
                        )
                    }
                    
                    ToolExecutionResult(
                        success = true,
                        toolName = toolName,
                        result = newHtml,
                        isHtml = true,
                        isEdit = true
                    )
                }
                
                "read_current_code" -> {
                    val section = arguments["section"] as? String ?: "all"
                    val code = when (section) {
                        "head" -> extractSection(agentContext.currentHtml, "head")
                        "body" -> extractSection(agentContext.currentHtml, "body")
                        "style" -> extractSection(agentContext.currentHtml, "style")
                        "script" -> extractSection(agentContext.currentHtml, "script")
                        else -> agentContext.currentHtml
                    }
                    
                    ToolExecutionResult(
                        success = true,
                        toolName = toolName,
                        result = if (code.isBlank()) "Current" else code
                    )
                }
                
                "check_syntax" -> {
                    val errors = checkSyntax(agentContext.currentHtml)
                    val resultMsg = if (errors.isEmpty()) {
                        "✅ "
                    } else {
                        "⚠️  ${errors.size} :\n${errors.joinToString("\n") { "- $it" }}"
                    }
                    ToolExecutionResult(
                        success = true,
                        toolName = toolName,
                        result = resultMsg
                    )
                }
                
                "preview" -> {
                    ToolExecutionResult(
                        success = true,
                        toolName = toolName,
                        result = "🔍 "
                    )
                }
                
                else -> ToolExecutionResult(
                    success = false,
                    toolName = toolName,
                    result = "❌ Unknown: $toolName"
                )
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Tool execution failed: $toolName", e)
            ToolExecutionResult(
                success = false,
                toolName = toolName,
                result = "❌ Failed: ${e.message}"
            )
        }
    }
    
    /**
     * Note.
     */
    fun shouldTriggerPreview(toolName: String): Boolean = toolName == "preview"
    
    private fun extractSection(html: String, tag: String): String {
        val pattern = SECTION_REGEX_MAP[tag] ?: return ""
        return pattern.find(html)?.groupValues?.get(1)?.trim() ?: ""
    }
    
    private fun checkSyntax(html: String): List<String> {
        val errors = mutableListOf<String>()
        // Note.
        val tagStack = mutableListOf<String>()
        
        TAG_PATTERN_REGEX.findAll(html).forEach { match ->
            val isClosing = match.groupValues[1] == "/"
            val tagName = match.groupValues[2].lowercase()
            val isSelfClosing = match.groupValues[3].endsWith("/") || tagName in SELF_CLOSING_TAGS
            
            if (!isSelfClosing) {
                if (isClosing) {
                    if (tagStack.isNotEmpty() && tagStack.last() == tagName) {
                        tagStack.removeAt(tagStack.lastIndex)
                    } else if (tagStack.contains(tagName)) {
                        errors.add(" <$tagName> Error")
                    } else {
                        errors.add(" </$tagName>")
                    }
                } else {
                    tagStack.add(tagName)
                }
            }
        }
        
        tagStack.forEach { tag ->
            errors.add(" <$tag> ")
        }
        
        return errors
    }
    
    // ==================== ReAct ====================
    
    /**
     * Agent ReAct.
     * 
     * Note.
     * Note.
     * Note.
     * Note.
     */
    fun chat(
        userMessage: String,
        agentContext: AgentContext,
        config: SessionConfig,
        apiKey: ApiKeyConfig,
        model: SavedModel
    ): Flow<AgentEvent> = flow {
        agentContext.addUserMessage(userMessage)
        agentContext.iterationCount = 0
        
        emit(AgentEvent.Started)
        
        // ReAct.
        while (agentContext.iterationCount < MAX_TOOL_ITERATIONS) {
            agentContext.iterationCount++
            AppLogger.d(TAG, "ReAct iteration ${agentContext.iterationCount}/$MAX_TOOL_ITERATIONS")
            
            val messages = buildMessages(agentContext, config)
            val contentBuilder = StringBuilder()
            val toolCalls = mutableListOf<ToolCall>()
            var currentToolName = ""
            val currentToolArgs = StringBuilder()
            
            // AI.
            emit(AgentEvent.Thinking("..."))
            
            try {
                // AI.
                withTimeout(STREAM_TIMEOUT_MS) {
                    aiClient.chatStreamWithTools(
                        apiKey = apiKey,
                        model = model.model,
                        messages = messages.map { 
                            mapOf("role" to (it["role"] as String), "content" to (it["content"] as String))
                        },
                        tools = tools.map { it.toOpenAIFormat() }
                    ).collect { event ->
                        when (event) {
                            is ApiToolStreamEvent.Started -> {
                                // Note.
                            }
                            is ApiToolStreamEvent.TextDelta -> {
                                contentBuilder.clear()
                                contentBuilder.append(event.accumulated)
                                emit(AgentEvent.Content(event.delta, event.accumulated))
                            }
                            is ApiToolStreamEvent.ThinkingDelta -> {
                                emit(AgentEvent.Thinking(event.accumulated))
                            }
                            is ApiToolStreamEvent.ToolCallStart -> {
                                currentToolName = event.toolName
                                currentToolArgs.clear()
                                emit(AgentEvent.ToolCallStart(event.toolName, event.toolCallId))
                            }
                            is ApiToolStreamEvent.ToolArgumentsDelta -> {
                                currentToolArgs.clear()
                                currentToolArgs.append(event.accumulated)
                                // HTML.
                                emit(AgentEvent.ToolArgumentsStreaming(
                                    currentToolName,
                                    event.toolCallId,
                                    event.delta,
                                    event.accumulated
                                ))
                            }
                            is ApiToolStreamEvent.ToolCallComplete -> {
                                toolCalls.add(ToolCall(
                                    id = event.toolCallId,
                                    name = event.toolName,
                                    arguments = event.arguments
                                ))
                                emit(AgentEvent.ToolCallComplete(event.toolName, event.toolCallId, event.arguments))
                            }
                            is ApiToolStreamEvent.Done -> {
                                // stream completed
                            }
                            is ApiToolStreamEvent.Error -> {
                                // Note.
                                val textToolCalls = parseToolCallsFromText(contentBuilder.toString())
                                if (textToolCalls.isNotEmpty()) {
                                    toolCalls.addAll(textToolCalls)
                                } else {
                                    throw Exception(event.message)
                                }
                            }
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                AppLogger.e(TAG, "AI call timeout")
                emit(AgentEvent.Error("，"))
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.e(TAG, "AI call failed", e)
                // Note.
                val textToolCalls = parseToolCallsFromText(contentBuilder.toString())
                if (textToolCalls.isNotEmpty()) {
                    toolCalls.addAll(textToolCalls)
                } else {
                    emit(AgentEvent.Error("AI Failed: ${e.message}"))
                    break
                }
            }
            
            // Note.
            agentContext.addAssistantMessage(
                contentBuilder.toString(),
                if (toolCalls.isNotEmpty()) toolCalls else null
            )
            
            // Note.
            if (toolCalls.isEmpty()) {
                AppLogger.d(TAG, "No tool calls, ending ReAct loop")
                emit(AgentEvent.Completed(contentBuilder.toString(), agentContext.currentHtml))
                break
            }
            
            // Execute.
            var hasHtmlUpdate = false
            for (call in toolCalls) {
                emit(AgentEvent.ToolExecuting(call.name, call.id))
                
                val arguments = try {
                    @Suppress("UNCHECKED_CAST")
                    gson.fromJson(call.arguments, Map::class.java) as Map<String, Any?>
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Failed to parse tool arguments: ${e.message}")
                    mapOf<String, Any?>()
                }
                
                val result = executeToolCall(call.name, arguments, agentContext)
                agentContext.recordToolCall(call, result)
                
                // Update HTML.
                if (result.isHtml) {
                    agentContext.currentHtml = result.result
                    hasHtmlUpdate = true
                }
                
                // Note.
                val resultMessage = buildToolResultMessage(result)
                agentContext.addToolResult(call.id, resultMessage)
                
                emit(AgentEvent.ToolResult(call.name, call.id, result))
                
                // Note.
                if (shouldTriggerPreview(call.name)) {
                    emit(AgentEvent.PreviewRequested(agentContext.currentHtml))
                }
            }
            
            // HTML write_html.
            if (hasHtmlUpdate && toolCalls.any { it.name == "write_html" }) {
                AppLogger.d(TAG, "HTML updated via write_html, completing")
                emit(AgentEvent.HtmlUpdated(agentContext.currentHtml, "HTML "))
                emit(AgentEvent.Completed(contentBuilder.toString(), agentContext.currentHtml))
                break
            }
        }
        
        if (agentContext.iterationCount >= MAX_TOOL_ITERATIONS) {
            emit(AgentEvent.Warning(""))
            emit(AgentEvent.Completed("", agentContext.currentHtml))
        }
        
    }.flowOn(Dispatchers.IO)
    
    /**
     * Note.
     */
    private fun parseToolCallsFromText(text: String): List<ToolCall> {
        val calls = mutableListOf<ToolCall>()
        
        TOOL_CALL_BLOCK_REGEX.findAll(text).forEach { match ->
            try {
                val json = JsonParser.parseString(match.groupValues[1]).asJsonObject
                val name = json.get("name")?.asString ?: return@forEach
                val arguments = json.getAsJsonObject("arguments")?.toString() ?: "{}"
                calls.add(ToolCall(name = name, arguments = arguments))
            } catch (e: Exception) {
                AppLogger.w(TAG, "Failed to parse tool call: ${e.message}")
            }
        }
        
        return calls
    }
    
    private fun buildToolResultMessage(result: ToolExecutionResult): String {
        return result.result
    }
}

// ==================== ====================

data class ToolDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, Any>
) {
    fun toOpenAIFormat(): Map<String, Any> = mapOf(
        "type" to "function",
        "function" to mapOf(
            "name" to name,
            "description" to description,
            "parameters" to parameters
        )
    )
}

sealed class AgentEvent {
    object Started : AgentEvent()
    data class Thinking(val message: String) : AgentEvent()
    data class Content(val delta: String, val accumulated: String) : AgentEvent()
    data class ToolCallStart(val toolName: String, val callId: String) : AgentEvent()
    data class ToolArgumentsStreaming(val toolName: String, val callId: String, val delta: String, val accumulated: String) : AgentEvent()
    data class ToolCallComplete(val toolName: String, val callId: String, val arguments: String) : AgentEvent()
    data class ToolExecuting(val toolName: String, val callId: String) : AgentEvent()
    data class ToolResult(val toolName: String, val callId: String, val result: ToolExecutionResult) : AgentEvent()
    data class PreviewRequested(val html: String) : AgentEvent()
    data class HtmlUpdated(val html: String, val description: String) : AgentEvent()
    data class Warning(val message: String) : AgentEvent()
    data class Error(val message: String) : AgentEvent()
    data class Completed(val response: String, val finalHtml: String) : AgentEvent()
}


