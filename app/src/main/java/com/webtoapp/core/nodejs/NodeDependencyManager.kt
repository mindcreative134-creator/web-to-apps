package com.webtoapp.core.nodejs

import android.content.Context
import android.os.Build
import com.webtoapp.core.download.DependencyDownloadEngine
import com.webtoapp.core.download.DependencyDownloadNotification
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

/**
 * Node.js 
 * 
 *  Node.js 。
 *  nodejs-mobile  Android  Node.js Build（libnode.so）。
 * libnode.so （shared library）， JNI dlopen + node::Start() 。
 * 
 * ：
 * - App： (nodejs_deps/node/{abi}/libnode.so)  dlopen 
 * - Export APK (Shell )：Build lib/{abi}/libnode.so， nativeLibraryDir
 *    dlopen （Android 10+ W^X / Android 15+ SELinux ）
 * 
 * 。
 */
object NodeDependencyManager {
    
    private const val TAG = "NodeDependencyManager"
    
    /**
     * Node.js Version (nodejs-mobile  Android Build)
     * : github.com/nodejs-mobile/nodejs-mobile
     * : libnode.so（， dlopen + node::Start() ）
     */
    const val NODE_VERSION = "18.20.4"
    
    // ====================  ====================
    
    enum class MirrorRegion { CN, GLOBAL }
    
    /**  GitHub （） */
    private val GITHUB_CN_PROXIES = listOf(
        "https://ghfast.top/",
        "https://gh-proxy.com/",
        "https://ghproxy.cc/"
    )
    
    /** GitHub  Node.js  */
    private val NODE_GITHUB_URL = "https://github.com/nodejs-mobile/nodejs-mobile/releases/download/v${NODE_VERSION}/nodejs-mobile-v${NODE_VERSION}-android.zip"
    
    data class MirrorConfig(
        /** nodejs-mobile  URL （， fallback） */
        val nodeUrls: List<String>
    )
    
    /**
     * 
     * nodejs-mobile GitHub  +  fallback
     */
    private val CN_MIRROR = MirrorConfig(
        nodeUrls = GITHUB_CN_PROXIES.map { proxy -> "${proxy}${NODE_GITHUB_URL}" } + NODE_GITHUB_URL
    )
    
    /**
     * 
     * nodejs-mobile GitHub Releases 
     */
    private val GLOBAL_MIRROR = MirrorConfig(
        nodeUrls = listOf(NODE_GITHUB_URL)
    )
    
    /**  URL  */
    private const val MAX_RETRY_PER_URL = 2
    
    /** （） */
    private const val RETRY_DELAY_MS = 2000L
    
    // ====================  ====================
    
    sealed class DownloadState {
        object Idle : DownloadState()
        data class Downloading(val progress: Float, val currentFile: String, val bytesDownloaded: Long, val totalBytes: Long) : DownloadState()
        data class Verifying(val fileName: String) : DownloadState()
        data class Extracting(val fileName: String) : DownloadState()
        object Complete : DownloadState()
        data class Error(val message: String, val retryable: Boolean = true) : DownloadState()
        /**  */
        data class Paused(val progress: Float, val currentFile: String, val bytesDownloaded: Long, val totalBytes: Long) : DownloadState()
    }
    
    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState
    
    /** Settings（null = ） */
    private var _userMirrorRegion: MirrorRegion? = null
    
    // ====================  API ====================
    
    /**
     * Settings
     */
    fun setMirrorRegion(region: MirrorRegion?) {
        _userMirrorRegion = region
    }
    
    /**
     * Current（Settings）
     */
    fun getMirrorRegion(): MirrorRegion {
        _userMirrorRegion?.let { return it }
        val lang = Locale.getDefault().language
        return if (lang == "zh") MirrorRegion.CN else MirrorRegion.GLOBAL
    }
    
    /**
     * Current
     */
    fun getMirrorConfig(): MirrorConfig {
        return when (getMirrorRegion()) {
            MirrorRegion.CN -> CN_MIRROR
            MirrorRegion.GLOBAL -> GLOBAL_MIRROR
        }
    }
    
    /**
     * 
     */
    fun getDepsDir(context: Context): File {
        return File(context.filesDir, "nodejs_deps").also { it.mkdirs() }
    }
    
    /**
     *  Node.js 
     */
    fun getNodeDir(context: Context): File {
        val abi = getDeviceAbi()
        return File(getDepsDir(context), "node/$abi").also { it.mkdirs() }
    }
    
