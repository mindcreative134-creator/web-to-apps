package com.webtoapp.core.disguise

import android.annotation.SuppressLint
import android.content.Context
import com.webtoapp.core.logging.AppLogger

/**
 * AppDisguise v2.0
 * 
 * ## Icon Storm 
 * 
 * ： Android  activity-alias  MAIN/LAUNCHER intent-filter
 * Icon。 alias  Launcher App。
 * 
 * ### 
 * ```
 * DisguiseConfig.multiLauncherIcons = N
 *     ↓ (APK Build Time)
 * AxmlRebuilder.addActivityAliases(N-1)
 *     ↓ (For each i in 1..N-1)
 *     <activity-alias
 *         android:name=".LauncherAlias{i}"
 *         android:targetActivity="com.webtoapp.ui.shell.ShellActivity"
 *         android:exported="true">
 *         <intent-filter>
 *             <action android:name="android.intent.action.MAIN" />
 *             <category android:name="android.intent.category.LAUNCHER" />
 *         </intent-filter>
 *     </activity-alias>
 *     ↓ (Install Time)
 * PackageManager  LAUNCHER intent-filter
 *     ↓
 * Launcher  entry CreateIcon
 * ```
 * 
 * ### Launcher 
 * 
 * Android Launcher ( Pixel Launcher, One UI Home, MIUI Home) AppIcon：
 * 1. ****: PackageManagerService  manifest， LAUNCHER category
 * 2. ****: LauncherApps.getActivityList() Back ActivityInfo
 * 3. ****:  ActivityInfo Create ShortcutInfo 
 * 
 * Icon (500+) ：
 * - PMS  manifest 
 * - Launcher  RecyclerView/GridView IconCreate ViewHolder
 * - Icon Bitmap 
 * -  Launcher  SQLite ， INSERT  I/O 
 * 
 *  Android ，。
 */
@SuppressLint("StaticFieldLeak")
class AppDisguiseManager(private val context: Context) {
    
    companion object {
        private const val TAG = "AppDisguiseManager"
        
        @Volatile
        private var instance: AppDisguiseManager? = null
        
        fun getInstance(context: Context): AppDisguiseManager {
            return instance ?: synchronized(this) {
                instance ?: AppDisguiseManager(context.applicationContext).also { instance = it }
            }
        }
        
        /**
         * 
         */
        fun release() {
            instance = null
        }
        
        /**
         * Icon
         *  Icon Storm  randomizeNames 
         * 
         * App Name
         */
        private val FAKE_APP_NAMES = listOf(
            "Settings", "System UI", "Google Play", "Chrome", "Camera",
            "Gallery", "Messages", "Phone", "Calendar", "Clock",
            "Calculator", "Files", "Music", "Maps", "Photos",
            "Gmail", "YouTube", "Drive", "Contacts", "Weather",
            "Notes", "Recorder", "Translate", "Lens", "Wallet",
            "Health", "Fitness", "Podcasts", "News", "Books",
            "Meet", "Chat", "Duo", "Sheets", "Docs",
            "Slides", "Keep", "Tasks", "Home", "Store",
            "Security", "Cleaner", "Manager", "Monitor", "Scanner",
            "Backup", "Updater", "Launcher", "Finder", "Browser"
        )
        
        /**
         *  i  alias 
         * 
         * @param index alias  (1-based)
         * @param appName App
         * @param randomize 
         * @param prefix Custom ( appName)
         */
        fun generateAliasLabel(
            index: Int,
            appName: String,
            randomize: Boolean,
            prefix: String
        ): String {
            return when {
                randomize -> {
                    // Loop，
                    val baseName = FAKE_APP_NAMES[index % FAKE_APP_NAMES.size]
                    if (index > FAKE_APP_NAMES.size) "$baseName ${index / FAKE_APP_NAMES.size + 1}" else baseName
                }
                prefix.isNotEmpty() -> "$prefix $index"
                else -> appName
            }
        }
    }
    
    /**
     * CurrentAppPackage Name
     * Export APK 
     */
    fun getCurrentPackageName(): String {
        return context.packageName
    }
    
    /**
     * Current Shell 
     * Shell Export APK 
     */
    fun isRunningInShellMode(): Boolean {
        return try {
            // Export APK Package Name com.webtoapp
            context.packageName != "com.webtoapp"
        } catch (e: Exception) {
            AppLogger.d(TAG, " Shell Failed", e)
            false
        }
    }
    
    /**
     * Icon：
     * 
     * Icon AndroidManifest  activity-alias ，
     * Icon，None。
     * 
     * ：
     * -  DisguiseConfig Settings multiLauncherIcons 
     * - Build APK ，AxmlRebuilder  activity-alias
     * -  alias  MAIN/LAUNCHER intent-filter，Icon
     * 
     * v2.0 ：
     * - NoneIcon (Icon Storm)
     * -  (Normal → Research)
     * - Icon
     * - Custom
     * - 
     */
    fun getMultiIconInfo(): String {
        return "Icon activity-alias ， APK Build。v2.0 None。"
    }
    
    /**
     * Icon
     */
    fun assessDeviceImpact(iconCount: Int): DeviceImpactReport {
        val aliasCount = (iconCount - 1).coerceAtLeast(0)
        val manifestOverheadKb = (aliasCount * 520L) / 1024
        val impactLevel = DisguiseConfig.assessImpactLevel(iconCount)
        
        return DeviceImpactReport(
            iconCount = iconCount,
            aliasCount = aliasCount,
            manifestOverheadKb = manifestOverheadKb,
            impactLevel = impactLevel,
            expectedLauncherLag = when (impactLevel) {
                0 -> "None"
                1 -> "Unnoticeable"
                2 -> "Brief stutter on install"
                3 -> "1-5 seconds scroll lag"
                4 -> "10-30 seconds freeze, possible ANR"
                else -> "Device may become unresponsive, reboot required"
            },
            estimatedInstallTime = when {
                aliasCount < 50 -> "Normal"
                aliasCount < 500 -> "+${aliasCount / 100} seconds"
                aliasCount < 2000 -> "+${aliasCount / 50} seconds"
                else -> "Minutes (PMS parsing bottleneck)"
            }
        )
    }
    
    /**
     * 
     */
    data class DeviceImpactReport(
        val iconCount: Int,
        val aliasCount: Int,
        val manifestOverheadKb: Long,
        val impactLevel: Int,
        val expectedLauncherLag: String,
        val estimatedInstallTime: String
    )
}



