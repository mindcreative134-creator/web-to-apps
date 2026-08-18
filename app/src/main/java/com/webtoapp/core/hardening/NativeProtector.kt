package com.webtoapp.core.hardening

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.crypto.EnhancedCrypto
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Native SO 
 * 
 *  Native ：
 * 1. Section  -  .text/.rodata  section
 * 2. ELF  -  ELF ， IDA/Ghidra 
 * 3.  -  + （）
 * 4.  Dump  -  dump 
 * 
 * ：
 * - Section  AES-256-GCM，Package Name+
 * - ELF  e_shoff/e_shnum/e_shstrndx 
 * - ，
 * -  Dump  inotify  /proc/self/maps + mprotect 
 */
class NativeProtector(private val context: Context) {
    
    companion object {
        private const val TAG = "NativeProtector"
        private const val ALGORITHM = "AES/GCM/NoPadding"
        private const val IV_SIZE = 12
        private const val TAG_SIZE = 128
        
        // ELF 
        private val ELF_MAGIC = byteArrayOf(0x7F, 0x45, 0x4C, 0x46) // "\x7FELF"
        
        //  SO 
        private val PROTECTED_SO_MAGIC = byteArrayOf(0x57, 0x53, 0x4F, 0x50) // "WSOP"
    }
    
    private val secureRandom = SecureRandom()
    
