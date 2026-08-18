package com.webtoapp.core.shell

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.webtoapp.core.logging.AppLogger

/**
 * App Update Manager
 *
 * Compliant with Google Play Developer Policy (Device and Network Abuse policy):
 * Directs users to the Google Play Store for official updates.
 */
class AppUpdateManager(private val context: Context) {

    companion object {
        private const val TAG = "AppUpdateManager"

        /**
         * Opens the app page on Google Play Store with a web browser fallback.
         */
        fun openPlayStore(context: Context, packageName: String = context.packageName) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                AppLogger.i(TAG, "Opened Play Store for $packageName")
            } catch (e: Exception) {
                try {
                    val browserIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(browserIntent)
                    AppLogger.i(TAG, "Opened Play Store in browser for $packageName")
                } catch (e2: Exception) {
                    AppLogger.e(TAG, "Failed to open Play Store for $packageName", e2)
                }
            }
        }
    }

    /**
     * Redirects the user to the update source (Play Store / official website).
     */
    fun startUpdate(downloadUrl: String = "", versionName: String = "") {
        AppLogger.i(TAG, "Starting update check/redirect for v$versionName")
        if (downloadUrl.isNotBlank() && (downloadUrl.startsWith("http://") || downloadUrl.startsWith("https://"))) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                openPlayStore(context)
            }
        } else {
            openPlayStore(context)
        }
    }

    /**
     * Backward-compatible alias for update triggers.
     */
    fun downloadAndInstall(
        downloadUrl: String,
        versionName: String = "",
        showNotification: Boolean = true,
        autoInstall: Boolean = true
    ) {
        startUpdate(downloadUrl, versionName)
    }

    /**
     * Releases resources.
     */
    fun destroy() {
        // No background receivers or tasks to cancel
    }
}
