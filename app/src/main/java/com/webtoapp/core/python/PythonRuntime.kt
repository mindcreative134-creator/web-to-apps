package com.webtoapp.core.python

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.port.PortManager
import com.webtoapp.core.shell.ShellLogger
import com.webtoapp.util.destroyForciblyCompat
import com.webtoapp.util.isAliveCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Python Web App
 * 
 *  CPython  Python Web 。
 *  PHP：ProcessBuilder 。
 * 
 * ：Flask / Django / FastAPI / Tornado /  Python
 * 
 * ：
 * 1. 
 * 2.  requirements.txt （pip install --target）
 * 3. Build（）
 * 4.  ProcessBuilder  Python 
 * 5. 
 */
class PythonRuntime(private val context: Context) {
    
    companion object {
        private const val TAG = "PythonRuntime"
        private const val MAX_HEALTH_CHECK_RETRIES = 60
        private const val HEALTH_CHECK_INTERVAL_MS = 500L
    }
    
    // ====================  ====================
    
    sealed class ServerState {
        object Stopped : ServerState()
        object Starting : ServerState()
        object InstallingDeps : ServerState()
        data class Running(val port: Int, val pid: Long) : ServerState()
        data class Error(val message: String) : ServerState()
    }
    
    private val _serverState = MutableStateFlow<ServerState>(ServerState.Stopped)
    val serverState: StateFlow<ServerState> = _serverState

    private var pythonProcess: Process? = null
    private var currentPort: Int = 0
    private val pythonOutputBuffer = StringBuffer()
    private val pythonStderrBuffer = StringBuffer()
    
    // ====================  API ====================
    
    fun getProjectsDir(): File {
        return File(context.filesDir, "python_projects").also { it.mkdirs() }
    }
    
    fun getProjectDir(projectId: String): File {
        return File(getProjectsDir(), projectId)
    }
    
    /**
     *  Python 
     */
    fun isPythonAvailable(): Boolean {
        return PythonDependencyManager.isPythonReady(context)
    }
    
