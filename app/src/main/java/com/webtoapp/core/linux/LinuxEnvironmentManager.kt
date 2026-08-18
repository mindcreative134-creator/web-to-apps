package com.webtoapp.core.linux

import android.annotation.SuppressLint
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
 * ：
 * 
 * ： Android Build
 * 
 * ：
 * - PRoot + Alpine + Node.js = ，
 * - ，Failed
 * - SELinux 
 * 
 * ：
 * 1. Build（dist/build ）
 * 2. Build， esbuild（ Android ）
 * 3. ： Kotlin Build
 * 
 * ：
 * -  PRoot
 * -  Linux rootfs
 * -  Node.js
 * - ，
 */
@SuppressLint("StaticFieldLeak")
class LinuxEnvironmentManager(private val context: Context) {
    
    companion object {
        private const val TAG = "LinuxEnvManager"
        
        @Volatile
        private var instance: LinuxEnvironmentManager? = null
        
        fun getInstance(context: Context): LinuxEnvironmentManager {
            return instance ?: synchronized(this) {
                instance ?: LinuxEnvironmentManager(context.applicationContext).also { 
                    instance = it 
                }
            }
        }
    }

    init {
        synchronized(Companion) {
            if (instance == null) {
                instance = this
            }
        }
    }
    
    // Note
    private val _state = MutableStateFlow<EnvironmentState>(EnvironmentState.NotInstalled)
    val state: StateFlow<EnvironmentState> = _state
    
    private val _progress = MutableStateFlow(InstallProgress())
    val installProgress: StateFlow<InstallProgress> = _progress
    
    // Build
    private val buildEngine by lazy { PureBuildEngine(context) }
    
    // Note
    private val engineDir: File by lazy { File(context.filesDir, "build_engine") }
    
    /**
     * （esbuild ）
     */
    fun isInstalled(): Boolean = NativeNodeEngine.isAvailable(context)
    
    /**
     * 
     */
    suspend fun checkEnvironment() = withContext(Dispatchers.IO) {
        _state.value = when {
            NativeNodeEngine.isAvailable(context) -> EnvironmentState.Ready
            else -> EnvironmentState.NotInstalled
        }
    }
    
    /**
     * 
     * 
     *  esbuild
     */
    suspend fun initialize(
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            AppLogger.d(TAG, "Build")
            
            _state.value = EnvironmentState.Downloading("esbuild", 0f)
            onProgress("Build...", 0.1f)
            
            val result = NativeNodeEngine.initialize(context) { step, progress ->
                _state.value = EnvironmentState.Installing(step, progress)
                _progress.value = InstallProgress(step, progress)
                onProgress(step, progress)
            }
            
            if (result.isFailure) {
                // esbuild Failed，
                //  Kotlin Build
                AppLogger.w(TAG, "esbuild Failed，Build")
                _state.value = EnvironmentState.Ready
                onProgress("Build", 1f)
                return@withContext Result.success(Unit)
            }
            
            _state.value = EnvironmentState.Ready
            onProgress("Done", 1f)
            
            AppLogger.d(TAG, "Build")
            Result.success(Unit)
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "Initialization failed", e)
            // Failed， Ready
            //  Kotlin Build
            _state.value = EnvironmentState.Ready
            Result.success(Unit)
        }
    }
    
    /**
     * Build
     */
    suspend fun buildProject(
        projectPath: String,
        outputPath: String,
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<BuildResult> = withContext(Dispatchers.IO) {
        buildEngine.build(projectPath, outputPath, onProgress)
    }
    
    /**
     * 
     */
    suspend fun getEnvironmentInfo(): EnvironmentInfo = withContext(Dispatchers.IO) {
        val esbuildAvailable = NativeNodeEngine.isAvailable(context)
        
        EnvironmentInfo(
            isInstalled = true, // （ Kotlin Build）
            nodeVersion = null,
            npmVersion = null,
            yarnVersion = null,
            pnpmVersion = null,
            esbuildAvailable = esbuildAvailable,
            storageUsed = calculateSize(engineDir),
            cacheSize = calculateSize(File(context.cacheDir, "build_cache"))
        )
    }
    
    /**
     * 
     */
    suspend fun clearCache(): Result<Long> = withContext(Dispatchers.IO) {
        try {
            var freed = 0L
            val cacheDir = File(context.cacheDir, "build_cache")
            if (cacheDir.exists()) {
                freed = calculateSize(cacheDir)
                cacheDir.deleteRecursively()
            }
            Result.success(freed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 
     */
    suspend fun reset(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            NativeNodeEngine.reset(context)
            engineDir.deleteRecursively()
            _state.value = EnvironmentState.NotInstalled
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * （）
     */
    suspend fun executeCommand(
        command: String,
        args: List<String> = emptyList(),
        workingDir: String = "",
        env: Map<String, String> = emptyMap(),
        timeout: Long = 300_000,
        onOutput: (String) -> Unit = {}
    ): CommandResult = withContext(Dispatchers.IO) {
        // If it is esbuild 
        if (command == "esbuild" && NativeNodeEngine.isAvailable(context)) {
            val result = NativeNodeEngine.executeEsbuild(
                context = context,
                args = args,
                workingDir = if (workingDir.isNotEmpty()) File(workingDir) else context.filesDir,
                env = env,
                timeout = timeout,
                onOutput = onOutput
            )
            return@withContext CommandResult(
                exitCode = result.exitCode,
                stdout = result.stdout,
                stderr = result.stderr,
                duration = result.duration
            )
        }
        
        // Note
        CommandResult(
            exitCode = -1,
            stdout = "",
            stderr = ": $command",
            duration = 0
        )
    }
    
    private fun calculateSize(dir: File): Long {
        if (!dir.exists()) return 0
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}

// ==========  ==========

sealed class EnvironmentState {
    object NotInstalled : EnvironmentState()
    object NodeNotInstalled : EnvironmentState()
    data class Downloading(val component: String, val progress: Float) : EnvironmentState()
    data class Installing(val step: String, val progress: Float) : EnvironmentState()
    object Ready : EnvironmentState()
    data class Error(val message: String, val recoverable: Boolean) : EnvironmentState()
}

data class CommandResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val duration: Long
)

data class EnvironmentInfo(
    val isInstalled: Boolean,
    val nodeVersion: String?,
    val npmVersion: String?,
    val yarnVersion: String?,
    val pnpmVersion: String?,
    val esbuildAvailable: Boolean = false,
    val storageUsed: Long,
    val cacheSize: Long
)

data class InstallProgress(
    val currentStep: String = "",
    val progress: Float = 0f
)

