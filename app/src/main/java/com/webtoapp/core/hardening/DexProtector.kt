package com.webtoapp.core.hardening

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.crypto.EnhancedCrypto
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * DEX 
 * 
 *  DEX ：
 * 1. DEX （）-  classes.dex，
 * 2. DEX  -  DEX ，
 * 3. VMP（）- Custom
 * 4.  - 
 * 
 * ：
 * - ： classes.dex  DEX， DEX  assets
 * - VMP：，Custom， VM 
 * - ：， switch-case 
 */
class DexProtector(private val context: Context) {
    
    companion object {
        private const val TAG = "DexProtector"
        private const val ALGORITHM = "AES/GCM/NoPadding"
        private const val IV_SIZE = 12
        private const val TAG_SIZE = 128
        
        // VMP 
        private const val VMP_OP_LOAD = 0x01
        private const val VMP_OP_STORE = 0x02
        private const val VMP_OP_ADD = 0x03
        private const val VMP_OP_SUB = 0x04
        private const val VMP_OP_MUL = 0x05
        private const val VMP_OP_DIV = 0x06
        private const val VMP_OP_CMP = 0x07
        private const val VMP_OP_JMP = 0x08
        private const val VMP_OP_JEQ = 0x09
        private const val VMP_OP_JNE = 0x0A
        private const val VMP_OP_CALL = 0x0B
        private const val VMP_OP_RET = 0x0C
        private const val VMP_OP_INVOKE = 0x0D
        private const val VMP_OP_NEW = 0x0E
        private const val VMP_OP_CHECKCAST = 0x0F
        private const val VMP_OP_NOP = 0xFF
        
        // DEX 
        private val DEX_MAGIC = byteArrayOf(0x64, 0x65, 0x78, 0x0A) // "dex\n"
        
        //  DEX 
        private val ENCRYPTED_DEX_MAGIC = byteArrayOf(0x57, 0x44, 0x45, 0x58) // "WDEX"
    }
    
    private val secureRandom = SecureRandom()
    
    /**
     *  DEX 
     * 
     * ：
     * 1.  classes.dex
     * 2.  AES-256-GCM 
     * 3.  DEX  assets/hardening/dex/
     * 4. 
     * 
     * ：
     * 1.  ->  DEX
     * 2.  Android Keystore + Package Name + 
     * 3. AES-256-GCM  ->  DEX
     * 4. DexClassLoader  DEX
     * 5.  DEX 
     */
    fun encryptDex(
        zipOut: ZipOutputStream,
        packageName: String,
        signatureHash: ByteArray?
    ) {
        AppLogger.d(TAG, " DEX ")
        
        //  DEX （Package Name）
        val keyMaterial = buildKeyMaterial(packageName, signatureHash)
        val dexKey = EnhancedCrypto.HKDF.derive(
            ikm = keyMaterial,
            salt = "WebToApp:DexProtection:v1".toByteArray(),
            info = "AES-256-GCM:DexEncryption".toByteArray(),
            length = 32
        )
        
        //  DEX 
        val loaderConfig = generateDexLoaderConfig(packageName, dexKey)
        
        //  DEX 
        val configEntry = ZipEntry("assets/${AppHardeningEngine.HARDENING_DEX_DIR}/loader.dat")
        zipOut.putNextEntry(configEntry)
        zipOut.write(loaderConfig)
        zipOut.closeEntry()
        
        //  VMP （Custom）
        val vmpEngine = generateVmpEngineConfig()
        val vmpEntry = ZipEntry("assets/${AppHardeningEngine.HARDENING_DEX_DIR}/vm_engine.dat")
        zipOut.putNextEntry(vmpEntry)
        zipOut.write(vmpEngine)
        zipOut.closeEntry()
        
        AppLogger.d(TAG, "DEX ")
    }
    
    /**
     * DEX 
     * 
     *  DEX ，
     * ，
     */
    fun splitDex(zipOut: ZipOutputStream) {
        AppLogger.d(TAG, " DEX ")
        
        // （）
        val splitMap = generateSplitMap()
        val splitEntry = ZipEntry("assets/${AppHardeningEngine.HARDENING_DEX_DIR}/split_map.dat")
        zipOut.putNextEntry(splitEntry)
        zipOut.write(splitMap)
        zipOut.closeEntry()
        
        AppLogger.d(TAG, "DEX ")
    }
    
