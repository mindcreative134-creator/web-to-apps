package com.webtoapp.core.linux

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.*

/**
 * Build
 * 
 * ：
 * Build？
 * 1. 
 * 2. 
 * 3. （TypeScript -> JavaScript, JSX -> JavaScript）
 * 4. Build bundle
 * 5.  HTML
 * 
 *  Node.js 
 * 
 * 
 * esbuild ：
 * -  Go ，
 * -  Android
 * - Build Vue/React/Vite 
 * - 
 * 
 *  esbuild None？
 * 
 * ： Kotlin  JavaScript Build
 * - 
 * -  JVM 
 * - Build
 */
class PureBuildEngine(private val context: Context) {
    
    companion object {
        private const val TAG = "PureBuildEngine"
        
        // detectEntryFile
        private val PACKAGE_JSON_MAIN_REGEX = Regex(""""main"\s*:\s*"([^"]+)"""")
        
        // buildSimpleBundle - import/export 
        private val IMPORT_FROM_REGEX = Regex("""import\s+.*?from\s+['"][^'"]+['"];?\s*""")
        private val IMPORT_SIDE_EFFECT_REGEX = Regex("""import\s+['"][^'"]+['"];?\s*""")
        private val EXPORT_DEFAULT_REGEX = Regex("""export\s+default\s+""")
        private val EXPORT_NAMED_REGEX = Regex("""export\s+\{[^}]*\};?\s*""")
        private val EXPORT_DECLARATION_REGEX = Regex("""export\s+(const|let|var|function|class)\s+""")
        
        // stripTypeAnnotations
        private val TS_TYPE_IMPORT_REGEX = Regex("""import\s+type\s+.*?;""")
        private val TS_TYPE_ANNOTATION_REGEX = Regex("""\s*:\s*[A-Z][a-zA-Z0-9<>,\s\[\]|&]*(?=\s*[=;,)\]])""")
        private val TS_RETURN_TYPE_REGEX = Regex("""\)\s*:\s*[A-Z][a-zA-Z0-9<>,\s\[\]|&]*\s*(?=\{)""")
        private val TS_GENERICS_REGEX = Regex("""<[A-Z][a-zA-Z0-9<>,\s\[\]|&]*>""")
        private val TS_INTERFACE_TYPE_REGEX = Regex("""(interface|type)\s+\w+\s*[^{]*\{[^}]*\}""")
        
        // transformJsx
        private val JSX_SELF_CLOSING_REGEX = Regex("""<(\w+)\s*/>""")
        private val JSX_SIMPLE_TAG_REGEX = Regex("""<(\w+)>([^<]*)</\1>""")
    }
    
    private val _state = MutableStateFlow<PureBuildState>(PureBuildState.Idle)
    val state: StateFlow<PureBuildState> = _state
    
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs
    
    /**
     * Build
     * 
     * ：
     * 1.  dist ，
     * 2.  esbuild， esbuild Build
     * 3.  Kotlin Build
     */
    suspend fun build(
        projectPath: String,
        outputPath: String,
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): Result<BuildResult> = withContext(Dispatchers.IO) {
        try {
            _state.value = PureBuildState.Analyzing
            _logs.value = emptyList()
            
            log(": $projectPath")
            
            val projectDir = File(projectPath)
            if (!projectDir.exists()) {
                throw Exception("")
            }
            
            // CheckBuild
            val existingDist = findExistingDist(projectDir)
            if (existingDist != null) {
                log("Build: ${existingDist.name}")
                _state.value = PureBuildState.Copying(0f)
                
                val outputDir = File(outputPath)
                copyDirectory(existingDist, outputDir) { progress ->
                    _state.value = PureBuildState.Copying(progress)
                    onProgress("Copy", progress)
                }
                
                _state.value = PureBuildState.Success(outputPath)
                return@withContext Result.success(BuildResult(
                    outputPath = outputPath,
                    method = BuildMethod.EXISTING_DIST,
                    fileCount = countFiles(outputDir),
                    totalSize = calculateSize(outputDir)
                ))
            }
            
            // Check esbuild 
            if (NativeNodeEngine.isAvailable(context)) {
                log(" esbuild Build")
                return@withContext buildWithEsbuild(projectDir, File(outputPath), onProgress)
            }
            
            //  esbuild
            log("Build...")
            val initResult = NativeNodeEngine.initialize(context) { step, progress ->
                log(step)
                onProgress(step, progress * 0.3f)
            }
            
            if (initResult.isSuccess && NativeNodeEngine.isAvailable(context)) {
                log(" esbuild Build")
                return@withContext buildWithEsbuild(projectDir, File(outputPath), onProgress)
            }
            
            // ： Kotlin Build
            log("Build")
            return@withContext buildWithPureKotlin(projectDir, File(outputPath), onProgress)
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "Build failed", e)
            log("Error: ${e.message}")
            _state.value = PureBuildState.Error(e.message ?: "UnknownError")
            Result.failure(e)
        }
    }
    
