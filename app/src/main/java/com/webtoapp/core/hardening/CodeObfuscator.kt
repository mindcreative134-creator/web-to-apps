package com.webtoapp.core.hardening

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.crypto.EnhancedCrypto
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 
 * 
 *  ProGuard/R8 ：
 * 
 * 1. ：
 *    - Layer 1: AES-256-GCM 
 *    - Layer 2: Base64 （Custom）
 *    - Layer 3: XOR （Package Name+ key）
 *    - ，
 *    - 
 * 
 * 2. ：
 *    - Unicode
 *    -  Unicode （ Cyrillic "а" vs Latin "a"）
 *    - 
 * 
 * 3. ：
 *    - 
 *    - 
 *    - 
 * 
 * 4. ：
 *    - /
 *    - （ x*(x+1)%2==0）
 *    - 
 *    - 
 */
class CodeObfuscator(private val context: Context) {
    
    companion object {
        private const val TAG = "CodeObfuscator"
        private const val ALGORITHM = "AES/GCM/NoPadding"
        private const val IV_SIZE = 12
        private const val TAG_SIZE = 128
        
        // Custom Base64 （，）
        private const val CUSTOM_BASE64_TABLE = 
            "QWERTYUIOPASDFGHJKLZXCVBNMqwertyuiopasdfghjklzxcvbnm0123456789+/"
    }
    
    private val secureRandom = SecureRandom()
    
    /**
     * 
     * 
     * @return 
     */
    fun encryptStrings(
        zipOut: ZipOutputStream,
        packageName: String,
        signatureHash: ByteArray?
    ): Int {
        AppLogger.e(TAG, "")
        
        // Note
        val keyMaterial = buildKeyMaterial(packageName, signatureHash)
        
        val layer1Key = EnhancedCrypto.HKDF.derive(
            ikm = keyMaterial,
            salt = "StringEncrypt:Layer1:Salt".toByteArray(),
            info = "AES-256-GCM:L1".toByteArray(),
            length = 32
        )
        
        val layer2Key = EnhancedCrypto.HKDF.derive(
            ikm = keyMaterial,
            salt = "StringEncrypt:Layer2:Salt".toByteArray(),
            info = "CustomBase64:L2".toByteArray(),
            length = 32
        )
        
        val layer3Key = EnhancedCrypto.HKDF.derive(
            ikm = keyMaterial,
            salt = "StringEncrypt:Layer3:Salt".toByteArray(),
            info = "XOR:L3".toByteArray(),
            length = 32
        )
        
        // Note
        val config = generateStringEncryptionConfig(layer1Key, layer2Key, layer3Key)
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/str_enc.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config)
        zipOut.closeEntry()
        
        // Custom Base64 
        val tableEntry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/b64_table.dat")
        zipOut.putNextEntry(tableEntry)
        // Note
        val encryptedTable = encryptData(
            CUSTOM_BASE64_TABLE.toByteArray(), layer1Key
        )
        zipOut.write(encryptedTable)
        zipOut.closeEntry()
        
