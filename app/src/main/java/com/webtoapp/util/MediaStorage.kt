package com.webtoapp.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.data.model.GalleryItem
import com.webtoapp.data.model.GalleryItemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * 
 * Save/APP
 * （）
 */
object MediaStorage {
    
    private const val TAG = "MediaStorage"
    private const val MEDIA_DIR = "media_apps"
    private const val GALLERY_DIR = "gallery_apps"
    private const val THUMBNAIL_DIR = "thumbnails"
    
    // Note
    private const val THUMBNAIL_WIDTH = 300
    private const val THUMBNAIL_HEIGHT = 300
    private const val THUMBNAIL_QUALITY = 80
    
    // ====================  ====================
    
    /**
     * SaveApp（）
     * @return Save，FailedBack null
     */
    fun saveMedia(context: Context, uri: Uri, isVideo: Boolean): String? {
        return try {
            val mediaDir = File(context.filesDir, MEDIA_DIR)
            if (!mediaDir.exists()) {
                mediaDir.mkdirs()
            }
            
            val extension = if (isVideo) "mp4" else "png"
            val fileName = "media_${UUID.randomUUID()}.$extension"
            val destFile = File(mediaDir, fileName)
            
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            
            destFile.absolutePath
        } catch (e: Exception) {
            AppLogger.e(TAG, "Operation failed", e)
            null
        }
    }
    
    /**
     * Delete media file
     */
    fun deleteMedia(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            File(path).delete()
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * 
     */
    fun getMediaFile(path: String?): File? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        return if (file.exists()) file else null
    }
    
    // ====================  ====================
    
    /**
     * 
     */
    private fun getGalleryDir(context: Context): File {
        val dir = File(context.filesDir, GALLERY_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
    
    /**
     * 
     */
    private fun getThumbnailDir(context: Context): File {
        val dir = File(context.filesDir, THUMBNAIL_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
    
    /**
     * Save（）
     * @return SavedMediaInfo Save、、
     */
    suspend fun saveGalleryMedia(
        context: Context, 
        uri: Uri, 
        type: GalleryItemType
    ): SavedMediaInfo? = withContext(Dispatchers.IO) {
        try {
            val galleryDir = getGalleryDir(context)
            
            // OK
            val extension = getExtensionFromUri(context, uri, type)
            val fileName = "gallery_${UUID.randomUUID()}.$extension"
            val destFile = File(galleryDir, fileName)
            
            // Copy
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            
            // Get
            val mediaInfo = getMediaInfo(destFile, type)
            
            // Generate
            val thumbnailPath = generateThumbnail(context, destFile, type)
            
            SavedMediaInfo(
                path = destFile.absolutePath,
                thumbnailPath = thumbnailPath,
                width = mediaInfo.width,
                height = mediaInfo.height,
                duration = mediaInfo.duration,
                fileSize = destFile.length()
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to save gallery media: ${e.message}", e)
            null
        }
    }
    
    /**
     * Save
     * @return SuccessSave GalleryItem 
     */
    suspend fun saveGalleryMediaBatch(
        context: Context,
        items: List<Pair<Uri, GalleryItemType>>
    ): List<GalleryItem> = withContext(Dispatchers.IO) {
        items.mapIndexedNotNull { index, (uri, type) ->
            val info = saveGalleryMedia(context, uri, type)
            if (info != null) {
                //  uri 
                val displayName = getDisplayNameFromUri(context, uri)
                
                GalleryItem(
                    path = info.path,
                    type = type,
                    name = displayName,
                    thumbnailPath = info.thumbnailPath,
                    duration = info.duration,
                    width = info.width,
                    height = info.height,
                    fileSize = info.fileSize,
                    sortIndex = index
                )
            } else {
                null
            }
        }
    }
    
    /**
     * Delete（）
     */
    fun deleteGalleryMedia(item: GalleryItem): Boolean {
        var success = true
        
        // Delete
        try {
            File(item.path).delete()
        } catch (e: Exception) {
            success = false
        }
        
        // Delete
        item.thumbnailPath?.let { path ->
            try {
                File(path).delete()
            } catch (e: Exception) {
                // Failed to delete
            }
        }
        
        return success
    }
    
    /**
     * Delete
     */
    fun deleteGalleryMediaBatch(items: List<GalleryItem>): Int {
        var count = 0
        items.forEach { item ->
            if (deleteGalleryMedia(item)) count++
        }
        return count
    }
    
    // ====================  ====================
    
    /**
     * 
     * @return ，FailedBack null
     */
    private fun generateThumbnail(
        context: Context, 
        file: File, 
        type: GalleryItemType
    ): String? {
        return try {
            val thumbnailDir = getThumbnailDir(context)
            val thumbnailFile = File(thumbnailDir, "thumb_${file.nameWithoutExtension}.jpg")
            
            val bitmap = when (type) {
                GalleryItemType.IMAGE -> generateImageThumbnail(file)
                GalleryItemType.VIDEO -> generateVideoThumbnail(file)
            }
            
            bitmap?.let {
                FileOutputStream(thumbnailFile).use { fos ->
                    it.compress(Bitmap.CompressFormat.JPEG, THUMBNAIL_QUALITY, fos)
                }
                it.recycle()
                thumbnailFile.absolutePath
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to generate thumbnail: ${e.message}", e)
            null
        }
    }
    
    /**
     * 
     */
    private fun generateImageThumbnail(file: File): Bitmap? {
        // Note
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, options)
        
        // Note
        val sampleSize = calculateInSampleSize(options.outWidth, options.outHeight)
        
        // Note
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOptions) ?: return null
        
        // Zoom
        return scaleBitmap(bitmap)
    }
    
    /**
     * 
     */
    private fun generateVideoThumbnail(file: File): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            // Get1，1
            val frame = retriever.getFrameAtTime(1000000) // 1 = 1000000
                ?: retriever.getFrameAtTime(0)
            frame?.let { scaleBitmap(it) }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to generate video thumbnail: ${e.message}", e)
            null
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // ignore
            }
        }
    }
    
    /**
     * 
     */
    private fun calculateInSampleSize(width: Int, height: Int): Int {
        var inSampleSize = 1
        if (height > THUMBNAIL_HEIGHT || width > THUMBNAIL_WIDTH) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= THUMBNAIL_HEIGHT &&
                   (halfWidth / inSampleSize) >= THUMBNAIL_WIDTH) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
    
    /**
     *  Bitmap 
     */
    private fun scaleBitmap(bitmap: Bitmap): Bitmap {
        val ratio = minOf(
            THUMBNAIL_WIDTH.toFloat() / bitmap.width,
            THUMBNAIL_HEIGHT.toFloat() / bitmap.height
        )
        val newWidth = (bitmap.width * ratio).toInt()
        val newHeight = (bitmap.height * ratio).toInt()
        
        val scaled = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
        if (scaled != bitmap) {
            bitmap.recycle()
        }
        return scaled
    }
    
    // ====================  ====================
    
    /**
     * 
     */
    private fun getMediaInfo(file: File, type: GalleryItemType): MediaInfo {
        return when (type) {
            GalleryItemType.IMAGE -> getImageInfo(file)
            GalleryItemType.VIDEO -> getVideoInfo(file)
        }
    }
    
    /**
     * 
     */
    private fun getImageInfo(file: File): MediaInfo {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, options)
        return MediaInfo(
            width = options.outWidth,
            height = options.outHeight,
            duration = 0
        )
    }
    
