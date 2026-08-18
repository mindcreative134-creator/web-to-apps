package com.webtoapp.core.bgm

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import com.webtoapp.core.crypto.AssetDecryptor
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.data.model.BgmConfig
import com.webtoapp.data.model.BgmItem
import com.webtoapp.data.model.BgmPlayMode
import java.io.File

/**
 * Background Music
 * Loop、、
 * 
 */
class BgmPlayer(private val context: Context) {
    
    companion object {
        private const val TAG = "BgmPlayer"
    }
    
    private var mediaPlayer: MediaPlayer? = null
    private var config: BgmConfig? = null
    private var currentIndex: Int = 0
    private var shuffledIndices: List<Int> = emptyList()
    private var isReleased = false
    
    // Encryption
    private val assetDecryptor by lazy { AssetDecryptor(context) }
    
    // （BGM）
    private val tempFileCache = mutableMapOf<String, File>()
    
    // Play
    private var onTrackChangedListener: ((BgmItem?) -> Unit)? = null
    private var onProgressListener: ((Long, Long) -> Unit)? = null  // (currentMs, totalMs)
    private var onPlayStateChangedListener: ((Boolean) -> Unit)? = null  // isPlaying
    
    //  Handler
    private val progressHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val progressRunnable = object : Runnable {
        override fun run() {
            if (!isReleased && mediaPlayer?.isPlaying == true) {
                try {
                    val current = mediaPlayer?.currentPosition?.toLong() ?: 0L
                    val total = mediaPlayer?.duration?.toLong() ?: 0L
                    onProgressListener?.invoke(current, total)
                } catch (e: Exception) {
                    // ignore
                }
                progressHandler.postDelayed(this, 100)  //  100ms 
            }
        }
    }
    
    /**
     * Settings
     */
    fun setOnTrackChangedListener(listener: ((BgmItem?) -> Unit)?) {
        onTrackChangedListener = listener
    }
    
    /**
     * Settings（）
     */
    fun setOnProgressListener(listener: ((Long, Long) -> Unit)?) {
        onProgressListener = listener
    }
    
    /**
     * Settings
     */
    fun setOnPlayStateChangedListener(listener: ((Boolean) -> Unit)?) {
        onPlayStateChangedListener = listener
    }
    
    /**
     * 
     */
    fun initialize(bgmConfig: BgmConfig) {
        if (bgmConfig.playlist.isEmpty()) return
        
        config = bgmConfig
        currentIndex = 0
        
        // Shuffle
        if (bgmConfig.playMode == BgmPlayMode.SHUFFLE) {
            shuffledIndices = bgmConfig.playlist.indices.shuffled()
        }
        
        if (bgmConfig.autoPlay) {
            playCurrentTrack()
        }
    }
    
