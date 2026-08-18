package com.webtoapp.core.apkbuilder

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.webtoapp.core.logging.AppLogger
import com.android.apksig.ApkSigner
import com.android.apksig.ApkVerifier
import com.webtoapp.util.threadLocalCompat
import java.io.*
import java.math.BigInteger
import java.security.*
import java.security.cert.X509Certificate
import java.util.*
import java.util.zip.*
import javax.security.auth.x500.X500Principal

/**
 * Note: brief English comment.
 * Note: brief English comment.
 * Note: brief English comment.
 * Note: brief English comment.
 * Note: brief English comment.
 * 
 * Note: brief English comment.
 */
class JarSigner(private val context: Context) {

    companion object {
        private const val TAG = "JarSigner"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "WebToAppKey"
        private const val FALLBACK_KEY_ALIAS = "WebToAppFallback"
        private const val CUSTOM_KEY_ALIAS = "CustomKey"
        private const val DIGEST_ALGORITHM = "SHA-256"
        private const val SIGNATURE_ALGORITHM = "SHA256withRSA"
        private const val KEY_SIZE = 2048
        private const val VALIDITY_YEARS = 20L  //  2050 ， GeneralizedTime 
        
        // Note: brief English comment.
        private const val DEFAULT_PKCS12_FILE = "webtoapp_keystore.p12"
        private const val CUSTOM_PKCS12_FILE = "custom_keystore.p12"
        private const val LEGACY_AUTO_PASSWORD_FILE = ".ks_credential"
        private const val LEGACY_CUSTOM_PASSWORD_FILE = "custom_keystore_password.txt"
        private const val SIGNING_PREFS_NAME = "webtoapp_signing_secure"
        private const val KEY_AUTO_PASSWORD = "auto_pkcs12_password"
        private const val KEY_CUSTOM_PASSWORD = "custom_pkcs12_password"
        private const val LEGACY_PKCS12_PASSWORD = "webtoapp_sign"
        
        // Note: brief English comment.
        private val GENERALIZED_TIME_FORMAT = threadLocalCompat {
            java.text.SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }
        private val UTC_TIME_FORMAT = threadLocalCompat {
            java.text.SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }
    }
    
    /**
     * Note: brief English comment.
     */
    enum class SignerType {
        ANDROID_KEYSTORE,  // Android 
        PKCS12_AUTO,       // Auto PKCS12
        PKCS12_CUSTOM      // UserImportCustom PKCS12
    }

