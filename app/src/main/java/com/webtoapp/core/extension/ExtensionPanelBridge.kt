package com.webtoapp.core.extension

import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Extension Modules
 * 
 * Extension Modules UI ，UI
 * UI：、、、、、、CustomUI
 */
class ExtensionPanelBridge(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        const val JS_INTERFACE_NAME = "ExtensionPanel"
    }
    
    // Register UI 
    private val registeredModules = mutableMapOf<String, ModuleUIInfo>()
    
    // CurrentID
    private var activeModuleId: String? = null
    
    // WebView 
    private var webViewRef: WebView? = null

    /**
     *  UI 
     */
    data class ModuleUIInfo(
        val id: String,
        val name: String,
        val icon: String,
        val color: String,
        val uiType: String = "FLOATING_BUTTON",
        val hasPanel: Boolean = false,
        val panelHtml: String = "",
        val uiConfigJson: String = "{}"
    )
    
    fun setWebView(webView: WebView) {
        webViewRef = webView
    }
    
    /**
     * Register
     * @param moduleId ID
     * @param name 
     * @param icon Icon（emoji）
     * @param color Theme Color（）
     */
    @JavascriptInterface
    fun registerModule(moduleId: String, name: String, icon: String, color: String) {
        scope.launch(Dispatchers.Main) {
            registeredModules[moduleId] = ModuleUIInfo(
                id = moduleId,
                name = name,
                icon = icon,
                color = color
            )
            updatePanelUI()
        }
    }
    
    /**
     * Register（UI）
     * @param moduleId ID
     * @param name 
     * @param icon Icon（emoji）
     * @param uiType UI
     * @param uiConfigJson UIJSON
     */
    @JavascriptInterface
    fun registerModuleWithConfig(
        moduleId: String, 
        name: String, 
        icon: String, 
        uiType: String,
        uiConfigJson: String
    ) {
        scope.launch(Dispatchers.Main) {
            registeredModules[moduleId] = ModuleUIInfo(
                id = moduleId,
                name = name,
                icon = icon,
                color = "",
                uiType = uiType,
                uiConfigJson = uiConfigJson
            )
        }
    }
    
    /**
     * Register
     * @param moduleId ID
     * @param panelHtml HTML
     */
    @JavascriptInterface
    fun registerModulePanel(moduleId: String, panelHtml: String) {
        scope.launch(Dispatchers.Main) {
            registeredModules[moduleId]?.let { info ->
                registeredModules[moduleId] = info.copy(hasPanel = true, panelHtml = panelHtml)
            }
        }
    }

    /**
     * 
     */
    @JavascriptInterface
    fun showModulePanel(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            activeModuleId = moduleId
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.showModulePanel('$moduleId')",
                null
            )
        }
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun hidePanel() {
        scope.launch(Dispatchers.Main) {
            activeModuleId = null
            webViewRef?.evaluateJavascript("__WTA_PANEL__.hidePanel()", null)
        }
    }
    
    /**
     *  Toast Notice
     */
    @JavascriptInterface
    fun showToast(message: String, duration: Int = 2000) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.showToast('${message.replace("'", "\\'")}', $duration)",
                null
            )
        }
    }
    
    // ====================  ====================
    
    /**
     * 
     */
    @JavascriptInterface
    fun showSidebar(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.showSidebar('$moduleId')",
                null
            )
        }
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun hideSidebar(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.hideSidebar('$moduleId')",
                null
            )
        }
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun toggleSidebar(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.toggleSidebar('$moduleId')",
                null
            )
        }
    }
    
    // ====================  ====================
    
    /**
     * 
     */
    @JavascriptInterface
    fun showFloatingPanel(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.showFloatingPanel('$moduleId')",
                null
            )
        }
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun hideFloatingPanel(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.hideFloatingPanel('$moduleId')",
                null
            )
        }
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun updateFloatingPanelContent(moduleId: String, html: String) {
        scope.launch(Dispatchers.Main) {
            val escapedHtml = html.replace("\\", "\\\\").replace("'", "\\'")
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.updateFloatingPanelContent('$moduleId', '$escapedHtml')",
                null
            )
        }
    }
    
    // ====================  ====================
    
    /**
     * Settings
     */
    @JavascriptInterface
    fun setBottomBarVisible(visible: Boolean) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.setBottomBarVisible($visible)",
                null
            )
        }
    }
    
    // ====================  ====================
    
    /**
     * 
     */
    @JavascriptInterface
    fun toggleToolbarCollapse(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.toggleToolbarCollapse('$moduleId')",
                null
            )
        }
    }
    
    // ====================  ====================
    
    /**
     * 
     */
    @JavascriptInterface
    fun updateMiniButtonBadge(moduleId: String, count: Int) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.updateMiniButtonBadge('$moduleId', $count)",
                null
            )
        }
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun showMiniButtonPanel(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.showMiniButtonPanel('$moduleId')",
                null
            )
        }
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun hideMiniButtonPanel(moduleId: String) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.hideMiniButtonPanel('$moduleId')",
                null
            )
        }
    }
    
    // ==================== CustomUI ====================
    
    /**
     * CustomUI
     */
    @JavascriptInterface
    fun updateCustomUI(moduleId: String, html: String) {
        scope.launch(Dispatchers.Main) {
            val escapedHtml = html.replace("\\", "\\\\").replace("'", "\\'")
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.updateCustomUI('$moduleId', '$escapedHtml')",
                null
            )
        }
    }
    
    // ====================  ====================
    
    /**
     *  UI
     */
    private fun updatePanelUI() {
        webViewRef?.evaluateJavascript("__WTA_PANEL__.updateModules()", null)
    }
    
    /**
     * SettingsFAB
     */
    @JavascriptInterface
    fun setFabVisible(visible: Boolean) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.setFabVisible($visible)",
                null
            )
        }
    }
    
    /**
     * SettingsFAB
     */
    @JavascriptInterface
    fun setFabPosition(bottom: Int, right: Int) {
        scope.launch(Dispatchers.Main) {
            webViewRef?.evaluateJavascript(
                "__WTA_PANEL__.setFabPosition($bottom, $right)",
                null
            )
        }
    }
    
    /**
     * Register（JSON）
     */
    @JavascriptInterface
    fun getRegisteredModules(): String {
        val modules = registeredModules.values.map { info ->
            """{"id":"${info.id}","name":"${info.name}","icon":"${info.icon}","uiType":"${info.uiType}","hasPanel":${info.hasPanel}}"""
        }
        return "[${modules.joinToString(",")}]"
    }
    
    /**
     * UI
     */
    @JavascriptInterface
    fun getSupportedUITypes(): String {
        return """["FLOATING_BUTTON","FLOATING_TOOLBAR","SIDEBAR","BOTTOM_BAR","FLOATING_PANEL","MINI_BUTTON","CUSTOM"]"""
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun getSupportedPositions(): String {
        return """["TOP_LEFT","TOP_CENTER","TOP_RIGHT","CENTER_LEFT","CENTER","CENTER_RIGHT","BOTTOM_LEFT","BOTTOM_CENTER","BOTTOM_RIGHT"]"""
    }
}
