package com.webtoapp.core.crypto

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.google.gson.annotations.SerializedName
import java.io.InputStream
import javax.crypto.SecretKey

/**
 * 
 * 
 */
class AssetDecryptor(private val context: Context) {
    
    companion object {
        private const val TAG = "AssetDecryptor"
        private const val ENCRYPTION_META_FILE = "encryption_meta.json"
    }
    
    private val gson = com.webtoapp.util.GsonProvider.gson
    private val keyManager = KeyManager.getInstance(context)
    @Volatile
    private var cachedKey: SecretKey? = null
    @Volatile
    private var cachedMetadata: EncryptionMetadataRuntime? = null
    
    /**
     * 
     *  encryption_meta.json 
     */
    private fun getKey(): SecretKey {
        cachedKey?.let { return it }
        
        synchronized(this) {
            cachedKey?.let { return it }
            
            val key = try {
                // Note
                val metadata = loadEncryptionMetadata()
                if (metadata != null && metadata.signatureHash.isNotBlank()) {
                    AppLogger.d(TAG, "")
                    val signatureHash = metadata.signatureHash.hexToByteArray()
                    if (signatureHash.isNotEmpty()) {
                        keyManager.generateKeyForPackage(metadata.packageName, signatureHash)
                    } else {
                        AppLogger.w(TAG, "Failed，CurrentApp")
                        keyManager.getAppKey()
                    }
                } else {
                    AppLogger.d(TAG, "，CurrentApp")
                    keyManager.getAppKey()
                }
            } catch (e: Exception) {
                AppLogger.e(TAG, "Failed，CurrentApp", e)
                keyManager.getAppKey()
            }
            
            cachedKey = key
            return key
        }
    }
    
    /**
     * （）
     */
    private fun loadEncryptionMetadata(): EncryptionMetadataRuntime? {
        cachedMetadata?.let { return it }
        
        return try {
            val metaJson = context.assets.open(ENCRYPTION_META_FILE).use { 
                it.bufferedReader().readText() 
            }
            val metadata = gson.fromJson(metaJson, EncryptionMetadataRuntime::class.java)
            cachedMetadata = metadata
            AppLogger.d(TAG, "Success")
            metadata
        } catch (e: Exception) {
            AppLogger.d(TAG, "None: ${e.message}")
            null
        }
    }
    
    /**
     * 
     */
    private fun String.hexToByteArray(): ByteArray {
        if (length % 2 != 0) {
            AppLogger.w(TAG, ": $length")
            return ByteArray(0)
        }
        return try {
            chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            ByteArray(0)
        }
    }
    
    /**
     * 
     * 
     * @param encryptedData 
     * @return 
     */
    fun decrypt(encryptedData: ByteArray): ByteArray {
        return try {
            // Parse
            val (assetPath, encrypted) = parseEncryptedAsset(encryptedData)
            
            AppLogger.d(TAG, ": $assetPath")
            
            // Decryption
            val decrypted = AesCryptoEngine.decryptWithKey(
                encryptedPackage = encrypted,
                secretKey = getKey(),
                associatedData = assetPath.toByteArray(Charsets.UTF_8)
            )
            
            AppLogger.d(TAG, ": $assetPath")
            decrypted
            
        } catch (e: CryptoException) {
            throw e
        } catch (e: Exception) {
            AppLogger.e(TAG, "Decryption failed", e)
            throw CryptoException("Failed: ${e.message}", e)
        }
    }
    
    /**
     * 
     */
    fun decryptToString(encryptedData: ByteArray): String {
        return String(decrypt(encryptedData), Charsets.UTF_8)
    }
    