    /**
     *  Python 
     * 
     * @param projectDir Python 
     * @param entryFile 
     * @param framework 
     * @param port （0=）
     * @param envVars 
     * @param installDeps 
     * @return ，FailedBack -1
     */
    suspend fun startServer(
        projectDir: String,
        entryFile: String = "app.py",
        framework: String = "raw",
        port: Int = 0,
        envVars: Map<String, String> = emptyMap(),
        installDeps: Boolean = true
    ): Int = withContext(Dispatchers.IO) {
        try {
            if (!isPythonAvailable()) {
                _serverState.value = ServerState.Error("Python ，")
                return@withContext -1
            }
            
            stopServer()
            _serverState.value = ServerState.Starting
            
            val projDir = File(projectDir)
            val pythonBin = PythonDependencyManager.getPythonExecutablePath(context)
            val pythonHome = PythonDependencyManager.getPythonHome(context)
            val muslLinker = PythonDependencyManager.getMuslLinkerPath(context)
            
            AppLogger.i(TAG, "musl linker: ${muslLinker ?: "( - Python None)"}")
            ShellLogger.i(TAG, "musl linker: ${muslLinker ?: "()"}")
            
            // === ： Python  ===
            val binFile = File(pythonBin)
            AppLogger.i(TAG, "Python : ${binFile.absolutePath} (${binFile.length() / 1024} KB, executable=${binFile.canExecute()})")
            ShellLogger.i(TAG, "Python : ${binFile.absolutePath} (${binFile.length() / 1024} KB)")
            
            // （ Python  > 1MB）
            if (binFile.length() < 1024 * 1024) {
                val errMsg = "Python None:  (${binFile.length()} bytes)， Python Build APK"
                AppLogger.e(TAG, errMsg)
                ShellLogger.e(TAG, errMsg)
                _serverState.value = ServerState.Error(errMsg)
                return@withContext -1
            }
            
            //  PYTHONHOME 
            val stdlibDir = File(pythonHome, "lib/python${PythonDependencyManager.PYTHON_VERSION}")
            if (!stdlibDir.exists()) {
                AppLogger.w(TAG, "PYTHONHOME : ${stdlibDir.absolutePath}")
                ShellLogger.w(TAG, "PYTHONHOME : ${stdlibDir.absolutePath}")
            } else {
                val fileCount = stdlibDir.walkTopDown().filter { it.isFile }.count()
                AppLogger.i(TAG, "PYTHONHOME : ${stdlibDir.absolutePath} ($fileCount )")
            }
            
            //  --version 
            val versionCheck = verifyPythonBinary(pythonBin, pythonHome, muslLinker)
            if (versionCheck == null) {
                val errMsg = "Python None:  --version Failed。" +
                    (if (muslLinker == null) " musl Link， Python " else "Current") +
                    "， Python Build APK"
                AppLogger.e(TAG, errMsg)
                ShellLogger.e(TAG, errMsg)
                _serverState.value = ServerState.Error(errMsg)
                return@withContext -1
            }
            AppLogger.i(TAG, "Python Version: $versionCheck")
            ShellLogger.i(TAG, "Python Version: $versionCheck")
            
            // Note
            if (installDeps && File(projDir, "requirements.txt").exists()) {
                _serverState.value = ServerState.InstallingDeps
                AppLogger.i(TAG, " Python ...")
                ShellLogger.i(TAG, " Python ...")
                val depsInstalled = PythonDependencyManager.installRequirements(context, projDir) { line ->
                    ShellLogger.d(TAG, "[pip] $line")
                }
                if (!depsInstalled) {
                    // pip install Failed， .pypackages  APK assets （Build），
                    val sitePackages = File(projDir, ".pypackages")
                    val existingPackages = sitePackages.listFiles()
                    if (sitePackages.exists() && existingPackages != null && existingPackages.isNotEmpty()) {
                        AppLogger.w(TAG, "pip install Failed， .pypackages  ${existingPackages.size} ，")
                        ShellLogger.w(TAG, "Failed，Build")
                    } else {
                        val errMsg = "Python Failed。：1) None 2) requirements.txt  3) Android "
                        AppLogger.e(TAG, errMsg)
                        ShellLogger.e(TAG, errMsg)
                        _serverState.value = ServerState.Error(errMsg)
                        return@withContext -1
                    }
                }
            }
            
            // Note
            val projectId = projDir.name
            val serverPort = PortManager.allocateForPython(projectId, port)
            if (serverPort < 0) {
                _serverState.value = ServerState.Error("None")
                return@withContext -1
            }
            currentPort = serverPort
            
            // Note
            val entryFilePath = File(projDir, entryFile)
            if (!entryFilePath.exists()) {
                _serverState.value = ServerState.Error(": $entryFile")
                PortManager.release(serverPort)
                return@withContext -1
            }
            
            // Create（ importlib.metadata ）
            createBootstrapScript(projDir, serverPort)
            
            // Build
            val command = buildPythonCommand(pythonBin, framework, entryFile, serverPort, muslLinker, pythonHome)
            
            AppLogger.i(TAG, " Python : ${command.joinToString(" ")}")
            AppLogger.i(TAG, ": $projectDir, : $serverPort, : $framework")
            ShellLogger.i(TAG, " Python : ${command.joinToString(" ")}")
            
            val processBuilder = ProcessBuilder(command)
            processBuilder.directory(projDir)
            
            // Settings
            val env = processBuilder.environment()
            env["PYTHONHOME"] = pythonHome
            env["HOME"] = context.filesDir.absolutePath
            env["TMPDIR"] = context.cacheDir.absolutePath
            env["PORT"] = serverPort.toString()
            env["HOST"] = "127.0.0.1"
            env["FLASK_ENV"] = "production"
            env["DJANGO_SETTINGS_MODULE"] = detectDjangoSettings(projDir)
            
            // PYTHONPATH:  +  + 
            val sitePackages = File(projDir, ".pypackages")
            val pythonPath = buildList {
                add("${pythonHome}/lib/python${PythonDependencyManager.PYTHON_VERSION}")
                add("${pythonHome}/lib/python${PythonDependencyManager.PYTHON_VERSION}/lib-dynload")
                if (sitePackages.exists()) add(sitePackages.absolutePath)
                add(projDir.absolutePath)
            }.joinToString(":")
            env["PYTHONPATH"] = pythonPath
            env["LD_LIBRARY_PATH"] = "${pythonHome}/lib"
            
            // ★ 
            AppLogger.i(TAG, "=== Python  ===")
            AppLogger.i(TAG, "PYTHONHOME=$pythonHome")
            AppLogger.i(TAG, "PYTHONPATH=$pythonPath")
            AppLogger.i(TAG, "LD_LIBRARY_PATH=${pythonHome}/lib")
            AppLogger.i(TAG, "musl linker=$muslLinker")
            AppLogger.i(TAG, ".pypackages =${sitePackages.exists()}, =${sitePackages.listFiles()?.size ?: 0}")
            AppLogger.i(TAG, "stdlib =${File(pythonHome, "lib/python${PythonDependencyManager.PYTHON_VERSION}").exists()}, =${File(pythonHome, "lib/python${PythonDependencyManager.PYTHON_VERSION}").walkTopDown().filter { it.isFile }.count()}")
            AppLogger.i(TAG, "libpython so =${File(pythonHome, "lib/libpython3.12.so.1.0").exists()}, =${File(pythonHome, "lib/libpython3.12.so.1.0").let { if (it.exists()) "${it.length()/1024}KB" else "N/A" }}")
            AppLogger.i(TAG, "=========================")
            
            env["PATH"] = "${File(pythonHome, "bin").absolutePath}:${env["PATH"] ?: "/usr/bin"}"
            
            // Custom
            envVars.forEach { (k, v) -> env[k] = v }
            
            pythonOutputBuffer.setLength(0)
            pythonStderrBuffer.setLength(0)
            pythonProcess = processBuilder.start()
            
            // stdout 
            pythonProcess?.inputStream?.let { stream ->
                Thread {
                    try {
                        stream.bufferedReader().forEachLine { line ->
                            AppLogger.d(TAG, "[Python] $line")
                            ShellLogger.d(TAG, "[Python] $line")
                            if (pythonOutputBuffer.length < 4096) pythonOutputBuffer.appendLine(line)
                        }
                    } catch (e: Exception) { AppLogger.d(TAG, "Python stdout reader ended", e) }
                }.apply { isDaemon = true; start() }
            }
            
            // stderr 
            pythonProcess?.errorStream?.let { stream ->
                Thread {
                    try {
                        stream.bufferedReader().forEachLine { line ->
                            AppLogger.w(TAG, "[Python-ERR] $line")
                            ShellLogger.w(TAG, "[Python-ERR] $line")
                            if (pythonStderrBuffer.length < 4096) pythonStderrBuffer.appendLine(line)
                        }
                    } catch (e: Exception) { AppLogger.d(TAG, "Python stderr reader ended", e) }
                }.apply { isDaemon = true; start() }
            }
            
            // Note
            val ready = waitForServerReady(serverPort)
            if (ready) {
                val pid = getProcessPid(pythonProcess)
                pythonProcess?.let { PortManager.registerProcess(serverPort, it, pid) }
                _serverState.value = ServerState.Running(serverPort, pid)
                AppLogger.i(TAG, "Python : 127.0.0.1:$serverPort (PID: $pid)")
                ShellLogger.i(TAG, "Python : 127.0.0.1:$serverPort")
                serverPort
            } else {
                val stdout = pythonOutputBuffer.toString().trim().take(500)
                val stderr = pythonStderrBuffer.toString().trim().take(500)
                val processAlive = pythonProcess?.isAliveCompat() == true
                val exitCode = if (!processAlive) try { pythonProcess?.exitValue() } catch (_: Exception) { null } else null
                val detail = "processAlive=$processAlive, exitCode=$exitCode\nstdout: ${stdout.ifEmpty { "(None)" }}\nstderr: ${stderr.ifEmpty { "(None)" }}"
                AppLogger.e(TAG, "Python , $detail")
                val errorMsg = if (stderr.isNotEmpty()) {
                    "Python \n$stderr"
                } else if (stdout.isNotEmpty()) {
                    "Python \n$stdout"
                } else {
                    "Python （None）"
                }
                stopServer()
                _serverState.value = ServerState.Error(errorMsg)
                -1
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, " Python Failed", e)
            ShellLogger.e(TAG, " Python Failed: ${e.message}")
            _serverState.value = ServerState.Error("Failed: ${e.message}")
            -1
        }
    }
    
