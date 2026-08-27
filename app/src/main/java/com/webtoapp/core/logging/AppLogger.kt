package com.webtoapp.core.logging

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.Process
import android.util.Log
import com.webtoapp.util.threadLocalCompat
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * App
 * 
 * ：
 * 1. App
 * 2. （）
 * 3. （VERBOSE/DEBUG/INFO/WARN/ERROR/FATAL）
 * 4. （/UI///WebView）
 * 5. ，
 * 6. 
 * 7. 
 * 
 * ：/data/data/[Package Name]/files/logs/run_[].log
 * 
 * ：
 * ```kotlin
 * // （ Application.onCreate ）
 * AppLogger.init(applicationContext)
 * 
 * // 
 * AppLogger.i("MainActivity", "")
 * AppLogger.d("Network", " URL: https://example.com")
 * AppLogger.e("Database", "Failed", exception)
 * 
 * // 
 * AppLogger.lifecycle("MainActivity", "onCreate")
 * 
 * // 
 * AppLogger.userAction("CreateApp", "appName=TestApp, url=https://example.com")
 * 
 * // App
 * AppLogger.shutdown()
 * ```
 */
@SuppressLint("StaticFieldLeak")
object AppLogger {
    
    private const val TAG = "AppLogger"
    private const val LOG_DIR_NAME = "logs"
    private const val LOG_FILE_PREFIX = "run_"
    private const val LOG_FILE_EXTENSION = ".log"
    private const val MAX_LOG_FILES = 20  // 20
    private const val MAX_LOG_SIZE = 10 * 1024 * 1024L  // 10MB
    private const val FLUSH_INTERVAL_MS = 3000L  // 3Refresh
    private const val MAX_BUFFER_SIZE = 100  // 
    
    // Note
    enum class Level(val value: Int, val label: String) {
        VERBOSE(0, "V"),
        DEBUG(1, "D"),
        INFO(2, "I"),
        WARN(3, "W"),
        ERROR(4, "E"),
        FATAL(5, "F")
    }
    
    // Note
    enum class Category(val label: String) {
        SYSTEM("SYSTEM"),           // 
        LIFECYCLE("LIFECYCLE"),     // 
        UI("UI"),                   // UI 
        USER_ACTION("USER_ACTION"), // 
        NETWORK("NETWORK"),         // 
        DATABASE("DATABASE"),       // 
        WEBVIEW("WEBVIEW"),         // WebView 
        APK_BUILD("APK_BUILD"),     // APK Build
        EXTENSION("EXTENSION"),     // Extension Modules
        AI("AI"),                   // AI 
        CRYPTO("CRYPTO"),           // 
        MEDIA("MEDIA"),             // 
        FILE("FILE"),               // 
        GENERAL("GENERAL")          // 
    }
    
    private var context: Context? = null
    private var logFile: File? = null
    private var logDir: File? = null
    private var sessionId: String = ""
    private var startTime: Long = 0
    
    private val isInitialized = AtomicBoolean(false)
    private val isShutdown = AtomicBoolean(false)
    
