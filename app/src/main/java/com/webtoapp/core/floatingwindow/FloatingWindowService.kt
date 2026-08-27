package com.webtoapp.core.floatingwindow

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.webkit.WebView
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.data.model.FloatingWindowConfig

/**
 * Floating Window
 * Floating Window，
 *
 * ：
 * 1. Floating Window，
 * 2. Android 8.0+ 
 * 3. （/Close）
 */
class FloatingWindowService : Service() {

    companion object {
        private const val TAG = "FloatingWindowService"
        private const val NOTIFICATION_CHANNEL_ID = "floating_window_channel"
        private const val NOTIFICATION_ID = 2024
        
        // Intent extras
        const val EXTRA_CONFIG = "extra_floating_window_config"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_ACTION = "extra_action"
        
        // Actions
        const val ACTION_SHOW = "action_show"
        const val ACTION_DISMISS = "action_dismiss"
        const val ACTION_MINIMIZE = "action_minimize"
        const val ACTION_RESTORE = "action_restore"
        
        @Volatile
        private var instance: FloatingWindowService? = null
        
        fun getInstance(): FloatingWindowService? = instance
        
        /**
         * Floating Window
         */
        fun canDrawOverlays(context: android.content.Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else {
                true
            }
        }
        
        /**
         * Floating Window
         */
        fun requestOverlayPermission(context: android.content.Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:${context.packageName}")
                )
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        }
    }
    
    private lateinit var floatingWindowManager: FloatingWindowManager
    
    override fun onCreate() {
        super.onCreate()
        instance = this
        floatingWindowManager = FloatingWindowManager(this)
        createNotificationChannel()
        AppLogger.i(TAG, "FloatingWindowService Create")
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.getStringExtra(EXTRA_ACTION) ?: ACTION_SHOW
        
        when (action) {
            ACTION_SHOW -> {
                val configJson = intent?.getStringExtra(EXTRA_CONFIG)
                val url = intent?.getStringExtra(EXTRA_URL) ?: ""
                val appName = intent?.getStringExtra(EXTRA_APP_NAME) ?: ""
                
                val config = if (configJson != null) {
                    try {
                        com.webtoapp.util.GsonProvider.gson.fromJson(
                            configJson, FloatingWindowConfig::class.java
                        )
                    } catch (e: Exception) {
                        AppLogger.e(TAG, "Floating WindowFailed", e)
                        FloatingWindowConfig(enabled = true)
                    }
                } else {
                    FloatingWindowConfig(enabled = true)
                }
                
                // Note
                startForeground(NOTIFICATION_ID, createNotification(appName))
                
                // CreateFloating Window
                floatingWindowManager.onDismiss = {
                    stopSelf()
                }
                floatingWindowManager.show(config, appName, url)
                
                AppLogger.i(TAG, "Floating Window: url=$url, size=${config.windowSizePercent}%, opacity=${config.opacity}%")
            }
            
            ACTION_DISMISS -> {
                floatingWindowManager.dismiss()
                stopSelf()
            }
            
            ACTION_MINIMIZE -> {
                floatingWindowManager.minimize()
            }
            
            ACTION_RESTORE -> {
                floatingWindowManager.restore()
            }
        }
        
        return START_NOT_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onDestroy() {
        floatingWindowManager.dismiss()
        instance = null
        AppLogger.i(TAG, "FloatingWindowService ")
        super.onDestroy()
    }
    
    /**
     * Floating Window
     */
    fun getManager(): FloatingWindowManager = floatingWindowManager
    
    /**
     * Floating Window WebView
     */
    fun getWebView(): WebView? = floatingWindowManager.getWebView()
    
    /**
     * Create
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                AppStringsProvider.current().floatingWindowNotificationChannel,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = AppStringsProvider.current().floatingWindowNotificationChannelDesc
                setShowBadge(false)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    /**
     * Create
     */
    private fun createNotification(appName: String = ""): Notification {
        val title = AppStringsProvider.current().floatingWindowNotificationTitle
        val content = if (appName.isNotBlank()) {
            String.format(AppStringsProvider.current().floatingWindowNotificationContent, appName)
        } else {
            AppStringsProvider.current().floatingWindowNotificationContentDefault
        }
        
        // CloseFloating Window PendingIntent
        val dismissIntent = Intent(this, FloatingWindowService::class.java).apply {
            putExtra(EXTRA_ACTION, ACTION_DISMISS)
        }
        val dismissPendingIntent = PendingIntent.getService(
            this, 0, dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, NOTIFICATION_CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        
        return builder
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .apply {
                @Suppress("DEPRECATION")
                addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    AppStringsProvider.current().floatingWindowClose,
                    dismissPendingIntent
                )
            }
            .build()
    }
}