    fun stopServer() {
        try {
            pythonProcess?.let { process ->
                process.destroy()
                try {
                    Thread.sleep(200)
                    if (process.isAliveCompat()) process.destroyForciblyCompat()
                } catch (e: Exception) { AppLogger.d(TAG, "Force kill Python process failed", e) }
                AppLogger.i(TAG, "Python ")
                ShellLogger.i(TAG, "Python ")
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, " Python : ${e.message}")
        } finally {
            if (currentPort > 0) PortManager.release(currentPort)
            pythonProcess = null
            currentPort = 0
            _serverState.value = ServerState.Stopped
        }
    }
    
    fun isServerRunning(): Boolean {
        return try { pythonProcess?.isAliveCompat() == true } catch (_: Exception) { false }
    }
    
    fun getCurrentPort(): Int = currentPort
    
    fun getServerUrl(): String? {
        return if (isServerRunning() && currentPort > 0) "http://127.0.0.1:$currentPort" else null
    }

    // ====================  ====================
    
    fun detectFramework(projectDir: File): String {
        val candidates = listOf("app.py", "main.py", "wsgi.py", "application.py", "run.py")
        for (candidate in candidates) {
            val file = File(projectDir, candidate)
            if (file.exists()) {
                try {
                    val content = file.readText()
                    if (content.contains("from flask") || content.contains("import flask")) return "flask"
                    if (content.contains("from fastapi") || content.contains("import fastapi")) return "fastapi"
                    if (content.contains("from tornado") || content.contains("import tornado")) return "tornado"
                } catch (e: Exception) { AppLogger.w(TAG, "Failed to read $candidate for framework detection", e) }
            }
        }
        if (File(projectDir, "manage.py").exists()) return "django"
        val requirements = File(projectDir, "requirements.txt")
        if (requirements.exists()) {
            try {
                val content = requirements.readText().lowercase()
                if (content.contains("flask")) return "flask"
                if (content.contains("django")) return "django"
                if (content.contains("fastapi")) return "fastapi"
                if (content.contains("tornado")) return "tornado"
            } catch (e: Exception) { AppLogger.w(TAG, "Failed to read requirements.txt", e) }
        }
        val pyproject = File(projectDir, "pyproject.toml")
        if (pyproject.exists()) {
            try {
                val content = pyproject.readText().lowercase()
                if (content.contains("flask")) return "flask"
                if (content.contains("django")) return "django"
                if (content.contains("fastapi")) return "fastapi"
                if (content.contains("tornado")) return "tornado"
            } catch (e: Exception) { AppLogger.w(TAG, "Failed to read pyproject.toml", e) }
        }
        return "raw"
    }
    
