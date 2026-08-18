package com.webtoapp.core.autostart

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.shell.ShellRuntimeServices

/**
 *
 *
 * ：
 * - BOOT_COMPLETED —
 * - QUICKBOOT_POWERON — HTC/Samsung （）
 * - LOCKED_BOOT_COMPLETED — Direct Boot （Android 7+）
 * - TIME_SET —
 * - TIMEZONE_CHANGED —
 * - MY_PACKAGE_REPLACED — （ PendingIntent）
 *
 * （v2）：
 * 1. goAsync() ， 10s ANR
 * 2. WakeLock CPU Handler.postDelayed
 * 3. HTC/Samsung QUICKBOOT_POWERON
 * 4.
 * 5. bootDelay
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
        private const val WAKELOCK_TAG = "WebToApp:BootReceiver"
        private const val WAKELOCK_TIMEOUT_MS = 60_000L // 60s
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON" -> {
                handleBootCompleted(context)
            }
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                handlePackageReplaced(context)
            }
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                handleTimeChanged(context, intent.action ?: "")
            }
        }
    }

    /**
     * Note.
     */
    private fun handleBootCompleted(context: Context) {
        AppLogger.d(TAG, "")

        // goAsync() （ 10s 30s）
        val pendingResult = goAsync()

        val autoStartManager = AutoStartManager(context)
        val bootDelay = autoStartManager.getBootDelay()

        // WakeLock CPU
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKELOCK_TAG
        ).apply {
            acquire(WAKELOCK_TIMEOUT_MS)
        }

        try {
            // ①
            val isShellMode = try {
                ShellRuntimeServices.shellMode.isShellMode()
            } catch (e: Exception) {
                false
            }

            if (isShellMode) {
                val config = try {
                    ShellRuntimeServices.shellMode.getConfig()
                } catch (e: Exception) {
                    null
                }
                if (config?.autoStartConfig?.bootStartEnabled == true) {
                    AppLogger.d(TAG, "Shell ： ${bootDelay}ms App")
                    AutoStartLauncher.launch(
                        context = context,
                        source = "BootReceiver/Shell",
                        delayMs = bootDelay
                    )
                }
            } else {
                val bootStartAppId = autoStartManager.getBootStartAppId()
                if (bootStartAppId > 0) {
                    AppLogger.d(TAG, "App： ${bootDelay}ms App $bootStartAppId")
                    AutoStartLauncher.launch(
                        context = context,
                        source = "BootReceiver/Main",
                        appId = bootStartAppId,
                        delayMs = bootDelay
                    )
                }
            }

            // ② （）
            autoStartManager.rescheduleAlarmIfNeeded()
        } catch (e: Exception) {
            AppLogger.e(TAG, "", e)
        } finally {
            // WakeLock +
            try {
                if (wakeLock.isHeld) wakeLock.release()
            } catch (_: Exception) {}
            try {
                pendingResult.finish()
            } catch (_: Exception) {}
        }
    }

    /**
     * Note.
     * ， PendingIntent ，
     */
    private fun handlePackageReplaced(context: Context) {
        AppLogger.d(TAG, "App Update，")
        try {
            val autoStartManager = AutoStartManager(context)
            autoStartManager.rescheduleAlarmIfNeeded()
        } catch (e: Exception) {
            AppLogger.e(TAG, "App UpdateFailed", e)
        }
    }

    /**
     *
     * ，，
     */
    private fun handleTimeChanged(context: Context, action: String) {
        AppLogger.d(TAG, ": $action")

        try {
            val autoStartManager = AutoStartManager(context)
            autoStartManager.rescheduleAlarmIfNeeded()
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
        }
    }
}


