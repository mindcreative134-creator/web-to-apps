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
 * ：
 * 
 * 1. （）：
 *    - CPU （ARM vs x86 ）
 *    - （//）
 *    - /（Back）
 *    - GPU （OpenGL ES ）
 *    - /WiFi 
 *    - IMEI/IMSI 
 * 
 * 2. ：
 *    - VirtualXposed /  
 *    - Parallel Space / Dual Space 
 *    - VMOS / x8sandbox 
 *    - （）
 *    - uid/gid 
 * 
 * 3. USB ：
 *    - Settings.Global.ADB_ENABLED
 *    - USB 
 *    - ADB over WiFi（5555 ）
 * 
 * 4. VPN/：
 *    - NetworkInterface （tun0/ppp0）
 *    - ConnectivityManager VPN 
 *    - Settings
 *    - HTTP_PROXY 
 * 
 * 5. ：
 *    - Settings.Global.DEVELOPMENT_SETTINGS_ENABLED
 *    - /GPU 
 */
class EnvironmentDetector(private val context: Context) {
    
    companion object {
        private const val TAG = "EnvironmentDetector"
    }
    
    /**
     * 
     */
    data class EnvironmentConfig(
        val advancedEmulatorDetection: Boolean = false,
        val virtualAppDetection: Boolean = true,
        val usbDebuggingDetection: Boolean = false,
        val vpnDetection: Boolean = false,
        val developerOptionsDetection: Boolean = false
    )
    
    /**
     *  APK
     */
    fun writeEnvironmentConfig(zipOut: ZipOutputStream, config: EnvironmentConfig) {
        AppLogger.e(TAG, "")
        
        val configData = generateEnvironmentConfigData(config)
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/env_detect.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(configData)
        zipOut.closeEntry()
        
        // Note
        if (config.advancedEmulatorDetection) {
            writeEmulatorFingerprints(zipOut)
        }
        
        // App
        if (config.virtualAppDetection) {
            writeVirtualAppSignatures(zipOut)
        }
        
        AppLogger.e(TAG, "")
    }
    
    /**
     * 
     */
    private fun generateEnvironmentConfigData(config: EnvironmentConfig): ByteArray {
        val data = ByteArrayOutputStream()
        
        // Note
        data.write(byteArrayOf(0x45, 0x4E, 0x56, 0x44)) // "ENVD"
        
        // Version
        data.write(byteArrayOf(0x00, 0x01))
        
        // Note
        var bitmap = 0
        if (config.advancedEmulatorDetection) bitmap = bitmap or 0x01
        if (config.virtualAppDetection) bitmap = bitmap or 0x02
        if (config.usbDebuggingDetection) bitmap = bitmap or 0x04
        if (config.vpnDetection) bitmap = bitmap or 0x08
        if (config.developerOptionsDetection) bitmap = bitmap or 0x10
        data.write(byteArrayOf(bitmap.toByte()))
        
        // Note
        if (config.advancedEmulatorDetection) {
            // Note
            data.write(byteArrayOf(0x06)) // 6 
            // （）
            data.write(byteArrayOf(
                0x14, // CPU : 20 
                0x19, // : 25 
                0x0F, // : 15 
                0x0A, // GPU : 10 
                0x14, // : 20 
                0x0A  // IMEI/IMSI: 10 
            ))
            // （ 100，）
            data.write(byteArrayOf(0x3C)) // 60 
            
            // Note
            data.write(byteArrayOf(
                0x00, 0x0A, // : 10
                0x00, 0x64  // : 100ms
            ))
        }
        
        // VPN 
        if (config.vpnDetection) {
            // VPN 
            val vpnInterfaces = listOf("tun0", "ppp0", "pptp0", "l2tp0", "ipsec0")
            data.write(vpnInterfaces.size.toByte().toInt())
            vpnInterfaces.forEach { iface ->
                val bytes = iface.toByteArray()
                data.write(bytes.size.toByte().toInt())
                data.write(bytes)
            }
        }
        
        // Note
        val padding = ByteArray(16)
        SecureRandom().nextBytes(padding)
        data.write(padding)
        
        return data.toByteArray()
    }
    