    fun detectEntryFile(projectDir: File, framework: String): String {
        return when (framework) {
            "django" -> if (File(projectDir, "manage.py").exists()) "manage.py" else "app.py"
            "flask" -> listOf("app.py", "application.py", "wsgi.py", "run.py", "main.py")
                .firstOrNull { File(projectDir, it).exists() } ?: "app.py"
            "fastapi" -> listOf("main.py", "app.py", "api.py", "server.py")
                .firstOrNull { File(projectDir, it).exists() } ?: "main.py"
            "tornado" -> listOf("app.py", "main.py", "server.py")
                .firstOrNull { File(projectDir, it).exists() } ?: "app.py"
            else -> listOf("app.py", "main.py", "server.py", "index.py", "run.py")
                .firstOrNull { File(projectDir, it).exists() } ?: "app.py"
        }
    }
    
    fun createProject(projectId: String, sourceDir: File): File {
        val projectDir = File(getProjectsDir(), projectId)
        projectDir.mkdirs()
        val excludeDirs = setOf("venv", ".venv", "__pycache__", ".git", "node_modules", ".idea", ".mypy_cache", ".pytest_cache", "env")
        sourceDir.walkTopDown()
            .filter { file -> !excludeDirs.any { excluded -> file.absolutePath.contains("/$excluded/") || file.absolutePath.endsWith("/$excluded") } }
            .filter { it.isFile }
            .forEach { file ->
                val relativePath = file.relativeTo(sourceDir).path
                val destFile = File(projectDir, relativePath)
                destFile.parentFile?.mkdirs()
                file.copyTo(destFile, overwrite = true)
            }
        AppLogger.i(TAG, "Python Copied: ${projectDir.absolutePath}")
        return projectDir
    }
    
