package com.webtoapp.core.python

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
import java.util.Locale

/**
 * Python 
 * 
 *  Python （python-build-standalone  Android Build）。
 *  ProcessBuilder  Python ， PHP 。
 * 
 * ：
 * - App： (python_deps/{abi}/) 
 * - Export APK (Shell )：Build lib/{abi}/libpython*.so， nativeLibraryDir
 * 
 * 。
 */
object PythonDependencyManager {
    
    private const val TAG = "PythonDependencyManager"
    
    /**
     * Python Version
     * : github.com/astral-sh/python-build-standalone
     * : tar.gz (install_only_stripped)  Python  + 
     *  musl LinkBuild， musl Link Android 
     * 
     * musl Link: Alpine Linux  (dl-cdn.alpinelinux.org)
     * : ld-musl-{arch}.so.1 --library-path <lib_dir> python3.12 script.py
     */
    const val PYTHON_VERSION = "3.12"
    const val PYTHON_FULL_VERSION = "3.12.12"
    private const val PYTHON_BUILD_TAG = "20260211"
    
    // musl LinkVersion（ Alpine Linux）
    private const val MUSL_VERSION = "1.2.5-r9"
    private const val MUSL_ALPINE_BRANCH = "v3.21"
    
    // ====================  ====================
    
    enum class MirrorRegion { CN, GLOBAL }
    
    /**  GitHub  */
    private val GITHUB_CN_PROXIES = listOf(
        "https://ghfast.top/",
        "https://gh-proxy.com/",
        "https://ghproxy.cc/"
    )

    /**
     * （ABI -> GitHub Release URL）
     * astral-sh/python-build-standalone  musl Link CPython Build
     * musl BuildNone glibc ， Android  Linux 
     * 
     *  URL (HTTP 200):
     * - aarch64-unknown-linux-musl (arm64-v8a)
     * - x86_64-unknown-linux-musl  (x86_64)
     * armv7  gnueabihf Build（Link），
     */
    private fun getPythonUrl(abi: String): String {
        // ABI -> (arch-triple, variant)
        //  musl Link；armv7  gnueabihf
        val tripleMap = mapOf(
            "arm64-v8a"   to "aarch64-unknown-linux-musl",
            "x86_64"      to "x86_64-unknown-linux-musl",
            "armeabi-v7a" to "armv7-unknown-linux-gnueabihf",
            "x86"         to "x86_64-unknown-linux-musl"  // x86 ， x86_64
        )
        val triple = tripleMap[abi] ?: "aarch64-unknown-linux-musl"
        // URL  + ，GitHub 
        return "https://github.com/astral-sh/python-build-standalone/releases/download/$PYTHON_BUILD_TAG/cpython-${PYTHON_FULL_VERSION}+${PYTHON_BUILD_TAG}-${triple}-install_only_stripped.tar.gz"
    }
    
    /**
     * musl Link（ Alpine Linux ）
     *  aarch64  x86_64 （armv7 Python  gnueabihf Build， musl）
     */
    private fun getMuslLinkerUrl(abi: String): String? {
        val archMap = mapOf(
            "arm64-v8a"   to "aarch64",
            "x86_64"      to "x86_64",
            "x86"         to "x86_64"
        )
        val arch = archMap[abi] ?: return null
        return "https://dl-cdn.alpinelinux.org/alpine/$MUSL_ALPINE_BRANCH/main/$arch/musl-$MUSL_VERSION.apk"
    }
    
    /**
     *  musl Link
     */
    fun getMuslLinkerName(abi: String): String {
        val archMap = mapOf(
            "arm64-v8a"   to "aarch64",
            "x86_64"      to "x86_64",
            "x86"         to "x86_64",
            "armeabi-v7a" to "armhf"
        )
        val arch = archMap[abi] ?: "aarch64"
        return "ld-musl-$arch.so.1"
    }
    
    data class MirrorConfig(
        val pythonUrls: List<String>,
        val muslLinkerUrl: String? = null
    )
    
    private fun getCnMirror(abi: String): MirrorConfig {
        val baseUrl = getPythonUrl(abi)
        return MirrorConfig(
            pythonUrls = GITHUB_CN_PROXIES.map { proxy -> "${proxy}${baseUrl}" } + baseUrl,
            muslLinkerUrl = getMuslLinkerUrl(abi)
        )
    }
    
