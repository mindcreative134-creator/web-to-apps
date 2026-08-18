package com.webtoapp.core.crypto

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.os.Process
import com.webtoapp.core.logging.AppLogger
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * 
 * 
 * 
 */
@SuppressLint("StaticFieldLeak")
class RuntimeProtection(private val context: Context) {
    
    companion object {
        private const val TAG = "RuntimeProtection"
        
        // Note
        const val THREAT_NONE = 0
        const val THREAT_LOW = 1
        const val THREAT_MEDIUM = 2
        const val THREAT_HIGH = 3
        const val THREAT_CRITICAL = 4
        
        // Note
        private const val CHECK_INTERVAL_MS = 5000L
        
        @Volatile
        private var instance: RuntimeProtection? = null
        
        fun getInstance(context: Context): RuntimeProtection {
            return instance ?: synchronized(this) {
                instance ?: RuntimeProtection(context.applicationContext).also { instance = it }
            }
        }
    }
    
    // Note
    private val isMonitoring = AtomicBoolean(false)
    private val threatLevel = AtomicInteger(THREAT_NONE)
    private var monitorThread: Thread? = null
    
    // Note
    @Volatile
    private var lastCheckResult: ProtectionResult? = null
    private var lastCheckTime = 0L
    
    // Callback
    private var onThreatDetected: ((ProtectionResult) -> Unit)? = null
    
    /**
     * Settings
     */
    fun setThreatCallback(callback: (ProtectionResult) -> Unit) {
        onThreatDetected = callback
    }
    
    /**
     * 
     */
    fun startMonitoring() {
        if (isMonitoring.getAndSet(true)) return
        
        monitorThread = Thread({
            while (isMonitoring.get()) {
                try {
                    val result = performCheck()
                    if (result.threatLevel >= THREAT_MEDIUM) {
                        onThreatDetected?.invoke(result)
                    }
                    Thread.sleep(CHECK_INTERVAL_MS)
                } catch (e: InterruptedException) {
                    break
                } catch (e: Exception) {
                    AppLogger.e(TAG, "Monitor error", e)
                }
            }
        }, "RuntimeProtection-Monitor")
        monitorThread?.isDaemon = true
        monitorThread?.start()
        
        AppLogger.d(TAG, "Runtime protection monitoring started")
    }
    
    /**
     * 
     */
    fun stopMonitoring() {
        isMonitoring.set(false)
        monitorThread?.interrupt()
        monitorThread = null
    }
    
    /**
     * 
     */
    fun performCheck(forceRefresh: Boolean = false): ProtectionResult {
        val now = System.currentTimeMillis()
        
        // （5）
        if (!forceRefresh && now - lastCheckTime < 5000) {
            lastCheckResult?.let { return it }
        }
        
        val threats = mutableListOf<ThreatInfo>()
        var maxLevel = THREAT_NONE
        
        // 1. 
        if (isDebuggerAttached()) {
            threats.add(ThreatInfo("debugger", "", THREAT_HIGH))
            maxLevel = maxOf(maxLevel, THREAT_HIGH)
        }
        
        // 2. Frida  (Run synchronously since we are already in performCheck which should be called from background if possible)
        val fridaResult = detectFrida()
        if (fridaResult.detected) {
            threats.add(ThreatInfo("frida", fridaResult.details, THREAT_CRITICAL))
            maxLevel = maxOf(maxLevel, THREAT_CRITICAL)
        }
        
        // 3. Xposed/LSPosed 
        val xposedResult = detectXposed()
        if (xposedResult.detected) {
            threats.add(ThreatInfo("xposed", xposedResult.details, THREAT_MEDIUM))
            maxLevel = maxOf(maxLevel, THREAT_MEDIUM)
        }
        
        // 4. Root 
        if (isRooted()) {
            threats.add(ThreatInfo("root", " Root", THREAT_LOW))
            maxLevel = maxOf(maxLevel, THREAT_LOW)
        }
        
        // 5. （）
        if (isEmulator()) {
            threats.add(ThreatInfo("emulator", "", THREAT_LOW))
            // Note
        }
        
        // 6. 
        if (!verifySignature()) {
            threats.add(ThreatInfo("signature", "Failed", THREAT_HIGH))
            maxLevel = maxOf(maxLevel, THREAT_HIGH)
        }
        
        // 7. App
        if (!verifyAppIntegrity()) {
            threats.add(ThreatInfo("integrity", "AppFailed", THREAT_HIGH))
            maxLevel = maxOf(maxLevel, THREAT_HIGH)
        }
        
        // 8. 
        if (detectMemoryTampering()) {
            threats.add(ThreatInfo("memory", "", THREAT_CRITICAL))
            maxLevel = maxOf(maxLevel, THREAT_CRITICAL)
        }
        
        val result = ProtectionResult(
            threatLevel = maxLevel,
            threats = threats,
            timestamp = now,
            isEmulator = isEmulator()
        )
        
        lastCheckResult = result
        lastCheckTime = now
        threatLevel.set(maxLevel)
        
        return result
    }
    