    /**
     * Build
     */
    private fun findExistingDist(projectDir: File): File? {
        val candidates = listOf("dist", "build", "out", ".output", "public")
        
        for (name in candidates) {
            val dir = File(projectDir, name)
            if (dir.exists() && dir.isDirectory) {
                // Check index.html
                if (File(dir, "index.html").exists()) {
                    return dir
                }
                // Check
                dir.listFiles()?.forEach { subDir ->
                    if (subDir.isDirectory && File(subDir, "index.html").exists()) {
                        return subDir
                    }
                }
            }
        }
        
        // CheckBuild
        if (File(projectDir, "index.html").exists()) {
            return projectDir
        }
        
        return null
    }
    
    /**
     *  esbuild Build
     */
    private suspend fun buildWithEsbuild(
        projectDir: File,
        outputDir: File,
        onProgress: (String, Float) -> Unit
    ): Result<BuildResult> = withContext(Dispatchers.IO) {
        _state.value = PureBuildState.Building("esbuild", 0f)
        
        // Note
        val entryFile = detectEntryFile(projectDir)
            ?: throw Exception("")
        
        log(": ${entryFile.name}")
        
        outputDir.mkdirs()
        
        // Build
        val args = mutableListOf(
            entryFile.absolutePath,
            "--bundle",
            "--outdir=${outputDir.absolutePath}",
            "--format=esm",
            "--platform=browser",
            "--target=es2020",
            "--minify",
            "--sourcemap"
        )
        
        // If it is JSX/TSX， loader
        if (entryFile.extension in listOf("jsx", "tsx")) {
            args.add("--loader:.jsx=jsx")
            args.add("--loader:.tsx=tsx")
        }
        
        log(" esbuild...")
        onProgress("Build", 0.5f)
        
        val result = NativeNodeEngine.executeEsbuild(
            context = context,
            args = args,
            workingDir = projectDir,
            onOutput = { log(it) }
        )
        
        if (result.exitCode != 0) {
            throw Exception("esbuild Build failed: ${result.stderr}")
        }
        
        // Generate index.html
        generateIndexHtml(outputDir, entryFile.nameWithoutExtension)
        
        // Copy
        copyStaticAssets(projectDir, outputDir)
        
        _state.value = PureBuildState.Success(outputDir.absolutePath)
        onProgress("Done", 1f)
        
        Result.success(BuildResult(
            outputPath = outputDir.absolutePath,
            method = BuildMethod.ESBUILD,
            fileCount = countFiles(outputDir),
            totalSize = calculateSize(outputDir)
        ))
    }
    
    /**
     *  Kotlin Build
     * 
     * ，
     */
    private suspend fun buildWithPureKotlin(
        projectDir: File,
        outputDir: File,
        onProgress: (String, Float) -> Unit
    ): Result<BuildResult> = withContext(Dispatchers.IO) {
        _state.value = PureBuildState.Building("Build", 0f)
        log("Build（）")
        
        outputDir.mkdirs()
        
        // Note
        val entryFile = detectEntryFile(projectDir)
        
        if (entryFile != null) {
            // Build： JS/TS 
            log("...")
            onProgress("", 0.3f)
            
            val sourceFiles = collectSourceFiles(projectDir)
            log(" ${sourceFiles.size} ")
            
            // （）
            log("Build...")
            onProgress("Build", 0.6f)
            
            val bundleContent = buildSimpleBundle(sourceFiles, entryFile)
            
            // Note
            File(outputDir, "bundle.js").writeText(bundleContent)
            
            // Generate index.html
            generateIndexHtml(outputDir, "bundle", isModule = false)
        }
        
        // Copy
        log("Copy...")
        onProgress("Copy", 0.8f)
        copyStaticAssets(projectDir, outputDir)
        
        //  index.html，Copy
        val indexHtml = File(projectDir, "index.html")
        if (indexHtml.exists()) {
            indexHtml.copyTo(File(outputDir, "index.html"), overwrite = true)
        }
        
        _state.value = PureBuildState.Success(outputDir.absolutePath)
        onProgress("Done", 1f)
        
        Result.success(BuildResult(
            outputPath = outputDir.absolutePath,
            method = BuildMethod.PURE_KOTLIN,
            fileCount = countFiles(outputDir),
            totalSize = calculateSize(outputDir)
        ))
    }
    