    private fun getGlobalMirror(abi: String): MirrorConfig {
        return MirrorConfig(
            pythonUrls = listOf(getPythonUrl(abi)),
            muslLinkerUrl = getMuslLinkerUrl(abi)
        )
    }
    
    /**  URL  */
    private const val MAX_RETRY_PER_URL = 2
    private const val RETRY_DELAY_MS = 2000L
    
    // ====================  ====================
    
    sealed class DownloadState {
        object Idle : DownloadState()
        data class Downloading(val progress: Float, val currentFile: String, val bytesDownloaded: Long, val totalBytes: Long) : DownloadState()
        data class Extracting(val fileName: String) : DownloadState()
        object Complete : DownloadState()
        data class Error(val message: String, val retryable: Boolean = true) : DownloadState()
        data class Paused(val progress: Float, val currentFile: String, val bytesDownloaded: Long, val totalBytes: Long) : DownloadState()
    }
    
    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState
    
    private var _userMirrorRegion: MirrorRegion? = null
    
    // ====================  API ====================
    
    fun setMirrorRegion(region: MirrorRegion?) {
        _userMirrorRegion = region
    }
    
    fun getMirrorRegion(): MirrorRegion {
        _userMirrorRegion?.let { return it }
        val lang = Locale.getDefault().language
        return if (lang == "zh") MirrorRegion.CN else MirrorRegion.GLOBAL
    }
    
    fun getDepsDir(context: Context): File {
        return File(context.filesDir, "python_deps").also { it.mkdirs() }
    }
    
    fun getPythonDir(context: Context): File {
        return File(getDepsDir(context), "python").also { it.mkdirs() }
    }
    
    fun getProjectsDir(context: Context): File {
        return File(context.filesDir, "python_projects").also { it.mkdirs() }
    }
    
    fun getDeviceAbi(): String {
        return Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
    }
    
    /**
     *  Python 
     *  python3.12（） python3（Link）
     *  > 1MB Link
     */
    fun isPythonReady(context: Context): Boolean {
        val pythonBin312 = File(getPythonDir(context), "bin/python3.12")
        if (pythonBin312.exists() && pythonBin312.length() > 1024 * 1024) return true
        val pythonBin = File(getPythonDir(context), "bin/python3")
        if (pythonBin.exists() && pythonBin.length() > 1024 * 1024) return true
        //  nativeLibraryDir（Export APK ）
        val nativePython = File(context.applicationInfo.nativeLibraryDir, "libpython3.so")
        return nativePython.exists() && nativePython.length() > 1024 * 1024
    }
    
    /**
     *  Python 
     *  python3.12（） python3（Link）
     */
    fun getPythonExecutablePath(context: Context): String {
        //  nativeLibraryDir（SELinux ，Export APK ）
        val nativePython = File(context.applicationInfo.nativeLibraryDir, "libpython3.so")
        if (nativePython.exists() && nativePython.length() > 1024 * 1024) {
            AppLogger.d(TAG, " nativeLibraryDir Python: ${nativePython.absolutePath} (${nativePython.length() / 1024} KB)")
            return nativePython.absolutePath
        }
        //  -  python3.12（）， python3（Link）
        val downloaded312 = File(getPythonDir(context), "bin/python3.12")
        if (downloaded312.exists() && downloaded312.length() > 1024 * 1024) {
            AppLogger.d(TAG, " Python: ${downloaded312.absolutePath} (${downloaded312.length() / 1024} KB)")
            return downloaded312.absolutePath
        }
        val downloaded = File(getPythonDir(context), "bin/python3")
        AppLogger.d(TAG, " Python (fallback): ${downloaded.absolutePath}")
        return downloaded.absolutePath
    }
    
    /**
     *  Python （PYTHONHOME）
     */
    fun getPythonHome(context: Context): String {
        return getPythonDir(context).absolutePath
    }
    
    /**
     *  musl Link
     *  Android  musl Link Python  musl linker :
     *   ld-musl-aarch64.so.1 --library-path <lib_dir> python3.12 script.py
     * @return linker ，Back null
     */
    fun getMuslLinkerPath(context: Context): String? {
        //  nativeLibraryDir（Export APK ，SELinux ）
        val nativeLinker = File(context.applicationInfo.nativeLibraryDir, "libmusl-linker.so")
        if (nativeLinker.exists()) {
            return nativeLinker.absolutePath
        }
        // Note
        val abi = getDeviceAbi()
        val linkerName = getMuslLinkerName(abi)
        val downloadedLinker = File(getPythonDir(context), "lib/$linkerName")
        if (downloadedLinker.exists()) {
            return downloadedLinker.absolutePath
        }
        return null
    }
    
