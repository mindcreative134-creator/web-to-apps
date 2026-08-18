package com.webtoapp.core.hardening

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 
 * 
 *  360 ：
 * 
 * 1. （4 ）：
 *    - L1: ptrace （）
 *    - L2: （）
 *    - L3: （SIGTRAP ，）
 *    - L4: （ TracerPid）
 * 
 * 2.  Frida （5 ）：
 *    - （27042-27045 + Custom）
 *    - /proc/self/maps 
 *    - （frida-server/frida-agent）
 *    - （ Frida ）
 *    - （ gum-js-loop/gmain ）
 * 
 * 3.  Xposed/LSPosed ：
 *    - （XposedBridge ）
 *    - ART  Hook （）
 *    - （ Xposed ）
 * 
 * 4. Magisk/Shamiko ：
 *    - （/proc/self/mountinfo）
 *    - （ Native ）
 *    - MagiskHide 
 * 
 * 5.  Dump：
 *    - mprotect 
 *    - inotify  /proc/self/maps
 * 
 * 6. ：
 *    - WindowManager.LayoutParams.FLAG_SECURE
 */
class AntiReverseEngine(private val context: Context) {
    
    companion object {
        private const val TAG = "AntiReverseEngine"
    }
    
    /**
     * 
     */
    data class AntiReverseConfig(
        val multiLayerAntiDebug: Boolean = true,
        val advancedFridaDetection: Boolean = true,
        val deepXposedDetection: Boolean = true,
        val magiskDetection: Boolean = false,
        val antiMemoryDump: Boolean = false,
        val antiScreenCapture: Boolean = false
    )
    
    /**
     *  APK
     */
    fun writeAntiReverseConfig(zipOut: ZipOutputStream, config: AntiReverseConfig) {
        AppLogger.d(TAG, "")
        
        val configData = generateAntiReverseConfigData(config)
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/anti_reverse.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(configData)
        zipOut.closeEntry()
        
        // Note
        if (config.multiLayerAntiDebug) {
            writeAntiDebugCheckpoints(zipOut)
        }
        
        //  Frida 
        if (config.advancedFridaDetection) {
            writeFridaSignatures(zipOut)
        }
        
        //  Xposed 
        if (config.deepXposedDetection) {
            writeXposedDetectionConfig(zipOut)
        }
        
        AppLogger.d(TAG, "")
    }
    
    /**
     * 
     */
    private fun generateAntiReverseConfigData(config: AntiReverseConfig): ByteArray {
        val data = ByteArrayOutputStream()
        
        // Note
        data.write(byteArrayOf(0x41, 0x52, 0x45, 0x56)) // "AREV"
        
        // Version
        data.write(byteArrayOf(0x00, 0x01))
        
        // Note
        var bitmap = 0
        if (config.multiLayerAntiDebug) bitmap = bitmap or 0x01
        if (config.advancedFridaDetection) bitmap = bitmap or 0x02
        if (config.deepXposedDetection) bitmap = bitmap or 0x04
        if (config.magiskDetection) bitmap = bitmap or 0x08
        if (config.antiMemoryDump) bitmap = bitmap or 0x10
        if (config.antiScreenCapture) bitmap = bitmap or 0x20
        data.write(byteArrayOf(bitmap.toByte()))
        
        // （）
        data.write(byteArrayOf(0x00, 0x00, 0x0B, 0xB8.toByte())) // 3000ms
        
        // （）
        data.write(byteArrayOf(0x00, 0x00, 0x03, 0xE8.toByte())) // ±1000ms
        
        // Note
        if (config.multiLayerAntiDebug) {
            // 4 
            data.write(byteArrayOf(0x04))
            // Note
            data.write(byteArrayOf(
                0x01, // L1: ptrace
                0x02, // L2: timing
                0x03, // L3: signal
                0x04  // L4: thread monitor
            ))
            // （）
            data.write(byteArrayOf(0x00, 0x00, 0x27, 0x10)) // 10000ns
        }
        
        // Note
        val padding = ByteArray(24)
        SecureRandom().nextBytes(padding)
        data.write(padding)
        
        return data.toByteArray()
    }
    
    /**
     * 
     * ，，
     */
    private fun writeAntiDebugCheckpoints(zipOut: ZipOutputStream) {
        val checkpoints = ByteArrayOutputStream()
        
        // Note
        checkpoints.write(byteArrayOf(0x43, 0x4B, 0x50, 0x54)) // "CKPT"
        
        // Note
        val pointCount = 8
        checkpoints.write(byteArrayOf(pointCount.toByte()))
        
        // ：
        // - （ptrace/timing/signal/thread）
        // - （onCreate/onResume/delay/random）
        // - （native/java/mixed）
        val checkPointTypes = byteArrayOf(
            0x01, 0x01, 0x01,  // ptrace, onCreate, native
            0x02, 0x02, 0x02,  // timing, onResume, java
            0x03, 0x03, 0x03,  // signal, delay(3s), native
            0x04, 0x04, 0x01,  // thread, random, native
            0x01, 0x04, 0x03,  // ptrace, random, mixed
            0x02, 0x01, 0x02,  // timing, onCreate, java
            0x03, 0x02, 0x03,  // signal, onResume, native
            0x04, 0x03, 0x03   // thread, delay(5s), mixed
        )
        checkpoints.write(checkPointTypes)
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/debug_checkpoints.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(checkpoints.toByteArray())
        zipOut.closeEntry()
    }
    
