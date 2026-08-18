package com.webtoapp.core.crypto

/**
 * 
 */
object CryptoConstants {
    // Encryption（）
    const val ENCRYPTED_HEADER_MAGIC = 0x57544145 // "WTAE" = WebToApp Encrypted
    const val ENCRYPTED_HEADER_VERSION = 2  // Version
    
    // Encryption
    const val AES_KEY_SIZE = 256
    const val AES_GCM_IV_SIZE = 12
    const val AES_GCM_TAG_SIZE = 128
    const val PBKDF2_KEY_LENGTH = 32
    
    // PBKDF2 （）
    const val PBKDF2_ITERATIONS_FAST = 5000
    const val PBKDF2_ITERATIONS_STANDARD = 10000
    const val PBKDF2_ITERATIONS_HIGH = 50000
    const val PBKDF2_ITERATIONS_PARANOID = 100000
    
    // Default（backward compatible）
    const val PBKDF2_ITERATIONS = PBKDF2_ITERATIONS_STANDARD
    
    // Encryption
    const val ENCRYPTED_EXTENSION = ".enc"
    
    // Configure
    const val CONFIG_FILE = "app_config.json"
    const val ENCRYPTED_CONFIG_FILE = "app_config.json.enc"
    const val ENCRYPTION_META_FILE = "encryption_meta.json"
    
    // Encryption
    const val ENCRYPTED_ASSETS_DIR = "encrypted"
    const val ENCRYPTED_HTML_DIR = "encrypted/html"
    const val ENCRYPTED_MEDIA_DIR = "encrypted/media"
    
    // Key（，Package Name SHA-256  APK ）
    // NOTE: This base salt is public; security relies on per-package combination in deriveKeyFromPackage().
    val KEY_DERIVATION_SALT = byteArrayOf(
        0x57, 0x65, 0x62, 0x54, 0x6F, 0x41, 0x70, 0x70,  // "WebToApp"
        0x45, 0x6E, 0x63, 0x72, 0x79, 0x70, 0x74, 0x21   // "Encrypt!"
    )
    
    // HKDF 
    val HKDF_SALT = "WebToApp:KeyDerivation:v2".toByteArray()
    val HKDF_INFO_ENCRYPTION = "AES-256-GCM:AppEncryption".toByteArray()
    val HKDF_INFO_INTEGRITY = "HMAC-SHA256:Integrity".toByteArray()
    val HKDF_INFO_OBFUSCATION = "XOR:StringObfuscation".toByteArray()
    
    // Security
    const val THREAT_CHECK_INTERVAL_MS = 5000L
    const val MAX_THREAT_LEVEL_ALLOWED = 2  // THREAT_MEDIUM
    
    // Note
    const val INTEGRITY_CHECK_ENABLED = "integrity_check"
    const val ANTI_DEBUG_ENABLED = "anti_debug"
    const val ANTI_TAMPER_ENABLED = "anti_tamper"
    
    // Native  (must match System.loadLibrary call in NativeCrypto.kt)
    const val NATIVE_LIB_NAME = "crypto_engine"
}
