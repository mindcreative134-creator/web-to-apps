package com.webtoapp.core.frontend

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Build
 * 
 * ImportBuild：
 * 1. 
 * 2. Build
 * 3. Copy
 * 
 * ：Build，Build
 */
class FrontendProjectBuilder(private val context: Context) {
    
    companion object {
        private const val TAG = "FrontendProjectBuilder"
    }
    
    // Build
    private val _buildState = MutableStateFlow<BuildState>(BuildState.Idle)
    val buildState: StateFlow<BuildState> = _buildState
    
    // Build
    private val _buildLogs = MutableStateFlow<List<BuildLogEntry>>(emptyList())
    val buildLogs: StateFlow<List<BuildLogEntry>> = _buildLogs
    
    /**
     * Import
     * 
     * @param projectPath （ dist ）
     * @return Import
     */
    suspend fun importProject(projectPath: String): Result<ImportResult> = withContext(Dispatchers.IO) {
        _buildLogs.value = emptyList()
        
        try {
            _buildState.value = BuildState.Scanning
            addLog(LogLevel.INFO, "...")
            
            val projectDir = File(projectPath)
            if (!projectDir.exists()) {
                throw Exception(": $projectPath")
            }
            
            // Note
            addLog(LogLevel.INFO, "...")
            val detection = ProjectDetector.detectProject(projectPath)
            
            addLog(LogLevel.INFO, ": ${getFrameworkDisplayName(detection.framework)}")
            if (detection.frameworkVersion != null) {
                addLog(LogLevel.INFO, "Version: ${detection.frameworkVersion}")
            }

            
            // Check
            detection.issues.forEach { issue ->
                when (issue.severity) {
                    IssueSeverity.ERROR -> {
                        addLog(LogLevel.ERROR, issue.message)
                        throw Exception(issue.message)
                    }
                    IssueSeverity.WARNING -> addLog(LogLevel.WARNING, issue.message)
                    IssueSeverity.INFO -> addLog(LogLevel.INFO, issue.message)
                }
            }
            
            // OK
            val outputDir = File(detection.outputDir)
            if (!outputDir.exists() || !outputDir.isDirectory) {
                throw Exception("Build， npm run build")
            }
            
            // Check index.html
            val indexHtml = File(outputDir, "index.html")
            if (!indexHtml.exists()) {
                throw Exception(" index.html")
            }
            
            addLog(LogLevel.INFO, ": ${outputDir.name}")
            
            // Note
            val files = outputDir.walkTopDown().filter { it.isFile }.toList()
            addLog(LogLevel.INFO, " ${files.size} ")
            
            _buildState.value = BuildState.Importing(0f, "Import...")
            
            // Return result（Copy ViewModel ）
            _buildState.value = BuildState.Success(outputDir.absolutePath, files.size)
            addLog(LogLevel.INFO, "，Import")
            
            Result.success(ImportResult(
                outputPath = outputDir.absolutePath,
                framework = detection.framework,
                fileCount = files.size,
                hasTypeScript = detection.hasTypeScript,
                dependencies = detection.dependencies.size + detection.devDependencies.size
            ))
            
        } catch (e: Exception) {
            AppLogger.d(TAG, "ImportFailed", e)
            addLog(LogLevel.ERROR, "ImportFailed: ${e.message}")
            _buildState.value = BuildState.Error(e.message ?: "UnknownError")
            Result.failure(e)
        }
    }
    
    /**
     * 
     */
    private fun addLog(level: LogLevel, message: String) {
        val entry = BuildLogEntry(
            timestamp = System.currentTimeMillis(),
            level = level,
            message = message
        )
        _buildLogs.value = _buildLogs.value + entry
    }
    
    /**
     * 
     */
    fun reset() {
        _buildState.value = BuildState.Idle
        _buildLogs.value = emptyList()
    }
    
    /**
     * 
     */
    private fun getFrameworkDisplayName(framework: FrontendFramework): String {
        return when (framework) {
            FrontendFramework.VUE -> "Vue.js"
            FrontendFramework.REACT -> "React"
            FrontendFramework.NEXT -> "Next.js"
            FrontendFramework.NUXT -> "Nuxt.js"
            FrontendFramework.ANGULAR -> "Angular"
            FrontendFramework.SVELTE -> "Svelte"
            FrontendFramework.VITE -> "Vite"
            FrontendFramework.UNKNOWN -> "Website"
        }
    }
}

/**
 * Import
 */
data class ImportResult(
    val outputPath: String,
    val framework: FrontendFramework,
    val fileCount: Int,
    val hasTypeScript: Boolean,
    val dependencies: Int
)