    /**
     * （）
     */
    fun quickCheck(): Boolean {
        // Note
        if (isEmulator()) {
            return true
        }
        
        return !isDebuggerAttached() && !detectFrida().detected
    }
    
    /**
     * Current
     */
    fun getThreatLevel(): Int = threatLevel.get()
    
    // ====================  ====================
    
    /**
     * 
     */
    private fun isDebuggerAttached(): Boolean {
        // Method1: Debug.isDebuggerConnected()
        if (Debug.isDebuggerConnected()) {
            return true
        }
        
        // Method2:  TracerPid
        try {
            BufferedReader(FileReader("/proc/self/status")).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val currentLine = line ?: continue
                    if (currentLine.startsWith("TracerPid:")) {
                        val tracerPid = currentLine.substringAfter(":").trim().toIntOrNull() ?: 0
                        if (tracerPid != 0) {
                            return true
                        }
                        break
                    }
                }
            }
        } catch (e: Exception) {
            // Note
        }
        
        // Method3: 
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebuggable && Debug.isDebuggerConnected()) {
            return true
        }
        
        return false
    }
    
    /**
     *  Frida
     */
    private fun detectFrida(): DetectionResult {
        val details = mutableListOf<String>()
        
        // Method1:  Frida 
        val fridaPorts = listOf(27042, 27043, 27044, 27045)
        for (port in fridaPorts) {
            try {
                Socket().use { socket ->
                    socket.soTimeout = 100
                    socket.connect(InetSocketAddress("127.0.0.1", port), 100)
                    details.add("Frida  $port ")
                    return DetectionResult(true, details.joinToString("; "))
                }
            } catch (e: Exception) {
                // ，
            }
        }
        
        // Method2:  /proc/self/maps
        try {
            BufferedReader(FileReader("/proc/self/maps")).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val lowerLine = (line ?: continue).lowercase()
                    if (lowerLine.contains("frida") || 
                        lowerLine.contains("gadget") ||
                        (lowerLine.contains("agent") && lowerLine.contains(".so"))) {
                        details.add("Frida : $line")
                        return DetectionResult(true, details.joinToString("; "))
                    }
                }
            }
        } catch (e: Exception) {
            // Note
        }
        
        // Method3:  Frida 
        val fridaFiles = listOf(
            "/data/local/tmp/frida-server",
            "/data/local/tmp/re.frida.server",
            "/data/local/tmp/frida-agent.so"
        )
        for (file in fridaFiles) {
            if (File(file).exists()) {
                details.add("Frida : $file")
                return DetectionResult(true, details.joinToString("; "))
            }
        }
        
        // Method4:  D-Bus / FD Link
        try {
            val dbus = File("/proc/${Process.myPid()}/fd")
            dbus.listFiles()?.forEach { fd ->
                try {
                    val link = fd.canonicalPath
                    if (link.contains("frida") || link.contains("linjector")) {
                        details.add("Frida FD: $link")
                        return DetectionResult(true, details.joinToString("; "))
                    }
                } catch (e: Exception) {
                    // Note
                }
            }
        } catch (e: Exception) {
            // Note
        }
        
        // Method5:  /proc/self/task  frida 
        try {
            val taskDir = File("/proc/self/task")
            taskDir.listFiles()?.forEach { tidDir ->
                try {
                    val commFile = File(tidDir, "comm")
                    if (commFile.exists()) {
                        val threadName = commFile.readText().trim().lowercase()
                        if (threadName.contains("frida") ||
                            threadName.contains("gmain") ||
                            threadName == "gum-js-loop" ||
                            threadName == "pool-frida") {
                            details.add("Frida : $threadName")
                            return DetectionResult(true, details.joinToString("; "))
                        }
                    }
                } catch (e: Exception) {
                    // Note
                }
            }
        } catch (e: Exception) {
            // Note
        }
        
        // Method6:  Frida 
        val extraFridaPaths = listOf(
            "/data/local/tmp/frida-server-arm",
            "/data/local/tmp/frida-server-arm64",
            "/data/local/tmp/frida-server-x86",
            "/data/local/tmp/frida-server-x86_64",
            "/data/local/tmp/frida-gadget.so",
            "/data/local/tmp/frida-agent-64.so",
            "/data/local/tmp/frida-agent-32.so"
        )
        for (path in extraFridaPaths) {
            if (File(path).exists()) {
                details.add("Frida : $path")
                return DetectionResult(true, details.joinToString("; "))
            }
        }
        
        return DetectionResult(false, "")
    }
    
    /**
     *  Xposed/LSPosed
     */
    private fun detectXposed(): DetectionResult {
        val details = mutableListOf<String>()
        
        // Method1:  Xposed 
        val xposedClasses = listOf(
            "de.robv.android.xposed.XposedBridge",
            "de.robv.android.xposed.XposedHelpers",
            "de.robv.android.xposed.XC_MethodHook"
        )
        for (className in xposedClasses) {
            try {
                Class.forName(className)
                details.add("Xposed : $className")
                return DetectionResult(true, details.joinToString("; "))
            } catch (e: ClassNotFoundException) {
                // Class，
            }
        }
        
        // Method2: 
        val xposedPaths = listOf(
            "/system/framework/XposedBridge.jar",
            "/system/lib/libxposed_art.so",
            "/system/lib64/libxposed_art.so",
            "/data/adb/lspd",
            "/data/adb/modules/zygisk_lsposed",
            "/data/adb/modules/riru_lsposed"
        )
        for (path in xposedPaths) {
            if (File(path).exists()) {
                details.add("Xposed : $path")
                return DetectionResult(true, details.joinToString("; "))
            }
        }
        
        // Method3: 
        try {
            throw Exception("Stack trace check")
        } catch (e: Exception) {
            val stackTrace = e.stackTrace.joinToString("\n") { it.toString() }
            if (stackTrace.contains("xposed", ignoreCase = true) ||
                stackTrace.contains("lsposed", ignoreCase = true) ||
                stackTrace.contains("edxposed", ignoreCase = true)) {
                details.add(" Xposed")
                return DetectionResult(true, details.joinToString("; "))
            }
        }
        
        return DetectionResult(false, "")
    }
    
    /**
     *  Root
     */
    private fun isRooted(): Boolean {
        val rootPaths = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su",
            "/data/adb/magisk"
        )
        
        return rootPaths.any { File(it).exists() }
    }
    
    /**
     * 
     */
    private fun isEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
                Build.FINGERPRINT.startsWith("unknown") ||
                Build.MODEL.contains("google_sdk") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("Android SDK built for x86") ||
                Build.MANUFACTURER.contains("Genymotion") ||
                (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) ||
                "google_sdk" == Build.PRODUCT ||
                Build.HARDWARE.contains("goldfish") ||
                Build.HARDWARE.contains("ranchu")
    }
    
    /**
     * 
     */
    @Suppress("DEPRECATION")
    private fun verifySignature(): Boolean {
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
                packageInfo.signatures
            }
            
            !signatures.isNullOrEmpty()
        } catch (e: Exception) {
            AppLogger.e(TAG, "Signature verification failed", e)
            false
        }
    }
    
    /**
     * App
     */
    private fun verifyAppIntegrity(): Boolean {
        return try {
            val apkPath = context.applicationInfo.sourceDir
            val apkFile = File(apkPath)
            
            // Check APK 
            if (!apkFile.exists()) return false
            
            // Check
            if (apkFile.length() < 1024) return false
            
            // ， DEX 
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, "Integrity check failed", e)
            false
        }
    }
    
    /**
     *  DEX 
     *  classes.dex  CRC  DEX 。
     *  CRC ，。
     */
    private fun detectMemoryTampering(): Boolean {
        return try {
            val apkPath = context.applicationInfo.sourceDir
            val zipFile = java.util.zip.ZipFile(apkPath)
            val dexEntry = zipFile.getEntry("classes.dex") ?: return false
            val currentCrc = dexEntry.crc
            zipFile.close()
            
            val prefs = context.getSharedPreferences("_rt_prot", Context.MODE_PRIVATE)
            val savedCrc = prefs.getLong("dex_crc", -1L)
            
            if (savedCrc == -1L) {
                // ，Save
                prefs.edit().putLong("dex_crc", currentCrc).apply()
                return false
            }
            
            // CRC  DEX 
            currentCrc != savedCrc
        } catch (e: Exception) {
            AppLogger.w(TAG, "DEX CRC check failed: ${e.message}")
            false
        }
    }
}

/**
 * 
 */
data class ProtectionResult(
    val threatLevel: Int,
    val threats: List<ThreatInfo>,
    val timestamp: Long,
    val isEmulator: Boolean
) {
    val isSecure: Boolean
        get() = threatLevel <= RuntimeProtection.THREAT_LOW
    
    val shouldBlock: Boolean
        get() = threatLevel >= RuntimeProtection.THREAT_HIGH
}

/**
 * 
 */
data class ThreatInfo(
    val type: String,
    val description: String,
    val level: Int
)

/**
 * 
 */
data class DetectionResult(
    val detected: Boolean,
    val details: String
)

