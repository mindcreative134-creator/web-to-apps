package com.webtoapp.core.perf

import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.*

/**
 * C + Kotlin 
 *
 * ##  (C native)
 * - CPU big.LITTLE  → 
 * -  (nice -8, URGENT_DISPLAY)
 * -  OOM score  → 
 * -  →  EMFILE
 * - I/O readahead → 
 * -  → 
 *
 * ## Android  (Kotlin)
 * - Window flags: FLAG_HARDWARE_ACCELERATED, FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
 * - WebView 
 * - GC  →  GC 
 * - Activity  →  GPU 
 * - WebView  + 
 * -  → >80°C Disable/
 *
 * ## 
 * ```kotlin
 * // Application.onCreate()
 * SystemPerfOptimizer.initSystem(this)
 *
 * // Activity.onCreate()
 * SystemPerfOptimizer.optimizeActivity(activity)
 *
 * // WebViewManager  WebView 
 * SystemPerfOptimizer.optimizeWebViewRuntime(webView)
 * ```
 */
object SystemPerfOptimizer {

    private const val TAG = "SysPerfOpt"

    @Volatile
    private var initialized = false

    @Volatile
    private var systemOptimized = false

    @Volatile
    private var isThrottling = false

    //  profile 
    @Volatile
    private var cachedProfile: SystemProfile? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     *  profile 
     */
    data class SystemProfile(
        val numCores: Int,
        val numBigCores: Int,
        val numLittleCores: Int,
        val totalRamMb: Int,
        val freeRamMb: Int,
        val maxCpuFreqMhz: Int,
        val maxThermalTempC: Int,
        val fdLimit: Int,
        val uptimeSec: Int
    ) {
        /** : 0=, 1=, 2= */
        val performanceTier: Int
            get() = when {
                totalRamMb >= 6000 && maxCpuFreqMhz >= 2500 && numBigCores >= 4 -> 2
                totalRamMb >= 3000 && maxCpuFreqMhz >= 1800 -> 1
                else -> 0
            }

        val isLowEnd: Boolean get() = performanceTier == 0
        val isHighEnd: Boolean get() = performanceTier == 2
    }

    // ====================  ====================

    /**
     *  ( Application.onCreate )
     *
     * :
     * 1.  C 
     * 2.  (CPU, FD, OOM score, nice)
     * 3. Build profile ()
     * 4. 
     */
    fun initSystem(context: Context) {
        if (initialized) return
        initialized = true

        scope.launch {
            try {
                // 1. C 
                if (NativeSysOptimizer.isAvailable()) {
                    val count = NativeSysOptimizer.optimizeSystem()
                    AppLogger.i(TAG, "System optimization: $count items succeeded")
                    systemOptimized = true

                    // 2. Build profile
                    cachedProfile = NativeSysOptimizer.getSystemProfile()
                    cachedProfile?.let { prof ->
                        AppLogger.i(TAG, "System profile: " +
                            "${prof.numCores} cores (${prof.numBigCores}B+${prof.numLittleCores}L), " +
                            "${prof.totalRamMb}MB RAM, " +
                            "${prof.maxCpuFreqMhz}MHz max, " +
                            "${prof.maxThermalTempC}°C, " +
                            "tier=${prof.performanceTier}")
                    }
                } else {
                    AppLogger.w(TAG, "Native system optimizer not available")
                }

                // 3. UI 
                mainHandler.post {
                    boostUiThread()
                }

                // 4. 
                startThermalMonitor()

            } catch (e: Exception) {
                AppLogger.e(TAG, "System init failed", e)
            }
        }
    }

