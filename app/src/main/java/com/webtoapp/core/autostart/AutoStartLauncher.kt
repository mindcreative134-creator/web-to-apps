package com.webtoapp.core.autostart

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.shell.ShellRuntimeServices
import com.webtoapp.ui.shell.ShellActivity
import com.webtoapp.ui.webview.WebViewActivity

/**
 * Note.
 * BootReceiver ScheduledStartReceiver ，
 */
object AutoStartLauncher {

    private const val TAG = "AutoStartLauncher"

    /**
     * Note.
     *
     * @param context parameter
     * @param source parameter
     * @param appId parameter
     * @param delayMs parameter
     */
    fun launch(
        context: Context,
        source: String,
        appId: Long = -1,
        delayMs: Long = 0
    ) {
        val action = Runnable {
            val isShellMode = try {
                ShellRuntimeServices.shellMode.isShellMode()
            } catch (e: Exception) {
                false
            }

            if (isShellMode) {
                launchShellApp(context, source)
            } else if (appId > 0) {
                launchWebViewApp(context, source, appId)
            } else {
                AppLogger.w(TAG, "[$source] None appId，")
            }
        }

        if (delayMs > 0) {
            AppLogger.d(TAG, "[$source]  ${delayMs}ms ")
            Handler(Looper.getMainLooper()).postDelayed(action, delayMs)
        } else {
            action.run()
        }
    }

    /**
     * Shell
     */
    private fun launchShellApp(context: Context, source: String) {
        try {
            val intent = Intent(context, ShellActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            AppLogger.d(TAG, "[$source] Shell App")
        } catch (e: Exception) {
            AppLogger.e(TAG, "[$source]  Shell AppFailed", e)
        }
    }

    /**
     * WebView
     */
    private fun launchWebViewApp(context: Context, source: String, appId: Long) {
        try {
            val intent = Intent(context, WebViewActivity::class.java).apply {
                putExtra("app_id", appId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            AppLogger.d(TAG, "[$source] WebView App, appId=$appId")
        } catch (e: Exception) {
            AppLogger.e(TAG, "[$source]  WebView AppFailed, appId=$appId", e)
        }
    }
}




