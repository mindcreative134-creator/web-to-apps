package com.webtoapp.core.stats

import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * App
 *  App 
 */
class AppUsageTracker(
    private val repository: AppStatsRepository
) {
    companion object {
        private const val TAG = "AppUsageTracker"
    }
    
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    // ：appId → 
    private val activeSessions = ConcurrentHashMap<Long, Long>()
    
    /**
     * App
     *  WebViewActivity / ShellActivity  onCreate 
     */
    fun trackLaunch(appId: Long) {
        activeSessions[appId] = System.currentTimeMillis()
        scope.launch {
            repository.recordLaunch(appId)
        }
        AppLogger.d(TAG, "trackLaunch: appId=$appId")
    }
    
    /**
     * AppClose
     *  WebViewActivity / ShellActivity  onDestroy 
     */
    fun trackClose(appId: Long) {
        val startTime = activeSessions.remove(appId) ?: return
        val duration = System.currentTimeMillis() - startTime
        if (duration > 1000) { //  1 
            scope.launch {
                repository.recordUsageDuration(appId, duration)
            }
            AppLogger.d(TAG, "trackClose: appId=$appId, duration=${duration}ms")
        }
    }
    
    /**
     * App（）
     *  onPause ，SaveCurrent
     */
    fun trackPause(appId: Long) {
        val startTime = activeSessions[appId] ?: return
        val duration = System.currentTimeMillis() - startTime
        if (duration > 1000) {
            scope.launch {
                repository.recordUsageDuration(appId, duration)
            }
        }
        // Note
        activeSessions[appId] = System.currentTimeMillis()
    }
    
    /**
     * App（）
     *  onResume 
     */
    fun trackResume(appId: Long) {
        activeSessions[appId] = System.currentTimeMillis()
    }
}

