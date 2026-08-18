package com.webtoapp.core.autostart

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.shell.ShellRuntimeServices
import java.util.Calendar

/**
 * Handles scheduled auto-start broadcast.
 *
 * Uses one-shot exact alarms plus rescheduling after each trigger.
 * Uses goAsync() and WakeLock for more reliable execution.
 */
class ScheduledStartReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ScheduledStartReceiver"
        private const val WAKELOCK_TAG = "WebToApp:ScheduledStart"
        private const val WAKELOCK_TIMEOUT_MS = 30_000L
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AutoStartManager.ACTION_SCHEDULED_START) return

        AppLogger.d(TAG, "")

        // goAsync()
        val pendingResult = goAsync()

        // WakeLock CPU
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKELOCK_TAG
        ).apply {
            acquire(WAKELOCK_TIMEOUT_MS)
        }

        try {
            val autoStartManager = AutoStartManager(context)

            // Note.
            val isShellMode = try {
                ShellRuntimeServices.shellMode.isShellMode()
            } catch (e: Exception) {
                false
            }

            // （ 1= .. 7=）
            val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            val dayOfWeek = if (today == Calendar.SUNDAY) 7 else today - 1

            if (isShellMode) {
                handleShellMode(context, dayOfWeek)
            } else {
                handleMainAppMode(context, autoStartManager, dayOfWeek)
            }

            // ★ ：
            autoStartManager.rescheduleAfterTrigger()
        } catch (e: Exception) {
            AppLogger.e(TAG, "", e)
        } finally {
            try {
                if (wakeLock.isHeld) wakeLock.release()
            } catch (_: Exception) {}
            try {
                pendingResult.finish()
            } catch (_: Exception) {}
        }
    }

    /**
     * Shell
     */
    private fun handleShellMode(context: Context, dayOfWeek: Int) {
        val config = try {
            ShellRuntimeServices.shellMode.getConfig()
        } catch (e: Exception) {
            AppLogger.e(TAG, " Shell Failed", e)
            return
        }

        val autoStartConfig = config?.autoStartConfig
        if (autoStartConfig?.scheduledStartEnabled != true) {
            AppLogger.d(TAG, "Shell ：Enable，")
            return
        }

        if (autoStartConfig.scheduledDays.contains(dayOfWeek)) {
            AppLogger.d(TAG, "Shell ：($dayOfWeek)，App")
            AutoStartLauncher.launch(
                context = context,
                source = "ScheduledStart/Shell"
            )
        } else {
            AppLogger.d(TAG, "Shell ：($dayOfWeek)，")
        }
    }

    /**
     * Note.
     */
    private fun handleMainAppMode(context: Context, autoStartManager: AutoStartManager, dayOfWeek: Int) {
        val config = autoStartManager.getScheduledStartConfig() ?: run {
            AppLogger.d(TAG, "App：None，")
            return
        }

        if (config.days.contains(dayOfWeek)) {
            AppLogger.d(TAG, "App：($dayOfWeek)，App ${config.appId}")
            AutoStartLauncher.launch(
                context = context,
                source = "ScheduledStart/Main",
                appId = config.appId
            )
        } else {
            AppLogger.d(TAG, "App：($dayOfWeek)，")
        }
    }
}


