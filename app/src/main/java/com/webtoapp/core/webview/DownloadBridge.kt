package com.webtoapp.core.webview

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import android.os.Build
import android.os.Environment
import android.util.Base64
import android.webkit.JavascriptInterface
import android.widget.Toast
import androidx.annotation.RequiresApi
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.util.DownloadNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * JavaScript 
 *  WebView  Blob Save
 * 
 * ：
 * 1. WebView None blob: URL 
 * 2. HTML AppExport
 * 3. （ JSON、CSV ）
 */
class DownloadBridge(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val notificationManager = DownloadNotificationManager.getInstance(context)
    
    // Note
    private data class ChunkedDownload(
        val filename: String,
        val mimeType: String,
        val totalSize: Long,
        val outputStream: java.io.OutputStream,
        val file: File,
        val notificationId: Int,
        var receivedChunks: Int = 0,
        var totalChunks: Int = 0
    )
    private val chunkedDownloads = java.util.concurrent.ConcurrentHashMap<String, ChunkedDownload>()
    companion object {
        const val JS_INTERFACE_NAME = "AndroidDownload"
        
        // Pre-compiled regex for sanitizing filenames
        private val UNSAFE_FILENAME_CHARS_REGEX = Regex("[/\\\\:*?\"<>|]")
        
        /**
         *  WebView  JavaScript 
         *  Blob 
         */
        fun getInjectionScript(): String {
            // GetTranslate
            val msgPreparingDownload = AppStringsProvider.current().preparingDownload
            val msgCannotGetFileData = AppStringsProvider.current().cannotGetFileData
            val msgDownloadUnavailable = AppStringsProvider.current().downloadUnavailable
            val msgProcessFileFailed = AppStringsProvider.current().processFileFailed
            val msgReadFileFailed = AppStringsProvider.current().readFileFailed
            val msgDownloadFailed = AppStringsProvider.current().downloadFailedPrefix
            
            return """
            (function() {
                // Note
                if (window._downloadBridgeInjected) return;
                window._downloadBridgeInjected = true;
                
                console.log('[DownloadBridge] Starting injection...');
                
                // Save
                const originalCreateElement = document.createElement.bind(document);
                const originalCreateObjectURL = URL.createObjectURL.bind(URL);
                const originalRevokeObjectURL = URL.revokeObjectURL.bind(URL);
                
                // Blob URL 
                const blobUrlMap = new Map();
                
                //  URL.createObjectURL
                URL.createObjectURL = function(blob) {
                    const url = originalCreateObjectURL(blob);
                    if (blob instanceof Blob) {
                        blobUrlMap.set(url, blob);
                        console.log('[DownloadBridge] Blob URL created:', url, 'type:', blob.type, 'size:', blob.size);
                    }
                    return url;
                };
                
                //  URL.revokeObjectURL
                URL.revokeObjectURL = function(url) {
                    // Delete，
                    setTimeout(() => {
                        blobUrlMap.delete(url);
                    }, 5000);
                    return originalRevokeObjectURL(url);
                };
                
                //  document.createElement， <a> Create
                document.createElement = function(tagName) {
                    const element = originalCreateElement(tagName);
                    
                    if (tagName.toLowerCase() === 'a') {
                        //  click 
                        const originalClick = element.click.bind(element);
                        element.click = function() {
                            const href = element.href || '';
                            const download = element.getAttribute('download');
                            
                            console.log('[DownloadBridge] <a>.click() intercepted:', href.substring(0, 100), 'download:', download);
                            
                            // Handle blob: URL
                            if (href.startsWith('blob:') && download) {
                                console.log('[DownloadBridge] Handling blob download programmatically');
                                handleBlobDownload(href, download);
                                return; // Default
                            }
                            
                            // Handle data: URL
                            if (href.startsWith('data:') && download) {
                                console.log('[DownloadBridge] Handling data URL download programmatically');
                                handleDataUrlDownload(href, download);
                                return; // Default
                            }
                            
                            //  click
                            return originalClick();
                        };
                    }
                    
                    return element;
                };
                
                //  a （ a ）
                document.addEventListener('click', function(e) {
                    let target = e.target;
                    //  a 
                    while (target && target.tagName !== 'A') {
                        target = target.parentElement;
                    }
                    
                    if (target && target.tagName === 'A') {
                        const href = target.href || '';
                        const download = target.getAttribute('download');
                        
                        // Handle blob: URL
                        if (href.startsWith('blob:') && download) {
                            e.preventDefault();
                            e.stopPropagation();
                            console.log('[DownloadBridge] Handling blob download from click event');
                            handleBlobDownload(href, download);
                            return false;
                        }
                        
                        // Handle data: URL
                        if (href.startsWith('data:') && download) {
                            e.preventDefault();
                            e.stopPropagation();
                            console.log('[DownloadBridge] Handling data URL download from click event');
                            handleDataUrlDownload(href, download);
                            return false;
                        }
                    }
                }, true);
                
                //  (10MB) - 
                const LARGE_FILE_THRESHOLD = 10 * 1024 * 1024;
                //  (1MB)
                const CHUNK_SIZE = 1024 * 1024;
                
                // Handle Blob URL  - Version，
                async function handleBlobDownload(blobUrl, filename) {
                    try {
                        console.log('[DownloadBridge] handleBlobDownload:', blobUrl, filename);
                        
                        // ShowDownloadingNotice
                        if (window.AndroidDownload && window.AndroidDownload.showToast) {
                            window.AndroidDownload.showToast('$msgPreparingDownload' + filename);
                        }
                        
                        //  Blob
                        let blob = blobUrlMap.get(blobUrl);
                        
                        if (!blob) {
                            //  fetch
                            console.log('[DownloadBridge] Blob not in cache, trying fetch...');
                            try {
                                const response = await fetch(blobUrl);
                                blob = await response.blob();
                            } catch (fetchError) {
                                console.error('[DownloadBridge] Fetch failed:', fetchError);
                                alert('$msgCannotGetFileData');
                                return;
                            }
                        }
                        
                        console.log('[DownloadBridge] Blob obtained, type:', blob.type, 'size:', blob.size);
                        const mimeType = blob.type || getMimeTypeFromFilename(filename) || 'application/octet-stream';
                        
                        // ，
                        if (blob.size <= LARGE_FILE_THRESHOLD) {
                            // : Base64
                            await processSmallBlob(blob, filename, mimeType);
                        } else {
                            // :  DOM 
                            await processLargeBlobInChunks(blob, filename, mimeType);
                        }
                    } catch (error) {
                        console.error('[DownloadBridge] Blob download error:', error);
                        alert('$msgDownloadFailed' + error.message);
                    }
                }
                
                // Note
                async function processSmallBlob(blob, filename, mimeType) {
                    return new Promise((resolve, reject) => {
                        const reader = new FileReader();
                        
                        reader.onloadend = function() {
                            try {
                                const base64Data = reader.result.split(',')[1];
                                console.log('[DownloadBridge] Sending to native, base64 length:', base64Data ? base64Data.length : 0);
                                
                                if (window.AndroidDownload && window.AndroidDownload.saveBase64File) {
                                    window.AndroidDownload.saveBase64File(base64Data, filename, mimeType);
                                    resolve();
                                } else {
                                    console.error('[DownloadBridge] AndroidDownload bridge not available');
                                    alert('$msgDownloadUnavailable');
                                    reject(new Error('Bridge not available'));
                                }
                            } catch (e) {
                                console.error('[DownloadBridge] Error processing blob:', e);
                                alert('$msgProcessFileFailed' + e.message);
                                reject(e);
                            }
                        };
                        
                        reader.onerror = function() {
                            console.error('[DownloadBridge] FileReader error');
                            alert('$msgReadFileFailed');
                            reject(new Error('FileReader error'));
                        };
                        
                        reader.readAsDataURL(blob);
                    });
                }
                
                //  -  requestIdleCallback 
                async function processLargeBlobInChunks(blob, filename, mimeType) {
                    console.log('[DownloadBridge] Processing large file in chunks:', blob.size, 'bytes');
                    
                    // Note
                    if (window.AndroidDownload && window.AndroidDownload.startChunkedDownload) {
                        const downloadId = window.AndroidDownload.startChunkedDownload(filename, mimeType, blob.size);
                        
                        let offset = 0;
                        const totalChunks = Math.ceil(blob.size / CHUNK_SIZE);
                        let currentChunk = 0;
                        
                        // Efficient Base64 encoder using sub-batch processing to avoid DOM freeze
                        function uint8ToBase64(uint8Array) {
                            const SUB_BATCH = 8192;
                            const parts = [];
                            for (let i = 0; i < uint8Array.length; i += SUB_BATCH) {
                                parts.push(String.fromCharCode.apply(null, uint8Array.subarray(i, i + SUB_BATCH)));
                            }
                            return btoa(parts.join(''));
                        }
                        
                        const processNextChunk = () => {
                            if (offset >= blob.size) {
                                // Note
                                window.AndroidDownload.finishChunkedDownload(downloadId);
                                console.log('[DownloadBridge] Large file download complete');
                                return;
                            }
                            
                            const chunk = blob.slice(offset, offset + CHUNK_SIZE);
                            chunk.arrayBuffer().then(function(arrayBuffer) {
                                const bytes = new Uint8Array(arrayBuffer);
                                const base64Chunk = uint8ToBase64(bytes);
                                
                                // Send
                                window.AndroidDownload.appendChunk(downloadId, base64Chunk, currentChunk, totalChunks);
                                
                                offset += CHUNK_SIZE;
                                currentChunk++;
                                
                                // ， DOM 
                                setTimeout(processNextChunk, 0);
                            });
                        };
                        
                        processNextChunk();
                    } else {
                        //  ( DOM )
                        console.warn('[DownloadBridge] Chunked download not supported, falling back to regular processing');
                        await processSmallBlob(blob, filename, mimeType);
                    }
                }
                
                // Handle Data URL 
                function handleDataUrlDownload(dataUrl, filename) {
                    try {
                        console.log('[DownloadBridge] handleDataUrlDownload:', filename);
                        
                        const parts = dataUrl.split(',');
                        const meta = parts[0];
                        const base64Data = parts[1];
                        
                        //  MIME 
                        const mimeMatch = meta.match(/data:([^;]+)/);
                        const mimeType = mimeMatch ? mimeMatch[1] : getMimeTypeFromFilename(filename) || 'application/octet-stream';
                        
                        if (window.AndroidDownload && window.AndroidDownload.saveBase64File) {
                            window.AndroidDownload.saveBase64File(base64Data, filename, mimeType);
                        } else {
                            console.error('[DownloadBridge] AndroidDownload bridge not available');
                            alert('$msgDownloadUnavailable');
                        }
                    } catch (error) {
                        console.error('[DownloadBridge] Data URL download error:', error);
                        alert('$msgDownloadFailed' + error.message);
                    }
                }
                
                //  MIME 
                function getMimeTypeFromFilename(filename) {
                    const ext = filename.split('.').pop().toLowerCase();
                    const mimeTypes = {
                        'json': 'application/json',
                        'txt': 'text/plain',
                        'html': 'text/html',
                        'htm': 'text/html',
                        'css': 'text/css',
                        'js': 'application/javascript',
                        'xml': 'application/xml',
                        'csv': 'text/csv',
                        'pdf': 'application/pdf',
                        'zip': 'application/zip',
                        'png': 'image/png',
                        'jpg': 'image/jpeg',
                        'jpeg': 'image/jpeg',
                        'gif': 'image/gif',
                        'webp': 'image/webp',
                        'svg': 'image/svg+xml',
                        'mp3': 'audio/mpeg',
                        'mp4': 'video/mp4',
                        'webm': 'video/webm'
                    };
                    return mimeTypes[ext] || null;
                }
                
                //  HTML App
                window.nativeDownload = function(data, filename, mimeType) {
                    mimeType = mimeType || getMimeTypeFromFilename(filename) || 'application/octet-stream';
                    
                    console.log('[DownloadBridge] nativeDownload called:', filename, mimeType);
                    
                    if (typeof data === 'string') {
                        // ， Base64
                        const base64 = btoa(unescape(encodeURIComponent(data)));
                        if (window.AndroidDownload && window.AndroidDownload.saveBase64File) {
                            window.AndroidDownload.saveBase64File(base64, filename, mimeType);
                        }
                    } else if (data instanceof Blob) {
                        // Blob 
                        const reader = new FileReader();
                        reader.onloadend = function() {
                            const base64Data = reader.result.split(',')[1];
                            if (window.AndroidDownload && window.AndroidDownload.saveBase64File) {
                                window.AndroidDownload.saveBase64File(base64Data, filename, mimeType);
                            }
                        };
                        reader.readAsDataURL(data);
                    } else if (data instanceof ArrayBuffer) {
                        // ArrayBuffer 
                        const bytes = new Uint8Array(data);
                        let binary = '';
                        for (let i = 0; i < bytes.byteLength; i++) {
                            binary += String.fromCharCode(bytes[i]);
                        }
                        const base64 = btoa(binary);
                        if (window.AndroidDownload && window.AndroidDownload.saveBase64File) {
                            window.AndroidDownload.saveBase64File(base64, filename, mimeType);
                        }
                    }
                };
                
                //  JSON Export
                window.nativeDownloadJSON = function(obj, filename) {
                    const json = JSON.stringify(obj, null, 2);
                    window.nativeDownload(json, filename || 'data.json', 'application/json');
                };
                
                // Export
                window.nativeDownloadText = function(text, filename) {
                    window.nativeDownload(text, filename || 'text.txt', 'text/plain');
                };
                
                // Check
                window.isNativeDownloadAvailable = function() {
                    return !!(window.AndroidDownload && window.AndroidDownload.saveBase64File);
                };
                
                console.log('[DownloadBridge] Injection complete, bridge available:', window.isNativeDownloadAvailable());
            })();
        """.trimIndent()
        }
    }
    
    /**
     *  Toast Notice
     */
    @JavascriptInterface
    fun showToast(message: String) {
        scope.launch(Dispatchers.Main) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    
    // ====================  ====================
    
    /**
     *  - Create
     * @param filename 
     * @param mimeType MIME 
     * @param totalSize 
     * @return  ID，
     */
    @JavascriptInterface
    fun startChunkedDownload(filename: String, mimeType: String, totalSize: Long): String {
        val downloadId = java.util.UUID.randomUUID().toString()
        val safeFilename = sanitizeFilename(filename)
        
        try {
            // Create
            val tempDir = context.cacheDir
            val tempFile = File(tempDir, "download_${downloadId}_$safeFilename")
            val outputStream = java.io.FileOutputStream(tempFile)
            
            // Note
            val notificationId = notificationManager.showIndeterminateProgress(safeFilename)
            
            chunkedDownloads[downloadId] = ChunkedDownload(
                filename = safeFilename,
                mimeType = mimeType,
                totalSize = totalSize,
                outputStream = outputStream,
                file = tempFile,
                notificationId = notificationId
            )
            
            AppLogger.d("DownloadBridge", "Starting chunked download: id=$downloadId, file=$safeFilename, size=$totalSize")
            
            scope.launch(Dispatchers.Main) {
                Toast.makeText(context, AppStringsProvider.current().startDownload.replace("%s", safeFilename), Toast.LENGTH_SHORT).show()
            }
            
            return downloadId
        } catch (e: Exception) {
            AppLogger.e("DownloadBridge", "Failed to create chunked download", e)
            return ""
        }
    }
    
    /**
     * 
     * @param downloadId  ID
     * @param base64Chunk Base64 
     * @param chunkIndex Current
     * @param totalChunks 
     */
    @JavascriptInterface
    fun appendChunk(downloadId: String, base64Chunk: String, chunkIndex: Int, totalChunks: Int) {
        scope.launch(Dispatchers.IO) {
            try {
                val download = chunkedDownloads[downloadId] ?: run {
                    AppLogger.e("DownloadBridge", "Download task not found: $downloadId")
                    return@launch
                }
                
                download.totalChunks = totalChunks
                
                // Note
                val chunkBytes = Base64.decode(base64Chunk, Base64.DEFAULT)
                download.outputStream.write(chunkBytes)
                download.receivedChunks++
                
                // Note
                val progress = ((download.receivedChunks.toFloat() / totalChunks) * 100).toInt()
                AppLogger.d("DownloadBridge", "Chunk progress: $chunkIndex/$totalChunks ($progress%)")
                
                //  ( 5% )
                if (progress % 5 == 0 || progress == 100) {
                    notificationManager.updateProgress(download.notificationId, download.filename, progress)
                }
                
            } catch (e: Exception) {
                AppLogger.e("DownloadBridge", "Failed to write chunk", e)
                // Failed
                cleanupChunkedDownload(downloadId, false)
            }
        }
    }
    
    /**
     * 
     * @param downloadId  ID
     */
    @JavascriptInterface
    fun finishChunkedDownload(downloadId: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val download = chunkedDownloads[downloadId] ?: run {
                    AppLogger.e("DownloadBridge", "Download task not found: $downloadId")
                    return@launch
                }
                
                // Close
                download.outputStream.flush()
                download.outputStream.close()
                
                AppLogger.d("DownloadBridge", "Chunked download complete, saving file: ${download.filename}")
                
                // Save
                val fileBytes = download.file.readBytes()
                
                if (com.webtoapp.util.MediaSaver.isMediaFile(download.mimeType, download.filename)) {
                    // Save
                    val result = com.webtoapp.util.MediaSaver.saveFromBytes(
                        context, fileBytes, download.filename, download.mimeType
                    )
                    
                    withContext(Dispatchers.Main) {
                        when (result) {
                            is com.webtoapp.util.MediaSaver.SaveResult.Success -> {
                                val isImage = download.mimeType.startsWith("image/")
                                val typeText = if (isImage) AppStringsProvider.current().image else AppStringsProvider.current().video
                                Toast.makeText(context, AppStringsProvider.current().savedToGallery.replace("%s", typeText), Toast.LENGTH_SHORT).show()
                                notificationManager.showMediaSaveComplete(
                                    fileName = download.filename,
                                    uri = result.uri,
                                    mimeType = download.mimeType,
                                    isImage = isImage,
                                    progressNotificationId = download.notificationId
                                )
                            }
                            is com.webtoapp.util.MediaSaver.SaveResult.Error -> {
                                Toast.makeText(context, AppStringsProvider.current().saveFailedWithReason.replace("%s", result.message), Toast.LENGTH_SHORT).show()
                                notificationManager.showSaveFailed(download.filename, result.message, download.notificationId)
                            }
                        }
                    }
                } else {
                    // Save
                    val savedFile = saveToDownloadsInternal(fileBytes, download.filename)
                    
                    withContext(Dispatchers.Main) {
                        if (savedFile != null) {
                            Toast.makeText(context, AppStringsProvider.current().savedTo.replace("%s", savedFile.name), Toast.LENGTH_LONG).show()
                            notificationManager.showSaveComplete(
                                fileName = savedFile.name,
                                filePath = savedFile.absolutePath,
                                mimeType = download.mimeType,
                                progressNotificationId = download.notificationId
                            )
                        } else {
                            Toast.makeText(context, AppStringsProvider.current().saveFailed, Toast.LENGTH_SHORT).show()
                            notificationManager.showSaveFailed(download.filename, "Cannot write file", download.notificationId)
                        }
                    }
                }
                
                // Note
                cleanupChunkedDownload(downloadId, true)
                
            } catch (e: Exception) {
                AppLogger.e("DownloadBridge", "Failed to finish chunked download", e)
                cleanupChunkedDownload(downloadId, false)
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, AppStringsProvider.current().saveFailedWithReason.replace("%s", e.message ?: ""), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    /**
     * 
     */
    private fun cleanupChunkedDownload(downloadId: String, success: Boolean) {
        chunkedDownloads.remove(downloadId)?.let { download ->
            try {
                download.outputStream.close()
            } catch (e: Exception) { /*  */ }
            
            // Delete
            if (download.file.exists()) {
                download.file.delete()
            }
            
            AppLogger.d("DownloadBridge", "Chunked download cleanup complete: $downloadId, success=$success")
        }
    }
    
    /**
     * Save Base64 
     * （/）Save，Save
     * @param base64Data Base64 
     * @param filename 
     * @param mimeType MIME 
     */
    @JavascriptInterface
    fun saveBase64File(base64Data: String, filename: String, mimeType: String) {
        scope.launch(Dispatchers.IO) {
            // Show
            val progressNotificationId = notificationManager.showIndeterminateProgress(filename)
            
            try {
                //  Base64 
                val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)
                
                // Note
                val safeFilename = sanitizeFilename(filename)
                
                // Check
                if (com.webtoapp.util.MediaSaver.isMediaFile(mimeType, safeFilename)) {
                    // MediaSave
                    val result = com.webtoapp.util.MediaSaver.saveFromBytes(
                        context, decodedBytes, safeFilename, mimeType
                    )
                    
                    withContext(Dispatchers.Main) {
                        when (result) {
                            is com.webtoapp.util.MediaSaver.SaveResult.Success -> {
                                val isImage = mimeType.startsWith("image/")
                                val typeText = if (isImage) AppStringsProvider.current().image else AppStringsProvider.current().video
                                Toast.makeText(context, AppStringsProvider.current().savedToGallery.replace("%s", typeText), Toast.LENGTH_SHORT).show()
                                
                                // Show
                                notificationManager.showMediaSaveComplete(
                                    fileName = safeFilename,
                                    uri = result.uri,
                                    mimeType = mimeType,
                                    isImage = isImage,
                                    progressNotificationId = progressNotificationId
                                )
                            }
                            is com.webtoapp.util.MediaSaver.SaveResult.Error -> {
                                Toast.makeText(context, AppStringsProvider.current().saveFailedWithReason.replace("%s", result.message), Toast.LENGTH_SHORT).show()
                                notificationManager.showSaveFailed(safeFilename, result.message, progressNotificationId)
                            }
                        }
                    }
                } else {
                    // Save
                    val savedFile = saveToDownloadsInternal(decodedBytes, safeFilename)
                    
                    withContext(Dispatchers.Main) {
                        if (savedFile != null) {
                            Toast.makeText(context, AppStringsProvider.current().savedTo.replace("%s", savedFile.name), Toast.LENGTH_LONG).show()
                            
                            // Show
                            notificationManager.showSaveComplete(
                                fileName = savedFile.name,
                                filePath = savedFile.absolutePath,
                                mimeType = mimeType,
                                progressNotificationId = progressNotificationId
                            )
                        } else {
                            Toast.makeText(context, AppStringsProvider.current().saveFailed, Toast.LENGTH_SHORT).show()
                            notificationManager.showSaveFailed(safeFilename, "Cannot write file", progressNotificationId)
                        }
                    }
                }
                
            } catch (e: Exception) {
                AppLogger.e("DownloadBridge", "Failed to save file", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, AppStringsProvider.current().saveFailedWithReason.replace("%s", e.message ?: ""), Toast.LENGTH_SHORT).show()
                    notificationManager.showSaveFailed(filename, e.message ?: "Unknown error", progressNotificationId)
                }
            }
        }
    }
    
    /**
     * Save（，BackSave）
     * Android 10+  MediaStore API Save
     * Android 9  API
     */
    private fun saveToDownloadsInternal(bytes: ByteArray, filename: String): File? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+  MediaStore API Save
            saveToDownloadsMediaStore(bytes, filename)
        } else {
            // Android 9 
            saveToDownloadsLegacy(bytes, filename)
        }
    }
    
    /**
     * Android 10+  MediaStore API Save
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToDownloadsMediaStore(bytes: ByteArray, filename: String): File? {
        try {
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, filename)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, getMimeType(filename))
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/WebToApp")
                put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
            }
            
            val uri = context.contentResolver.insert(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                contentValues
            ) ?: return null
            
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(bytes)
            }
            
            // Note
            contentValues.clear()
            contentValues.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
            context.contentResolver.update(uri, contentValues, null, null)
            
            // Back File 
            val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val appDir = File(downloadDir, "WebToApp")
            AppLogger.d("DownloadBridge", "Save: ${appDir.absolutePath}/$filename")
            return File(appDir, filename)
            
        } catch (e: Exception) {
            AppLogger.e("DownloadBridge", "MediaStore Failed to save，", e)
            // App
            return saveToAppPrivateDir(bytes, filename)
        }
    }
    
    /**
     * Android 9  API
     */
    private fun saveToDownloadsLegacy(bytes: ByteArray, filename: String): File? {
        val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val appDir = File(downloadDir, "WebToApp")
        
        // Note
        if (!appDir.exists()) {
            appDir.mkdirs()
        }
        
        // Handle
        var targetFile = File(appDir, filename)
        var counter = 1
        val nameWithoutExt = filename.substringBeforeLast(".")
        val ext = if (filename.contains(".")) ".${filename.substringAfterLast(".")}" else ""
        
        while (targetFile.exists()) {
            targetFile = File(appDir, "${nameWithoutExt}_$counter$ext")
            counter++
        }
        
        // Note
        return try {
            FileOutputStream(targetFile).use { fos ->
                fos.write(bytes)
            }
            AppLogger.d("DownloadBridge", "Save: ${targetFile.absolutePath}")
            targetFile
        } catch (e: Exception) {
            AppLogger.e("DownloadBridge", "Failed to write file", e)
            null
        }
    }
    
    /**
     * SaveApp（）
     */
    private fun saveToAppPrivateDir(bytes: ByteArray, filename: String): File? {
        val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: context.filesDir
        
        // Note
        if (!downloadDir.exists()) {
            downloadDir.mkdirs()
        }
        
        // Handle
        var targetFile = File(downloadDir, filename)
        var counter = 1
        val nameWithoutExt = filename.substringBeforeLast(".")
        val ext = if (filename.contains(".")) ".${filename.substringAfterLast(".")}" else ""
        
        while (targetFile.exists()) {
            targetFile = File(downloadDir, "${nameWithoutExt}_$counter$ext")
            counter++
        }
        
        // Note
        return try {
            FileOutputStream(targetFile).use { fos ->
                fos.write(bytes)
            }
            AppLogger.d("DownloadBridge", "SaveApp: ${targetFile.absolutePath}")
            targetFile
        } catch (e: Exception) {
            AppLogger.e("DownloadBridge", "Failed to write file", e)
            null
        }
    }
    
    /**
     *  MIME 
     */
    private fun getMimeType(filename: String): String {
        val ext = filename.substringAfterLast(".", "").lowercase()
        return when (ext) {
            "json" -> "application/json"
            "txt" -> "text/plain"
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js" -> "application/javascript"
            "xml" -> "application/xml"
            "csv" -> "text/csv"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "svg" -> "image/svg+xml"
            "mp3" -> "audio/mpeg"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            else -> "application/octet-stream"
        }
    }
    
    /**
     * Save
     * @param content 
     * @param filename 
     */
    @JavascriptInterface
    fun saveTextFile(content: String, filename: String) {
        val base64Data = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.DEFAULT)
        saveBase64File(base64Data, filename, "text/plain")
    }
    
    /**
     * Save JSON 
     * @param jsonContent JSON 
     * @param filename 
     */
    @JavascriptInterface
    fun saveJsonFile(jsonContent: String, filename: String) {
        val base64Data = Base64.encodeToString(jsonContent.toByteArray(Charsets.UTF_8), Base64.DEFAULT)
        val safeFilename = if (filename.endsWith(".json")) filename else "$filename.json"
        saveBase64File(base64Data, safeFilename, "application/json")
    }
    
    /**
     * 
     */
    @JavascriptInterface
    fun isAvailable(): Boolean = true
    
    /**
     * （ JS ）
     */
    @JavascriptInterface
    fun getDownloadPath(): String {
        val downloadDir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: context.filesDir
        } else {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        }
        return downloadDir.absolutePath
    }
    
    /**
     * ，
     */
    private fun sanitizeFilename(filename: String): String {
        // Note
        var safe = filename.replace(UNSAFE_FILENAME_CHARS_REGEX, "_")
        
        // Note
        if (safe.length > 200) {
            val ext = safe.substringAfterLast(".", "")
            val name = safe.substringBeforeLast(".")
            safe = if (ext.isNotEmpty()) {
                "${name.take(190)}.$ext"
            } else {
                name.take(200)
            }
        }
        
        // Note
        if (safe.isBlank()) {
            safe = "download_${System.currentTimeMillis()}"
        }
        
        return safe
    }
}


