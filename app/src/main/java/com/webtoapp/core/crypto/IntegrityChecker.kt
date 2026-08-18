package com.webtoapp.core.crypto

import android.content.Context
import android.os.Build
import com.webtoapp.core.logging.AppLogger
import java.io.File
import java.util.zip.ZipFile

/**
 * 
 *  APK 
 */
class IntegrityChecker(private val context: Context) {
    
    companion object {
        private const val TAG = "IntegrityChecker"
        
        // （BuildSettings）
        //  ApkBuilder 
        private const val EXPECTED_SIGNATURE_PLACEHOLDER = "SIGNATURE_HASH_PLACEHOLDER_DO_NOT_MODIFY"
    }
    
    private val keyManager = KeyManager.getInstance(context)
    
    /**
     * 
     * @return 
     */
    fun check(): IntegrityResult {
        val results = mutableListOf<CheckItem>()
        
        // 1. 
        results.add(checkSignature())
        
        // 2. 
        results.add(checkDebugMode())
        
        // 3. 
        results.add(checkInstaller())
        
        // 4. APK 
        results.add(checkApkIntegrity())
        
        // 5. 
        results.add(checkEnvironment())
        
        val passed = results.all { it.passed }
        val failedChecks = results.filter { !it.passed }
        
        if (!passed) {
            AppLogger.w(TAG, "Failed: ${failedChecks.map { it.name }}")
        }
        
        return IntegrityResult(
            passed = passed,
            checks = results,
            failedChecks = failedChecks,
            errors = failedChecks.map { it.message }
        )
    }
    
    /**
     * 
     */
    fun verifyAll(): IntegrityResult {
        return check()
    }
    
    /**
     * （）
     * ，
     */
    fun quickCheck(): Boolean {
        // ，（root/frida）
        if (isEmulator()) {
            AppLogger.d(TAG, "Running in emulator, performing signature check only")
            return checkSignature().passed
        }
        return checkSignature().passed && checkDebugMode().passed
    }
    
    /**
     * App
     */
    private fun checkSignature(): CheckItem {
        return try {
            val currentSignature = keyManager.getAppSignature()
            val currentHash = currentSignature.toHexString()
            
            // If it is，Version，
            if (EXPECTED_SIGNATURE_PLACEHOLDER.contains("PLACEHOLDER")) {
                AppLogger.d(TAG, "Version，")
                return CheckItem("signature", true, "Version")
            }
            
            val expectedHash = EXPECTED_SIGNATURE_PLACEHOLDER
            val passed = currentHash.equals(expectedHash, ignoreCase = true)
            
            CheckItem(
                name = "signature",
                passed = passed,
                message = if (passed) "" else ""
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            CheckItem("signature", false, ": ${e.message}")
        }
    }
    
    /**
     * 
     */
    private fun checkDebugMode(): CheckItem {
        val isDebuggable = (context.applicationInfo.flags and 
                android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        
        // Check
        val isDebuggerConnected = android.os.Debug.isDebuggerConnected()
        
        val passed = !isDebuggable && !isDebuggerConnected
        
        return CheckItem(
            name = "debug",
            passed = passed,
            message = when {
                isDebuggerConnected -> ""
                isDebuggable -> "App"
                else -> ""
            }
        )
    }
    
    /**
     * 
     */
    private fun checkInstaller(): CheckItem {
        return try {
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName)
            }
            
            // Allow
            val allowedInstallers = setOf(
                "com.android.vending",           // Google Play
                "com.huawei.appmarket",          // App
                "com.xiaomi.market",             // App Store
                "com.oppo.market",               // OPPO App Store
                "com.vivo.appstore",             // vivo App Store
                "com.tencent.android.qqdownloader", // App
                null                              // Allow adb （）
            )
            
            val passed = installer in allowedInstallers || installer == null
            
            CheckItem(
                name = "installer",
                passed = passed,
                message = ": ${installer ?: "Unknown"}"
            )
        } catch (e: Exception) {
            // None，
            CheckItem("installer", true, "None")
        }
    }
    
    /**
     *  APK 
     */
    private fun checkApkIntegrity(): CheckItem {
        return try {
            val apkPath = context.applicationInfo.sourceDir
            val apkFile = File(apkPath)
            
            if (!apkFile.exists()) {
                return CheckItem("apk_integrity", false, "APK ")
            }
            
            // Check APK 
            ZipFile(apkFile).use { zip ->
                // Check
                val requiredEntries = listOf(
                    "AndroidManifest.xml",
                    "classes.dex",
                    "resources.arsc"
                )
                
                val missingEntries = requiredEntries.filter { zip.getEntry(it) == null }
                
                if (missingEntries.isNotEmpty()) {
                    return CheckItem(
                        "apk_integrity",
                        false,
                        "APK : $missingEntries"
                    )
                }
            }
            
            CheckItem("apk_integrity", true, "APK ")
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "APK Failed", e)
            CheckItem("apk_integrity", false, "APK : ${e.message}")
        }
    }
    
    /**
     * 
     */
    private fun checkEnvironment(): CheckItem {
        val issues = mutableListOf<String>()
        
        // Check
        if (isEmulator()) {
            issues.add("")
        }
        
        // Check Root
        if (isRooted()) {
            issues.add("Root ")
        }
        
        // Check Xposed 
        if (hasXposed()) {
            issues.add("Xposed ")
        }
        
        // Check Frida
        if (hasFrida()) {
            issues.add("Frida ")
        }
        
        val passed = issues.isEmpty()
        
        return CheckItem(
            name = "environment",
            passed = passed,
            message = if (passed) "" else ": ${issues.joinToString(", ")}"
        )
    }
    
    /**
     * 
     */
    private fun isEmulator(): Boolean {
        return (Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk" == Build.PRODUCT
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu"))
    }
    
    /**
     *  Root
     */
    private fun isRooted(): Boolean {
        val rootPaths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su"
        )
        
        return rootPaths.any { File(it).exists() }
    }
    
    /**
     *  Xposed 
     */
    private fun hasXposed(): Boolean {
        return try {
            // Check Xposed 
            Class.forName("de.robv.android.xposed.XposedBridge")
            true
        } catch (e: ClassNotFoundException) {
            false
        }
    }
    
    /**
     *  Frida
     */
    private fun hasFrida(): Boolean {
        // Check Frida Default
        return try {
            java.net.Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress("127.0.0.1", 27042), 100)
                true
            }
        } catch (e: Exception) {
            false
        }
    }
}

/**
 * 
 */
data class IntegrityResult(
    val passed: Boolean,
    val checks: List<CheckItem>,
    val failedChecks: List<CheckItem>,
    val errors: List<String> = emptyList()
) {
    val isValid: Boolean get() = passed
}

/**
 * 
 */
data class CheckItem(
    val name: String,
    val passed: Boolean,
    val message: String
)