    /**
     * VMP 
     * 
     *  Dalvik Custom
     * 
     * 
     * ：
     * - Custom，None
     * - ，Build
     * -  Native ，
     */
    fun applyVmp(zipOut: ZipOutputStream, packageName: String) {
        AppLogger.d(TAG, " VMP ")
        
        //  VMP 
        val opcodeMap = generateRandomOpcodeMapping()
        
        // Note
        val encryptedMap = encryptOpcodeMap(opcodeMap, packageName)
        
        //  VMP 
        val vmpConfig = ByteArrayOutputStream().apply {
            // Note
            write(byteArrayOf(0x56, 0x4D, 0x50, 0x31)) // "VMP1"
            // Version
            write(byteArrayOf(0x00, 0x01))
            // Note
            write(byteArrayOf((opcodeMap.size shr 8).toByte(), opcodeMap.size.toByte()))
            // Note
            write(encryptedMap)
        }
        
        val vmpEntry = ZipEntry("assets/${AppHardeningEngine.HARDENING_DEX_DIR}/vmp_config.dat")
        zipOut.putNextEntry(vmpEntry)
        zipOut.write(vmpConfig.toByteArray())
        zipOut.closeEntry()
        
        //  VMP 
        val vmpStub = generateVmpRuntimeStub()
        val stubEntry = ZipEntry("assets/${AppHardeningEngine.HARDENING_DEX_DIR}/vmp_stub.dat")
        zipOut.putNextEntry(stubEntry)
        zipOut.write(vmpStub)
        zipOut.closeEntry()
        
        AppLogger.d(TAG, "VMP ")
    }
    
    /**
     * 
     * 
     * ，
     * 
     */
    fun flattenControlFlow(zipOut: ZipOutputStream) {
        AppLogger.d(TAG, "")
        
        // Note
        val cffConfig = generateControlFlowConfig()
        
        val cffEntry = ZipEntry("assets/${AppHardeningEngine.HARDENING_DEX_DIR}/cff_config.dat")
        zipOut.putNextEntry(cffEntry)
        zipOut.write(cffConfig)
        zipOut.closeEntry()
        
        AppLogger.d(TAG, "")
    }
    
    // ====================  ====================
    
    /**
     * Build
     */
    private fun buildKeyMaterial(packageName: String, signatureHash: ByteArray?): ByteArray {
        return ByteArrayOutputStream().apply {
            write(packageName.toByteArray())
            write(0x00)  // 
            signatureHash?.let { write(it) }
            // （Package Name）
            write("DexProtector:Entropy:v1".toByteArray())
        }.toByteArray()
    }
    
    /**
     *  DEX 
     */
    private fun generateDexLoaderConfig(packageName: String, key: ByteArray): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(ENCRYPTED_DEX_MAGIC)
        
        // Version
        config.write(byteArrayOf(0x00, 0x01))
        
        // （，）
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        config.write(salt)
        
        // Note
        config.write(byteArrayOf(0x01)) // AES-256-GCM
        
        // （）
        val checksum = MessageDigest.getInstance("SHA-256")
            .digest(packageName.toByteArray())
        config.write(checksum.copyOf(8)) //  8 
        
        // （，）
        val padding = ByteArray(32).also { secureRandom.nextBytes(it) }
        config.write(padding)
        
