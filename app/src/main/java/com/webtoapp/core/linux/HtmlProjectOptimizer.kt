package com.webtoapp.core.linux

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * HTML 
 * 
 *  Linux Build（esbuild） HTML ：
 * - JS/CSS （minify）
 * - TypeScript  JavaScript
 * -  JS Build bundle
 * 
 *  esbuild ， Kotlin  fallback。
 */
object HtmlProjectOptimizer {
    
    private const val TAG = "HtmlProjectOptimizer"
    
    /**
     * 
     */
    data class OptimizeResult(
        val success: Boolean,
        val jsFilesOptimized: Int = 0,
        val cssFilesOptimized: Int = 0,
        val tsFilesCompiled: Int = 0,
        val savedBytes: Long = 0,
        val error: String? = null
    )
    
    /**
     * （：HTML+CSS+JS ）
     * 
     * @param context Android Context
     * @param jsFilePath JS （ null）
     * @param cssFilePath CSS （ null）
     * @param onProgress 
     * @return 
     */
    suspend fun optimizeFiles(
        context: Context,
        jsFilePath: String?,
        cssFilePath: String?,
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): OptimizeResult = withContext(Dispatchers.IO) {
        var jsOptimized = 0
        var cssOptimized = 0
        var savedBytes = 0L
        
        try {
            val esbuildAvailable = NativeNodeEngine.isAvailable(context)
            
            //  JS 
            if (jsFilePath != null) {
                val jsFile = File(jsFilePath)
                if (jsFile.exists() && jsFile.length() > 0) {
                    onProgress(" JavaScript...", 0.2f)
                    val originalSize = jsFile.length()
                    
                    if (esbuildAvailable) {
                        val result = minifyWithEsbuild(context, jsFile)
                        if (result) {
                            savedBytes += originalSize - jsFile.length()
                            jsOptimized++
                        }
                    } else {
                        val result = minifyJsPure(jsFile)
                        if (result) {
                            savedBytes += originalSize - jsFile.length()
                            jsOptimized++
                        }
                    }
                }
            }
            
            //  CSS 
            if (cssFilePath != null) {
                val cssFile = File(cssFilePath)
                if (cssFile.exists() && cssFile.length() > 0) {
                    onProgress(" CSS...", 0.6f)
                    val originalSize = cssFile.length()
                    
                    if (esbuildAvailable) {
                        val result = minifyWithEsbuild(context, cssFile)
                        if (result) {
                            savedBytes += originalSize - cssFile.length()
                            cssOptimized++
                        }
                    } else {
                        val result = minifyCssPure(cssFile)
                        if (result) {
                            savedBytes += originalSize - cssFile.length()
                            cssOptimized++
                        }
                    }
                }
            }
            
            onProgress("", 1f)
            
            OptimizeResult(
                success = true,
                jsFilesOptimized = jsOptimized,
                cssFilesOptimized = cssOptimized,
                savedBytes = savedBytes
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            OptimizeResult(success = false, error = e.message)
        }
    }
    
    /**
     * （ZIP Import）
     * 
     * @param context Android Context
     * @param projectDir 
     * @param onProgress 
     * @return 
     */
    suspend fun optimizeDirectory(
        context: Context,
        projectDir: String,
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): OptimizeResult = withContext(Dispatchers.IO) {
        var jsOptimized = 0
        var cssOptimized = 0
        var tsCompiled = 0
        var savedBytes = 0L
        
        try {
            val dir = File(projectDir)
            if (!dir.exists() || !dir.isDirectory) {
                return@withContext OptimizeResult(success = false, error = "")
            }
            
            val esbuildAvailable = NativeNodeEngine.isAvailable(context)
            
            // Note
            val jsFiles = mutableListOf<File>()
            val cssFiles = mutableListOf<File>()
            val tsFiles = mutableListOf<File>()
            
            dir.walkTopDown()
                .filter { it.isFile }
                .filter { !it.absolutePath.contains("/node_modules/") }
                .filter { !it.absolutePath.contains("/.git/") }
                .forEach { file ->
                    when (file.extension.lowercase()) {
                        "js", "mjs" -> jsFiles.add(file)
                        "css" -> cssFiles.add(file)
                        "ts" -> tsFiles.add(file)
                        "tsx", "jsx" -> tsFiles.add(file)
                    }
                }
            
            val totalFiles = jsFiles.size + cssFiles.size + tsFiles.size
            if (totalFiles == 0) {
                return@withContext OptimizeResult(success = true)
            }
            
            var processedCount = 0
            
            // 1.  TypeScript 
            if (tsFiles.isNotEmpty() && esbuildAvailable) {
                onProgress(" TypeScript (${tsFiles.size} )...", 0.1f)
                
                for (tsFile in tsFiles) {
                    val originalSize = tsFile.length()
                    val outputFile = File(tsFile.parentFile, tsFile.nameWithoutExtension + ".js")
                    
                    val result = compileTypeScriptWithEsbuild(context, tsFile, outputFile)
                    if (result) {
                        tsCompiled++
                        //  HTML ：.ts → .js
                        updateHtmlReferences(dir, tsFile.name, outputFile.name)
                    }
                    processedCount++
                    onProgress(
                        " TypeScript: ${tsFile.name}",
                        processedCount.toFloat() / totalFiles
                    )
                }
            }
            
            // 2.  JS 
            if (jsFiles.isNotEmpty()) {
                onProgress(" JavaScript (${jsFiles.size} )...", 
                    processedCount.toFloat() / totalFiles)
                
                for (jsFile in jsFiles) {
                    val originalSize = jsFile.length()
                    
                    val result = if (esbuildAvailable) {
                        minifyWithEsbuild(context, jsFile)
                    } else {
                        minifyJsPure(jsFile)
                    }
                    
                    if (result) {
                        savedBytes += originalSize - jsFile.length()
                        jsOptimized++
                    }
                    processedCount++
                    onProgress(
                        " JS: ${jsFile.name}",
                        processedCount.toFloat() / totalFiles
                    )
                }
            }
            
            // 3.  CSS 
            if (cssFiles.isNotEmpty()) {
                onProgress(" CSS (${cssFiles.size} )...",
                    processedCount.toFloat() / totalFiles)
                
                for (cssFile in cssFiles) {
                    val originalSize = cssFile.length()
                    
                    val result = if (esbuildAvailable) {
                        minifyWithEsbuild(context, cssFile)
                    } else {
                        minifyCssPure(cssFile)
                    }
                    
                    if (result) {
                        savedBytes += originalSize - cssFile.length()
                        cssOptimized++
                    }
                    processedCount++
                    onProgress(
                        " CSS: ${cssFile.name}",
                        processedCount.toFloat() / totalFiles
                    )
                }
            }
            
            onProgress("", 1f)
            
            OptimizeResult(
                success = true,
                jsFilesOptimized = jsOptimized,
                cssFilesOptimized = cssOptimized,
                tsFilesCompiled = tsCompiled,
                savedBytes = savedBytes
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            OptimizeResult(success = false, error = e.message)
        }
    }
    
    // ==================== esbuild  ====================
    
    /**
     *  esbuild （）
     */
    private suspend fun minifyWithEsbuild(
        context: Context,
        file: File
    ): Boolean {
        val tempOutput = File(file.parentFile, "${file.nameWithoutExtension}.min.${file.extension}")
        
        try {
            val args = listOf(
                file.absolutePath,
                "--outfile=${tempOutput.absolutePath}",
                "--minify",
                "--allow-overwrite"
            )
            
            val result = NativeNodeEngine.executeEsbuild(
                context = context,
                args = args,
                workingDir = file.parentFile ?: file,
                timeout = 30_000
            )
            
            if (result.exitCode == 0 && tempOutput.exists() && tempOutput.length() > 0) {
                // Note
                tempOutput.copyTo(file, overwrite = true)
                tempOutput.delete()
                return true
            } else {
                tempOutput.delete()
                AppLogger.w(TAG, "esbuild minify Failed: ${result.stderr}")
                return false
            }
        } catch (e: Exception) {
            tempOutput.delete()
            AppLogger.w(TAG, "esbuild minify : ${e.message}")
            return false
        }
    }
    
    /**
     *  esbuild  TypeScript  JavaScript
     */
    private suspend fun compileTypeScriptWithEsbuild(
        context: Context,
        tsFile: File,
        outputFile: File
    ): Boolean {
        try {
            val loader = when (tsFile.extension.lowercase()) {
                "tsx" -> "tsx"
                "jsx" -> "jsx"
                else -> "ts"
            }
            
            val args = listOf(
                tsFile.absolutePath,
                "--outfile=${outputFile.absolutePath}",
                "--loader:.${tsFile.extension}=$loader",
                "--minify",
                "--platform=browser",
                "--target=es2020"
            )
            
            val result = NativeNodeEngine.executeEsbuild(
                context = context,
                args = args,
                workingDir = tsFile.parentFile ?: tsFile,
                timeout = 30_000
            )
            
            return result.exitCode == 0 && outputFile.exists() && outputFile.length() > 0
        } catch (e: Exception) {
            AppLogger.w(TAG, "TypeScript Failed: ${e.message}")
            return false
        }
    }
    
    // ====================  Kotlin Fallback ====================
    
    /**
     *  Kotlin JS （）
     * 、、
     */
    private fun minifyJsPure(file: File): Boolean {
        try {
            val content = file.readText()
            if (content.length < 100) return false // 
            
            val minified = StringBuilder()
            var i = 0
            var inString = false
            var stringChar = ' '
            var inSingleLineComment = false
            var inMultiLineComment = false
            var lastChar = ' '
            
            while (i < content.length) {
                val c = content[i]
                val next = if (i + 1 < content.length) content[i + 1] else ' '
                
                when {
                    // Note
                    inString -> {
                        minified.append(c)
                        if (c == stringChar && lastChar != '\\') {
                            inString = false
                        }
                    }
                    // Note
                    inSingleLineComment -> {
                        if (c == '\n') {
                            inSingleLineComment = false
                            minified.append('\n')
                        }
                    }
                    // Note
                    inMultiLineComment -> {
                        if (c == '*' && next == '/') {
                            inMultiLineComment = false
                            i++ //  '/'
                        }
                    }
                    // Note
                    c == '/' && next == '/' -> {
                        inSingleLineComment = true
                        i++
                    }
                    c == '/' && next == '*' -> {
                        inMultiLineComment = true
                        i++
                    }
                    // Note
                    c == '"' || c == '\'' || c == '`' -> {
                        inString = true
                        stringChar = c
                        minified.append(c)
                    }
                    // Note
                    c.isWhitespace() -> {
                        if (minified.isNotEmpty() && !minified.last().isWhitespace()) {
                            // （）
                            if (minified.last().isLetterOrDigit() || minified.last() == '_' || minified.last() == '$') {
                                minified.append(' ')
                            }
                        }
                    }
                    else -> {
                        minified.append(c)
                    }
                }
                
                lastChar = c
                i++
            }
            
            val result = minified.toString().trim()
            if (result.length < content.length) {
                file.writeText(result)
                return true
            }
            return false
        } catch (e: Exception) {
            AppLogger.w(TAG, " Kotlin JS Failed: ${e.message}")
            return false
        }
    }
    
    /**
     *  Kotlin CSS （）
     * 、、
     */
    private fun minifyCssPure(file: File): Boolean {
        try {
            val content = file.readText()
            if (content.length < 100) return false
            
            var result = content
            //  CSS 
            result = result.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
            // Note
            result = result.replace(Regex("\\s+"), " ")
            // Note
            result = result.replace(Regex("\\s*([{}:;,>~+])\\s*"), "$1")
            // Note
            result = result.replace(Regex(";\\}"), "}")
            // Note
            result = result.trim()
            
            if (result.length < content.length) {
                file.writeText(result)
                return true
            }
            return false
        } catch (e: Exception) {
            AppLogger.w(TAG, " Kotlin CSS Failed: ${e.message}")
            return false
        }
    }
    
    // ====================  ====================
    
    /**
     *  HTML （.ts → .js）
     */
    private fun updateHtmlReferences(projectDir: File, oldName: String, newName: String) {
        projectDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in listOf("html", "htm") }
            .forEach { htmlFile ->
                try {
                    var content = htmlFile.readText()
                    if (content.contains(oldName)) {
                        content = content.replace(oldName, newName)
                        htmlFile.writeText(content)
                        AppLogger.d(TAG, " HTML : ${htmlFile.name} ($oldName → $newName)")
                    }
                } catch (e: Exception) {
                    AppLogger.w(TAG, " HTML Failed: ${htmlFile.name}", e)
                }
            }
    }
}