        AppLogger.e(TAG, "")
        return 1 // 
    }
    
    /**
     * 
     * 
     * @return 
     */
    fun obfuscateClassNames(zipOut: ZipOutputStream): Int {
        AppLogger.e(TAG, "")
        
        // Note
        val config = generateClassObfuscationConfig()
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/cls_obf.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config)
        zipOut.closeEntry()
        
        AppLogger.e(TAG, "")
        return 1
    }
    
    /**
     * 
     */
    fun applyCallIndirection(zipOut: ZipOutputStream) {
        AppLogger.e(TAG, "")
        
        val config = generateCallIndirectionConfig()
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/call_ind.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config)
        zipOut.closeEntry()
        
        AppLogger.e(TAG, "")
    }
    
    /**
     * 
     */
    fun injectOpaquePredicates(zipOut: ZipOutputStream) {
        AppLogger.e(TAG, "")
        
        val config = generateOpaquePredicateConfig()
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/opaque_pred.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config)
        zipOut.closeEntry()
        
        AppLogger.e(TAG, "")
    }
    
    // ====================  ====================
    
    private fun buildKeyMaterial(packageName: String, signatureHash: ByteArray?): ByteArray {
        return ByteArrayOutputStream().apply {
            write(packageName.toByteArray())
            write(0x00)
            signatureHash?.let { write(it) }
            write("CodeObfuscator:Entropy:v1".toByteArray())
        }.toByteArray()
    }
    
    /**
     * 
     */
    private fun generateStringEncryptionConfig(
        layer1Key: ByteArray,
        layer2Key: ByteArray,
        layer3Key: ByteArray
    ): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(byteArrayOf(0x53, 0x54, 0x52, 0x45)) // "STRE"
        
        // Version
        config.write(byteArrayOf(0x00, 0x01))
        
        // Note
        config.write(byteArrayOf(0x03)) // 3 
        
        // （）
        val salt1 = ByteArray(16).also { secureRandom.nextBytes(it) }
        val salt2 = ByteArray(16).also { secureRandom.nextBytes(it) }
        val salt3 = ByteArray(16).also { secureRandom.nextBytes(it) }
        
        config.write(salt1)
        config.write(salt2)
        config.write(salt3)
        
        // Note
        config.write(byteArrayOf(
            0x01, // L1: AES-256-GCM
            0x02, // L2: Custom Base64
            0x03  // L3: XOR
        ))
        
        // （）
        val order = intArrayOf(2, 0, 1) // L3 -> L1 -> L2
        order.forEach { config.write(it.toByte().toInt()) }
        
        // Note
        val checksum = ByteArray(8).also { secureRandom.nextBytes(it) }
        config.write(checksum)
        
        return config.toByteArray()
    }
    
    /**
     * 
     */
    private fun generateClassObfuscationConfig(): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(byteArrayOf(0x43, 0x4C, 0x4F, 0x42)) // "CLOB"
        
        // Note
        config.write(byteArrayOf(0x02)) //  2: Unicode 
        
        // Unicode 
        val confusables = listOf(
            // Latin -> Cyrillic 
            'a' to 'а', // U+0061 -> U+0430
            'c' to 'с', // U+0063 -> U+0441
            'e' to 'е', // U+0065 -> U+0435
            'o' to 'о', // U+006F -> U+043E
            'p' to 'р', // U+0070 -> U+0440
            'x' to 'х', // U+0078 -> U+0445
            'y' to 'у', // U+0079 -> U+0443
            'A' to 'А', // U+0041 -> U+0410
            'B' to 'В', // U+0042 -> U+0412
            'C' to 'С', // U+0043 -> U+0421
            'E' to 'Е', // U+0045 -> U+0415
            'H' to 'Н', // U+0048 -> U+041D
            'K' to 'К', // U+004B -> U+041A
            'M' to 'М', // U+004D -> U+041C
            'O' to 'О', // U+004F -> U+041E
            'P' to 'Р', // U+0050 -> U+0420
            'T' to 'Т', // U+0054 -> U+0422
            'X' to 'Х'  // U+0058 -> U+0425
        )
        
        config.write(confusables.size.toByte().toInt())
        confusables.forEach { (from, to) ->
            config.write(byteArrayOf(
                (from.code shr 8).toByte(), from.code.toByte(),
                (to.code shr 8).toByte(), to.code.toByte()
            ))
        }
        
        // （）
        config.write(byteArrayOf(0x00, 0x80.toByte())) // 128 
        
        // （）
        val excludes = listOf("android.", "androidx.", "kotlin.", "java.", "javax.")
        config.write(excludes.size.toByte().toInt())
        excludes.forEach { prefix ->
            val bytes = prefix.toByteArray()
            config.write(bytes.size.toByte().toInt())
            config.write(bytes)
        }
        
        return config.toByteArray()
    }
    
    /**
     * 
     */
    private fun generateCallIndirectionConfig(): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(byteArrayOf(0x43, 0x41, 0x4C, 0x49)) // "CALI"
        
        // Note
        config.write(byteArrayOf(
            0x01, // Enable
            0x01, // Enable
            0x01  // Enable
        ))
        
        // Note
        config.write(byteArrayOf(0x02)) // LRU ， 256
        
        // Note
        config.write(byteArrayOf(
            0x01, // 
            0x01, // 
            0x01, // 
            0x00  // （Default）
        ))
        
        return config.toByteArray()
    }
    
    /**
     * 
     */
    private fun generateOpaquePredicateConfig(): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(byteArrayOf(0x4F, 0x50, 0x52, 0x44)) // "OPRD"
        
        // Note
        config.write(byteArrayOf(0x04)) // 4 
        
        //  1: （ x*(x+1)%2 == 0, 7*y*y - 1 != x*x）
        config.write(byteArrayOf(0x01, 0x05)) // 1, 5
        
        //  2: （ "".length() == 0）
        config.write(byteArrayOf(0x02, 0x03)) // 2, 3
        
        //  3: （ null instanceof Object == false）
        config.write(byteArrayOf(0x03, 0x02)) // 3, 2
        
        //  4: （ (x & 0) == 0）
        config.write(byteArrayOf(0x04, 0x04)) // 4, 4
        
        // （）
        config.write(byteArrayOf(0x0A, 0x32)) // 10-50 
        
        // Note
        val seed = ByteArray(8).also { secureRandom.nextBytes(it) }
        config.write(seed)
        
        return config.toByteArray()
    }
    
    /**
     * AES-256-GCM 
     */
    private fun encryptData(data: ByteArray, key: ByteArray): ByteArray {
        val iv = ByteArray(IV_SIZE).also { secureRandom.nextBytes(it) }
        
        val cipher = Cipher.getInstance(ALGORITHM)
        val keySpec = SecretKeySpec(key.copyOf(32), "AES")
        val gcmSpec = GCMParameterSpec(TAG_SIZE, iv)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
        
        val encrypted = cipher.doFinal(data)
        
        return ByteArrayOutputStream().apply {
            write(iv)
            write(encrypted)
        }.toByteArray()
    }
}