    /**
     *  pip 
     */
    fun getPipPath(context: Context): String {
        return File(getPythonDir(context), "bin/pip3").absolutePath
    }
    
    /**
     *  Python 
     */
    suspend fun downloadPythonRuntime(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            _downloadState.value = DownloadState.Idle
            DependencyDownloadNotification.getInstance(context)
            DependencyDownloadEngine.reset()
            
            if (isPythonReady(context)) {
                _downloadState.value = DownloadState.Complete
                return@withContext true
            }
            
            val abi = getDeviceAbi()
            val mirror = when (getMirrorRegion()) {
                MirrorRegion.CN -> getCnMirror(abi)
                MirrorRegion.GLOBAL -> getGlobalMirror(abi)
            }
            
            val success = downloadPython(context, mirror, abi)
            if (!success) return@withContext false
            
            _downloadState.value = DownloadState.Complete
            AppLogger.i(TAG, "Python Download complete")
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, " Python Failed", e)
            _downloadState.value = DownloadState.Error(e.message ?: "UnknownError")
            false
        }
    }
    
    /**
     *  pip 
     */
    suspend fun installRequirements(
        context: Context,
        projectDir: File,
        onOutput: ((String) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val reqFile = File(projectDir, "requirements.txt")
        if (!reqFile.exists()) {
            AppLogger.i(TAG, "None requirements.txt，")
            return@withContext true
        }
        
        //  .pypackages ，（Build APK）
        val sitePackages = File(projectDir, ".pypackages")
        val existingPackages = sitePackages.listFiles()
        if (sitePackages.exists() && existingPackages != null && existingPackages.isNotEmpty()) {
            AppLogger.i(TAG, ".pypackages  (${existingPackages.size} items)， pip install")
            onOutput?.invoke("，")
            return@withContext true
        }
        
        val pythonBin = getPythonExecutablePath(context)
        val pythonHome = getPythonHome(context)
        val muslLinker = getMuslLinkerPath(context)
        
        try {
            sitePackages.mkdirs()
            onOutput?.invoke(" Python ...")
            
            // ★ ：Create shell wrapper + Python bootstrap 
            //  Android ，pip  subprocess  sys.executable Failed，
            //  Python  ELF  /lib/ld-musl-aarch64.so.1 。
            // 
            // : Create shell wrapper ，:
            //   #!/system/bin/sh
            //   exec /path/to/musl-linker --library-path /path/to/lib /path/to/python "$@"
            // 
            // Settings sys.executable = wrapper_path， pip 
            //  wrapper → musl linker → python 。
            
            val result = if (muslLinker != null) {
                runPipWithWrapper(context, projectDir, pythonBin, pythonHome, muslLinker,
                    sitePackages, reqFile, onOutput)
            } else {
                // None musl linker， pip（）
                runPipDirect(context, projectDir, pythonBin, pythonHome,
                    sitePackages, reqFile, onOutput)
            }
            
            if (result) {
                AppLogger.i(TAG, "Python Success")
                onOutput?.invoke("")
            } else {
                AppLogger.e(TAG, "Python Failed")
                onOutput?.invoke("Failed")
            }
            result
        } catch (e: Exception) {
            AppLogger.e(TAG, " Python ", e)
            onOutput?.invoke(": ${e.message}")
            false
        }
    }
    
    /**
     *  shell wrapper + Python bootstrap  pip install
     * 
     *  Android  pip install ：
     * 1. Create shell wrapper  →  musl-linker + python 
     * 2. Settings sys.executable = wrapper → pip  wrapper 
     * 3.  pip._internal.cli.main  →  -m pip 
     */
    private fun runPipWithWrapper(
        context: Context,
        projectDir: File,
        pythonBin: String,
        pythonHome: String,
        muslLinker: String,
        sitePackages: File,
        reqFile: File,
        onOutput: ((String) -> Unit)?
    ): Boolean {
        val cacheDir = context.cacheDir
        
        // 1. Create shell wrapper 
        val wrapperScript = File(cacheDir, "python_wrapper.sh")
        wrapperScript.writeText("""#!/system/bin/sh
exec "$muslLinker" --library-path "$pythonHome/lib" "$pythonBin" "${'$'}@"
""")
        wrapperScript.setExecutable(true, false)
        AppLogger.d(TAG, "Create Python wrapper: ${wrapperScript.absolutePath}")
        
        // 2. Create Python bootstrap 
        // :  import pip  sys.executable，
        //  pip  subprocess.Popen([sys.executable, ...]) 
        //  wrapper ， musl linker  Python。
        val bootstrapScript = File(cacheDir, "pip_bootstrap.py")
        bootstrapScript.writeText("""
import sys
import os

# ★ :  sys.executable  shell wrapper
# pip  sys.executable，
#  libpython3.so (musl ELF)， exec Failed
# wrapper  musl-linker ，
wrapper_path = os.environ.get('_PYTHON_WRAPPER')
if wrapper_path and os.path.exists(wrapper_path):
    sys.executable = wrapper_path
    #  _base_executable  venv/pip  wrapper
    if hasattr(sys, '_base_executable'):
        sys._base_executable = wrapper_path

# : monkey-patch subprocess.Popen  os.execv
#  pip  sys.executable 
import subprocess
_OrigPopen = subprocess.Popen
_MUSL = os.environ.get('_WTA_MUSL_LINKER', '')
_LIB = os.environ.get('_WTA_MUSL_LIB_PATH', '')
_PYBIN = os.environ.get('_WTA_PYTHON_BIN', '')
_PYNAMES = ('python3', 'python3.12', 'libpython3.so')

def _is_py(p):
    return p == _PYBIN or os.path.basename(str(p)) in _PYNAMES

class _MPopen(_OrigPopen):
    def __init__(self, args, *a, **kw):
        if isinstance(args, (list, tuple)) and len(args) > 0 and _MUSL and _LIB:
            if _is_py(str(args[0])):
                args = [_MUSL, '--library-path', _LIB] + list(args)
        super().__init__(args, *a, **kw)

subprocess.Popen = _MPopen

_oexecv = os.execv
def _mexecv(p, a):
    if _MUSL and _LIB and _is_py(p):
        a = [_MUSL, '--library-path', _LIB] + list(a)
        p = _MUSL
    return _oexecv(p, a)
os.execv = _mexecv

if hasattr(os, 'execve'):
    _oexecve = os.execve
    def _mexecve(p, a, e):
        if _MUSL and _LIB and _is_py(p):
            a = [_MUSL, '--library-path', _LIB] + list(a)
            p = _MUSL
        return _oexecve(p, a, e)
    os.execve = _mexecve

#  pip
from pip._internal.cli.main import main
sys.exit(main())
""".trimIndent())

        // 3. Build pip  (--timeout 30 , --retries 2 Failed)
        val pipArgs = listOf(
            "install",
            "--target", sitePackages.absolutePath,
            "--no-cache-dir",
            "--disable-pip-version-check",
            "--no-compile",
            "--timeout", "30",
            "--retries", "2",
            "--only-binary", ":all:",
            "-r", reqFile.absolutePath
        )
        
        // 4.  musl linker  bootstrap 
        val command = listOf(
            muslLinker, "--library-path", "$pythonHome/lib",
            pythonBin, bootstrapScript.absolutePath
        ) + pipArgs
        
        AppLogger.i(TAG, " Python  (wrapper): ${command.joinToString(" ")}")
        
        val exitCode = executeCommand(command, projectDir, pythonBin, pythonHome, muslLinker,
            wrapperScript.absolutePath, context, onOutput)
        
        if (exitCode == 0) return true
        
        // Failed (--only-binary)，
        AppLogger.w(TAG, "pip --only-binary Failed (exitCode=$exitCode)，...")
        onOutput?.invoke("...")
        sitePackages.deleteRecursively()
        sitePackages.mkdirs()
        
        val retryArgs = listOf(
            "install",
            "--target", sitePackages.absolutePath,
            "--no-cache-dir",
            "--disable-pip-version-check",
            "--no-compile",
            "--timeout", "30",
            "--retries", "2",
            "-r", reqFile.absolutePath
        )
        
        val retryCommand = listOf(
            muslLinker, "--library-path", "$pythonHome/lib",
            pythonBin, bootstrapScript.absolutePath
        ) + retryArgs
        
        AppLogger.i(TAG, " Python  (wrapper-): ${retryCommand.joinToString(" ")}")
        
        return executeCommand(retryCommand, projectDir, pythonBin, pythonHome, muslLinker,
            wrapperScript.absolutePath, context, onOutput) == 0
    }
    
    /**
     *  pip install（None musl linker ）
     */
    private fun runPipDirect(
        context: Context,
        projectDir: File,
        pythonBin: String,
        pythonHome: String,
        sitePackages: File,
        reqFile: File,
        onOutput: ((String) -> Unit)?
    ): Boolean {
        val command = listOf(
            pythonBin, "-m", "pip", "install",
            "--target", sitePackages.absolutePath,
            "--no-cache-dir",
            "--disable-pip-version-check",
            "--no-compile",
            "-r", reqFile.absolutePath
        )
        AppLogger.i(TAG, " Python  (): ${command.joinToString(" ")}")
        return executeCommand(command, projectDir, pythonBin, pythonHome, null, null,
            context, onOutput) == 0
    }
    
    /**
     * 
     */
    private fun executeCommand(
        command: List<String>,
        workDir: File,
        pythonBin: String,
        pythonHome: String,
        muslLinker: String?,
        wrapperPath: String?,
        context: Context,
        onOutput: ((String) -> Unit)?
    ): Int {
        val processBuilder = ProcessBuilder(command)
        processBuilder.directory(workDir)
        processBuilder.redirectErrorStream(true)
        
        val env = processBuilder.environment()
        env["PYTHONHOME"] = pythonHome
        env["PYTHONPATH"] = "$pythonHome/lib/python$PYTHON_VERSION"
        env["LD_LIBRARY_PATH"] = "$pythonHome/lib"
        env["HOME"] = context.filesDir.absolutePath
        env["TMPDIR"] = context.cacheDir.absolutePath
        env["PATH"] = "${File(pythonHome, "bin").absolutePath}:${env["PATH"] ?: "/usr/bin"}"
        env["PYTHONDONTWRITEBYTECODE"] = "1"
        if (muslLinker != null) {
            env["_WTA_MUSL_LINKER"] = muslLinker
            env["_WTA_MUSL_LIB_PATH"] = "$pythonHome/lib"
        }
        env["_WTA_PYTHON_BIN"] = pythonBin
        if (wrapperPath != null) {
            env["_PYTHON_WRAPPER"] = wrapperPath
        }
        
        AppLogger.i(TAG, "executeCommand: ...")
        val process = processBuilder.start()
        
        // （）
        val outputLines = mutableListOf<String>()
        val readerThread = Thread {
            try {
                process.inputStream.bufferedReader().forEachLine { line ->
                    AppLogger.d(TAG, "[pip] $line")
                    onOutput?.invoke(line)
                    synchronized(outputLines) {
                        if (outputLines.size < 50) outputLines.add(line)
                    }
                }
            } catch (e: Exception) {
                AppLogger.d(TAG, "pip : ${e.message}")
            }
        }.apply { isDaemon = true; start() }
        
        // ， 120 
        val PIP_TIMEOUT_SECONDS = 120L
        val completed = process.waitFor(PIP_TIMEOUT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)
        
        if (!completed) {
            // ：
            AppLogger.e(TAG, "pip install  (${PIP_TIMEOUT_SECONDS})，")
            onOutput?.invoke(" (${PIP_TIMEOUT_SECONDS})")
            process.destroyForcibly()
            readerThread.interrupt()
            return -1
        }
        
        // Note
        readerThread.join(3000)
        
        val exitCode = process.exitValue()
        if (exitCode != 0) {
            val lastOutput = synchronized(outputLines) { outputLines.takeLast(5).joinToString("\n") }
            AppLogger.e(TAG, "pip install Failed, exitCode=$exitCode, output=$lastOutput")
            onOutput?.invoke("Failed (exitCode=$exitCode)")
        }
        return exitCode
    }
    
    fun clearCache(context: Context) {
        getDepsDir(context).deleteRecursively()
        AppLogger.i(TAG, "Python ")
    }
    
    fun getCacheSize(context: Context): Long {
        return getDepsDir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
    
    // ====================  ====================
    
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
    
    private suspend fun downloadPython(context: Context, mirror: MirrorConfig, abi: String): Boolean {
        val pythonUrls = mirror.pythonUrls
        val fileName = pythonUrls.first().substringAfterLast("/")
        val destDir = getPythonDir(context)
        val archiveFile = File(getDepsDir(context), fileName)
        
        AppLogger.i(TAG, " Python  ( ${pythonUrls.size} )")
        
        val downloaded = downloadWithRetry(pythonUrls, archiveFile, "Python $PYTHON_FULL_VERSION ($abi)", context)
        syncEngineState()
        if (!downloaded) return false
        
        //  tar.gz
        _downloadState.value = DownloadState.Extracting("Python")
        DependencyDownloadEngine._state.value = DependencyDownloadEngine.State.Extracting("Python")
        try {
            // python-build-standalone  install_only tar.gz  python/ 
            //  python/bin/python3.12, python/lib/python3.12/ 
            // : python3  python3.12 Link， python3.12
            extractTarGz(archiveFile, destDir, stripPrefix = "python/")
            
            //  python3.12（ python3 Link）
            val pythonBin312 = File(destDir, "bin/python3.12")
            val pythonBin = File(destDir, "bin/python3")
            if (pythonBin312.exists() && pythonBin312.length() > 1024 * 1024) {
                pythonBin312.setExecutable(true, false)
                pythonBin312.setReadable(true, true)
                AppLogger.i(TAG, "Python : ${pythonBin312.absolutePath} (${pythonBin312.length() / 1024} KB)")
                //  python3 /Link，
                if (!pythonBin.exists() || pythonBin.length() < 1024 * 1024) {
                    pythonBin312.copyTo(pythonBin, overwrite = true)
                    pythonBin.setExecutable(true, false)
                    AppLogger.i(TAG, "Copy python3.12 -> python3 (Link)")
                }
            } else if (pythonBin.exists() && pythonBin.length() > 1024 * 1024) {
                pythonBin.setExecutable(true, false)
                pythonBin.setReadable(true, true)
                AppLogger.i(TAG, "Python : ${pythonBin.absolutePath}")
            } else {
                // ： 1MB  Python 
                AppLogger.w(TAG, " python3.12  python3，")
                val found = destDir.walkTopDown()
                    .filter { it.name.startsWith("python3") && it.isFile && it.length() > 1024 * 1024 }
                    .firstOrNull()
                
                if (found != null) {
                    val binDir = File(destDir, "bin")
                    binDir.mkdirs()
                    val target = File(binDir, "python3.12")
                    found.copyTo(target, overwrite = true)
                    target.setExecutable(true, false)
                    target.copyTo(File(binDir, "python3"), overwrite = true)
                    File(binDir, "python3").setExecutable(true, false)
                    AppLogger.i(TAG, "Python : ${target.absolutePath}")
                } else {
                    AppLogger.e(TAG, " Python  (>1MB)")
                    _downloadState.value = DownloadState.Error(" Python ")
                    return false
                }
            }
            
            // Settings bin 
            File(destDir, "bin").listFiles()?.forEach { it.setExecutable(true, false) }
            
            // Settings lib  .so 
            File(destDir, "lib").listFiles()?.filter { it.name.endsWith(".so") || it.name.contains(".so.") }?.forEach {
                it.setExecutable(true, false)
            }
            
            // Note
            archiveFile.delete()
        } catch (e: Exception) {
            AppLogger.e(TAG, " Python Failed", e)
            _downloadState.value = DownloadState.Error(" Python Failed: ${e.message}")
            return false
        }
        
        //  musl Link（Android  musl Link Python ）
        if (mirror.muslLinkerUrl != null) {
            val muslSuccess = downloadMuslLinker(context, mirror.muslLinkerUrl, abi)
            if (!muslSuccess) {
                AppLogger.w(TAG, "musl LinkDownload failed，Python None Android ")
            }
        } else {
            AppLogger.w(TAG, "Current ABI ($abi) None musl linker")
        }
        
        return true
    }
    
    /**
     *  musl Link（ Alpine Linux ）
     * Alpine APK  tar.gz ， lib/ld-musl-{arch}.so.1
     */
    private suspend fun downloadMuslLinker(context: Context, url: String, abi: String): Boolean {
        val linkerName = getMuslLinkerName(abi)
        val destDir = getPythonDir(context)
        val linkerFile = File(destDir, "lib/$linkerName")
        
        if (linkerFile.exists() && linkerFile.length() > 100 * 1024) {
            AppLogger.i(TAG, "musl linker : ${linkerFile.absolutePath} (${linkerFile.length() / 1024} KB)")
            return true
        }
        
        try {
            AppLogger.i(TAG, " musl linker: $url")
            val apkFile = File(getDepsDir(context), "musl-${abi}.apk")
            val downloaded = downloadWithRetry(listOf(url), apkFile, "musl linker ($abi)", context)
            if (!downloaded) return false
            
            // Alpine APK  tar.gz， lib/ld-musl-*.so.1
            val gzipStream = java.util.zip.GZIPInputStream(apkFile.inputStream().buffered())
            val tarStream = org.apache.commons.compress.archivers.tar.TarArchiveInputStream(gzipStream)
            var found = false
            tarStream.use { tar ->
                var entry = tar.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && !entry.isSymbolicLink && entry.name.endsWith(linkerName)) {
                        linkerFile.parentFile?.mkdirs()
                        FileOutputStream(linkerFile).use { fos ->
                            tar.copyTo(fos)
                        }
                        linkerFile.setExecutable(true, false)
                        found = true
                        AppLogger.i(TAG, "musl linker : ${linkerFile.absolutePath} (${linkerFile.length() / 1024} KB)")
                        break
                    }
                    entry = tar.nextEntry
                }
            }
            apkFile.delete()
            
            if (!found) {
                AppLogger.e(TAG, "Alpine APK  $linkerName")
            }
            return found
        } catch (e: Exception) {
            AppLogger.e(TAG, " musl linker Failed", e)
            return false
        }
    }
    
    /**
     *  tar.gz 
     * @param stripPrefix ，
     *                     stripPrefix="python/"  "python/bin/python3"  "bin/python3"
     * Link: tar Link，，
     *                  Copy""Link
     */
    private fun extractTarGz(archiveFile: File, destDir: File, stripPrefix: String? = null) {
        AppLogger.i(TAG, " ${archiveFile.name}  ${destDir.absolutePath}" +
            (if (stripPrefix != null) " (: $stripPrefix)" else ""))
        
        val gzipStream = java.util.zip.GZIPInputStream(archiveFile.inputStream().buffered())
        val tarStream = org.apache.commons.compress.archivers.tar.TarArchiveInputStream(gzipStream)
        
        // Link，
        val deferredSymlinks = mutableListOf<Pair<String, String>>() // (entryName, linkTarget)
        var fileCount = 0
        
        tarStream.use { tar ->
            var entry = tar.nextEntry
            while (entry != null) {
                var entryName = entry.name
                
                // Note
                if (stripPrefix != null && entryName.startsWith(stripPrefix)) {
                    entryName = entryName.removePrefix(stripPrefix)
                    if (entryName.isEmpty()) {
                        entry = tar.nextEntry
                        continue
                    }
                }
                
                val outFile = File(destDir, entryName)
                
                // ：
                if (!outFile.canonicalPath.startsWith(destDir.canonicalPath)) {
                    AppLogger.w(TAG, ": ${entry.name}")
                    entry = tar.nextEntry
                    continue
                }
                
                if (entry.isSymbolicLink) {
                    // Link
                    var linkTarget = entry.linkName
                    if (stripPrefix != null && linkTarget.startsWith(stripPrefix)) {
                        linkTarget = linkTarget.removePrefix(stripPrefix)
                    }
                    deferredSymlinks.add(entryName to linkTarget)
                } else if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        tar.copyTo(fos)
                    }
                    // Note
                    if (entry.mode and 0b001_000_000 != 0) {
                        outFile.setExecutable(true, false)
                    }
                    fileCount++
                }
                entry = tar.nextEntry
            }
        }
        
        // Link：Copy""Link
        var resolvedLinks = 0
        for ((linkName, targetName) in deferredSymlinks) {
            val linkFile = File(destDir, linkName)
            val linkParent = linkFile.parentFile ?: destDir
            val targetFile = File(linkParent, targetName)
            
            if (targetFile.exists() && targetFile.isFile) {
                try {
                    linkFile.parentFile?.mkdirs()
                    targetFile.copyTo(linkFile, overwrite = true)
                    if (targetFile.canExecute()) {
                        linkFile.setExecutable(true, false)
                    }
                    resolvedLinks++
                } catch (e: Exception) {
                    AppLogger.w(TAG, "LinkFailed: $linkName -> $targetName: ${e.message}")
                }
            } else {
                AppLogger.d(TAG, "Link（）: $linkName -> $targetName")
            }
        }
        
        AppLogger.i(TAG, ": $fileCount , $resolvedLinks/${deferredSymlinks.size} Link")
    }
    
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
}