    /**
     * 
     */
    private fun getVideoInfo(file: File): MediaInfo {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
            
            MediaInfo(width, height, duration)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to get video info: ${e.message}", e)
            MediaInfo(0, 0, 0)
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // ignore
            }
        }
    }
    
    // ====================  ====================
    
    /**
     *  Uri 
     */
    private fun getExtensionFromUri(
        context: Context, 
        uri: Uri, 
        type: GalleryItemType
    ): String {
        //  MIME 
        val mimeType = context.contentResolver.getType(uri)
        val extension = mimeType?.let {
            when {
                it.contains("jpeg") || it.contains("jpg") -> "jpg"
                it.contains("png") -> "png"
                it.contains("gif") -> "gif"
                it.contains("webp") -> "webp"
                it.contains("mp4") -> "mp4"
                it.contains("webm") -> "webm"
                it.contains("avi") -> "avi"
                it.contains("mkv") -> "mkv"
                it.contains("mov") -> "mov"
                else -> null
            }
        }
        
        // None，Default
        return extension ?: when (type) {
            GalleryItemType.IMAGE -> "jpg"
            GalleryItemType.VIDEO -> "mp4"
        }
    }
    
    /**
     *  Uri 
     */
    private fun getDisplayNameFromUri(context: Context, uri: Uri): String {
        //  ContentResolver 
        context.contentResolver.query(
            uri, 
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) {
                    val name = cursor.getString(nameIndex)
                    if (!name.isNullOrBlank()) {
                        // Note
                        return name.substringBeforeLast(".")
                    }
                }
            }
        }
        
        // ：
        return uri.lastPathSegment?.substringBeforeLast(".") ?: "Media"
    }
    
    /**
     *  Uri 
     */
    fun isVideoUri(context: Context, uri: Uri): Boolean {
        val mimeType = context.contentResolver.getType(uri)
        return mimeType?.startsWith("video/") == true
    }
    
    /**
     *  Uri 
     */
    fun isImageUri(context: Context, uri: Uri): Boolean {
        val mimeType = context.contentResolver.getType(uri)
        return mimeType?.startsWith("image/") == true
    }
    
    /**
     *  Uri 
     */
    fun getMediaType(context: Context, uri: Uri): GalleryItemType? {
        return when {
            isVideoUri(context, uri) -> GalleryItemType.VIDEO
            isImageUri(context, uri) -> GalleryItemType.IMAGE
            else -> null
        }
    }
    
    /**
     * （）
     */
    fun clearAllGalleryFiles(context: Context) {
        getGalleryDir(context).deleteRecursively()
        getThumbnailDir(context).deleteRecursively()
    }
}

/**
 * Save
 */
data class SavedMediaInfo(
    val path: String,              // Save
    val thumbnailPath: String?,    // 
    val width: Int,                // MediaWidth
    val height: Int,               // MediaHeight
    val duration: Long,            // Video（）
    val fileSize: Long             // File
)

/**
 * 
 */
private data class MediaInfo(
    val width: Int,
    val height: Int,
    val duration: Long
)