    /**
     *  Node.js 
     */
    fun getNodeProjectsDir(context: Context): File {
        return File(context.filesDir, "nodejs_projects").also { it.mkdirs() }
    }
    
    /**
     * Node.js （ nativeLibraryDir ）
     */
    const val NODE_BINARY_NAME = "libnode.so"
    
    /**
     *  Node.js 
     *  nativeLibraryDir（ SELinux ），。
     */
    fun isNodeReady(context: Context): Boolean {
        // 1.  nativeLibraryDir (bundled via jniLibs, SELinux apk_data_file label)
        val nativeNode = File(context.applicationInfo.nativeLibraryDir, NODE_BINARY_NAME)
        if (nativeNode.exists()) return true
        // 2. 
        val cachedNode = File(getNodeDir(context), NODE_BINARY_NAME)
        return cachedNode.exists()
    }
    
    /**
     *  Node.js 
     *  nativeLibraryDir（SELinux  execute_no_trans），
     */
    fun getNodeExecutablePath(context: Context): String {
        val nativeNode = File(context.applicationInfo.nativeLibraryDir, NODE_BINARY_NAME)
        if (nativeNode.exists()) {
            AppLogger.d(TAG, " nativeLibraryDir Node: ${nativeNode.absolutePath}")
            return nativeNode.absolutePath
        }
        val cachedNode = File(getNodeDir(context), NODE_BINARY_NAME)
        AppLogger.d(TAG, " Node: ${cachedNode.absolutePath}")
        return cachedNode.absolutePath
    }
    
    /**
     *  libnode.so （ dlopen ）
     *  nativeLibraryDir，
     * @return ，Back null
     */
    fun getNodeLibraryPath(context: Context): String? {
        // 1. nativeLibraryDir（Export APK App）
        val nativeNode = File(context.applicationInfo.nativeLibraryDir, NODE_BINARY_NAME)
        if (nativeNode.exists()) {
            AppLogger.d(TAG, "libnode.so  (nativeLibraryDir): ${nativeNode.absolutePath}")
            return nativeNode.absolutePath
        }
        // 2. 
        val cachedNode = File(getNodeDir(context), NODE_BINARY_NAME)
        if (cachedNode.exists()) {
            AppLogger.d(TAG, "libnode.so  (): ${cachedNode.absolutePath}")
            return cachedNode.absolutePath
        }
        AppLogger.w(TAG, "libnode.so ")
        return null
    }
    
