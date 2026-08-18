package com.webtoapp.core.crypto

import android.content.Context
import com.webtoapp.core.logging.AppLogger

/**
 * Native  JNI 
 *  Native /
 */
object NativeCrypto {
    
    private const val TAG = "NativeCrypto"
    
    // Native 
    @Volatile
    private var isLoaded = false
    
    // Native 
    @Volatile
    private var isAvailable = false
    
    /**
     *  Native 
     * Failed， Java 
     */
    fun load(): Boolean {
        if (isLoaded) return isAvailable
        
        synchronized(this) {
            if (isLoaded) return isAvailable
            
            isAvailable = try {
                System.loadLibrary("crypto_engine")
                AppLogger.i(TAG, "Native crypto library loaded successfully")
                true
            } catch (e: UnsatisfiedLinkError) {
                //  native 
                // ， Java 
                AppLogger.w(TAG, "Native crypto library not available: ${e.message}")
                AppLogger.w(TAG, "This is normal on emulators or some devices, using Java fallback")
                false
            } catch (e: SecurityException) {
                AppLogger.w(TAG, "Security exception loading native library: ${e.message}")
                false
            } catch (e: Exception) {
                AppLogger.e(TAG, "Unexpected error loading native crypto library", e)
                false
            } catch (e: Error) {
                //  Error（ NoClassDefFoundError, ExceptionInInitializerError ）
                AppLogger.e(TAG, "Critical error loading native crypto library: ${e.message}")
                false
            }
            
            isLoaded = true
        }
        
        return isAvailable
    }
    
    /**
     *  Native 
     */
    fun isNativeAvailable(): Boolean {
        load()
        return isAvailable
    }
    
    /**
     * 
     */
    fun initialize(context: Context): Boolean {
        if (!load()) {
            AppLogger.w(TAG, "Native library not available, using Java fallback")
            return false
        }
        
        return try {
            init(context)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to initialize native crypto", e)
            false
        }
    }
    
    /**
     * 
     * 
     * @param encrypted 
     * @param context 
     * @return ，FailedBack null
     */
    fun decryptData(encrypted: ByteArray, context: Context): ByteArray? {
        if (!isAvailable) {
            AppLogger.w(TAG, "Native library not available")
            return null
        }
        
        return try {
            val keyManager = KeyManager.getInstance(context)
            val packageName = context.packageName
            val signature = keyManager.getAppSignature()
            
            decrypt(encrypted, packageName, signature)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Native decryption failed", e)
            null
        }
    }
    
    /**
     * 
     */
    fun checkIntegrity(context: Context): Boolean {
        if (!isAvailable) {
            AppLogger.w(TAG, "Native library not available, skipping integrity check")
            return true  //  Native ，
        }
        
        return try {
            verifyIntegrity(context)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Integrity check failed", e)
            false
        }
    }
    
    /**
     * 
     */
    fun getSignatureHashString(context: Context): String? {
        if (!isAvailable) {
            return null
        }
        
        return try {
            getSignatureHash(context)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to get signature hash", e)
            null
        }
    }
    
    /**
     * Clear Cache
     */
    fun clear() {
        if (isAvailable) {
            try {
                clearCache()
            } catch (e: Exception) {
                AppLogger.e(TAG, "Failed to clear cache", e)
            }
        }
    }
    
    // ==================== Native  ====================
    
    /**
     * 
     */
    private external fun init(context: Context): Boolean
    
    /**
     * 
     */
    private external fun decrypt(
        encrypted: ByteArray,
        packageName: String,
        signature: ByteArray
    ): ByteArray?
    
    /**
     * 
     */
    private external fun verifyIntegrity(context: Context): Boolean
    
    /**
     * Clear Cache
     */
    private external fun clearCache()
    
    /**
     * 
     */
    private external fun getSignatureHash(context: Context): String
}

/**
 * 
 * ：
 * 1.  Native ( AES,  PBKDF2) — 
 * 2.  Native () — 
 * 3. Java  — 
 */
class HybridDecryptor(private val context: Context) {
    