    fun generatePreviewHtml(projectDir: File, framework: String, entryFile: String): String {
        val entryFileObj = File(projectDir, entryFile)
        val sourceCode = if (entryFileObj.exists()) {
            try { entryFileObj.readText().take(8000) } catch (_: Exception) { "# None" }
        } else "# : $entryFile"
        val reqFile = File(projectDir, "requirements.txt")
        val requirements = if (reqFile.exists()) { try { reqFile.readText().trim() } catch (_: Exception) { "" } } else ""
        val fileList = projectDir.walkTopDown().filter { it.isFile }.take(30).map { it.relativeTo(projectDir).path }.toList()
        val frameworkLabel = framework.replaceFirstChar { it.uppercase() }
        val escapedSource = sourceCode.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        val escapedReqs = requirements.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val filesHtml = fileList.joinToString("\n") { "  <li>$it</li>" }
        val pythonReady = isPythonAvailable()
        val statusBadge = if (pythonReady) "<span class=\"badge ready\"></span>"
        else "<span class=\"badge warn\"> Python </span>"
        return """<!DOCTYPE html>
<html lang="zh"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
<title>$frameworkLabel - </title>
<style>*{margin:0;padding:0;box-sizing:border-box}body{font-family:-apple-system,system-ui,sans-serif;background:#0d1117;color:#c9d1d9;padding:16px;line-height:1.6}.header{text-align:center;padding:24px 0;border-bottom:1px solid #30363d;margin-bottom:20px}.header h1{font-size:22px;color:#3776AB;margin-bottom:8px}.badge{display:inline-block;background:#3776AB;color:#fff;padding:4px 12px;border-radius:12px;font-size:13px;margin:4px}.badge.warn{background:#d29922}.badge.ready{background:#2ea043}.section{background:#161b22;border:1px solid #30363d;border-radius:8px;margin-bottom:16px;overflow:hidden}.section-title{padding:12px 16px;background:#21262d;font-weight:600;font-size:14px;color:#8b949e;border-bottom:1px solid #30363d}pre{padding:16px;overflow-x:auto;font-size:13px;font-family:'SF Mono',Consolas,monospace;white-space:pre-wrap;word-break:break-all;color:#c9d1d9;max-height:400px;overflow-y:auto}ul{padding:12px 16px 12px 32px;font-size:13px}li{padding:2px 0;color:#8b949e}.tip{background:#1a2332;border:1px solid #3776AB;border-radius:8px;padding:16px;margin-top:16px;font-size:13px;color:#3776AB}</style></head><body>
<div class="header"><h1>🐍 $frameworkLabel </h1><span class="badge">$frameworkLabel</span>$statusBadge</div>
<div class="section"><div class="section-title">📄 $entryFile</div><pre>$escapedSource</pre></div>
${if (escapedReqs.isNotBlank()) """<div class="section"><div class="section-title">📦 requirements.txt</div><pre>$escapedReqs</pre></div>""" else ""}
<div class="section"><div class="section-title">📁  (${fileList.size}${if (fileList.size >= 30) "+" else ""})</div><ul>$filesHtml</ul></div>
<div class="tip">💡  $frameworkLabel App。${if (pythonReady) "Python ，。" else " Python 。"}</div>
</body></html>"""
    }
    
