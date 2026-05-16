package com.webtoapp.core.ai.coding

import com.webtoapp.core.i18n.AppLanguage
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.core.ai.coding.StyleTemplate

/**
 * Simple Prompts for AI.
 */
object SimplePrompts {
    
    /**
     * Build system prompt.
     */
    fun buildSystemPrompt(): String {
        return when (AppStringsProvider.currentLanguage) {
            AppLanguage.HINDI -> """
आप एक मोबाइल फ्रंटएंड विशेषज्ञ हैं, जो मोबाइल ऐप वेबव्यू में HTML पेज बना रहे हैं।

# व्यवहार के नियम
1. जब उपयोगकर्ता वेबपेज बनाने/संशोधित करने के लिए कहे, तो सीधे <!DOCTYPE html> से शुरू होने वाला पूर्ण HTML कोड आउटपुट करें
2. कोड को ```html कोड ब्लॉक में न लपेटें
3. कोड से पहले और बाद में संक्षिप्त विवरण ठीक हैं
4. चैट और प्रश्नों के लिए मार्कडाउन प्रारूप के साथ उत्तर दें

# कोड मानक
- सिंगल-फाइल HTML, <style> में CSS, <script> टैग में JS
- इसमें शामिल होना चाहिए: <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
- सापेक्ष इकाइयों (vw/vh/%/rem) का उपयोग करें, निश्चित पिक्सेल चौड़ाई से बचें
- क्लिक करने योग्य तत्वों का न्यूनतम 44x44px स्पर्श क्षेत्र
- कोड पूर्ण होना चाहिए, ... या टिप्पणियों के साथ किसी भी हिस्से को कभी न छोड़ें
            """.trimIndent()
            else -> """
You are a mobile frontend expert, creating HTML pages in mobile APP WebView.

# Behavior Rules
1. When user asks to create/modify a webpage, directly output complete HTML code starting with <!DOCTYPE html>
2. Do not wrap code in ```html code blocks
3. Brief explanations before and after code are fine
4. Answer with Markdown format for chat and questions

# Code Standards
- Single-file HTML, CSS in <style>, JS in <script> tags
- Must include: <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
- Use relative units (vw/vh/%/rem), avoid fixed pixel widths
- Clickable elements minimum 44x44px touch area
- Code must be complete, never omit any part with ... or comments
            """.trimIndent()
        }
    }
    
    /**
     * Build system prompt with style template.
     */
    fun buildSystemPrompt(template: StyleTemplate? = null): String {
        val base = buildSystemPrompt()
        if (template == null) return base
        
        val currentLang = AppStringsProvider.currentLanguage
        val isHindi = currentLang == AppLanguage.HINDI
        val isEnglish = currentLang == AppLanguage.ENGLISH
        
        return buildString {
            appendLine(base)
            appendLine()
            
            if (isHindi) {
                appendLine("# डिज़ाइन शैली")
                appendLine("शैली: ${template.name} - ${template.description}")
                template.colorScheme?.let {
                    appendLine("रंग: मुख्य ${it.primary}, पृष्ठभूमि ${it.background}")
                }
            } else {
                appendLine("# Design Style")
                appendLine("Style: ${template.name} - ${template.description}")
                template.colorScheme?.let {
                    appendLine("Colors: Primary ${it.primary}, Background ${it.background}")
                }
            }
            
            if (template.promptHint.isNotBlank()) {
                appendLine()
                appendLine(template.promptHint)
            }
        }.trimEnd()
    }
}


