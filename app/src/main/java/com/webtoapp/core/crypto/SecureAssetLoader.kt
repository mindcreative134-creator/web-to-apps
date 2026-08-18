package com.webtoapp.core.crypto

import android.annotation.SuppressLint
import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.shell.ShellConfig
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * 
 * 
 */
@SuppressLint("StaticFieldLeak")
class SecureAssetLoader(private val context: Context) {
    
    companion object {
        private const val TAG = "SecureAssetLoader"
        
        @Volatile
        private var instance: SecureAssetLoader? = null
        
        fun getInstance(context: Context): SecureAssetLoader {
            return instance ?: synchronized(this) {
                instance ?: SecureAssetLoader(context.applicationContext).also { instance = it }
            }
        }
    }
    
    private val decryptor = AssetDecryptor(context)
    private val integrityChecker = IntegrityChecker(context)
    private val gson = com.webtoapp.util.GsonProvider.gson
    
    // Cache
    private val cache = ConcurrentHashMap<String, ByteArray>()
    
    // YesEnable
    var integrityCheckEnabled = true
    
    /**
     * 
     */
    fun loadConfig(): ShellConfig? {
        return try {
            // Execute
            if (integrityCheckEnabled && !integrityChecker.quickCheck()) {
                AppLogger.w(TAG, "Failed，")
                return null
            }
            
            val configJson = loadAssetAsString(CryptoConstants.CONFIG_FILE)
            gson.fromJson(configJson, ShellConfig::class.java)
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            null
        }
    }
    
    /**
     *  HTML 
     */
    fun loadHtml(htmlPath: String): String {
        val fullPath = if (htmlPath.startsWith("html/")) htmlPath else "html/$htmlPath"
        return loadAssetAsString(fullPath)
    }
    
    /**
     * 
     */
    fun loadAsset(assetPath: String): ByteArray {
        // Check
        cache[assetPath]?.let { return it }
        
        val data = decryptor.loadAsset(assetPath)
        
        // Cache
        if (data.size < 1024 * 1024) { // < 1MB
            cache[assetPath] = data
        }
        
        return data
    }
    
    /**
     * 
     */
    fun loadAssetAsString(assetPath: String): String {
        return String(loadAsset(assetPath), Charsets.UTF_8)
    }
    
    /**
     * 
     */
    fun openAsset(assetPath: String): InputStream {
        return loadAsset(assetPath).inputStream()
    }
    
    /**
     * 
     */
    fun assetExists(assetPath: String): Boolean {
        return decryptor.assetExists(assetPath)
    }
    
    /**
     * 
     */
    fun isEncrypted(assetPath: String): Boolean {
        return decryptor.isEncrypted(assetPath)
    }
    
    /**
     * 
     */
    fun checkIntegrity(): IntegrityResult {
        return integrityChecker.check()
    }
    
    /**
     * Clear Cache
     */
    fun clearCache() {
        cache.clear()
        decryptor.clearCache()
    }
    
    /**
     * 
     */
    fun preload(assetPaths: List<String>) {
        assetPaths.forEach { path ->
            try {
                loadAsset(path)
            } catch (e: Exception) {
                AppLogger.w(TAG, "Failed: $path", e)
            }
        }
    }
}

/**
 * 
 *  ShellModeManager 
 */
class SecureConfigLoader(private val context: Context) {
    
    companion object {
        private const val TAG = "SecureConfigLoader"
    }
    
    private val secureLoader = SecureAssetLoader.getInstance(context)
    @Volatile
    private var cachedConfig: ShellConfig? = null
    @Volatile
    private var configLoaded = false
    
    /**
     *  Shell 
     */
    fun isShellMode(): Boolean {
        return loadConfig() != null
    }
    
    /**
     * 
     */
    fun getConfig(): ShellConfig? {
        return loadConfig()
    }
    
    /**
     * 
     */
    private fun loadConfig(): ShellConfig? {
        if (configLoaded) return cachedConfig
        
        synchronized(this) {
            if (configLoaded) return cachedConfig
            
            configLoaded = true
            cachedConfig = try {
            secureLoader.loadConfig()?.also { config ->
                // Verify
                val normalizedAppType = config.appType.trim().uppercase()
                val isValid = when {
                    normalizedAppType == "HTML" || normalizedAppType == "FRONTEND" -> {
                        // Verify entryFile （ .html ）
                        val entryFile = config.htmlConfig.entryFile
                        entryFile.isNotBlank() && entryFile.substringBeforeLast(".").isNotBlank()
                    }
                    normalizedAppType == "IMAGE" || normalizedAppType == "VIDEO" -> true
                    normalizedAppType == "GALLERY" -> true
                    normalizedAppType == "WORDPRESS" -> true
                    normalizedAppType == "NODEJS_APP" -> true
                    normalizedAppType == "PHP_APP" -> true
                    normalizedAppType == "PYTHON_APP" -> true
                    normalizedAppType == "GO_APP" -> true
                    else -> !config.targetUrl.isNullOrBlank()
                }
                
                if (!isValid) {
                    AppLogger.w(TAG, "None")
                    return null
                }
                
                AppLogger.d(TAG, "Success: appType=${config.appType}")
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            null
        }
        
            return cachedConfig
        }
    }
    
    /**
     * 
     */
    fun reload() {
        synchronized(this) {
            configLoaded = false
            cachedConfig = null
            secureLoader.clearCache()
        }
    }
}


