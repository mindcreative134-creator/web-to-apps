package com.webtoapp.core.shell

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.*

/**
 * Shell App
 * 
 * Build APK ，：
 * 1. App
 * 2. 
 * 3. 
 * 
 * ：Android/data/[Package Name]/files/logs/app_log.txt
 * Send
 */
object ShellLogger {
    
    private const val TAG = "ShellLogger"
    private const val LOG_FILE_NAME = "app_log.txt"
    private const val MAX_LOG_SIZE = 2 * 1024 * 1024L // 2MB ，
    
    private var logFile: File? = null
    private var isInitialized = false
    private var appName: String = "ShellApp"
    private var appVersion: String = "1.0.0"
    private var packageName: String = ""

    private fun now(): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())
    }
    
    /**
     * 
     * 
     * SaveApp，：
     * Android/data/[Package Name]/files/logs/app_log.txt
     */
    @Synchronized
    fun init(context: Context, appName: String = "ShellApp", appVersion: String = "1.0.0") {
        if (isInitialized) return
        
        try {
            this.appName = appName
            this.appVersion = appVersion
            this.packageName = context.packageName
            
            // App，
            // Path: Android/data/[Package Name]/files/logs/
            val externalDir = context.getExternalFilesDir(null)
            val logDir = if (externalDir != null) {
                File(externalDir, "logs")
            } else {
                // Note
                File(context.filesDir, "logs")
            }
            
            if (!logDir.exists()) {
                logDir.mkdirs()
            }
            
            // Create
            logFile = File(logDir, LOG_FILE_NAME)
            
            // ，
            checkAndTruncateLog()
            
            isInitialized = true
            
            // Set（，）
            setupCrashHandler(context)
            
            // App
            logAppStart(context)
            
            Log.d(TAG, "ShellLogger Success")
            Log.d(TAG, ": ${logFile?.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "ShellLogger Failed", e)
        }
    }
    
    /**
     * 
     */
    fun i(tag: String, message: String) {
        log("INFO", tag, message)
        Log.i(tag, message)
    }
    
    /**
     * 
     */
    fun d(tag: String, message: String) {
        log("DEBUG", tag, message)
        Log.d(tag, message)
    }
    
    /**
     * Warning
     */
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        log("WARN", tag, message, throwable)
        if (throwable != null) {
            Log.w(tag, message, throwable)
        } else {
            Log.w(tag, message)
        }
    }
    
    /**
     * Error
     */
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        log("ERROR", tag, message, throwable)
        if (throwable != null) {
            Log.e(tag, message, throwable)
        } else {
            Log.e(tag, message)
        }
    }
    
    /**
     * 
     */
    fun logFeature(feature: String, action: String, details: String = "") {
        val message = buildString {
            append("Feature: $feature, Action: $action")
            if (details.isNotEmpty()) {
                append(", Details: $details")
            }
        }
        log("FEATURE", "FeatureTrack", message)
    }
    
    /**
     *  WebView 
     */
    fun logWebView(action: String, url: String = "", details: String = "") {
        val message = buildString {
            append("Action: $action")
            if (url.isNotEmpty()) {
                append(", URL: $url")
            }
            if (details.isNotEmpty()) {
                append(", Details: $details")
            }
        }
        log("WEBVIEW", "WebView", message)
    }
    
    /**
     * 
     */
    fun logLifecycle(component: String, event: String) {
        log("LIFECYCLE", component, "Event: $event")
    }
    
    /**
     * 
     */
    fun getLogFilePath(): String? {
        return logFile?.absolutePath
    }
    
    /**
     * 
     */
    fun getLogContent(maxLines: Int = 500): String {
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
    
    /**
     * 
     */
    fun clearLog() {
        try {
            logFile?.let { file ->
                if (file.exists()) {
                    file.writeText("")
                    i(TAG, "")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed", e)
        }
    }
    
    // ====================  ====================
    
    private fun log(level: String, tag: String, message: String, throwable: Throwable? = null) {
        if (!isInitialized || logFile == null) return
        
        try {
            val timestamp = now()
            val logLine = buildString {
                append("[$timestamp] [$level] [$tag] $message")
                if (throwable != null) {
                    append("\n")
                    append(getStackTraceString(throwable))
                }
                append("\n")
            }
            
            synchronized(this) {
                FileWriter(logFile, true).use { writer ->
                    writer.append(logLine)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed", e)
        }
    }
    
    private fun logAppStart(context: Context) {
        val separator = "=" .repeat(60)
        val startInfo = buildString {
            append("\n$separator\n")
            append("App - ${now()}\n")
            append("$separator\n")
            append("App Name: $appName\n")
            append("AppVersion: $appVersion\n")
            append("Package Name: ${context.packageName}\n")
            append(": ${Build.MANUFACTURER} ${Build.MODEL}\n")
            append("AndroidVersion: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
            append(": ${Build.FINGERPRINT}\n")
            append("$separator\n")
        }
        
        try {
            synchronized(this) {
                FileWriter(logFile, true).use { writer ->
                    writer.append(startInfo)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed", e)
        }
    }
    
    private fun setupCrashHandler(context: Context) {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val crashInfo = buildString {
                    append("\n")
                    append("!" .repeat(60))
                    append("\n")
                    append("App - ${now()}\n")
                    append("!" .repeat(60))
                    append("\n")
                    append(": ${thread.name}\n")
                    append(": ${throwable.javaClass.name}\n")
                    append(": ${throwable.message}\n")
                    append(":\n")
                    append(getStackTraceString(throwable))
                    append("\n")
                    append("!" .repeat(60))
                    append("\n")
                }
                
                synchronized(this@ShellLogger) {
                    FileWriter(logFile, true).use { writer ->
                        writer.append(crashInfo)
                    }
                }
                
                Log.e(TAG, "App")
            } catch (e: Exception) {
                Log.e(TAG, "Failed", e)
            }
            
            // Default
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
    
    /**
     * ，
     */
    private fun checkAndTruncateLog() {
        try {
            logFile?.let { file ->
                if (file.exists() && file.length() > MAX_LOG_SIZE) {
                    //  500KB 
                    val keepSize = 500 * 1024
                    val content = file.readText()
                    if (content.length > keepSize) {
                        val truncatedContent = buildString {
                            append("=".repeat(60))
                            append("\n[] ，\n")
                            append(": ${now()}\n")
                            append("=".repeat(60))
                            append("\n\n")
                            append(content.takeLast(keepSize))
                        }
                        file.writeText(truncatedContent)
                    }
                    Log.d(TAG, "")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed", e)
        }
    }
    
    /**
     * Notice（）
     */
    fun getLogFileLocationHint(): String {
        return "Android/data/$packageName/files/logs/$LOG_FILE_NAME"
    }
    
    private fun getStackTraceString(throwable: Throwable): String {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        throwable.printStackTrace(pw)
        return sw.toString()
    }
}