    // ====================  ====================
    
    /**
     *  Python 
     *  musl linker  python --version，BackVersion，FailedBack null
     */
    private fun verifyPythonBinary(pythonBin: String, pythonHome: String, muslLinker: String? = null): String? {
        return try {
            //  musl linker （Android None /lib/ld-musl-aarch64.so.1）
            val cmd = if (muslLinker != null) {
                listOf(muslLinker, "--library-path", "${pythonHome}/lib", pythonBin, "--version")
            } else {
                listOf(pythonBin, "--version")
            }
            AppLogger.d(TAG, "verifyPythonBinary: ${cmd.joinToString(" ")}")
            val pb = ProcessBuilder(cmd)
            val env = pb.environment()
            env["PYTHONHOME"] = pythonHome
            env["PYTHONPATH"] = "${pythonHome}/lib/python${PythonDependencyManager.PYTHON_VERSION}"
            env["LD_LIBRARY_PATH"] = "${pythonHome}/lib"
            env["HOME"] = context.filesDir.absolutePath
            env["TMPDIR"] = context.cacheDir.absolutePath
            pb.redirectErrorStream(true)
            val process = pb.start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()
            AppLogger.d(TAG, "Python --version: exitCode=$exitCode, output='$output'")
            if (exitCode == 0 && output.contains("Python", ignoreCase = true)) {
                output
            } else if (output.isNotEmpty()) {
                AppLogger.e(TAG, "Python --version : exitCode=$exitCode, output='$output'")
                null
            } else {
                AppLogger.e(TAG, "Python --version None, exitCode=$exitCode" +
                    (if (muslLinker == null) " (None musl linker，None)" else ""))
                null
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, " Python Failed", e)
            null
        }
    }
    
    /**
     * Build Python 
     *  Android  musl linker  Python（ Python  musl Link）
     */
    private fun buildPythonCommand(
        pythonBin: String, framework: String, entryFile: String, port: Int,
        muslLinker: String? = null, pythonHome: String? = null
    ): List<String> {
        // musl linker : ld-musl-aarch64.so.1 --library-path <lib> python3.12 ...
        val linkerPrefix = if (muslLinker != null && pythonHome != null) {
            listOf(muslLinker, "--library-path", "${pythonHome}/lib")
        } else emptyList()
        
        val pythonArgs = when (framework) {
            "flask" -> {
                // Flask： importlib.metadata 
                listOf(pythonBin, "_w2a_bootstrap.py", entryFile, port.toString())
            }
            "django" -> {
                listOf(pythonBin, "manage.py", "runserver", "127.0.0.1:$port", "--noreload")
            }
            "fastapi" -> {
                val appModule = entryFile.removeSuffix(".py")
                listOf(pythonBin, "-m", "uvicorn", "$appModule:app", "--host", "127.0.0.1", "--port", port.toString())
            }
            "tornado" -> {
                listOf(pythonBin, "_w2a_bootstrap.py", entryFile, port.toString())
            }
            else -> {
                listOf(pythonBin, "_w2a_bootstrap.py", entryFile, port.toString())
            }
        }
        
        return linkerPrefix + pythonArgs
    }
    