    // Note
    private val logBuffer = ConcurrentLinkedQueue<String>()
    private val executor = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "AppLogger-Writer").apply { isDaemon = true }
    }
    
    // ThreadLocal to ensure thread safety — SimpleDateFormat is not thread-safe
    private val dateFormat = threadLocalCompat {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    }
    private val fileNameFormat = threadLocalCompat {
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    }
    
    // （）
    var minLevel: Level = Level.VERBOSE
    
    //  Logcat
    var logToLogcat: Boolean = true
    
    /**
     * 
     *  Application.onCreate() 
     */
    @Synchronized
    fun init(context: Context) {
        if (isInitialized.get()) {
            Log.w(TAG, "AppLogger already initialized")
            return
        }
        
        try {
            this.context = context.applicationContext
            this.startTime = System.currentTimeMillis()
            this.sessionId = generateSessionId()
            
            // Create
            logDir = File(context.filesDir, LOG_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }
            
            // CreateCurrent
            val timestamp = fileNameFormat.get()!!.format(Date(startTime))
            logFile = File(logDir, "$LOG_FILE_PREFIX$timestamp$LOG_FILE_EXTENSION")
            
            // Note
            cleanOldLogs()
            
            // Settings
            setupCrashHandler()
            
            // Refresh
            startFlushTask()
            
            isInitialized.set(true)
            
            // Note
            writeStartupInfo()
            
            Log.d(TAG, "AppLogger initialized, log file: ${logFile?.absolutePath}")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AppLogger", e)
        }
    }
    
    /**
     * Close
     *  Application.onTerminate() App
     */
    @Synchronized
    fun shutdown() {
        if (!isInitialized.get() || isShutdown.get()) return
        
        try {
            isShutdown.set(true)
            
            // Note
            writeShutdownInfo()
            
            // Refresh
            flushBuffer()
            
            // Close
            executor.shutdown()
            executor.awaitTermination(5, TimeUnit.SECONDS)
            
            Log.d(TAG, "AppLogger shutdown completed")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error during AppLogger shutdown", e)
        }
    }
    
    // ====================  ====================
    
    /** Verbose  */
    fun v(tag: String, message: String, throwable: Throwable? = null) {
        log(Level.VERBOSE, Category.GENERAL, tag, message, throwable)
    }
    
    /** Debug  */
    fun d(tag: String, message: String, throwable: Throwable? = null) {
        log(Level.DEBUG, Category.GENERAL, tag, message, throwable)
    }
    
    /** Info  */
    fun i(tag: String, message: String, throwable: Throwable? = null) {
        log(Level.INFO, Category.GENERAL, tag, message, throwable)
    }
    
    /** Warn  */
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        log(Level.WARN, Category.GENERAL, tag, message, throwable)
    }
    
    /** Error  */
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        log(Level.ERROR, Category.GENERAL, tag, message, throwable)
    }
    
    /** Fatal （Error/） */
    fun f(tag: String, message: String, throwable: Throwable? = null) {
        log(Level.FATAL, Category.GENERAL, tag, message, throwable)
    }
    
    // ====================  ====================
    
    /**  */
    fun lifecycle(component: String, event: String, details: String = "") {
        val message = buildString {
            append("$component.$event")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.INFO, Category.LIFECYCLE, "Lifecycle", message)
    }
    
    /**  */
    fun userAction(action: String, details: String = "") {
        val message = buildString {
            append("Action: $action")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.INFO, Category.USER_ACTION, "UserAction", message)
    }
    
    /** UI  */
    fun ui(component: String, action: String, details: String = "") {
        val message = buildString {
            append("$component: $action")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.DEBUG, Category.UI, "UI", message)
    }
    
    /**  */
    fun network(action: String, url: String = "", details: String = "") {
        val message = buildString {
            append("$action")
            if (url.isNotEmpty()) append(" | URL: $url")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.DEBUG, Category.NETWORK, "Network", message)
    }
    
    /**  */
    fun database(operation: String, table: String = "", details: String = "") {
        val message = buildString {
            append("$operation")
            if (table.isNotEmpty()) append(" | Table: $table")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.DEBUG, Category.DATABASE, "Database", message)
    }
    
    /** WebView  */
    fun webView(action: String, url: String = "", details: String = "") {
        val message = buildString {
            append("$action")
            if (url.isNotEmpty()) append(" | URL: $url")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.DEBUG, Category.WEBVIEW, "WebView", message)
    }
    
    /** APK Build */
    fun apkBuild(step: String, details: String = "", error: Throwable? = null) {
        val level = if (error != null) Level.ERROR else Level.INFO
        val message = buildString {
            append("Step: $step")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(level, Category.APK_BUILD, "ApkBuild", message, error)
    }
    
    /** Extension Modules */
    fun extension(moduleName: String, action: String, details: String = "") {
        val message = buildString {
            append("Module: $moduleName | Action: $action")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.DEBUG, Category.EXTENSION, "Extension", message)
    }
    
    /** AI  */
    fun ai(provider: String, action: String, details: String = "") {
        val message = buildString {
            append("Provider: $provider | Action: $action")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.DEBUG, Category.AI, "AI", message)
    }
    
    /**  */
    fun crypto(operation: String, details: String = "", error: Throwable? = null) {
        val level = if (error != null) Level.ERROR else Level.DEBUG
        val message = buildString {
            append("Operation: $operation")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(level, Category.CRYPTO, "Crypto", message, error)
    }
    
    /**  */
    fun media(action: String, type: String = "", details: String = "") {
        val message = buildString {
            append("$action")
            if (type.isNotEmpty()) append(" | Type: $type")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.DEBUG, Category.MEDIA, "Media", message)
    }
    
    /**  */
    fun file(operation: String, path: String = "", details: String = "") {
        val message = buildString {
            append("$operation")
            if (path.isNotEmpty()) append(" | Path: $path")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.DEBUG, Category.FILE, "File", message)
    }
    
    /**  */
    fun system(event: String, details: String = "") {
        val message = buildString {
            append("Event: $event")
            if (details.isNotEmpty()) append(" | $details")
        }
        log(Level.INFO, Category.SYSTEM, "System", message)
    }
    
    // ====================  ====================
    
    /** Current */
    fun getLogFilePath(): String? = logFile?.absolutePath
    
    /**  */
    fun getLogDirPath(): String? = logDir?.absolutePath
    
    /** Current ID */
    fun getSessionId(): String = sessionId
    
    /**  */
    fun getAllLogFiles(): List<File> {
        return logDir?.listFiles()
            ?.filter { it.name.startsWith(LOG_FILE_PREFIX) && it.name.endsWith(LOG_FILE_EXTENSION) }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }
    
    /** Current */
    fun getLogContent(maxLines: Int = 1000): String {
        flushBuffer()  // Refresh
        return try {
            logFile?.let { file ->
                if (file.exists()) {
                    val lines = file.readLines()
                    val startIndex = maxOf(0, lines.size - maxLines)
                    lines.subList(startIndex, lines.size).joinToString("\n")
                } else {
                    ""
                }
            } ?: ""
        } catch (e: Exception) {
            "Failed: ${e.message}"
        }
    }
    
    /**  */
    fun getSessionDuration(): Long {
        return System.currentTimeMillis() - startTime
    }
    
    /** Refresh */
    fun flush() {
        flushBuffer()
    }
    
    // ====================  ====================
    
    private fun log(
        level: Level,
        category: Category,
        tag: String,
        message: String,
        throwable: Throwable? = null
    ) {
        if (!isInitialized.get() || isShutdown.get()) return
        if (level.value < minLevel.value) return
        
        try {
            val timestamp = dateFormat.get()!!.format(Date())
            val pid = Process.myPid()
            val tid = Process.myTid()
            
            val logLine = buildString {
                append("$timestamp ")
                append("$pid-$tid ")
                append("[${level.label}] ")
                append("[${category.label}] ")
                append("[$tag] ")
                append(message)
                if (throwable != null) {
                    append("\n")
                    append(getStackTraceString(throwable))
                }
            }
            
            // Note
            logBuffer.offer(logLine)
            
            // ERROR/FATAL Refresh，
            if (level.value >= Level.ERROR.value || logBuffer.size >= MAX_BUFFER_SIZE) {
                flushBuffer()
            }
            
            //  Logcat
            if (logToLogcat) {
                val logcatTag = "[$category] $tag"
                when (level) {
                    Level.VERBOSE -> Log.v(logcatTag, message, throwable)
                    Level.DEBUG -> Log.d(logcatTag, message, throwable)
                    Level.INFO -> Log.i(logcatTag, message, throwable)
                    Level.WARN -> Log.w(logcatTag, message, throwable)
                    Level.ERROR -> Log.e(logcatTag, message, throwable)
                    Level.FATAL -> Log.wtf(logcatTag, message, throwable)
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write log", e)
        }
    }
    
    private fun writeStartupInfo() {
        val separator = "═".repeat(70)
        val info = buildString {
            append("\n$separator\n")
            append("  App - WebToApp \n")
            append("$separator\n")
            append("   ID:      $sessionId\n")
            append("  :     ${dateFormat.get()!!.format(Date(startTime))}\n")
            append("  Package Name:         ${context?.packageName ?: "N/A"}\n")
            append("  Version:         ${getAppVersion()}\n")
            append("  :     ${Build.MANUFACTURER} ${Build.MODEL}\n")
            append("  AndroidVersion:  ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
            append("  :     ${Build.FINGERPRINT}\n")
            append("  CPU ABI:      ${Build.SUPPORTED_ABIS.joinToString(", ")}\n")
            append("  :     ${getAvailableMemory()} MB\n")
            append("  :   ${Runtime.getRuntime().maxMemory() / 1024 / 1024} MB\n")
            append("$separator\n\n")
        }
        
        writeDirectly(info)
    }
    
    private fun writeShutdownInfo() {
        val duration = getSessionDuration()
        val hours = duration / 3600000
        val minutes = (duration % 3600000) / 60000
        val seconds = (duration % 60000) / 1000
        
        val separator = "═".repeat(70)
        val info = buildString {
            append("\n$separator\n")
            append("  App\n")
            append("$separator\n")
            append("   ID:      $sessionId\n")
            append("  :     ${dateFormat.get()!!.format(Date())}\n")
            append("  :     ${hours}h ${minutes}m ${seconds}s\n")
            append("  Current:     ${getUsedMemory()} MB\n")
            append("$separator\n")
        }
        
        writeDirectly(info)
    }
    
    private fun setupCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val separator = "!".repeat(70)
                val crashInfo = buildString {
                    append("\n$separator\n")
                    append("  !! App !!\n")
                    append("$separator\n")
            append("  :       ${dateFormat.get()!!.format(Date())}\n")
                    append("   ID:    $sessionId\n")
                    @Suppress("DEPRECATION")
                    append("  :       ${thread.name} (id=${thread.id})\n")
                    append("  :   ${throwable.javaClass.name}\n")
                    append("  :   ${throwable.message}\n")
                    append("  :\n")
                    append(getStackTraceString(throwable))
                    append("\n$separator\n")
                }
                
                // （）
                writeDirectly(crashInfo)
                
                Log.e(TAG, "Application crash logged", throwable)
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to log crash", e)
            }
            
            // Default
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
    
    private fun startFlushTask() {
        executor.scheduleWithFixedDelay({
            try {
                flushBuffer()
                checkLogFileSize()
            } catch (e: Exception) {
                Log.e(TAG, "Error in flush task", e)
            }
        }, FLUSH_INTERVAL_MS, FLUSH_INTERVAL_MS, TimeUnit.MILLISECONDS)
    }
    
    @Synchronized
    private fun flushBuffer() {
        if (logBuffer.isEmpty()) return
        
        try {
            val file = logFile ?: return
            
            FileWriter(file, true).use { writer ->
                var line = logBuffer.poll()
                while (line != null) {
                    writer.append(line)
                    writer.append("\n")
                    line = logBuffer.poll()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to flush buffer", e)
        }
    }
    
    @Synchronized
    private fun writeDirectly(content: String) {
        try {
            val file = logFile ?: return
            FileWriter(file, true).use { writer ->
                writer.append(content)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write directly", e)
        }
    }
    
    private fun checkLogFileSize() {
        try {
            logFile?.let { file ->
                if (file.exists() && file.length() > MAX_LOG_SIZE) {
                    // ，Create
                    val timestamp = fileNameFormat.get()!!.format(Date())
                    val newFile = File(logDir, "${LOG_FILE_PREFIX}${timestamp}_cont$LOG_FILE_EXTENSION")
                    logFile = newFile
                    
                    writeDirectly("\n[] : ${file.name} -> : ${newFile.name}\n")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check log file size", e)
        }
    }
    
    private fun cleanOldLogs() {
        try {
            val logFiles = logDir?.listFiles()
                ?.filter { it.name.startsWith(LOG_FILE_PREFIX) && it.name.endsWith(LOG_FILE_EXTENSION) }
                ?.sortedByDescending { it.lastModified() }
                ?: return
            
            if (logFiles.size > MAX_LOG_FILES) {
                logFiles.drop(MAX_LOG_FILES).forEach { file ->
                    if (file.delete()) {
                        Log.d(TAG, "Deleted old log: ${file.name}")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clean old logs", e)
        }
    }
    
    private fun generateSessionId(): String {
        return UUID.randomUUID().toString().substring(0, 8).uppercase()
    }
    
    private fun getAppVersion(): String {
        return try {
            context?.packageManager?.getPackageInfo(context?.packageName ?: "", 0)?.let { info ->
                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    info.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    info.versionCode.toLong()
                }
                "${info.versionName} ($versionCode)"
            } ?: "N/A"
        } catch (e: Exception) {
            "N/A"
        }
    }
    
    private fun getAvailableMemory(): Long {
        return try {
            val runtime = Runtime.getRuntime()
            (runtime.maxMemory() - runtime.totalMemory() + runtime.freeMemory()) / 1024 / 1024
        } catch (e: Exception) {
            0
        }
    }
    
    private fun getUsedMemory(): Long {
        return try {
            val runtime = Runtime.getRuntime()
            (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024
        } catch (e: Exception) {
            0
        }
    }
    
    private fun getStackTraceString(throwable: Throwable): String {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        throwable.printStackTrace(pw)
        return sw.toString()
    }
}