    private val javaDecryptor = AssetDecryptor(context)
    private val nativeAvailable: Boolean
    private val optimizedAvailable: Boolean
    
    init {
        //  Native 
        optimizedAvailable = try {
            NativeCryptoOptimized.isAvailable().also { available ->
                if (available) {
                    AppLogger.i("HybridDecryptor", "Using optimized native crypto" +
                        " (HW AES: ${NativeCryptoOptimized.hasHardwareAes()})")
                }
            }
        } catch (e: Exception) {
            AppLogger.w("HybridDecryptor", "Optimized crypto check failed: ${e.message}")
            false
        } catch (e: Error) {
            false
        }
        
        //  Native 
        nativeAvailable = try {
            NativeCrypto.isNativeAvailable().also { available ->
                if (available) {
                    NativeCrypto.initialize(context)
                }
            }
        } catch (e: Exception) {
            AppLogger.w("HybridDecryptor", "Failed to check native availability: ${e.message}")
            false
        } catch (e: Error) {
            AppLogger.e("HybridDecryptor", "Critical error checking native availability: ${e.message}")
            false
        }
    }
    
    /**
     *  ()
     */
    fun decrypt(encrypted: ByteArray): ByteArray {
        //  1:  Native 
        if (optimizedAvailable) {
            try {
                val result = decryptWithOptimized(encrypted)
                if (result != null) return result
                AppLogger.w("HybridDecryptor", "Optimized native returned null, trying legacy")
            } catch (e: Exception) {
                AppLogger.w("HybridDecryptor", "Optimized native failed: ${e.message}")
            } catch (e: Error) {
                AppLogger.e("HybridDecryptor", "Optimized native error: ${e.message}")
            }
        }
        
        //  2:  Native 
        if (nativeAvailable) {
            try {
                val result = NativeCrypto.decryptData(encrypted, context)
                if (result != null) {
                    return result
                }
                AppLogger.w("HybridDecryptor", "Native decryption returned null, falling back to Java")
            } catch (e: Exception) {
                AppLogger.w("HybridDecryptor", "Native decryption failed: ${e.message}, falling back to Java")
            } catch (e: Error) {
                AppLogger.e("HybridDecryptor", "Critical error in native decryption: ${e.message}, falling back to Java")
            }
        }
        
        //  3: Java 
        return javaDecryptor.decrypt(encrypted)
    }
    
    /**
     * 
     * : [4 bytes: path_len][path][IV(12)][ciphertext+tag(16)]
     */
    private fun decryptWithOptimized(encrypted: ByteArray): ByteArray? {
        if (encrypted.size < 4) return null
        
        // Note
        val pathLen = ((encrypted[0].toInt() and 0xFF) shl 24) or
                      ((encrypted[1].toInt() and 0xFF) shl 16) or
                      ((encrypted[2].toInt() and 0xFF) shl 8) or
                       (encrypted[3].toInt() and 0xFF)
        
        if (pathLen < 0 || pathLen > 1024) return null
        if (encrypted.size < 4 + pathLen + 12 + 16) return null
        
        val aad = encrypted.copyOfRange(4, 4 + pathLen) // path  AAD
        val encPart = encrypted.copyOfRange(4 + pathLen, encrypted.size) // IV + ciphertext + tag
        
        // Note
        val keyManager = KeyManager.getInstance(context)
        val key = keyManager.getAppKey()
        val keyBytes = key.encoded
        
        return NativeCryptoOptimized.decryptWithKey(encPart, keyBytes, aad)
    }
    
    /**
     * 
     */
    fun loadAsset(assetPath: String): ByteArray {
        return javaDecryptor.loadAsset(assetPath)
    }
    
    /**
     * 
     */
    fun verifyIntegrity(): Boolean {
        return try {
            if (nativeAvailable) {
                NativeCrypto.checkIntegrity(context)
            } else {
                // Java 
                IntegrityChecker(context).quickCheck()
            }
        } catch (e: Exception) {
            AppLogger.w("HybridDecryptor", "Integrity check failed: ${e.message}")
            false  // SECURITY: default to fail-closed on integrity check exceptions
        }
    }
}