    /**
     * 
     */
    private fun detectEntryFile(projectDir: File): File? {
        val candidates = listOf(
            "src/main.ts", "src/main.tsx", "src/main.js", "src/main.jsx",
            "src/index.ts", "src/index.tsx", "src/index.js", "src/index.jsx",
            "src/App.tsx", "src/App.jsx", "src/App.ts", "src/App.js",
            "main.ts", "main.tsx", "main.js", "main.jsx",
            "index.ts", "index.tsx", "index.js", "index.jsx"
        )
        
        for (candidate in candidates) {
            val file = File(projectDir, candidate)
            if (file.exists()) return file
        }
        
        //  package.json 
        val packageJson = File(projectDir, "package.json")
        if (packageJson.exists()) {
            try {
                val content = packageJson.readText()
                //  main 
                val mainMatch = PACKAGE_JSON_MAIN_REGEX.find(content)
                mainMatch?.groupValues?.get(1)?.let { main ->
                    val mainFile = File(projectDir, main)
                    if (mainFile.exists()) return mainFile
                }
            } catch (e: Exception) {
                AppLogger.w(TAG, " package.json Failed", e)
            }
        }
        
        return null
    }
    
    /**
     * 
     */
    private fun collectSourceFiles(projectDir: File): List<File> {
        val extensions = setOf("js", "jsx", "ts", "tsx", "mjs")
        val excludeDirs = setOf("node_modules", "dist", "build", ".git", ".cache")
        
        return projectDir.walkTopDown()
            .filter { it.isFile }
            .filter { it.extension in extensions }
            .filter { file -> 
                !excludeDirs.any { excluded -> 
                    file.absolutePath.contains("/$excluded/") 
                }
            }
            .toList()
    }
    
    /**
     * Build
     * 
     * ：
     * ，
     */
    private fun buildSimpleBundle(files: List<File>, entryFile: File): String {
        val sb = StringBuilder()
        
        sb.appendLine("// Auto-generated bundle")
        sb.appendLine("(function() {")
        sb.appendLine("'use strict';")
        sb.appendLine()
        
        // （：）
        val sortedFiles = files.sortedBy { 
            if (it == entryFile) 1 else 0 
        }
        
        for (file in sortedFiles) {
            sb.appendLine("// === ${file.name} ===")
            
            var content = file.readText()
            
            //  import/export （）
            content = content
                .replace(IMPORT_FROM_REGEX, "")
                .replace(IMPORT_SIDE_EFFECT_REGEX, "")
                .replace(EXPORT_DEFAULT_REGEX, "")
                .replace(EXPORT_NAMED_REGEX, "")
                .replace(EXPORT_DECLARATION_REGEX, "$1 ")
            
            //  TypeScript （）
            if (file.extension in listOf("ts", "tsx")) {
                content = stripTypeAnnotations(content)
            }
            
            //  JSX 
            if (file.extension in listOf("jsx", "tsx")) {
                content = transformJsx(content)
            }
            
            sb.appendLine(content)
            sb.appendLine()
        }
        
        sb.appendLine("})();")
        
        return sb.toString()
    }
    
    /**
     *  TypeScript （）
     */
    private fun stripTypeAnnotations(code: String): String {
        var result = code
        
        // Import
        result = result.replace(TS_TYPE_IMPORT_REGEX, "")
        
        //  (: Type)
        result = result.replace(TS_TYPE_ANNOTATION_REGEX, "")
        
        // Back
        result = result.replace(TS_RETURN_TYPE_REGEX, ") ")
        
        // Note
        result = result.replace(TS_GENERICS_REGEX, "")
        
        //  interface  type 
        result = result.replace(TS_INTERFACE_TYPE_REGEX, "")
        
        return result
    }
    
