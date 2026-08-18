package com.webtoapp.core.crypto

import com.webtoapp.core.logging.AppLogger
import javax.crypto.SecretKey

/**
 * 
 * Build APK 
 */
class AssetEncryptor(private val secretKey: SecretKey) {
    
    companion object {
        private const val TAG = "AssetEncryptor"
    }
    
    /**
     * 
     * 
     * @param data 
     * @param assetPath （，）
     * @return 
     */
    fun encrypt(data: ByteArray, assetPath: String): ByteArray {
        AppLogger.d(TAG, ": $assetPath")
        
        return try {
            val aad = assetPath.toByteArray(Charsets.UTF_8)
            
            //  Java AesCryptoEngine， (AssetDecryptor.decryptWithKey) 
            // ： NativeCryptoOptimized，：
            // 1. Native  Java AesCryptoEngine.decryptWithKey 
            // 2. BuildApp libcrypto_engine.so Export Shell APK  strip 
            // 3.  (AssetDecryptor)  AesCryptoEngine.decryptWithKey， Native 
            val encrypted = AesCryptoEngine.encryptWithKey(
                plainData = data,
                secretKey = secretKey,
                associatedData = aad
            )
            
            // Note
            val result = buildEncryptedAsset(encrypted, assetPath)
            AppLogger.d(TAG, ": $assetPath (native: ${NativeCryptoOptimized.isAvailable()})")
            result
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed: $assetPath", e)
            throw CryptoException("Failed: $assetPath", e)
        }
    }
    
    /**
     * 
     */
    fun encryptText(text: String, assetPath: String): ByteArray {
        return encrypt(text.toByteArray(Charsets.UTF_8), assetPath)
    }
    
    /**
     *  JSON 
     */
    fun encryptJson(json: String, assetPath: String): ByteArray {
        return encryptText(json, assetPath)
    }
    
    /**
     * 
     */
    fun encryptBatch(assets: Map<String, ByteArray>): Map<String, ByteArray> {
        AppLogger.d(TAG, " ${assets.size} ")
        
        return assets.mapValues { (path, data) ->
            encrypt(data, path)
        }
    }
    
    /**
     * Build
     * ：[4 bytes: path length][path bytes][encrypted data]
     */
    private fun buildEncryptedAsset(encryptedData: ByteArray, assetPath: String): ByteArray {
        val pathBytes = assetPath.toByteArray(Charsets.UTF_8)
        val pathLength = pathBytes.size
        
        return ByteArray(4 + pathLength + encryptedData.size).apply {
            // （）
            this[0] = ((pathLength shr 24) and 0xFF).toByte()
            this[1] = ((pathLength shr 16) and 0xFF).toByte()
            this[2] = ((pathLength shr 8) and 0xFF).toByte()
            this[3] = (pathLength and 0xFF).toByte()
            
            // Note
            System.arraycopy(pathBytes, 0, this, 4, pathLength)
            
            // Note
            System.arraycopy(encryptedData, 0, this, 4 + pathLength, encryptedData.size)
        }
    }
}

/**
 * 
 */
enum class EncryptionLevel(val iterations: Int, val description: String) {
    FAST(5000, "（）"),
    STANDARD(10000, "（）"),
    HIGH(50000, "（）"),
    PARANOID(100000, "（）")
}

/**
 * 
 * 
 */
data class EncryptionConfig(
    val enabled: Boolean = false,
    val encryptConfig: Boolean = true,      // Encryption app_config.json
    val encryptHtml: Boolean = true,        // Encryption HTML/CSS/JS 
    val encryptMedia: Boolean = false,      // Encryption（//）
    val encryptSplash: Boolean = false,     // Encryption
    val encryptBgm: Boolean = false,        // EncryptionBackground Music
    val customPassword: String? = null,     // CustomPassword（，）
    
    // Security
    val enableIntegrityCheck: Boolean = true,    // Enable
    val enableAntiDebug: Boolean = true,         // Enable
    val enableAntiTamper: Boolean = true,        // Enable
    val enableRootDetection: Boolean = false,    // Enable Root 
    val enableEmulatorDetection: Boolean = false,// Enable
    val obfuscateStrings: Boolean = false,       // （）
    val encryptionLevel: EncryptionLevel = EncryptionLevel.STANDARD,  // Encryption
    
    // Note
    val enableRuntimeProtection: Boolean = true, // Enable
    val blockOnThreat: Boolean = false,          // 
    val threatCheckInterval: Long = 5000L        // （）
) {
    companion object {
        /**
         * Default（）
         */
        val DISABLED = EncryptionConfig(enabled = false)
        
        /**
         * （）
         */
        val BASIC = EncryptionConfig(
            enabled = true,
            encryptConfig = true,
            encryptHtml = true,
            encryptMedia = false,
            enableIntegrityCheck = true,
            enableAntiDebug = false,
            enableAntiTamper = false,
            encryptionLevel = EncryptionLevel.STANDARD
        )
        
        /**
         * （）
         */
        val FULL = EncryptionConfig(
            enabled = true,
            encryptConfig = true,
            encryptHtml = true,
            encryptMedia = true,
            encryptSplash = true,
            encryptBgm = true,
            enableIntegrityCheck = true,
            enableAntiDebug = true,
            enableAntiTamper = true,
            encryptionLevel = EncryptionLevel.HIGH
        )
        
        /**
         * 
         */
        val MAXIMUM = EncryptionConfig(
            enabled = true,
            encryptConfig = true,
            encryptHtml = true,
            encryptMedia = true,
            encryptSplash = true,
            encryptBgm = true,
            enableIntegrityCheck = true,
            enableAntiDebug = true,
            enableAntiTamper = true,
            enableRootDetection = true,
            enableEmulatorDetection = false,
            obfuscateStrings = true,
            encryptionLevel = EncryptionLevel.PARANOID,
            enableRuntimeProtection = true,
            blockOnThreat = true
        )
    }
    
    /**
     * 
     */
    fun shouldEncrypt(assetPath: String): Boolean {
        if (!enabled) return false
        
        return when {
            assetPath == CryptoConstants.CONFIG_FILE -> encryptConfig
            assetPath.startsWith("html/") || assetPath.endsWith(".html") || 
            assetPath.endsWith(".css") || assetPath.endsWith(".js") -> encryptHtml
            assetPath.startsWith("splash_media.") -> encryptSplash
            assetPath.startsWith("bgm/") -> encryptBgm
            assetPath.startsWith("media_content.") -> encryptMedia
            isMediaFile(assetPath) -> encryptMedia
            else -> false
        }
    }
    
    private fun isMediaFile(path: String): Boolean {
        val ext = path.substringAfterLast('.', "").lowercase()
        return ext in setOf("png", "jpg", "jpeg", "gif", "webp", "mp4", "mp3", "wav", "ogg")
    }
    
    /**
     *  PBKDF2 
     */
    fun getKeyDerivationIterations(): Int = encryptionLevel.iterations
    
    /**
     * 
     */
    fun hasSecurityProtection(): Boolean {
        return enableIntegrityCheck || enableAntiDebug || enableAntiTamper || 
               enableRootDetection || enableEmulatorDetection || enableRuntimeProtection
    }
}