    /**
     * Activity  ( onCreate )
     */
    fun optimizeActivity(activity: Activity) {
        try {
            // 1. Window 
            activity.window.apply {
                addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
                addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

                //  GPU 
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                }
            }

            // 2. Disable
            val profile = cachedProfile
            if (profile != null && profile.isLowEnd) {
                try {
                    activity.window.setWindowAnimations(0)
                    AppLogger.d(TAG, "Window animations disabled (low-end device)")
                } catch (e: Exception) {
                    // ignore
                }
            }

            // 3.  UI 
            if (NativeSysOptimizer.isAvailable()) {
                NativeSysOptimizer.bindToBigCores()
            }

            AppLogger.d(TAG, "Activity optimized: ${activity.javaClass.simpleName}")

        } catch (e: Exception) {
            AppLogger.w(TAG, "Activity optimization failed", e)
        }
    }

    /**
     * WebView 
     * - 
     * - 
     * -  DOM cache
     */
    fun optimizeWebViewRuntime(webView: WebView) {
        try {
            val profile = cachedProfile

            webView.settings.apply {
                // Note
                when (profile?.performanceTier) {
                    0 -> {
                        // : 
                        @Suppress("DEPRECATION")
                        setRenderPriority(android.webkit.WebSettings.RenderPriority.HIGH)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            offscreenPreRaster = false  //  ()
                        }
                        // DOM  (setAppCacheMaxSize )
                    }
                    1 -> {
                        // : 
                        @Suppress("DEPRECATION")
                        setRenderPriority(android.webkit.WebSettings.RenderPriority.HIGH)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            offscreenPreRaster = true
                        }
                    }
                    2 -> {
                        // : 
                        @Suppress("DEPRECATION")
                        setRenderPriority(android.webkit.WebSettings.RenderPriority.HIGH)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            offscreenPreRaster = true
                        }
                    }
                }
            }

            // Note
            webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

            // , 
            if (isThrottling) {
                webView.setLayerType(View.LAYER_TYPE_NONE, null)  //  GPU 
                AppLogger.w(TAG, "WebView GPU layer disabled (thermal throttling)")
            }

        } catch (e: Exception) {
            AppLogger.w(TAG, "WebView runtime optimization failed", e)
        }
    }

    // ====================  ====================

    /**
     * 
     *  30  CPU , 
     */
    private fun startThermalMonitor() {
        scope.launch {
            while (isActive) {
                try {
                    delay(30_000)  // 30 

                    if (!NativeSysOptimizer.isAvailable()) continue

                    val temp = NativeSysOptimizer.getMaxThermalTemp()
                    if (temp > 0) {
                        val wasThrottling = isThrottling
                        isThrottling = temp >= 80  // 80°C 

                        if (isThrottling && !wasThrottling) {
                            AppLogger.w(TAG, "Thermal throttling ON: ${temp}°C")
                            //  JS 
                            mainHandler.post {
                                // , WebView inject 
                            }
                        } else if (!isThrottling && wasThrottling) {
                            AppLogger.i(TAG, "Thermal throttling OFF: ${temp}°C")
                        }
                    }
                } catch (e: Exception) {
                    // Note
                }
            }
        }
    }

    // ====================  ====================

    /**  UI  */
    private fun boostUiThread() {
        try {
            // Android  API
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_DISPLAY)
            AppLogger.d(TAG, "UI thread priority: URGENT_DISPLAY")
        } catch (e: Exception) {
            AppLogger.w(TAG, "UI thread boost failed", e)
        }
    }

    // ==================== WebView  ====================

    /**
     * Settings WebView 
     * Default, 
     */
    fun getOptimalCacheSize(context: Context): Long {
        val profile = cachedProfile
        val baseSize = when (profile?.performanceTier) {
            0 -> 50L * 1024 * 1024      // : 50MB
            1 -> 100L * 1024 * 1024     // : 100MB
            2 -> 200L * 1024 * 1024     // : 200MB
            else -> 100L * 1024 * 1024  // Default: 100MB
        }

        // ,  10%
        return try {
            val cacheDir = context.cacheDir
            val usableSpace = cacheDir.usableSpace
            minOf(baseSize, usableSpace / 10)
        } catch (e: Exception) {
            baseSize
        }
    }

    // ==================== I/O  ====================

    /**
     * 
     *  Application , 
     */
    fun readaheadCriticalFiles(context: Context) {
        if (!NativeSysOptimizer.isAvailable()) return

        scope.launch {
            try {
                // WebView  ( ~30-50MB, readahead )
                val webviewPath = "/system/app/WebViewGoogle/WebViewGoogle.apk"
                val webviewAlt = "/system/app/Chrome/Chrome.apk"
                if (java.io.File(webviewPath).exists()) {
                    NativeSysOptimizer.readaheadFile(webviewPath)
                } else if (java.io.File(webviewAlt).exists()) {
                    NativeSysOptimizer.readaheadFile(webviewAlt)
                }

                // App  (SQLite WAL )
                val dbPath = context.getDatabasePath("webtoapp.db")?.absolutePath
                if (dbPath != null && java.io.File(dbPath).exists()) {
                    NativeSysOptimizer.readaheadFile(dbPath)
                    // WAL 
                    val walPath = "$dbPath-wal"
                    if (java.io.File(walPath).exists()) {
                        NativeSysOptimizer.readaheadFile(walPath)
                    }
                }

                AppLogger.d(TAG, "Critical file readahead completed")
            } catch (e: Exception) {
                // Failed
            }
        }
    }

    // ====================  ====================

    /**  profile */
    fun getProfile(): SystemProfile? = cachedProfile

    /**  */
    fun isThermalThrottling(): Boolean = isThrottling

    /**  */
    fun getPerformanceTier(): Int = cachedProfile?.performanceTier ?: 1

    /**
     *  (Application.onTerminate)
     */
    fun release() {
        scope.cancel()
        AppLogger.d(TAG, "SystemPerfOptimizer released")
    }
}