    /**
     *  JSX 
     */
    private fun transformJsx(code: String): String {
        var result = code
        
        // : <Component /> -> React.createElement(Component)
        result = result.replace(
            JSX_SELF_CLOSING_REGEX
        ) { match ->
            val tag = match.groupValues[1]
            if (tag[0].isUpperCase()) {
                "React.createElement($tag)"
            } else {
                "React.createElement('$tag')"
            }
        }
        
        // : <div>content</div> -> React.createElement('div', null, 'content')
        result = result.replace(
            JSX_SIMPLE_TAG_REGEX
        ) { match ->
            val tag = match.groupValues[1]
            val content = match.groupValues[2].trim()
            val tagArg = if (tag[0].isUpperCase()) tag else "'$tag'"
            if (content.isEmpty()) {
                "React.createElement($tagArg)"
            } else {
                "React.createElement($tagArg, null, '$content')"
            }
        }
        
        return result
    }
    
    /**
     *  index.html
     */
    private fun generateIndexHtml(outputDir: File, bundleName: String, isModule: Boolean = true) {
        val moduleAttr = if (isModule) """ type="module"""" else ""
        val html = """
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>App</title>
    <link rel="stylesheet" href="style.css">
</head>
<body>
    <div id="root"></div>
    <div id="app"></div>
    <script$moduleAttr src="$bundleName.js"></script>
</body>
</html>
        """.trimIndent()
        
        val indexFile = File(outputDir, "index.html")
        if (!indexFile.exists()) {
            indexFile.writeText(html)
        }
    }
    
    /**
     * Copy
     */
    private fun copyStaticAssets(projectDir: File, outputDir: File) {
        val assetDirs = listOf("public", "static", "assets")
        val assetExtensions = setOf("css", "png", "jpg", "jpeg", "gif", "svg", "ico", "woff", "woff2", "ttf", "eot")
        
        // Copy
        for (dirName in assetDirs) {
            val dir = File(projectDir, dirName)
            if (dir.exists() && dir.isDirectory) {
                copyDirectory(dir, File(outputDir, dirName)) { }
            }
        }
        
        // Copy
        projectDir.listFiles()?.filter { 
            it.isFile && it.extension in assetExtensions 
        }?.forEach { file ->
            file.copyTo(File(outputDir, file.name), overwrite = true)
        }
        
        // Copy src  CSS
        val srcDir = File(projectDir, "src")
        if (srcDir.exists()) {
            srcDir.walkTopDown()
                .filter { it.isFile && it.extension == "css" }
                .forEach { cssFile ->
                    cssFile.copyTo(File(outputDir, cssFile.name), overwrite = true)
                }
        }
    }
    
    /**
     * Copy
     */
    private fun copyDirectory(src: File, dest: File, onProgress: (Float) -> Unit) {
        if (!src.exists()) return
        
        dest.mkdirs()
        
        val files = src.walkTopDown().filter { it.isFile }.toList()
        val total = files.size
        
        files.forEachIndexed { index, file ->
            val relativePath = file.relativeTo(src).path
            val destFile = File(dest, relativePath)
            destFile.parentFile?.mkdirs()
            file.copyTo(destFile, overwrite = true)
            onProgress((index + 1).toFloat() / total)
        }
    }
    
    private fun countFiles(dir: File): Int {
        return dir.walkTopDown().filter { it.isFile }.count()
    }
    
    private fun calculateSize(dir: File): Long {
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
    
    private fun log(message: String) {
        AppLogger.d(TAG, message)
        _logs.value = _logs.value + message
    }
    
    fun reset() {
        _state.value = PureBuildState.Idle
        _logs.value = emptyList()
    }
}

/**
 * Build
 */
sealed class PureBuildState {
    object Idle : PureBuildState()
    object Analyzing : PureBuildState()
    data class Copying(val progress: Float) : PureBuildState()
    data class Building(val tool: String, val progress: Float) : PureBuildState()
    data class Success(val outputPath: String) : PureBuildState()
    data class Error(val message: String) : PureBuildState()
}

/**
 * Build
 */
data class BuildResult(
    val outputPath: String,
    val method: BuildMethod,
    val fileCount: Int,
    val totalSize: Long
)

/**
 * Build
 */
enum class BuildMethod {
    EXISTING_DIST,  // Build
    ESBUILD,        //  esbuild
    PURE_KOTLIN     //  Kotlin Build
}