    /**
     *  Frida 
     *  Frida 
     */
    private fun writeFridaSignatures(zipOut: ZipOutputStream) {
        val sigs = ByteArrayOutputStream()
        
        // Note
        sigs.write(byteArrayOf(0x46, 0x52, 0x49, 0x44)) // "FRID"
        
        // Note
        val fridaPorts = intArrayOf(27042, 27043, 27044, 27045, 4444)
        sigs.write(fridaPorts.size.toByte().toInt())
        fridaPorts.forEach { port ->
            sigs.write(byteArrayOf((port shr 8).toByte(), port.toByte()))
        }
        
        // Note
        val memoryPatterns = listOf(
            "LIBFRIDA", "frida-agent", "frida-gadget",
            "gum-js-loop", "gmain", "linjector",
            "frida_agent_main", "frida_server",
            "re.frida.server", "frida-helper"
        )
        sigs.write(memoryPatterns.size.toByte().toInt())
        memoryPatterns.forEach { pattern ->
            val bytes = pattern.toByteArray()
            sigs.write(bytes.size.toByte().toInt())
            sigs.write(bytes)
        }
        
        // Note
        val threadPatterns = listOf(
            "gum-js-loop", "gmain", "gdbus",
            "frida", "agent", "linjector"
        )
        sigs.write(threadPatterns.size.toByte().toInt())
        threadPatterns.forEach { pattern ->
            val bytes = pattern.toByteArray()
            sigs.write(bytes.size.toByte().toInt())
            sigs.write(bytes)
        }
        
        // Note
        val filePaths = listOf(
            "/data/local/tmp/frida-server",
            "/data/local/tmp/re.frida.server",
            "/data/local/tmp/frida-agent.so",
            "/data/local/tmp/frida-agent-32.so",
            "/data/local/tmp/frida-agent-64.so"
        )
        sigs.write(filePaths.size.toByte().toInt())
        filePaths.forEach { path ->
            val bytes = path.toByteArray()
            sigs.write(bytes.size.toByte().toInt())
            sigs.write(bytes)
        }
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/frida_sigs.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(sigs.toByteArray())
        zipOut.closeEntry()
    }
    
    /**
     *  Xposed 
     */
    private fun writeXposedDetectionConfig(zipOut: ZipOutputStream) {
        val config = ByteArrayOutputStream()
        
        // Note
        config.write(byteArrayOf(0x58, 0x50, 0x4F, 0x53)) // "XPOS"
        
        // Note
        val classNames = listOf(
            "de.robv.android.xposed.XposedBridge",
            "de.robv.android.xposed.XposedHelpers",
            "de.robv.android.xposed.XC_MethodHook",
            "de.robv.android.xposed.XC_MethodReplacement",
            "de.robv.android.xposed.callbacks.XC_LoadPackage",
            "org.lsposed.lspd.core.Main",
            "io.github.libxposed.api.XposedModule",
            "com.elderdrivers.riru.edxp.core.Main"
        )
        config.write(classNames.size.toByte().toInt())
        classNames.forEach { className ->
            val bytes = className.toByteArray()
            config.write(byteArrayOf((bytes.size shr 8).toByte(), bytes.size.toByte()))
            config.write(bytes)
        }
        
        // Note
        val paths = listOf(
            "/system/framework/XposedBridge.jar",
            "/system/bin/app_process.orig",
            "/data/adb/lspd",
            "/data/adb/modules/zygisk_lsposed",
            "/data/adb/modules/riru_lsposed",
            "/data/adb/modules/edxposed",
            "/data/data/org.lsposed.manager",
            "/data/data/de.robv.android.xposed.installer"
        )
        config.write(paths.size.toByte().toInt())
        paths.forEach { path ->
            val bytes = path.toByteArray()
            config.write(byteArrayOf((bytes.size shr 8).toByte(), bytes.size.toByte()))
            config.write(bytes)
        }
        
        // ART Hook 
        config.write(byteArrayOf(0x01)) // Enable ART method entry point 
        config.write(byteArrayOf(0x01)) // Enable
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/xposed_detect.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(config.toByteArray())
        zipOut.closeEntry()
    }
}