    private var privateKey: PrivateKey? = null
    private var certificate: X509Certificate? = null
    private var initError: String? = null
    private var currentSignerType: SignerType = SignerType.ANDROID_KEYSTORE
    private val securePrefs = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            SIGNING_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        AppLogger.e(TAG, "，Password", e)
        null
    }

    init {
        initializeKey()
    }
    
    /**
     * Note: brief English comment.
     */
    fun getSignerType(): SignerType = currentSignerType
    
    /**
     * Note: brief English comment.
     * Note: brief English comment.
     */
    fun getCertificateSignatureHash(): ByteArray {
        val cert = certificate ?: throw IllegalStateException("")
        return java.security.MessageDigest.getInstance("SHA-256").digest(cert.encoded)
    }
    
    /**
     * Note: brief English comment.
     */
    fun getCertificateInfo(): String? {
        val cert = certificate ?: return null
        return """
            |: ${cert.subjectX500Principal.name}
            |: ${cert.issuerX500Principal.name}
            |: ${cert.serialNumber}
            |: ${cert.notBefore} - ${cert.notAfter}
            |: $currentSignerType
        """.trimMargin()
    }

    /**
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun initializeKey() {
        // Note: brief English comment.
        if (tryLoadOrCreateFallbackKey()) {
            AppLogger.d(TAG, "Success PKCS12 ")
            return
        }
        
        // Note: brief English comment.
        if (tryLoadFromAndroidKeyStore()) {
            AppLogger.d(TAG, "Success Android KeyStore ")
            currentSignerType = SignerType.ANDROID_KEYSTORE
            return
        }

        if (tryGenerateAndroidKeyStoreKey()) {
            AppLogger.d(TAG, "Success Android KeyStore ")
            currentSignerType = SignerType.ANDROID_KEYSTORE
            return
        }

        initError = "None"
        AppLogger.e(TAG, initError!!)
    }

    /**
     * Note: brief English comment.
     */
    private fun tryLoadFromAndroidKeyStore(): Boolean {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)

            if (keyStore.containsAlias(KEY_ALIAS)) {
                privateKey = keyStore.getKey(KEY_ALIAS, null) as? PrivateKey
                certificate = keyStore.getCertificate(KEY_ALIAS) as? X509Certificate
                privateKey != null && certificate != null
            } else {
                false
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, " Android KeyStore Failed", e)
            false
        }
    }

    /**
     * Note: brief English comment.
     */
    private fun tryGenerateAndroidKeyStoreKey(): Boolean {
        return try {
            // Note: brief English comment.
            try {
                val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
                keyStore.load(null)
                if (keyStore.containsAlias(KEY_ALIAS)) {
                    keyStore.deleteEntry(KEY_ALIAS)
                    AppLogger.d(TAG, "Delete KeyStore ")
                }
            } catch (e: Exception) {
                AppLogger.w(TAG, "DeleteFailed（）", e)
            }

            val keyPairGenerator = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_RSA,
                ANDROID_KEYSTORE
            )

            val notBefore = Date()
            val notAfter = Date(System.currentTimeMillis() + VALIDITY_YEARS * 365L * 24L * 60L * 60L * 1000L)

            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN
            )
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
                .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                .setKeySize(KEY_SIZE)
                .setCertificateSubject(X500Principal("CN=WebToApp, O=WebToApp, C=CN"))
                .setCertificateSerialNumber(BigInteger.valueOf(System.currentTimeMillis()))
                .setCertificateNotBefore(notBefore)
                .setCertificateNotAfter(notAfter)
                .build()

            keyPairGenerator.initialize(spec)
            val keyPair = keyPairGenerator.generateKeyPair()

            // Note: brief English comment.
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            privateKey = keyStore.getKey(KEY_ALIAS, null) as? PrivateKey
            certificate = keyStore.getCertificate(KEY_ALIAS) as? X509Certificate

            privateKey != null && certificate != null
        } catch (e: Exception) {
            AppLogger.e(TAG, " Android KeyStore Failed", e)
            false
        }
    }

    /**
     * Note: brief English comment.
     */
    private fun tryLoadOrCreateFallbackKey(): Boolean {
        // Note: brief English comment.
        if (tryLoadCustomPkcs12()) {
            currentSignerType = SignerType.PKCS12_CUSTOM
            return true
        }
        
        // Note: brief English comment.
        if (tryLoadOrCreateAutoPkcs12()) {
            currentSignerType = SignerType.PKCS12_AUTO
            return true
        }
        
        return false
    }
    
    /**
     * Note: brief English comment.
     */
    private fun tryLoadCustomPkcs12(): Boolean {
        val customFile = File(context.filesDir, CUSTOM_PKCS12_FILE)
        
        if (!customFile.exists()) {
            return false
        }

        val password = loadStoredPassword(KEY_CUSTOM_PASSWORD, LEGACY_CUSTOM_PASSWORD_FILE) ?: return false

        return try {
            loadPkcs12(customFile, password, CUSTOM_KEY_ALIAS)
        } catch (e: Exception) {
            AppLogger.w(TAG, "Custom PKCS12 Failed", e)
            false
        }
    }
    
    /**
     * Note: brief English comment.
     */
    private fun tryLoadOrCreateAutoPkcs12(): Boolean {
        val keyStoreFile = File(context.filesDir, DEFAULT_PKCS12_FILE)
        val keyStorePassword = getOrCreateKeystorePassword()

        return try {
            val keyStore = KeyStore.getInstance("PKCS12")

            if (keyStoreFile.exists()) {
                FileInputStream(keyStoreFile).use { fis ->
                    keyStore.load(fis, keyStorePassword)
                }
                privateKey = keyStore.getKey(FALLBACK_KEY_ALIAS, keyStorePassword) as? PrivateKey
                certificate = keyStore.getCertificate(FALLBACK_KEY_ALIAS) as? X509Certificate

                if (privateKey != null && certificate != null) {
                    // Note: brief English comment.
                    val cert = certificate!!
                    val now = Date()
                    if (cert.notAfter.before(now)) {
                        AppLogger.w(TAG, "None (notAfter=${cert.notAfter})，...")
                        keyStoreFile.delete()
                        privateKey = null
                        certificate = null
                    } else {
                        AppLogger.d(TAG, " PKCS12 Success， ${cert.notAfter}")
                        return true
                    }
                }
            }

            // Note: brief English comment.
            createNewPkcs12(keyStoreFile, keyStorePassword, FALLBACK_KEY_ALIAS)
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, " PKCS12 Failed", e)
            false
        }
    }
    
    /**
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun getOrCreateKeystorePassword(): CharArray {
        loadStoredPassword(KEY_AUTO_PASSWORD, LEGACY_AUTO_PASSWORD_FILE)?.let { return it }
        
        // Note: brief English comment.
        val keyStoreFile = File(context.filesDir, DEFAULT_PKCS12_FILE)
        if (keyStoreFile.exists()) {
            try {
                val ks = KeyStore.getInstance("PKCS12")
                FileInputStream(keyStoreFile).use { fis -> ks.load(fis, LEGACY_PKCS12_PASSWORD.toCharArray()) }
                persistPassword(KEY_AUTO_PASSWORD, LEGACY_PKCS12_PASSWORD, LEGACY_AUTO_PASSWORD_FILE)
                AppLogger.d(TAG, "Default PKCS12 Password")
                return LEGACY_PKCS12_PASSWORD.toCharArray()
            } catch (_: Exception) {
                // Note: brief English comment.
            }
        }
        
        // Note: brief English comment.
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#%^&*"
        val random = SecureRandom()
        val password = CharArray(32) { chars[random.nextInt(chars.length)] }
        persistPassword(KEY_AUTO_PASSWORD, String(password), LEGACY_AUTO_PASSWORD_FILE)
        
        return password
    }

    private fun loadStoredPassword(key: String, legacyFileName: String): CharArray? {
        securePrefs?.getString(key, null)?.trim()?.takeIf { it.isNotEmpty() }?.let {
            return it.toCharArray()
        }

        val legacyFile = File(context.filesDir, legacyFileName)
        if (!legacyFile.exists()) {
            return null
        }

        return try {
            val legacyPassword = legacyFile.readText().trim()
            legacyFile.delete()
            if (legacyPassword.isEmpty()) {
                null
            } else {
                persistPassword(key, legacyPassword, legacyFileName)
                legacyPassword.toCharArray()
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "PasswordFailed: $legacyFileName", e)
            null
        }
    }

    private fun persistPassword(key: String, password: String, legacyFileName: String) {
        File(context.filesDir, legacyFileName).delete()
        val prefs = securePrefs
        if (prefs == null) {
            AppLogger.w(TAG, "，PasswordCurrent")
            return
        }
        prefs.edit().putString(key, password).apply()
    }

    private fun clearStoredPassword(key: String, legacyFileName: String) {
        securePrefs?.edit()?.remove(key)?.apply()
        File(context.filesDir, legacyFileName).delete()
    }
    
    /**
     * Note: brief English comment.
     */
    private fun loadPkcs12(file: File, password: CharArray, alias: String? = null): Boolean {
        return try {
            val keyStore = KeyStore.getInstance("PKCS12")
            FileInputStream(file).use { fis ->
                keyStore.load(fis, password)
            }
            
            // Note: brief English comment.
            val keyAlias = alias ?: keyStore.aliases().toList().firstOrNull { 
                keyStore.isKeyEntry(it) 
            }
            
            if (keyAlias == null) {
                AppLogger.e(TAG, "PKCS12 ")
                return false
            }
            
            privateKey = keyStore.getKey(keyAlias, password) as? PrivateKey
            certificate = keyStore.getCertificate(keyAlias) as? X509Certificate
            
            val success = privateKey != null && certificate != null
            if (success) {
                AppLogger.d(TAG, " PKCS12 Success: alias=$keyAlias")
            }
            success
        } catch (e: Exception) {
            AppLogger.e(TAG, " PKCS12 Failed: ${file.absolutePath}", e)
            false
        }
    }
    
    /**
     * Note: brief English comment.
     * 
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun createNewPkcs12(file: File, password: CharArray, alias: String) {
        AppLogger.d(TAG, "Create PKCS12 ...")
        
        // Note: brief English comment.
        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(KEY_SIZE, SecureRandom())
        val keyPair = keyPairGenerator.generateKeyPair()
        AppLogger.d(TAG, "RSA  (${KEY_SIZE} bit)")
        
        // Note: brief English comment.
        val cert = try {
            generateCertViaAndroidKeyStore(keyPair)
        } catch (e: Exception) {
            AppLogger.w(TAG, "Android KeyStore Generation failed， ASN.1 : ${e.message}")
            generateSelfSignedCertificate(keyPair)
        }
        
        // Note: brief English comment.
        val keyStore = KeyStore.getInstance("PKCS12")
        keyStore.load(null, password)
        keyStore.setKeyEntry(alias, keyPair.private, password, arrayOf(cert))
        
        FileOutputStream(file).use { fos ->
            keyStore.store(fos, password)
        }

        privateKey = keyPair.private
        certificate = cert

        AppLogger.d(TAG, "Create PKCS12 Success: ${file.absolutePath},  ${cert.notAfter}")
    }
    
    /**
     * Note: brief English comment.
     * 
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun generateCertViaAndroidKeyStore(softwareKeyPair: KeyPair): X509Certificate {
        val tempAlias = "webtoapp_cert_gen_temp_${System.currentTimeMillis()}"
        
        try {
            // Note: brief English comment.
            val tempKpg = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_RSA,
                ANDROID_KEYSTORE
            )
            
            val notBefore = Date()
            val notAfter = Date(System.currentTimeMillis() + VALIDITY_YEARS * 365L * 24L * 60L * 60L * 1000L)
            
            val spec = KeyGenParameterSpec.Builder(
                tempAlias,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
                .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                .setKeySize(KEY_SIZE)
                .setCertificateSubject(X500Principal("CN=WebToApp, O=WebToApp, C=CN"))
                .setCertificateSerialNumber(BigInteger.valueOf(System.currentTimeMillis()))
                .setCertificateNotBefore(notBefore)
                .setCertificateNotAfter(notAfter)
                .build()
            
            tempKpg.initialize(spec)
            tempKpg.generateKeyPair()
            
            // Note: brief English comment.
            val aksKeyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            aksKeyStore.load(null)
            val aksCert = aksKeyStore.getCertificate(tempAlias) as X509Certificate
            
            // Note: brief English comment.
            val tbsCert = buildTBSCertificate(
                aksCert.subjectX500Principal,
                aksCert.issuerX500Principal,
                aksCert.serialNumber,
                aksCert.notBefore,
                aksCert.notAfter,
                softwareKeyPair.public
            )
            
            val sig = Signature.getInstance(SIGNATURE_ALGORITHM)
            sig.initSign(softwareKeyPair.private)
            sig.update(tbsCert)
            val signatureBytes = sig.sign()
            
            val certDer = buildCertificateDER(tbsCert, signatureBytes)
            val certFactory = java.security.cert.CertificateFactory.getInstance("X.509")
            val newCert = certFactory.generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate
            
            AppLogger.d(TAG, " Android KeyStore Success")
            return newCert
            
        } finally {
            // Note: brief English comment.
            try {
                val aksKeyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
                aksKeyStore.load(null)
                if (aksKeyStore.containsAlias(tempAlias)) {
                    aksKeyStore.deleteEntry(tempAlias)
                }
            } catch (e: Exception) {
                AppLogger.w(TAG, " KeyStore Failed（）", e)
            }
        }
    }
    
    /**
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    fun importPkcs12(sourceFile: File, password: String): Boolean {
        return try {
            val passwordChars = password.toCharArray()
            
            // Note: brief English comment.
            val keyStore = KeyStore.getInstance("PKCS12")
            FileInputStream(sourceFile).use { fis ->
                keyStore.load(fis, passwordChars)
            }
            
            // Note: brief English comment.
            val keyAlias = keyStore.aliases().toList().firstOrNull { keyStore.isKeyEntry(it) }
            if (keyAlias == null) {
                AppLogger.e(TAG, "ImportFailed: PKCS12 ")
                return false
            }
            
            // Note: brief English comment.
            val targetFile = File(context.filesDir, CUSTOM_PKCS12_FILE)
            sourceFile.copyTo(targetFile, overwrite = true)
            
            persistPassword(KEY_CUSTOM_PASSWORD, password, LEGACY_CUSTOM_PASSWORD_FILE)
            
            // Note: brief English comment.
            if (loadPkcs12(targetFile, passwordChars, null)) {
                currentSignerType = SignerType.PKCS12_CUSTOM
                AppLogger.d(TAG, "ImportCustom PKCS12 Success")
                return true
            }
            
            false
        } catch (e: Exception) {
            AppLogger.e(TAG, "Import PKCS12 Failed", e)
            false
        }
    }
    
    /**
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    fun importKeystore(sourceFile: File, password: String): Boolean {
        val passwordChars = password.toCharArray()
        
        // Note: brief English comment.
        val keystoreTypes = listOf("PKCS12", "BKS", "JKS")
        
        for (type in keystoreTypes) {
            try {
                val keyStore = KeyStore.getInstance(type)
                FileInputStream(sourceFile).use { fis ->
                    keyStore.load(fis, passwordChars)
                }
                
                // Note: brief English comment.
                val keyAlias = keyStore.aliases().toList().firstOrNull { keyStore.isKeyEntry(it) }
                if (keyAlias == null) {
                    AppLogger.w(TAG, "$type ，")
                    continue
                }
                
                AppLogger.d(TAG, "Success $type , alias=$keyAlias")
                
                if (type == "PKCS12") {
                    // Note: brief English comment.
                    val targetFile = File(context.filesDir, CUSTOM_PKCS12_FILE)
                    sourceFile.copyTo(targetFile, overwrite = true)
                } else {
                    // Note: brief English comment.
                    val key = keyStore.getKey(keyAlias, passwordChars) as? PrivateKey
                    val cert = keyStore.getCertificate(keyAlias) as? java.security.cert.X509Certificate
                    if (key == null || cert == null) {
                        AppLogger.w(TAG, "$type ")
                        continue
                    }
                    
                    val p12KeyStore = KeyStore.getInstance("PKCS12")
                    p12KeyStore.load(null, passwordChars)
                    p12KeyStore.setKeyEntry(keyAlias, key, passwordChars, arrayOf(cert))
                    
                    val targetFile = File(context.filesDir, CUSTOM_PKCS12_FILE)
                    FileOutputStream(targetFile).use { fos ->
                        p12KeyStore.store(fos, passwordChars)
                    }
                    AppLogger.d(TAG, " $type  PKCS12 Save")
                }
                
                persistPassword(KEY_CUSTOM_PASSWORD, password, LEGACY_CUSTOM_PASSWORD_FILE)
                
                // Note: brief English comment.
                val targetFile = File(context.filesDir, CUSTOM_PKCS12_FILE)
                if (loadPkcs12(targetFile, passwordChars, null)) {
                    currentSignerType = SignerType.PKCS12_CUSTOM
                    AppLogger.d(TAG, "ImportCustomSuccess (: $type)")
                    return true
                }
            } catch (e: Exception) {
                AppLogger.w(TAG, " $type Failed: ${e.message}")
            }
        }
        
        AppLogger.e(TAG, "None")
        return false
    }
    
    /**
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    fun exportPkcs12(targetFile: File, password: String): Boolean {
        val key = privateKey
        val cert = certificate
        
        if (key == null || cert == null) {
            AppLogger.e(TAG, "Failed to export: ")
            return false
        }
        
        return try {
            val keyStore = KeyStore.getInstance("PKCS12")
            keyStore.load(null, null)
            
            keyStore.setKeyEntry(
                "exported_key",
                key,
                password.toCharArray(),
                arrayOf(cert)
            )
            
            FileOutputStream(targetFile).use { fos ->
                keyStore.store(fos, password.toCharArray())
            }
            
            AppLogger.d(TAG, "Export PKCS12 Success: ${targetFile.absolutePath}")
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, "Export PKCS12 Failed", e)
            false
        }
    }
    
    /**
     * Note: brief English comment.
     */
    fun removeCustomPkcs12(): Boolean {
        return try {
            val customFile = File(context.filesDir, CUSTOM_PKCS12_FILE)
            
            customFile.delete()
            clearStoredPassword(KEY_CUSTOM_PASSWORD, LEGACY_CUSTOM_PASSWORD_FILE)
            
            // Note: brief English comment.
            initializeKey()
            
            AppLogger.d(TAG, "DeleteCustom PKCS12，: $currentSignerType")
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, "DeleteCustom PKCS12 Failed", e)
            false
        }
    }
    
    /**
     * Note: brief English comment.
     */
    fun getPkcs12FilePath(): String? {
        return when (currentSignerType) {
            SignerType.PKCS12_CUSTOM -> File(context.filesDir, CUSTOM_PKCS12_FILE).absolutePath
            SignerType.PKCS12_AUTO -> File(context.filesDir, DEFAULT_PKCS12_FILE).absolutePath
            else -> null
        }
    }

    /**
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun generateSelfSignedCertificate(keyPair: KeyPair): X509Certificate {
        val now = System.currentTimeMillis()
        val notBefore = Date(now)
        val notAfter = Date(now + VALIDITY_YEARS * 365L * 24L * 60L * 60L * 1000L)

        val subject = X500Principal("CN=WebToApp, O=WebToApp, C=CN")
        val serialNumber = BigInteger.valueOf(now)

        return createX509Certificate(
            subject,
            subject,
            serialNumber,
            notBefore,
            notAfter,
            keyPair.public,
            keyPair.private
        )
    }

    /**
     * Note: brief English comment.
     */
    private fun createX509Certificate(
        subject: X500Principal,
        issuer: X500Principal,
        serialNumber: BigInteger,
        notBefore: Date,
        notAfter: Date,
        publicKey: PublicKey,
        privateKey: PrivateKey
    ): X509Certificate {
        // Note: brief English comment.
        val tbsCert = buildTBSCertificate(
            subject, issuer, serialNumber, notBefore, notAfter, publicKey
        )

        // Signature
        val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
        signature.initSign(privateKey)
        signature.update(tbsCert)
        val signatureBytes = signature.sign()

        // Note: brief English comment.
        val certDer = buildCertificateDER(tbsCert, signatureBytes)

        // Note: brief English comment.
        val certFactory = java.security.cert.CertificateFactory.getInstance("X.509")
        return certFactory.generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate
    }

    /**
     * Note: brief English comment.
     */
    private fun buildTBSCertificate(
        subject: X500Principal,
        issuer: X500Principal,
        serialNumber: BigInteger,
        notBefore: Date,
        notAfter: Date,
        publicKey: PublicKey
    ): ByteArray {
        val out = ByteArrayOutputStream()

        // Version [0] EXPLICIT INTEGER 2 (v3)
        out.write(byteArrayOf(0xA0.toByte(), 0x03, 0x02, 0x01, 0x02))

        // Serial Number
        val serialBytes = serialNumber.toByteArray()
        out.write(wrapWithTag(0x02, serialBytes))

        // Signature Algorithm (SHA256withRSA)
        out.write(buildSignatureAlgorithmId())

        // Issuer
        out.write(issuer.encoded)

        // Validity
        out.write(buildValidity(notBefore, notAfter))

        // Subject
        out.write(subject.encoded)

        // Subject Public Key Info
        out.write(publicKey.encoded)

        return wrapWithTag(0x30, out.toByteArray())
    }

    private fun buildSignatureAlgorithmId(): ByteArray {
        // OID for SHA256withRSA: 1.2.840.113549.1.1.11
        val oid = byteArrayOf(
            0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(),
            0x0D, 0x01, 0x01, 0x0B
        )
        val nullParam = byteArrayOf(0x05, 0x00)
        return wrapWithTag(0x30, oid + nullParam)
    }

    private fun buildValidity(notBefore: Date, notAfter: Date): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(encodeTime(notBefore))
        out.write(encodeTime(notAfter))
        return wrapWithTag(0x30, out.toByteArray())
    }

    /**
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun encodeTime(date: Date): ByteArray {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.time = date
        val year = calendar.get(Calendar.YEAR)
        
        return if (year >= 2050) {
            // GeneralizedTime: yyyyMMddHHmmssZ
            val timeStr = GENERALIZED_TIME_FORMAT.get()!!.format(date)
            wrapWithTag(0x18, timeStr.toByteArray(Charsets.US_ASCII))
        } else {
            // UTCTime: yyMMddHHmmssZ
            val timeStr = UTC_TIME_FORMAT.get()!!.format(date)
            wrapWithTag(0x17, timeStr.toByteArray(Charsets.US_ASCII))
        }
    }

    private fun buildCertificateDER(tbsCert: ByteArray, signature: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tbsCert)
        out.write(buildSignatureAlgorithmId())
        // BIT STRING for signature (add leading 0x00 for unused bits)
        out.write(wrapWithTag(0x03, byteArrayOf(0x00) + signature))
        return wrapWithTag(0x30, out.toByteArray())
    }

    /**
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    fun sign(inputApk: File, outputApk: File): Boolean {
        // Note: brief English comment.
        if (!validateInputs(inputApk, outputApk)) {
            throw IllegalStateException("Failed: input=${inputApk.absolutePath}")
        }

        val key = privateKey
        val cert = certificate
        if (key == null || cert == null) {
            AppLogger.e(TAG, "，...")
            // Note: brief English comment.
            File(context.filesDir, DEFAULT_PKCS12_FILE).delete()
            clearStoredPassword(KEY_AUTO_PASSWORD, LEGACY_AUTO_PASSWORD_FILE)
            initializeKey()
            if (privateKey == null || certificate == null) {
                val errorDetail = initError ?: "key=${privateKey != null}, cert=${certificate != null}"
                throw IllegalStateException("Failed: $errorDetail")
            }
        }

        AppLogger.d(TAG, " APK: input=${inputApk.absolutePath} (size=${inputApk.length()})")
        AppLogger.d(TAG, ": $currentSignerType")

        // Note: brief English comment.
        return trySignWithRetry(inputApk, outputApk, maxRetries = 2)
    }

    /**
     * Note: brief English comment.
     */
    private fun validateInputs(inputApk: File, outputApk: File): Boolean {
        if (!inputApk.exists()) {
            AppLogger.e(TAG, " APK : ${inputApk.absolutePath}")
            return false
        }

        if (inputApk.length() == 0L) {
            AppLogger.e(TAG, " APK ")
            return false
        }

        if (!inputApk.canRead()) {
            AppLogger.e(TAG, "None APK")
            return false
        }

        // Note: brief English comment.
        val outputDir = outputApk.parentFile
        if (outputDir != null && !outputDir.exists()) {
            if (!outputDir.mkdirs()) {
                AppLogger.e(TAG, "NoneCreate: ${outputDir.absolutePath}")
                return false
            }
        }

        // Note: brief English comment.
        if (outputApk.exists()) {
            outputApk.delete()
        }

        return true
    }

    /**
     * Note: brief English comment.
     * 
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun trySignWithRetry(inputApk: File, outputApk: File, maxRetries: Int): Boolean {
        val errorMessages = mutableListOf<String>()
        var lastException: Throwable? = null
        
        data class SignConfig(val name: String, val v1: Boolean, val v2: Boolean, val v3: Boolean)
        
        val configs = listOf(
            SignConfig("V1+V2+V3", v1 = true, v2 = true, v3 = true),
            SignConfig("V1+V2", v1 = true, v2 = true, v3 = false),
            SignConfig("V1-only", v1 = true, v2 = false, v3 = false)
        )
        
        for (config in configs) {
            try {
                AppLogger.d(TAG, ": ${config.name}")
                
                // Note: brief English comment.
                if (outputApk.exists()) outputApk.delete()
                
                val success = attemptSign(inputApk, outputApk, config.v1, config.v2, config.v3)
                if (success) {
                    AppLogger.d(TAG, "Success: ${config.name}")
                    return true
                }
                
                errorMessages.add("${config.name}: None")
                
            } catch (e: Throwable) {
                lastException = e
                val causeChain = getExceptionChain(e)
                val msg = "${config.name}: $causeChain"
                errorMessages.add(msg)
                AppLogger.e(TAG, " [${config.name}]: $causeChain")
                AppLogger.e(TAG, ":", e)
                
                // Note: brief English comment.
                if (outputApk.exists()) outputApk.delete()
                
                // Note: brief English comment.
                if (causeChain.contains("key", ignoreCase = true) ||
                    causeChain.contains("sign", ignoreCase = true) ||
                    causeChain.contains("certificate", ignoreCase = true)) {
                    AppLogger.d(TAG, "，...")
                    File(context.filesDir, DEFAULT_PKCS12_FILE).delete()
                    clearStoredPassword(KEY_AUTO_PASSWORD, LEGACY_AUTO_PASSWORD_FILE)
                    initializeKey()
                }
            }
        }

        val detail = errorMessages.joinToString("; ")
        AppLogger.e(TAG, "Failed: $detail")
        throw RuntimeException("APK Failed (${configs.size} ): $detail", lastException)
    }
    
    /**
     * Note: brief English comment.
     */
    private fun getExceptionChain(e: Throwable): String {
        val parts = mutableListOf<String>()
        var current: Throwable? = e
        var depth = 0
        while (current != null && depth < 5) {
            parts.add("${current.javaClass.simpleName}: ${current.message}")
            current = current.cause
            depth++
        }
        return parts.joinToString(" → ")
    }

    /**
     * Note: brief English comment.
     */
    private fun attemptSign(
        inputApk: File, outputApk: File,
        v1: Boolean, v2: Boolean, v3: Boolean
    ): Boolean {
        val key = privateKey ?: throw IllegalStateException("")
        val cert = certificate ?: throw IllegalStateException("")

        AppLogger.d(TAG, ": subject=${cert.subjectX500Principal.name}, algo=${cert.sigAlgName}")
        AppLogger.d(TAG, ": algo=${key.algorithm}, format=${key.format}")
        AppLogger.d(TAG, ": ${cert.notBefore} - ${cert.notAfter}")
        AppLogger.d(TAG, ": V1=$v1, V2=$v2, V3=$v3, minSdk=23")
        
        val signerConfig = ApkSigner.SignerConfig.Builder(
            "WebToApp",
            key,
            listOf(cert)
        ).build()

        val builder = ApkSigner.Builder(listOf(signerConfig))
            .setInputApk(inputApk)
            .setOutputApk(outputApk)
            .setV1SigningEnabled(v1)
            .setV2SigningEnabled(v2)
            .setV3SigningEnabled(v3)
            .setMinSdkVersion(23)

        AppLogger.d(TAG, " ApkSigner.sign()...")
        builder.build().sign()
        AppLogger.d(TAG, "ApkSigner.sign() ")

        // Note: brief English comment.
        if (!outputApk.exists() || outputApk.length() == 0L) {
            AppLogger.e(TAG, "")
            return false
        }

        AppLogger.d(TAG, ": ${outputApk.length() / 1024} KB")
        
        // Note: brief English comment.
        verifyApkDetailed(outputApk, "ApkSigner-${if(v3) "V3" else if(v2) "V2" else "V1"}")
        return true
    }
    
    /**
     * Note: brief English comment.
     */
    private fun performApkSignerSign(inputApk: File, outputApk: File, key: PrivateKey, cert: X509Certificate): Boolean {
        AppLogger.d(TAG, "ApkSigner : ${inputApk.name}")
        
        val signerConfig = ApkSigner.SignerConfig.Builder(
            "WebToApp",
            key,
            listOf(cert)
        ).build()

        val builder = ApkSigner.Builder(listOf(signerConfig))
            .setInputApk(inputApk)
            .setOutputApk(outputApk)
            .setV1SigningEnabled(true)
            .setV2SigningEnabled(true)
            .setV3SigningEnabled(true)
            .setMinSdkVersion(23)  //  minSdk 

        try {
            val apkSigner = builder.build()
            apkSigner.sign()
        } catch (e: Exception) {
            AppLogger.e(TAG, "ApkSigner : ${e.message}")
            throw e
        }

        // Note: brief English comment.
        if (!outputApk.exists() || outputApk.length() == 0L) {
            AppLogger.e(TAG, "ApkSigner: None")
            return false
        }
        
        return verifyApkDetailed(outputApk, "ApkSigner")
    }
    
    /**
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun performV1Sign(inputApk: File, outputApk: File, key: PrivateKey, cert: X509Certificate): Boolean {
        AppLogger.d(TAG, "V1 : ${inputApk.name}")
        
        try {
            val digests = mutableMapOf<String, String>()
            val entries = mutableMapOf<String, ByteArray>()
            
            ZipFile(inputApk).use { zipFile ->
                zipFile.entries().toList().forEach { entry ->
                    if (!entry.isDirectory && !entry.name.startsWith("META-INF/")) {
                        val content = zipFile.getInputStream(entry).readBytes()
                        entries[entry.name] = content
                        digests[entry.name] = computeDigest(ByteArrayInputStream(content))
                    }
                }
            }
            
            val manifest = buildManifest(digests)
            val signatureFile = buildSignatureFile(manifest, digests)
            val pkcs7Signature = createSignatureBlock(signatureFile)
            
            FileOutputStream(outputApk).use { fos ->
                ZipOutputStream(fos).use { zos ->
                    writeZipEntry(zos, "META-INF/MANIFEST.MF", manifest)
                    writeZipEntry(zos, "META-INF/CERT.SF", signatureFile)
                    writeZipEntry(zos, "META-INF/CERT.RSA", pkcs7Signature)
                    
                    // Write resources.arsc FIRST with STORED + 4-byte alignment (Android R+ requirement)
                    entries["resources.arsc"]?.let { content ->
                        ZipUtils.writeEntryStored(zos, "resources.arsc", content)
                    }
                    
                    entries.forEach { (name, content) ->
                        if (name == "resources.arsc") return@forEach // already written above
                        val entry = ZipEntry(name)
                        zos.putNextEntry(entry)
                        zos.write(content)
                        zos.closeEntry()
                    }
                }
            }
            
            // Note: brief English comment.
            // Note: brief English comment.
            // Note: brief English comment.
            // Note: brief English comment.
            // Note: brief English comment.
            // Note: brief English comment.
            
            val verified = verifyApkDetailed(outputApk, "V1")
            
            // Note: brief English comment.
            if (!verified) {
                AppLogger.e(TAG, "V1 Failed，APK None")
                if (outputApk.exists()) outputApk.delete()
                return false
            }
            
            return verified
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "V1 Failed: ${e.message}")
            if (outputApk.exists()) outputApk.delete()
            return false
        }
    }

    /**
     * Note: brief English comment.
     * 
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     * Note: brief English comment.
     */
    private fun verifyApkDetailed(apk: File, source: String): Boolean {
        return try {
            AppLogger.d(TAG, "[$source]  APK: path=${apk.absolutePath}, size=${apk.length()}")
            val verifier = ApkVerifier.Builder(apk).build()
            val result = verifier.verify()

            AppLogger.d(TAG, "[$source] APK : isVerified=${result.isVerified}, " +
                    "v1Verified=${result.isVerifiedUsingV1Scheme}, " +
                    "v2Verified=${result.isVerifiedUsingV2Scheme}, " +
                    "v3Verified=${result.isVerifiedUsingV3Scheme}, " +
                    "errors=${result.errors.size}, warnings=${result.warnings.size}")

            if (result.errors.isNotEmpty()) {
                result.errors.forEachIndexed { index, error ->
                    AppLogger.w(TAG, "[$source] [$index]: $error")
                }
            }

            if (result.warnings.isNotEmpty()) {
                result.warnings.forEachIndexed { index, warning ->
                    AppLogger.w(TAG, "[$source] Warning[$index]: $warning")
                }
            }
            
            if (!result.isVerified) {
                AppLogger.w(TAG, "[$source] ApkVerifier ， APK ，" +
                    "。。")
            }

            result.isVerified
        } catch (e: Exception) {
            AppLogger.w(TAG, "[$source] （Build）: ${e.message}")
            false
        }
    }

    private fun computeDigest(input: InputStream): String {
        val md = MessageDigest.getInstance(DIGEST_ALGORITHM)
        val buffer = ByteArray(8192)
        var read: Int
        while (input.read(buffer).also { read = it } != -1) {
            md.update(buffer, 0, read)
        }
        return Base64.encodeToString(md.digest(), Base64.NO_WRAP)
    }

    private fun buildManifest(digests: Map<String, String>): ByteArray {
        val sb = StringBuilder()
        sb.append("Manifest-Version: 1.0\r\n")
        sb.append("Created-By: 1.0 (WebToApp)\r\n")
        sb.append("\r\n")

        digests.forEach { (name, digest) ->
            sb.append("Name: $name\r\n")
            sb.append("SHA-256-Digest: $digest\r\n")
            sb.append("\r\n")
        }

        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    private fun buildSignatureFile(manifest: ByteArray, digests: Map<String, String>): ByteArray {
        val sb = StringBuilder()
        sb.append("Signature-Version: 1.0\r\n")
        sb.append("Created-By: 1.0 (WebToApp)\r\n")
        
        // Note: brief English comment.
        val manifestDigest = Base64.encodeToString(
            MessageDigest.getInstance(DIGEST_ALGORITHM).digest(manifest),
            Base64.NO_WRAP
        )
        sb.append("SHA-256-Digest-Manifest: $manifestDigest\r\n")
        sb.append("\r\n")

        // Note: brief English comment.
        digests.forEach { (name, digest) ->
            val entryBlock = "Name: $name\r\nSHA-256-Digest: $digest\r\n\r\n"
            val entryDigest = Base64.encodeToString(
                MessageDigest.getInstance(DIGEST_ALGORITHM).digest(entryBlock.toByteArray()),
                Base64.NO_WRAP
            )
            sb.append("Name: $name\r\n")
            sb.append("SHA-256-Digest: $entryDigest\r\n")
            sb.append("\r\n")
        }

        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    /**
     * Note: brief English comment.
     */
    private fun createSignatureBlock(sfContent: ByteArray): ByteArray {
        // Note: brief English comment.
        val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
        signature.initSign(privateKey)
        signature.update(sfContent)
        val signatureBytes = signature.sign()

        // Note: brief English comment.
        return buildPkcs7SignedData(signatureBytes, certificate!!)
    }

    /**
     * Note: brief English comment.
     */
    private fun buildPkcs7SignedData(signature: ByteArray, cert: X509Certificate): ByteArray {
        val certBytes = cert.encoded

        // SEQUENCE (SignedData)
        val contentInfo = buildContentInfo(signature, certBytes)
        
        // OID: signedData (1.2.840.113549.1.7.2)
        val signedDataOid = byteArrayOf(
            0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 
            0x0D, 0x01, 0x07, 0x02
        )
        
        // Note: brief English comment.
        val innerContent = ByteArrayOutputStream()
        innerContent.write(signedDataOid)
        
        // [0] EXPLICIT
        val explicitTag = wrapWithTag(0xA0.toByte(), contentInfo)
        innerContent.write(explicitTag)
        
        // Note: brief English comment.
        return wrapWithTag(0x30, innerContent.toByteArray())
    }

    private fun buildContentInfo(signature: ByteArray, certBytes: ByteArray): ByteArray {
        val content = ByteArrayOutputStream()
        
        // version INTEGER 1
        content.write(byteArrayOf(0x02, 0x01, 0x01))
        
        // digestAlgorithms SET
        val digestAlgSet = buildDigestAlgorithmSet()
        content.write(digestAlgSet)
        
        // contentInfo (data)
        val dataContentInfo = buildDataContentInfo()
        content.write(dataContentInfo)
        
        // certificates [0] IMPLICIT
        val certsImplicit = wrapWithTag(0xA0.toByte(), certBytes)
        content.write(certsImplicit)
        
        // signerInfos SET
        val signerInfos = buildSignerInfos(signature, certificate!!)
        content.write(signerInfos)
        
        return wrapWithTag(0x30, content.toByteArray())
    }

    private fun buildDigestAlgorithmSet(): ByteArray {
        // SHA-256 OID: 2.16.840.1.101.3.4.2.1
        val sha256Oid = byteArrayOf(
            0x06, 0x09, 0x60, 0x86.toByte(), 0x48, 0x01, 0x65, 0x03, 0x04, 0x02, 0x01
        )
        val algId = wrapWithTag(0x30, sha256Oid + byteArrayOf(0x05, 0x00)) // NULL params
        return wrapWithTag(0x31, algId) // SET
    }

    private fun buildDataContentInfo(): ByteArray {
        // OID: data (1.2.840.113549.1.7.1)
        val dataOid = byteArrayOf(
            0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(),
            0x0D, 0x01, 0x07, 0x01
        )
        return wrapWithTag(0x30, dataOid)
    }

    private fun buildSignerInfos(signature: ByteArray, cert: X509Certificate): ByteArray {
        val signerInfo = ByteArrayOutputStream()
        
        // version INTEGER 1
        signerInfo.write(byteArrayOf(0x02, 0x01, 0x01))
        
        // issuerAndSerialNumber
        val issuerAndSerial = buildIssuerAndSerial(cert)
        signerInfo.write(issuerAndSerial)
        
        // digestAlgorithm
        val sha256Oid = byteArrayOf(
            0x06, 0x09, 0x60, 0x86.toByte(), 0x48, 0x01, 0x65, 0x03, 0x04, 0x02, 0x01
        )
        signerInfo.write(wrapWithTag(0x30, sha256Oid + byteArrayOf(0x05, 0x00)))
        
        // signatureAlgorithm (RSA)
        val rsaOid = byteArrayOf(
            0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(),
            0x0D, 0x01, 0x01, 0x0B // sha256WithRSAEncryption
        )
        signerInfo.write(wrapWithTag(0x30, rsaOid + byteArrayOf(0x05, 0x00)))
        
        // signature OCTET STRING
        signerInfo.write(wrapWithTag(0x04, signature))
        
        val signerInfoSeq = wrapWithTag(0x30, signerInfo.toByteArray())
        return wrapWithTag(0x31, signerInfoSeq) // SET
    }

    private fun buildIssuerAndSerial(cert: X509Certificate): ByteArray {
        val content = ByteArrayOutputStream()
        
        // Note: brief English comment.
        content.write(cert.issuerX500Principal.encoded)
        
        // serialNumber
        val serial = cert.serialNumber.toByteArray()
        content.write(wrapWithTag(0x02, serial))
        
        return wrapWithTag(0x30, content.toByteArray())
    }

    private fun wrapWithTag(tag: Byte, content: ByteArray): ByteArray {
        val result = ByteArrayOutputStream()
        result.write(tag.toInt())
        writeLength(result, content.size)
        result.write(content)
        return result.toByteArray()
    }

    private fun writeLength(out: ByteArrayOutputStream, length: Int) {
        if (length < 128) {
            out.write(length)
        } else if (length < 256) {
            out.write(0x81)
            out.write(length)
        } else if (length < 65536) {
            out.write(0x82)
            out.write(length shr 8)
            out.write(length and 0xFF)
        } else {
            out.write(0x83)
            out.write(length shr 16)
            out.write((length shr 8) and 0xFF)
            out.write(length and 0xFF)
        }
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, content: ByteArray) {
        val entry = ZipEntry(name)
        entry.method = ZipEntry.STORED
        entry.size = content.size.toLong()
        entry.compressedSize = content.size.toLong()
        
        val crc = CRC32()
        crc.update(content)
        entry.crc = crc.value
        
        zos.putNextEntry(entry)
        zos.write(content)
        zos.closeEntry()
    }

    fun isReady(): Boolean = privateKey != null && certificate != null
    
    /**
     * Note: brief English comment.
     */
    fun resetKeys(): Boolean {
        return try {
            AppLogger.d(TAG, "...")
            
            // Note: brief English comment.
            File(context.filesDir, DEFAULT_PKCS12_FILE).delete()
            File(context.filesDir, CUSTOM_PKCS12_FILE).delete()
            clearStoredPassword(KEY_AUTO_PASSWORD, LEGACY_AUTO_PASSWORD_FILE)
            clearStoredPassword(KEY_CUSTOM_PASSWORD, LEGACY_CUSTOM_PASSWORD_FILE)
            
            // Note: brief English comment.
            try {
                val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
                keyStore.load(null)
                if (keyStore.containsAlias(KEY_ALIAS)) {
                    keyStore.deleteEntry(KEY_ALIAS)
                    AppLogger.d(TAG, "Delete Android KeyStore ")
                }
            } catch (e: Exception) {
                AppLogger.w(TAG, "Delete Android KeyStore Failed", e)
            }
            
            // Note: brief English comment.
            privateKey = null
            certificate = null
            
            // Note: brief English comment.
            initializeKey()
            
            AppLogger.d(TAG, "，Current: $currentSignerType")
            privateKey != null && certificate != null
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            false
        }
    }
}



