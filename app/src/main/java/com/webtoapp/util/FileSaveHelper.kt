package com.webtoapp.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.webtoapp.core.logging.AppLogger
import java.io.File
import java.io.FileInputStream

/**
 * Helper to save built apps (APK/AAB) to user-accessible locations
 */
object FileSaveHelper {
    private const val TAG = "FileSaveHelper"

    /**
     * Save a file to the public Downloads directory
     * @return The URI of the saved file, or null if failed
     */
    fun saveToDownloads(context: Context, file: File): Uri? {
        if (!file.exists()) return null

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToDownloadsQ(context, file)
            } else {
                saveToDownloadsLegacy(context, file)
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to save file to downloads", e)
            null
        }
    }

    private fun saveToDownloadsQ(context: Context, file: File): Uri? {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, if (file.extension.lowercase() == "aab") "application/octet-stream" else "application/vnd.android.package-archive")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/WebToApp")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues) ?: return null

        return try {
            resolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(file).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            contentValues.clear()
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
            uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    private fun saveToDownloadsLegacy(context: Context, file: File): Uri? {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val appDir = File(downloadsDir, "WebToApp").apply { mkdirs() }
        val targetFile = File(appDir, file.name)

        FileInputStream(file).use { inputStream ->
            targetFile.outputStream().use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        }

        return Uri.fromFile(targetFile)
    }

    /**
     * Get a user-friendly path string for the saved file
     */
    fun getPublicPath(context: Context, file: File): String {
        return "Downloads/WebToApp/${file.name}"
    }

    /**
     * Share a file safely using system share sheet
     */
    fun shareFile(context: Context, file: File, title: String = "Share File") {
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = if (file.extension.lowercase() == "aab") "application/octet-stream" else "application/vnd.android.package-archive"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = android.content.Intent.createChooser(intent, title).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to share file", e)
        }
    }
}