    /**
     * Section 
     * 
     *  SO  section：
     * - .text（）
     * - .rodata（）
     * - .data（）
     * - .init_array（）
     * 
     * Custom linker 
     */
    fun encryptSections(zipOut: ZipOutputStream, packageName: String) {
        AppLogger.e(TAG, " SO Section ")
        
        //  section 
        val sectionKey = EnhancedCrypto.HKDF.derive(
            ikm = packageName.toByteArray(),
            salt = "WebToApp:SOProtection:v1".toByteArray(),
            info = "AES-256-GCM:SectionEncryption".toByteArray(),
            length = 32
        )
        
        val config = generateSectionEncryptionConfig(sectionKey)
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_SO_DIR}/section_config.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config)
        zipOut.closeEntry()
        
        AppLogger.e(TAG, "SO Section ")
    }
    
    /**
     * ELF 
     * 
     *  ELF ，None：
     * -  Section Header Table （e_shoff）
     * -  Section （e_shnum）
     * -  Section （e_shstrndx）
     * -  Section Header
     * -  Program Header 
     * 
     * ： PT_LOAD  Program Header
     */
    fun obfuscateElfHeaders(zipOut: ZipOutputStream) {
        AppLogger.e(TAG, " ELF ")
        
        val config = generateElfObfuscationConfig()
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_SO_DIR}/elf_obf_config.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config)
        zipOut.closeEntry()
        
        AppLogger.e(TAG, "ELF ")
    }
    
    /**
     *  + 
     * 
     * 1. （.symtab, .strtab, .debug_*）
     * 2.  .dynsym Export
     * 3. ，：
     *    - （ openssl_xxx, bouncycastle_xxx）
     *    - （ ssl_handshake, tls_verify）
     *    - （ sqlite_query, realm_insert）
     */
    fun stripAndFakeSymbols(zipOut: ZipOutputStream) {
        AppLogger.e(TAG, "")
        
        // Note
        val fakeSymbols = generateFakeSymbols()
        val config = ByteArrayOutputStream().apply {
            // Note
            write(byteArrayOf(0x53, 0x59, 0x4D, 0x46)) // "SYMF" (Symbol Fake)
            // Note
            write(byteArrayOf(
                (fakeSymbols.size shr 8).toByte(),
                fakeSymbols.size.toByte()
            ))
            // Note
            fakeSymbols.forEach { symbol ->
                val bytes = symbol.toByteArray(Charsets.UTF_8)
                write(bytes.size.toByte().toInt())
                write(bytes)
            }
        }
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_SO_DIR}/sym_config.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config.toByteArray())
        zipOut.closeEntry()
        
        AppLogger.e(TAG, "， ${fakeSymbols.size} ")
    }
    
    /**
     *  Dump 
     * 
     * ：
     * 1. mprotect：，
     * 2. inotify： /proc/self/maps  /proc/self/mem 
     * 3. ：
     * 4. MADV_DONTDUMP：
     */
    fun enableAntiDump(zipOut: ZipOutputStream) {
        AppLogger.e(TAG, " Dump ")
        
        val config = generateAntiDumpConfig()
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_SO_DIR}/anti_dump.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config)
        zipOut.closeEntry()
        
        AppLogger.e(TAG, " Dump ")
    }
    
    // ====================  ====================
    
    /**
     *  Section 
     */
    private fun generateSectionEncryptionConfig(key: ByteArray): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(PROTECTED_SO_MAGIC)
        
        // Version
        config.write(byteArrayOf(0x00, 0x01))
        
        //  section 
        val sections = listOf(".text", ".rodata", ".data", ".init_array")
        config.write(sections.size.toByte().toInt())
        sections.forEach { section ->
            val bytes = section.toByteArray()
            config.write(bytes.size.toByte().toInt())
            config.write(bytes)
        }
        
        // Note
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        config.write(salt)
        
        // Note
        config.write(byteArrayOf(0x00, 0x01, 0x00, 0x00)) // 65536
        
        // Note
        val checksum = ByteArray(8).also { secureRandom.nextBytes(it) }
        config.write(checksum)
        
        return config.toByteArray()
    }
    
    /**
     *  ELF 
     */
    private fun generateElfObfuscationConfig(): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(byteArrayOf(0x45, 0x4F, 0x42, 0x46)) // "EOBF"
        
        // Note
        val strategyBits = 0x1F //  5 
        config.write(byteArrayOf(strategyBits.toByte()))
        
        //  section 
        config.write(byteArrayOf(0x08)) //  8  section
        
        //  section 
        val fakeSections = listOf(
            ".gnu.hash2", ".note.android2", ".dynsym2", ".dynstr2",
            ".rela.dyn2", ".rela.plt2", ".plt2", ".got2"
        )
        fakeSections.forEach { name ->
            val bytes = name.toByteArray()
            config.write(bytes.size.toByte().toInt())
            config.write(bytes)
        }
        
        // Note
        val padding = ByteArray(32).also { secureRandom.nextBytes(it) }
        config.write(padding)
        
        return config.toByteArray()
    }
    
    /**
     * （）
     */
    private fun generateFakeSymbols(): List<String> {
        return listOf(
            // （）
            "EVP_EncryptInit_ex", "EVP_DecryptInit_ex", "EVP_CipherUpdate",
            "AES_set_encrypt_key", "AES_cbc_encrypt", "RSA_public_encrypt",
            "HMAC_Init_ex", "SHA256_Update", "EC_KEY_generate_key",
            
            // Note
            "SSL_CTX_new", "SSL_connect", "SSL_write", "SSL_read",
            "curl_easy_perform", "send_encrypted_payload", "verify_certificate",
            "tls_handshake_complete", "ssl_pinning_check",
            
            // Note
            "sqlite3_exec_encrypted", "realm_write_secure", "leveldb_put_secure",
            "decrypt_database_key", "init_secure_storage",
            
            // （）
            "check_root_access", "verify_device_integrity", "anti_tamper_check",
            "validate_license_key", "decrypt_config_data", "init_drm_module",
            "phone_home_callback", "report_threat_level",
            "obfuscation_layer_init", "vm_protect_entry",
            
            //  Hook 
            "detect_substrate_hooks", "scan_inline_hooks", "verify_got_table",
            "check_plt_integrity", "monitor_syscall_table",
            
            // Note
            "derive_master_key", "unwrap_session_key", "rotate_encryption_key",
            "store_key_in_tee", "fetch_remote_key"
        )
    }
    
    /**
     *  Dump 
     */
    private fun generateAntiDumpConfig(): ByteArray {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(byteArrayOf(0x41, 0x44, 0x4D, 0x50)) // "ADMP"
        
        // Note
        config.write(byteArrayOf(
            0x01, // Enable mprotect
            0x01, // Enable inotify
            0x01, // Enable
            0x01  // Enable MADV_DONTDUMP
        ))
        
        // （）
        config.write(byteArrayOf(0x00, 0x00, 0x13, 0x88.toByte())) // 5000ms
        
        // Note
        val paths = listOf("/proc/self/maps", "/proc/self/mem", "/proc/self/pagemap")
        config.write(paths.size.toByte().toInt())
        paths.forEach { path ->
            val bytes = path.toByteArray()
            config.write(bytes.size.toByte().toInt())
            config.write(bytes)
        }
        
        // Note
        val padding = ByteArray(16).also { secureRandom.nextBytes(it) }
        config.write(padding)
        
        return config.toByteArray()
    }
}