    /**
     *  Node.js 
     * 
     * @return true 
     */
    suspend fun downloadNodeRuntime(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            _downloadState.value = DownloadState.Idle
            DependencyDownloadNotification.getInstance(context)
            DependencyDownloadEngine.reset()
            val mirror = getMirrorConfig()
            
            if (!isNodeReady(context)) {
                val success = downloadNode(context, mirror)
                if (!success) return@withContext false
            }
            
            _downloadState.value = DownloadState.Complete
            AppLogger.i(TAG, "Node.js Download complete")
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, " Node.js Failed", e)
            _downloadState.value = DownloadState.Error(e.message ?: "UnknownError")
            false
        }
    }
    
    /**
     * 
     */
    fun clearCache(context: Context) {
        getDepsDir(context).deleteRecursively()
        AppLogger.i(TAG, "Node.js ")
    }
    
    /**
     * （）
     */
    fun getCacheSize(context: Context): Long {
        return getDepsDir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
    
    // ====================  ====================
    
    /**
     *  ABI
     */
    fun getDeviceAbi(): String {
        return Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
    }
    
    /**
     *  Node.js 
     * : github.com/nodejs-mobile/nodejs-mobile
     * : .zip  ABI  libnode.so
     */
    /**
     *  fallback + 
     */
    private suspend fun downloadWithRetry(
        urls: List<String>,
        destFile: File,
        displayName: String,
        context: Context?
    ): Boolean {
        for ((urlIndex, url) in urls.withIndex()) {
            val sourceName = if (urls.size > 1) "$displayName [${urlIndex + 1}/${urls.size}]" else displayName
            AppLogger.i(TAG, " $sourceName: $url")
            
            for (attempt in 1..MAX_RETRY_PER_URL) {
                val success = DependencyDownloadEngine.downloadFile(url, destFile, sourceName, context)
                if (success) return true
                
                if (attempt < MAX_RETRY_PER_URL) {
                    AppLogger.i(TAG, "$sourceName Download failed, ${RETRY_DELAY_MS / 1000}s  ($attempt/$MAX_RETRY_PER_URL)")
                    kotlinx.coroutines.delay(RETRY_DELAY_MS)
                    DependencyDownloadEngine._state.value = DependencyDownloadEngine.State.Idle
                }
            }
            
            if (urlIndex < urls.lastIndex) {
                val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
                tmpFile.delete()
                AppLogger.i(TAG, "$sourceName Failed，...")
                DependencyDownloadEngine._state.value = DependencyDownloadEngine.State.Idle
            }
        }
        return false
    }
    
    private suspend fun downloadNode(context: Context, mirror: MirrorConfig): Boolean {
        val abi = getDeviceAbi()
        val nodeUrls = mirror.nodeUrls
        val fileName = nodeUrls.first().substringAfterLast("/")
        val destDir = getNodeDir(context)
        val archiveFile = File(getDepsDir(context), fileName)
        
        AppLogger.i(TAG, " Node.js  ( ${nodeUrls.size} )")
        
        //  zip （ fallback + ）
        val downloaded = downloadWithRetry(nodeUrls, archiveFile, "Node.js $NODE_VERSION ($abi)", context)
        syncEngineState()
        if (!downloaded) return false
        
        //  zip
        _downloadState.value = DownloadState.Extracting("Node.js")
        DependencyDownloadEngine._state.value = DependencyDownloadEngine.State.Extracting("Node.js")
        try {
            extractNodeZip(archiveFile, destDir, abi)
            
            //  libnode.so 
            val nodeLib = File(destDir, NODE_BINARY_NAME)
            if (nodeLib.exists()) {
                nodeLib.setExecutable(true, false)
                AppLogger.i(TAG, "Node.js : ${nodeLib.absolutePath} (${nodeLib.length()} bytes)")
            } else {
                AppLogger.e(TAG, " $NODE_BINARY_NAME (ABI: $abi)")
                _downloadState.value = DownloadState.Error(" Node.js  (ABI: $abi)")
                return false
            }
            
            // Note
            archiveFile.delete()
            return true
        } catch (e: Exception) {
            AppLogger.e(TAG, " Node.js Failed", e)
            _downloadState.value = DownloadState.Error(" Node.js Failed: ${e.message}")
            return false
        }
    }
    
    /**
     *  nodejs-mobile zip Current ABI  libnode.so
     * zip : bin/<abi>/libnode.so
     * libnode.so ， JNI dlopen + node::Start() 
     */
    private fun extractNodeZip(zipFile: File, destDir: File, abi: String) {
        val zipInput = java.util.zip.ZipInputStream(zipFile.inputStream().buffered())
        var foundLib = false
        
        zipInput.use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                // Current ABI  libnode.so
                if (!entry.isDirectory && entry.name.contains(abi) && entry.name.endsWith("libnode.so")) {
                    val outFile = File(destDir, NODE_BINARY_NAME)
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        zis.copyTo(fos)
                    }
                    outFile.setExecutable(true, false)
                    foundLib = true
                    AppLogger.i(TAG, " ${entry.name} -> ${outFile.absolutePath}")
                } else if (!entry.isDirectory && entry.name.endsWith(".so") && entry.name.contains(abi)) {
                    // Current ABI  .so 
                    val soName = entry.name.substringAfterLast("/")
                    val outFile = File(destDir, soName)
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        zis.copyTo(fos)
                    }
                }
                entry = zis.nextEntry
            }
        }
        
        if (!foundLib) {
            throw IllegalStateException("zip  $abi/libnode.so")
        }
    }
    
    /**
     *  DownloadState
     */
    private fun syncEngineState() {
        when (val es = DependencyDownloadEngine.state.value) {
            is DependencyDownloadEngine.State.Downloading -> {
                _downloadState.value = DownloadState.Downloading(
                    progress = es.progress,
                    currentFile = es.displayName,
                    bytesDownloaded = es.bytesDownloaded,
                    totalBytes = es.totalBytes
                )
            }
            is DependencyDownloadEngine.State.Paused -> {
                _downloadState.value = DownloadState.Paused(
                    progress = es.progress,
                    currentFile = es.displayName,
                    bytesDownloaded = es.bytesDownloaded,
                    totalBytes = es.totalBytes
                )
            }
            is DependencyDownloadEngine.State.Error -> {
                _downloadState.value = DownloadState.Error(es.message)
            }
            else -> {}
        }
    }
    
    /**
     *  SHA-256 
     */
    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}