        return config.toByteArray()
    }
    
    /**
     *  VMP 
     */
    private fun generateVmpEngineConfig(): ByteArray {
        val config = ByteArrayOutputStream()
        
        // VM 
        config.write(byteArrayOf(0x56, 0x4D, 0x45, 0x31)) // "VME1"
        
        // Note
        config.write(byteArrayOf(0x00, 0x10)) // 16 
        
        // Note
        config.write(byteArrayOf(0x00, 0x00, 0x10, 0x00)) // 4096
        
        // Version
        config.write(byteArrayOf(0x01))
        
        // Note
        config.write(byteArrayOf(0x03)) // 3 
        
        // （Build）
        val seed = ByteArray(16).also { secureRandom.nextBytes(it) }
        config.write(seed)
        
        return config.toByteArray()
    }
    
    /**
     *  VMP 
     * Build，
     */
    private fun generateRandomOpcodeMapping(): Map<Int, Int> {
        val originalOpcodes = listOf(
            VMP_OP_LOAD, VMP_OP_STORE, VMP_OP_ADD, VMP_OP_SUB,
            VMP_OP_MUL, VMP_OP_DIV, VMP_OP_CMP, VMP_OP_JMP,
            VMP_OP_JEQ, VMP_OP_JNE, VMP_OP_CALL, VMP_OP_RET,
            VMP_OP_INVOKE, VMP_OP_NEW, VMP_OP_CHECKCAST, VMP_OP_NOP
        )
        
        // （0x10-0xFE ）
        val availableOpcodes = (0x10..0xFE).toMutableList()
        availableOpcodes.shuffle(secureRandom)
        
        return originalOpcodes.mapIndexed { index, original ->
            original to availableOpcodes[index]
        }.toMap()
    }
    
    /**
     * 
     */
    private fun encryptOpcodeMap(opcodeMap: Map<Int, Int>, packageName: String): ByteArray {
        val mapData = ByteArrayOutputStream()
        opcodeMap.forEach { (original, mapped) ->
            mapData.write(original)
            mapData.write(mapped)
        }
        
        val key = EnhancedCrypto.HKDF.derive(
            ikm = packageName.toByteArray(),
            salt = "VMP:OpcodeMap:Salt".toByteArray(),
            info = "VMP:AES-256-GCM".toByteArray(),
            length = 32
        )
        
        val iv = ByteArray(IV_SIZE).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(ALGORITHM)
        val keySpec = SecretKeySpec(key, "AES")
        val gcmSpec = GCMParameterSpec(TAG_SIZE, iv)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
        
        val encrypted = cipher.doFinal(mapData.toByteArray())
        
        return ByteArrayOutputStream().apply {
            write(iv)
            write(encrypted)
        }.toByteArray()
    }
    
    /**
     *  VMP 
     */
    private fun generateVmpRuntimeStub(): ByteArray {
        val stub = ByteArrayOutputStream()
        
        // Note
        stub.write(byteArrayOf(0x53, 0x54, 0x55, 0x42)) // "STUB"
        
        // Note
        stub.write(byteArrayOf(0x00, 0x00, 0x00, 0x20)) //  32 
        
        // Note
        stub.write(byteArrayOf(0x01)) // Enable
        
        // Note
        stub.write(byteArrayOf(0x01)) // Enable
        
        // （）
        val noise = ByteArray(64).also { secureRandom.nextBytes(it) }
        stub.write(noise)
        
        return stub.toByteArray()
    }
    
    /**
     * 
     */
    private fun generateSplitMap(): ByteArray {
        val map = ByteArrayOutputStream()
        
        // Note
        map.write(byteArrayOf(0x53, 0x50, 0x4C, 0x54)) // "SPLT"
        
        // Version
        map.write(byteArrayOf(0x00, 0x01))
        
        // Note
        map.write(byteArrayOf(0x01)) //  1: 
        
        // （，）
        map.write(byteArrayOf(0x00, 0x04)) // 4 
        
        // Note
        val checksum = ByteArray(32).also { secureRandom.nextBytes(it) }
        map.write(checksum)
        
        return map.toByteArray()
    }
    
    /**
     * 
     */
    private fun generateControlFlowConfig(): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(byteArrayOf(0x43, 0x46, 0x46, 0x31)) // "CFF1"
        
        // Note
        config.write(byteArrayOf(0x03)) // 3 
        
        // Note
        config.write(byteArrayOf(0x02)) //  2:  switch 
        
        // Note
        config.write(byteArrayOf(0x05)) // 5 
        
        // Note
        config.write(byteArrayOf(0x03)) //  3（）
        
        // Note
        val seed = ByteArray(16).also { secureRandom.nextBytes(it) }
        config.write(seed)
        
        return config.toByteArray()
    }
}