    /**
     *  assets 
     * 
     * @param assetPath （ .enc ）
     * @return ，Back
     */
    fun loadAsset(assetPath: String): ByteArray {
        // Version
        val encryptedPath = assetPath + CryptoConstants.ENCRYPTED_EXTENSION
        
        // Version
        val hasEncrypted = try {
            context.assets.open(encryptedPath).close()
            true
        } catch (e: Exception) {
            false
        }
        
        if (hasEncrypted) {
            try {
                val encryptedData = context.assets.open(encryptedPath).use { it.readBytes() }
                AppLogger.d(TAG, ": $encryptedPath")
                return try {
                    decrypt(encryptedData)
                } catch (e: Exception) {
                    AppLogger.e(TAG, "Failed，: $assetPath", e)
                    // Failed，（：Build）
                    try {
                        loadOriginalAsset(assetPath)
                    } catch (e2: Exception) {
                        AppLogger.e(TAG, ": $assetPath", e2)
                        // ，Failed
                        throw CryptoException("FailedNone: $assetPath (: ${e.message})", e)
                    }
                }
            } catch (e: CryptoException) {
                throw e
            } catch (e: Exception) {
                AppLogger.e(TAG, "Failed: $encryptedPath", e)
                // ，
            }
        }
        
        // VersionFailed，Version
        AppLogger.d(TAG, ": $assetPath")
        return loadOriginalAsset(assetPath)
    }
    
    /**
     * （）
     */
    private fun loadOriginalAsset(assetPath: String): ByteArray {
        return try {
            context.assets.open(assetPath).use { it.readBytes() }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Resource not found: $assetPath", e)
            throw CryptoException("Resource not found: $assetPath", e)
        }
    }
    
    /**
     *  assets 
     */
    fun loadAssetAsString(assetPath: String): String {
        return String(loadAsset(assetPath), Charsets.UTF_8)
    }
    
    /**
     * （）
     * ：，
     */
    fun openAsset(assetPath: String): InputStream {
        val data = loadAsset(assetPath)
        return data.inputStream()
    }
    
    /**
     * Check if resource exists (encrypted or not)
     */
    fun assetExists(assetPath: String): Boolean {
        return try {
            context.assets.open(assetPath + CryptoConstants.ENCRYPTED_EXTENSION).close()
            true
        } catch (e: Exception) {
            try {
                context.assets.open(assetPath).close()
                true
            } catch (e2: Exception) {
                false
            }
        }
    }
    
    /**
     * 
     */
    fun isEncrypted(assetPath: String): Boolean {
        return try {
            context.assets.open(assetPath + CryptoConstants.ENCRYPTED_EXTENSION).close()
            true
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * 
     * ：[4 bytes: path length][path bytes][encrypted data]
     */
    private fun parseEncryptedAsset(data: ByteArray): Pair<String, ByteArray> {
        if (data.size < 4) {
            throw CryptoException("")
        }
        
        // （）
        val pathLength = ((data[0].toInt() and 0xFF) shl 24) or
                ((data[1].toInt() and 0xFF) shl 16) or
                ((data[2].toInt() and 0xFF) shl 8) or
                (data[3].toInt() and 0xFF)
        
        if (pathLength < 0 || pathLength > 1024) {
            throw CryptoException("None: $pathLength")
        }
        
        if (data.size < 4 + pathLength) {
            throw CryptoException("")
        }
        
        // Note
        val pathBytes = data.copyOfRange(4, 4 + pathLength)
        val assetPath = String(pathBytes, Charsets.UTF_8)
        
        // Note
        val encryptedData = data.copyOfRange(4 + pathLength, data.size)
        
        return assetPath to encryptedData
    }
    
    /**
     * Clear Cache
     */
    fun clearCache() {
        cachedKey = null
        cachedMetadata = null
        keyManager.clearCache()
    }
}

/**
 * （ encryption_meta.json ）
 */
data class EncryptionMetadataRuntime(
    @SerializedName("version")
    val version: Int = 1,
    
    @SerializedName("encryptConfig")
    val encryptConfig: Boolean = true,
    
    @SerializedName("encryptHtml")
    val encryptHtml: Boolean = true,
    
    @SerializedName("encryptMedia")
    val encryptMedia: Boolean = false,
    
    @SerializedName("encryptSplash")
    val encryptSplash: Boolean = false,
    
    @SerializedName("encryptBgm")
    val encryptBgm: Boolean = false,
    
    @SerializedName("packageName")
    val packageName: String = "",
    
    @SerializedName("signatureHash")
    val signatureHash: String = ""
)


