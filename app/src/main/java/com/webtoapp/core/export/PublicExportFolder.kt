package com.webtoapp.core.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.webtoapp.core.logging.AppLogger
import java.io.File

/**
 * Saves generated APK, AAB, and Android Studio source archives into a dedicated
 * Downloads/WebToApp/<AppName>/ folder so users can inspect or share exports
 * without requiring in-app REQUEST_INSTALL_PACKAGES permission.
 */
object PublicExportFolder {
    private const val TAG = "PublicExportFolder"
    private const val ROOT_FOLDER = "WebToApp"

    data class SavedExport(
        val displayPath: String,
        val contentUri: Uri?,
        val file: File?
    )

    fun sanitizeName(raw: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifBlank { "WebApp" }

    fun displayFolderPath(appName: String): String =
        "Downloads/$ROOT_FOLDER/${sanitizeName(appName)}"

    fun saveArtifact(
        context: Context,
        sourceFile: File,
        appName: String,
        mimeType: String
    ): SavedExport? {
        if (!sourceFile.exists() || !sourceFile.isFile) return null
        val safeApp = sanitizeName(appName)
        val relativeDir = "${Environment.DIRECTORY_DOWNLOADS}/$ROOT_FOLDER/$safeApp"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, relativeDir)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = resolver.insert(collection, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    SavedExport(displayFolderPath(appName), uri, null)
                } else null
            } else {
                @Suppress("DEPRECATION")
                val baseDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val targetDir = File(File(baseDir, ROOT_FOLDER), safeApp).apply { mkdirs() }
                val dest = File(targetDir, sourceFile.name)
                sourceFile.copyTo(dest, overwrite = true)
                SavedExport(dest.parent ?: displayFolderPath(appName), Uri.fromFile(dest), dest)
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Failed saving ${sourceFile.name} to $relativeDir: ${e.message}")
            null
        }
    }

    fun openExportFolder(context: Context, appName: String): Boolean {
        val safeApp = sanitizeName(appName)
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val docId = "primary:Download/$ROOT_FOLDER/$safeApp"
                val folderUri = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    docId
                )
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(folderUri, DocumentsContract.Document.MIME_TYPE_DIR)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            } catch (e: Exception) {
                AppLogger.w(TAG, "Cannot open Downloads folder: ${e.message}")
                false
            }
        }
    }
}
