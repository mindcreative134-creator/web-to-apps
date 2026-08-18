package com.webtoapp.core.crypto

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import java.security.SecureRandom

/**
 *  Native  JNI 
 *
 *  NativeCrypto ：
 *
 * 1. ** AES S-Box** — 
 * 2. ** PBKDF2-HMAC-SHA256** — Error
 * 3. **HKDF (RFC 5869)** — 
 * 4. **4  AES-GCM-CTR** — 
 * 5. **** —  encrypt  decrypt
 * 6. **ARMv8  AES ** —  CPU 
 *
 * ：
 * - 
 * -  native ， Java  AesCryptoEngine
 * -  PBKDF2， Java 
 */
object NativeCryptoOptimized {

    private const val TAG = "NativeCryptoOpt"

    @Volatile
    private var isLoaded = false

    @Volatile
    private var isAvailable = false

    @Volatile
    private var hasHwAes = false

    private val secureRandom = SecureRandom()

    init {
        try {
            System.loadLibrary("crypto_optimized")
            isAvailable = true
            isLoaded = true
            
            nativeInit()
            hasHwAes = nativeHasHwAes()
            
            AppLogger.i(TAG, "Optimized crypto engine loaded (HW AES: $hasHwAes)")
        } catch (e: UnsatisfiedLinkError) {
            AppLogger.w(TAG, "Optimized crypto engine not available: ${e.message}")
            isLoaded = true
            isAvailable = false
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to initialize optimized crypto engine", e)
            isLoaded = true
            isAvailable = false
        }
    }

    /**
     * 
     */
    fun isAvailable(): Boolean = isAvailable

    /**
     *  AES 
     */
    fun hasHardwareAes(): Boolean = hasHwAes

    // ==================== AES-256-GCM  ====================

    /**
     * AES-256-GCM 
     *
     * @param plaintext 
     * @param key       32 
     * @param aad        ()
     * @return IV(12) +  + Tag(16)，FailedBack null
     */
    fun encrypt(plaintext: ByteArray, key: ByteArray, aad: ByteArray? = null): ByteArray? {
        if (!isAvailable) return null
        if (key.size != 32) {
            AppLogger.e(TAG, "Invalid key size: ${key.size}, expected 32")
            return null
        }

        return try {
            val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
            val encrypted = nativeEncrypt(plaintext, key, iv, aad)
            if (encrypted != null) {
                // Back: IV(12) + encrypted(+tag)
                iv + encrypted
            } else {
                null
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Native encryption failed", e)
            null
        }
    }

    /**
     * AES-256-GCM 
     *
     * @param data IV(12) +  + Tag(16)
     * @param key  32 
     * @param aad   ()
     * @return ，FailedBack null
     */
    fun decrypt(data: ByteArray, key: ByteArray, aad: ByteArray? = null): ByteArray? {
        if (!isAvailable) return null
        if (key.size != 32) return null
        if (data.size < 12 + 16) return null // IV + tag 

        return try {
            val iv = data.copyOfRange(0, 12)
            val ciphertext = data.copyOfRange(12, data.size)
            nativeDecrypt(ciphertext, key, iv, aad)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Native decryption failed", e)
            null
        }
    }

    // ====================  ====================

    /**
     * PBKDF2-HMAC-SHA256  (RFC 2898 )
     *
     *  C++ ：
     * -  HMAC-SHA256  PRF
     * -  RFC 2898
     * -  Java  SecretKeyFactory PBKDF2WithHmacSHA256 
     *
     * @param password   Password
     * @param salt       
     * @param iterations 
     * @param keyLength   ()
     * @return 
     */
    fun pbkdf2(password: ByteArray, salt: ByteArray, iterations: Int, keyLength: Int = 32): ByteArray? {
        if (!isAvailable) return null
        return try {
            nativePbkdf2(password, salt, iterations, keyLength)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Native PBKDF2 failed", e)
            null
        }
    }

    /**
     * HKDF  (RFC 5869)
     *
     * @param ikm    
     * @param salt    ()
     * @param info   
     * @param length 
     * @return 
     */
    fun hkdf(ikm: ByteArray, salt: ByteArray? = null, info: ByteArray = ByteArray(0), length: Int = 32): ByteArray? {
        if (!isAvailable) return null
        return try {
            nativeHkdf(ikm, salt, info, length)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Native HKDF failed", e)
            null
        }
    }

    // ====================  ====================

    /**
     * SHA-256 
     */
    fun sha256(data: ByteArray): ByteArray? {
        if (!isAvailable) return null
        return try {
            nativeSha256(data)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Native SHA-256 failed", e)
            null
        }
    }

    /**
     * HMAC-SHA256
     */
    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray? {
        if (!isAvailable) return null
        return try {
            nativeHmacSha256(key, data)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Native HMAC-SHA256 failed", e)
            null
        }
    }

    // ====================  API ====================

    /**
     *  ( AesCryptoEngine.encryptWithKey )
     * : IV(12) + Ciphertext + Tag(16)
     */
    fun encryptWithKey(plainData: ByteArray, keyBytes: ByteArray, associatedData: ByteArray? = null): ByteArray? {
        return encrypt(plainData, keyBytes, associatedData)
    }

    /**
     *  ( AesCryptoEngine.decryptWithKey )
     * : IV(12) + Ciphertext + Tag(16)
     */
    fun decryptWithKey(encryptedPackage: ByteArray, keyBytes: ByteArray, associatedData: ByteArray? = null): ByteArray? {
        return decrypt(encryptedPackage, keyBytes, associatedData)
    }

    /**
     * Package Name ( AesCryptoEngine.deriveKeyFromPackage )
     */
    fun deriveKeyFromPackage(packageName: String, signature: ByteArray, iterations: Int = CryptoConstants.PBKDF2_ITERATIONS): ByteArray? {
        if (!isAvailable) return null

        val sigHash = sha256(signature) ?: return null
        val password = (packageName + ":" + sigHash.toHexString()).toByteArray()

        val baseSalt = CryptoConstants.KEY_DERIVATION_SALT
        val pkgHash = sha256(packageName.toByteArray()) ?: return null
        val salt = baseSalt + pkgHash.copyOf(16)

        return pbkdf2(password, salt, iterations, 32)
    }

    // ==================== Native  ====================

    private external fun nativeInit(): Boolean
    private external fun nativeHasHwAes(): Boolean
    private external fun nativeEncrypt(plaintext: ByteArray, key: ByteArray, iv: ByteArray, aad: ByteArray?): ByteArray?
    private external fun nativeDecrypt(ciphertext: ByteArray, key: ByteArray, iv: ByteArray, aad: ByteArray?): ByteArray?
    private external fun nativePbkdf2(password: ByteArray, salt: ByteArray, iterations: Int, keyLength: Int): ByteArray?
    private external fun nativeHkdf(ikm: ByteArray, salt: ByteArray?, info: ByteArray?, length: Int): ByteArray?
    private external fun nativeSha256(data: ByteArray): ByteArray?
    private external fun nativeHmacSha256(key: ByteArray, data: ByteArray): ByteArray?
}

