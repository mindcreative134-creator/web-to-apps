package com.webtoapp.core.crypto

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.webtoapp.core.logging.AppLogger
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.SecretKey

/**
 * 
 * 、
 */
class KeyManager(private val context: Context) {
    
    companion object {
        private const val TAG = "KeyManager"
        
        @Volatile
        private var INSTANCE: KeyManager? = null
        
        /**
         * （）
         *  KeyManager，， PBKDF2 
         */
        fun getInstance(context: Context): KeyManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: KeyManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    init {
        synchronized(Companion) {
            if (INSTANCE == null) {
                INSTANCE = this
            }
        }
    }
    
    // Cache（）
    @Volatile
    private var cachedKey: SecretKey? = null
    
    @Volatile
    private var cachedIterations: Int = CryptoConstants.PBKDF2_ITERATIONS
    
    // ，
    private val keysByIterations = ConcurrentHashMap<Int, SecretKey>()
    
    /**
     * CurrentApp
     * Package Name， APK 
     */
    fun getAppKey(): SecretKey {
        cachedKey?.let { return it }
        
        synchronized(this) {
            cachedKey?.let { return it }
            
            val packageName = context.packageName
            val signature = getAppSignature()
            
            AppLogger.d(TAG, "App: package=$packageName")
            
            val key = AesCryptoEngine.deriveKeyFromPackage(packageName, signature)
            cachedKey = key
            return key
        }
    }
    
    /**
     * CurrentApp（）
     */
    fun getAppKey(iterations: Int): SecretKey {
        // Note
        keysByIterations[iterations]?.let { return it }
        
        synchronized(this) {
            keysByIterations[iterations]?.let { return it }
            
            val packageName = context.packageName
            val signature = getAppSignature()
            
            AppLogger.d(TAG, "App: package=$packageName, iterations=$iterations")
            
            val key = AesCryptoEngine.deriveKeyFromPackage(packageName, signature, iterations)
            keysByIterations[iterations] = key
            // Default
            cachedKey = key
            cachedIterations = iterations
            return key
        }
    }
    
    /**
     * Package Name（Build）
     */
    fun generateKeyForPackage(packageName: String, signatureHash: ByteArray): SecretKey {
        AppLogger.d(TAG, "Package Name: $packageName")
        return AesCryptoEngine.deriveKeyFromPackage(packageName, signatureHash)
    }
    
    /**
     * Package Name（）
     */
    fun generateKeyForPackage(
        packageName: String, 
        signatureHash: ByteArray,
        encryptionLevel: EncryptionLevel
    ): SecretKey {
        AppLogger.d(TAG, "Package Name: $packageName, level=${encryptionLevel.name}")
        return AesCryptoEngine.deriveKeyFromPackage(
            packageName, 
            signatureHash, 
            encryptionLevel.iterations
        )
    }
    
    /**
     *  HKDF 
     */
    fun deriveKeyWithHKDF(
        packageName: String,
        signatureHash: ByteArray,
        additionalEntropy: ByteArray? = null
    ): EnhancedCrypto.SecureKeyContainer {
        return EnhancedCrypto.deriveAppKey(packageName, signatureHash, additionalEntropy)
    }
    
    /**
     * Get app
     */
    @Suppress("DEPRECATION")
    fun getAppSignature(): ByteArray {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }
            
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                packageInfo.signatures
            }
            
            if (signatures.isNullOrEmpty()) {
                AppLogger.w(TAG, "NoneApp，Default")
                return getDefaultSignature()
            }
            
            //  SHA-256 
            val signature = signatures[0]
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "AppFailed", e)
            getDefaultSignature()
        }
    }
    
    /**
     * Build
     * Build APK 
     */
    fun getSignatureHashForBuild(): ByteArray {
        return getAppSignature()
    }
    
    /**
     * CurrentApp
     */
    fun verifySignature(expectedHash: ByteArray): Boolean {
        val currentHash = getAppSignature()
        return MessageDigest.isEqual(currentHash, expectedHash)
    }
    
    /**
     * Clear Cache
     */
    fun clearCache() {
        cachedKey = null
        cachedIterations = CryptoConstants.PBKDF2_ITERATIONS
        keysByIterations.clear()
    }
    
    /**
     * Default（Failed）
     */
    private fun getDefaultSignature(): ByteArray {
        // SECURITY WARNING: ，
        // Package Name/。
        AppLogger.e(TAG, "SECURITY: NoneApp，。！")
        // Package Name
        val packageHash = context.packageName.toByteArray().sha256()
        // Note
        val deviceInfo = "${Build.MANUFACTURER}:${Build.MODEL}:${Build.FINGERPRINT}"
        val deviceHash = deviceInfo.toByteArray().sha256()
        
        // Note
        return (packageHash + deviceHash).sha256()
    }
}

/**
 * 
 * Build
 */
data class KeyDerivationParams(
    val packageName: String,
    val signatureHash: ByteArray,
    val salt: ByteArray = CryptoConstants.KEY_DERIVATION_SALT,
    val iterations: Int = CryptoConstants.PBKDF2_ITERATIONS,
    val encryptionLevel: EncryptionLevel = EncryptionLevel.STANDARD
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as KeyDerivationParams
        return packageName == other.packageName &&
                signatureHash.contentEquals(other.signatureHash) &&
                salt.contentEquals(other.salt) &&
                iterations == other.iterations &&
                encryptionLevel == other.encryptionLevel
    }
    
    override fun hashCode(): Int {
        var result = packageName.hashCode()
        result = 31 * result + signatureHash.contentHashCode()
        result = 31 * result + salt.contentHashCode()
        result = 31 * result + iterations
        result = 31 * result + encryptionLevel.hashCode()
        return result
    }
}