    /**
     * 
     */
    private fun writeEmulatorFingerprints(zipOut: ZipOutputStream) {
        val fps = ByteArrayOutputStream()
        
        // Note
        fps.write(byteArrayOf(0x45, 0x4D, 0x46, 0x50)) // "EMFP"
        
        //  Build 
        val buildFingerprints = listOf(
            // Build.FINGERPRINT
            "generic", "unknown", "sdk_gphone", "vbox86",
            // Build.MODEL
            "google_sdk", "Emulator", "Android SDK built for x86",
            "Droid4X", "TiantianVM", "Andy",
            // Build.MANUFACTURER
            "Genymotion", "unknown",
            // Build.HARDWARE
            "goldfish", "ranchu", "vbox86",
            // Build.PRODUCT
            "google_sdk", "sdk_x86", "vbox86p", "nox"
        )
        fps.write(byteArrayOf((buildFingerprints.size shr 8).toByte(), buildFingerprints.size.toByte()))
        buildFingerprints.forEach { fp ->
            val bytes = fp.toByteArray()
            fps.write(bytes.size.toByte().toInt())
            fps.write(bytes)
        }
        
        // Note
        val emulatorFiles = listOf(
            "/dev/socket/qemud", "/dev/qemu_pipe",
            "/system/lib/libc_malloc_debug_qemu.so",
            "/sys/qemu_trace", "/system/bin/qemu-props",
            "/dev/goldfish_pipe", "/dev/vboxguest",
            "/dev/vboxuser", "/system/lib/vboxsf.ko",
            "/fstab.nox", "/init.nox.rc",
            "/ueventd.nox.rc", "/fstab.ttVM_x86",
            "/init.ttVM_x86.rc"
        )
        fps.write(byteArrayOf((emulatorFiles.size shr 8).toByte(), emulatorFiles.size.toByte()))
        emulatorFiles.forEach { file ->
            val bytes = file.toByteArray()
            fps.write(bytes.size.toByte().toInt())
            fps.write(bytes)
        }
        
        //  CPU 
        val cpuFeatures = listOf(
            "hypervisor", "vmx", "svm", "hvm"
        )
        fps.write(cpuFeatures.size.toByte().toInt())
        cpuFeatures.forEach { feature ->
            val bytes = feature.toByteArray()
            fps.write(bytes.size.toByte().toInt())
            fps.write(bytes)
        }
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/emu_fps.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(fps.toByteArray())
        zipOut.closeEntry()
    }
    
    /**
     * App
     */
    private fun writeVirtualAppSignatures(zipOut: ZipOutputStream) {
        val sigs = ByteArrayOutputStream()
        
        // Note
        sigs.write(byteArrayOf(0x56, 0x41, 0x50, 0x50)) // "VAPP"
        
        // AppPackage Name
        val virtualApps = listOf(
            // VirtualXposed
            "io.va.exposed", "com.lbe.parallel.intl",
            // Note
            "me.weishu.exp", "me.weishu.freeform",
            // Parallel Space
            "com.lbe.parallel.intl", "com.parallel.space.lite",
            // Dual Space
            "com.ludashi.dualspace", "com.excelliance.dualaid",
            // VMOS
            "com.vmos.pro", "com.vmos.lite",
            // x8sandbox
            "com.x8bit.biern",
            // App
            "com.applisto.appcloner", "com.applisto.appcloner.cloned",
            // Note
            "com.bly.dkplat", "info.cloneapp.mochat.in.goast",
            "com.oasisfeng.island"
        )
        sigs.write(byteArrayOf((virtualApps.size shr 8).toByte(), virtualApps.size.toByte()))
        virtualApps.forEach { pkg ->
            val bytes = pkg.toByteArray()
            sigs.write(byteArrayOf((bytes.size shr 8).toByte(), bytes.size.toByte()))
            sigs.write(bytes)
        }
        
        // Note
        val virtualPaths = listOf(
            "/data/data/io.va.exposed",
            "/data/user/0/io.va.exposed",
            "/data/data/com.lbe.parallel.intl",
            "/storage/emulated/0/parallel_intl"
        )
        sigs.write(virtualPaths.size.toByte().toInt())
        virtualPaths.forEach { path ->
            val bytes = path.toByteArray()
            sigs.write(bytes.size.toByte().toInt())
            sigs.write(bytes)
        }
        
        // Note
        //  getFilesDir() Back
        sigs.write(byteArrayOf(0x01)) // Enable
        sigs.write(byteArrayOf(0x04)) // : 4
        
        val entry = ZipEntry("assets/${AppHardeningEngine.HARDENING_ASSETS_DIR}/vapp_sigs.dat")
        zipOut.putNextEntry(entry)
        zipOut.write(sigs.toByteArray())
        zipOut.closeEntry()
    }
}

