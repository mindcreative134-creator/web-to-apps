package com.webtoapp.core.isolation

import android.annotation.SuppressLint
import android.content.Context
import com.webtoapp.core.logging.AppLogger
import android.webkit.WebView

/**
 * 
 * 
 * App，：
 * - 
 * - 
 * - 
 */
@SuppressLint("StaticFieldLeak")
class IsolationManager(private val context: Context) {
    
    companion object {
        private const val TAG = "IsolationManager"
        private const val PREFS_NAME = "isolation_prefs"
        private const val KEY_FINGERPRINT = "fingerprint"
        private const val KEY_CONFIG = "config"
        
        @Volatile
        private var instance: IsolationManager? = null
        
        fun getInstance(context: Context): IsolationManager {
            return instance ?: synchronized(this) {
                instance ?: IsolationManager(context.applicationContext).also { instance = it }
            }
        }
    }
    
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = com.webtoapp.util.GsonProvider.gson
    
    private var currentConfig: IsolationConfig? = null
    private var currentFingerprint: GeneratedFingerprint? = null
    
    /**
     * 
     */
    fun initialize(config: IsolationConfig) {
        currentConfig = config
        
        if (!config.enabled) {
            AppLogger.w(TAG, "Enable")
            return
        }
        
        AppLogger.w(TAG, ": $config")
        
        // Generate
        currentFingerprint = if (config.fingerprintConfig.regenerateOnLaunch) {
            // Note
            generateNewFingerprint(config.fingerprintConfig.fingerprintId)
        } else {
            // Save，
            loadFingerprint() ?: generateNewFingerprint(config.fingerprintConfig.fingerprintId)
        }
        
        // Save
        saveConfig(config)
    }
    
    /**
     * 
     */
    private fun generateNewFingerprint(seed: String): GeneratedFingerprint {
        val fingerprint = FingerprintGenerator.generateFingerprint(seed)
        saveFingerprint(fingerprint)
        AppLogger.w(TAG, ": UA=${fingerprint.userAgent.take(50)}...")
        return fingerprint
    }
    
    /**
     * Save
     */
    private fun saveFingerprint(fingerprint: GeneratedFingerprint) {
        prefs.edit().putString(KEY_FINGERPRINT, gson.toJson(fingerprint)).apply()
    }
    
    /**
     * 
     */
    private fun loadFingerprint(): GeneratedFingerprint? {
        val json = prefs.getString(KEY_FINGERPRINT, null) ?: return null
        return try {
            gson.fromJson(json, GeneratedFingerprint::class.java)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            null
        }
    }
    
    /**
     * Save
     */
    private fun saveConfig(config: IsolationConfig) {
        prefs.edit().putString(KEY_CONFIG, gson.toJson(config)).apply()
    }
    
    /**
     * 
     */
    fun loadConfig(): IsolationConfig? {
        val json = prefs.getString(KEY_CONFIG, null) ?: return null
        return try {
            gson.fromJson(json, IsolationConfig::class.java).also {
                currentConfig = it
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            null
        }
    }
    
    /**
     * Current
     */
    fun getConfig(): IsolationConfig? = currentConfig
    
    /**
     * Current
     */
    fun getFingerprint(): GeneratedFingerprint? = currentFingerprint
    
    /**
     *  User-Agent
     */
    fun getUserAgent(): String? {
        val config = currentConfig ?: return null
        if (!config.enabled) return null
        
        return config.fingerprintConfig.customUserAgent 
            ?: currentFingerprint?.userAgent
    }
    
    /**
     *  HTTP Headers
     */
    fun getCustomHeaders(): Map<String, String> {
        val config = currentConfig ?: return emptyMap()
        if (!config.enabled || !config.headerConfig.enabled) return emptyMap()
        
        val headers = mutableMapOf<String, String>()
        
        //  Headers
        config.headerConfig.customHeaders.forEach { (key, value) ->
            headers[key] = value
        }
        
        // Accept-Language
        config.headerConfig.acceptLanguage?.let {
            headers["Accept-Language"] = it
        } ?: currentFingerprint?.language?.let {
            headers["Accept-Language"] = it
        }
        
        // DNT
        if (config.headerConfig.dnt) {
            headers["DNT"] = "1"
        }
        
        // IP Disguise Headers
        if (config.ipSpoofConfig.enabled) {
            val fakeIp = config.ipSpoofConfig.customIp 
                ?: FingerprintGenerator.generateRandomIp(
                    config.ipSpoofConfig.randomIpRange,
                    config.ipSpoofConfig.searchKeyword
                )
            
            if (config.ipSpoofConfig.xForwardedFor) {
                headers["X-Forwarded-For"] = fakeIp
            }
            if (config.ipSpoofConfig.xRealIp) {
                headers["X-Real-IP"] = fakeIp
            }
            if (config.ipSpoofConfig.clientIp) {
                headers["Client-IP"] = fakeIp
            }
        }
        
        return headers
    }
    
    /**
     * 
     */
    fun generateIsolationScript(): String {
        val config = currentConfig ?: return ""
        val fingerprint = currentFingerprint ?: return ""
        
        if (!config.enabled) return ""
        
        return IsolationScriptInjector.generateIsolationScript(config, fingerprint)
    }
    
    /**
     * App WebView
     */
    fun applyToWebView(webView: WebView) {
        val config = currentConfig ?: return
        if (!config.enabled) return
        
        // Set User-Agent
        getUserAgent()?.let { ua ->
            webView.settings.userAgentString = ua
            AppLogger.w(TAG, "Settings User-Agent: ${ua.take(50)}...")
        }
        
        // Inject
        val script = generateIsolationScript()
        if (script.isNotEmpty()) {
            webView.evaluateJavascript(script) { result ->
                AppLogger.w(TAG, ": $result")
            }
        }
    }
    
    /**
     * 
     */
    fun injectOnPageStart(webView: WebView) {
        val script = generateIsolationScript()
        if (script.isNotEmpty()) {
            webView.evaluateJavascript(script, null)
        }
    }
    
    /**
     * 
     */
    fun clearData() {
        prefs.edit().clear().apply()
        currentConfig = null
        currentFingerprint = null
        AppLogger.w(TAG, "")
    }
    
    /**
     * 
     */
    fun regenerateFingerprint() {
        currentConfig ?: return
        currentFingerprint = generateNewFingerprint(java.util.UUID.randomUUID().toString())
        AppLogger.w(TAG, "")
    }
}