    /**
     * Current
     */
    private fun playCurrentTrack() {
        val cfg = config ?: return
        if (cfg.playlist.isEmpty()) return
        
        val actualIndex = when (cfg.playMode) {
            BgmPlayMode.SHUFFLE -> shuffledIndices.getOrElse(currentIndex) { 0 }
            else -> currentIndex
        }
        
        val bgmItem = cfg.playlist.getOrNull(actualIndex) ?: return
        
        try {
            releaseMediaPlayer()
            
            mediaPlayer = MediaPlayer().apply {
                // Set
                if (bgmItem.path.startsWith("asset:///")) {
                    val assetPath = bgmItem.path.removePrefix("asset:///")
                    setAssetDataSource(this, assetPath)
                } else {
                    setDataSource(bgmItem.path)
                }
                
                // Set
                setVolume(cfg.volume, cfg.volume)
                
                // SetLoop（Loop）
                isLooping = cfg.playMode == BgmPlayMode.LOOP && cfg.playlist.size == 1
                
                // Play
                setOnCompletionListener {
                    onTrackCompleted()
                }
                
                // Note
                prepare()
                start()
                
                // Note
                onTrackChangedListener?.invoke(bgmItem)
                onPlayStateChangedListener?.invoke(true)
                
                // Start
                startProgressUpdates()
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Operation failed", e)
            // Note
            if (cfg.playlist.size > 1) {
                playNext()
            }
        }
    }
    
    /**
     * 
     */
    private fun onTrackCompleted() {
        val cfg = config ?: return
        
        when (cfg.playMode) {
            BgmPlayMode.LOOP -> {
                if (cfg.playlist.size == 1) {
                    // Loop， isLooping 
                } else {
                    // Loop
                    playNext()
                }
            }
            BgmPlayMode.SEQUENTIAL -> {
                // Sequential，
                if (currentIndex < cfg.playlist.size - 1) {
                    playNext()
                } else {
                    // List，
                    currentIndex = 0
                    playCurrentTrack()
                }
            }
            BgmPlayMode.SHUFFLE -> {
                // Shuffle，
                playNext()
            }
        }
    }
    
    /**
     * 
     */
    fun playNext() {
        val cfg = config ?: return
        if (cfg.playlist.isEmpty()) return
        
        currentIndex = (currentIndex + 1) % cfg.playlist.size
        
        // Shuffle，，
        if (cfg.playMode == BgmPlayMode.SHUFFLE && currentIndex == 0) {
            shuffledIndices = cfg.playlist.indices.shuffled()
        }
        
        playCurrentTrack()
    }
    
    /**
     * 
     */
    fun playPrevious() {
        val cfg = config ?: return
        if (cfg.playlist.isEmpty()) return
        
        currentIndex = if (currentIndex > 0) currentIndex - 1 else cfg.playlist.size - 1
        playCurrentTrack()
    }
    
    /**
     * 
     */
    fun play() {
        if (mediaPlayer == null && config != null) {
            playCurrentTrack()
        } else {
            mediaPlayer?.start()
            onPlayStateChangedListener?.invoke(true)
            startProgressUpdates()
        }
    }
    
    /**
     * 
     */
    fun pause() {
        mediaPlayer?.pause()
        onPlayStateChangedListener?.invoke(false)
        stopProgressUpdates()
    }
    
    /**
     * 
     */
    fun stop() {
        mediaPlayer?.stop()
        onPlayStateChangedListener?.invoke(false)
        stopProgressUpdates()
        releaseMediaPlayer()
    }
    
    /**
     * （）
     */
    fun seekTo(positionMs: Long) {
        try {
            mediaPlayer?.seekTo(positionMs.toInt())
        } catch (e: Exception) {
            // ignore
        }
    }
    
    /**
     * Current（）
     */
    fun getCurrentPosition(): Long {
        return try {
            mediaPlayer?.currentPosition?.toLong() ?: 0L
        } catch (e: Exception) {
            0L
        }
    }
    
    /**
     * （）
     */
    fun getDuration(): Long {
        return try {
            mediaPlayer?.duration?.toLong() ?: 0L
        } catch (e: Exception) {
            0L
        }
    }
    
    /**
     * 
     */
    private fun startProgressUpdates() {
        progressHandler.removeCallbacks(progressRunnable)
        if (onProgressListener != null) {
            progressHandler.post(progressRunnable)
        }
    }
    
    /**
     * 
     */
    private fun stopProgressUpdates() {
        progressHandler.removeCallbacks(progressRunnable)
    }
    
    /**
     * 
     */
    fun isPlaying(): Boolean {
        return try {
            mediaPlayer?.isPlaying == true
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Settings
     */
    fun setVolume(volume: Float) {
        config = config?.copy(volume = volume)
        mediaPlayer?.setVolume(volume, volume)
    }
    
    /**
     * Current
     */
    fun getCurrentTrack(): BgmItem? {
        val cfg = config ?: return null
        val actualIndex = when (cfg.playMode) {
            BgmPlayMode.SHUFFLE -> shuffledIndices.getOrElse(currentIndex) { 0 }
            else -> currentIndex
        }
        return cfg.playlist.getOrNull(actualIndex)
    }
    
    /**
     *  MediaPlayer
     */
    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (e: Exception) {
            // ignore
        }
        try {
            mediaPlayer?.release()
        } catch (e: Exception) {
            // ignore
        }
        mediaPlayer = null
    }
    
    /**
     * Settings Asset （）
     */
    private fun setAssetDataSource(player: MediaPlayer, assetPath: String) {
        // Version
        val encryptedPath = "$assetPath.enc"
        val hasEncrypted = try {
            context.assets.open(encryptedPath).use { true }
        } catch (e: Exception) {
            false
        }
        
        if (hasEncrypted) {
            // EncryptionVersion，
            AppLogger.d(TAG, "BGM: $encryptedPath")
            
            // Check
            val cachedFile = tempFileCache[assetPath]
            if (cachedFile != null && cachedFile.exists()) {
                AppLogger.d(TAG, "BGM: ${cachedFile.absolutePath}")
                player.setDataSource(cachedFile.absolutePath)
                return
            }
            
            try {
                // Decryption
                val decryptedData = assetDecryptor.loadAsset(assetPath)
                val tempFile = File(context.cacheDir, "bgm_${assetPath.hashCode()}.mp3")
                tempFile.writeBytes(decryptedData)
                tempFileCache[assetPath] = tempFile
                
                AppLogger.d(TAG, "BGM: ${tempFile.absolutePath} (${decryptedData.size} bytes)")
                player.setDataSource(tempFile.absolutePath)
            } catch (e: Exception) {
                AppLogger.e(TAG, "BGMFailed: $assetPath", e)
                throw e
            }
        } else {
            // Version， openFd
            try {
                val afd: AssetFileDescriptor = context.assets.openFd(assetPath)
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                AppLogger.d(TAG, "BGM: $assetPath")
            } catch (e: Exception) {
                AppLogger.e(TAG, "BGMFailed: $assetPath", e)
                throw e
            }
        }
    }
    
    /**
     * 
     */
    private fun clearTempFiles() {
        tempFileCache.values.forEach { file ->
            try {
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                // ignore
            }
        }
        tempFileCache.clear()
    }
    
    /**
     * 
     */
    fun release() {
        isReleased = true
        stopProgressUpdates()
        releaseMediaPlayer()
        clearTempFiles()
        config = null
        onTrackChangedListener = null
        onProgressListener = null
        onPlayStateChangedListener = null
    }
}