    /**
     * Create Python 
     *  Android :
     * 1. importlib.metadata.PackageNotFoundError -  --target  .dist-info 
     * 2.  - Flask app.run()  WebToApp 
     */
    private fun createBootstrapScript(projectDir: File, port: Int) {
        val bootstrapFile = File(projectDir, "_w2a_bootstrap.py")
        bootstrapFile.writeText("""#!/usr/bin/env python3
# -*- coding: utf-8 -*-
# WebToApp Python Bootstrap - fixes Android runtime issues
import os, sys

# === 1. Patch importlib.metadata for --target installed packages ===
# When packages are installed via 'pip install --target .pypackages',
# the .dist-info directories may be missing, causing PackageNotFoundError.
try:
    import importlib.metadata
    _orig_version = importlib.metadata.version
    _orig_distribution = importlib.metadata.distribution
    
    def _patched_version(name):
        try:
            return _orig_version(name)
        except importlib.metadata.PackageNotFoundError:
            # Try to find __version__ from the package module directly
            try:
                mod = __import__(name.replace('-', '_'))
                if hasattr(mod, '__version__'):
                    return mod.__version__
            except (ImportError, Exception):
                pass
            return "0.0.0"
    
    importlib.metadata.version = _patched_version
except Exception:
    pass

# === 2. Fix port for Flask/Werkzeug ===
# WebToApp allocates a dynamic port, but app.py may hardcode a different one.
_w2a_port = int(sys.argv[2]) if len(sys.argv) > 2 else int(os.environ.get('PORT', '5000'))
os.environ['PORT'] = str(_w2a_port)

try:
    import flask
    _orig_run = flask.Flask.run
    def _patched_run(self, host=None, port=None, **kwargs):
        _orig_run(self, host='127.0.0.1', port=_w2a_port, **kwargs)
    flask.Flask.run = _patched_run
except ImportError:
    pass

# === 3. Execute the actual entry file ===
entry_file = sys.argv[1] if len(sys.argv) > 1 else 'app.py'
sys.argv = [entry_file]  # Reset argv so the app sees clean arguments

if os.path.exists(entry_file):
    with open(entry_file) as f:
        code = compile(f.read(), entry_file, 'exec')
        exec(code, {'__name__': '__main__', '__file__': entry_file})
else:
    print(f"Error: Entry file not found: {entry_file}", file=sys.stderr)
    sys.exit(1)
""")
        AppLogger.d(TAG, "Created bootstrap script: ${bootstrapFile.absolutePath}")
    }
    
    /**
     *  Django settings 
     */
    private fun detectDjangoSettings(projectDir: File): String {
        //  settings.py 
        projectDir.listFiles()?.forEach { dir ->
            if (dir.isDirectory && File(dir, "settings.py").exists()) {
                return "${dir.name}.settings"
            }
        }
        return "config.settings"
    }
    
    private suspend fun waitForServerReady(port: Int): Boolean {
        repeat(MAX_HEALTH_CHECK_RETRIES) { attempt ->
            var conn: HttpURLConnection? = null
            try {
                val url = URL("http://127.0.0.1:$port/")
                conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 500
                conn.readTimeout = 500
                conn.requestMethod = "GET"
                val code = conn.responseCode
                if (code in 200..499) {
                    AppLogger.i(TAG, "Python  ( ${attempt + 1})")
                    return true
                }
            } catch (e: Exception) {
                AppLogger.d(TAG, "Health check attempt failed: ${e.message}")
            } finally {
                try { conn?.disconnect() } catch (_: Exception) {}
            }
            
            pythonProcess?.let { process ->
                if (!process.isAliveCompat()) {
                    val exitCode = try { process.exitValue() } catch (_: Exception) { -1 }
                    Thread.sleep(200)
                    val stdout = pythonOutputBuffer.toString().trim().ifEmpty { "(no stdout)" }
                    val stderr = pythonStderrBuffer.toString().trim().ifEmpty { "(no stderr)" }
                    AppLogger.e(TAG, "Python , exitCode=$exitCode\nstdout: $stdout\nstderr: $stderr")
                    return false
                }
            }
            delay(HEALTH_CHECK_INTERVAL_MS)
        }
        AppLogger.e(TAG, "Python  (${MAX_HEALTH_CHECK_RETRIES * HEALTH_CHECK_INTERVAL_MS}ms)")
        return false
    }
    
    private fun getProcessPid(process: Process?): Long {
        if (process == null) return -1
        return try {
            val pidField = process.javaClass.getDeclaredField("pid")
            pidField.isAccessible = true
            pidField.getInt(process).toLong()
        } catch (_: Exception) { -1 }
    }
}



