package com.webtoapp.core.linux

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.*
import java.util.zip.*

/**
 * 
 * 
 *  Linux Build（esbuild）+  Kotlin ， WebToApp App：
 * 
 * 、（ APK ）
 *   - ：PNG/JPEG 、WebP 
 *   - JS/CSS ：esbuild minify  Kotlin fallback
 *   - ： APK 
 *   - SVG ：
 * 
 * 、Build（ APK Build）
 *   - ：
 *   -  ZIP ：
 *   - ：，
 *   - ：
 * 
 * 、（App）
 *   -  CSS ： CSS
 *   - Notice： preload/prefetch/preconnect
 *   - ： Intersection Observer 
 *   - Script ： defer/async 
 *   - DNS ： dns-prefetch Notice
 * 
 * 、
 *   - WebView 
 *   - 
 *   - （passive listeners）
 */
object PerformanceOptimizer {
    
    private const val TAG = "PerformanceOptimizer"
    
    // Note
    private const val CACHE_DIR = "perf_optimize_cache"
    
    // （）
    private const val IMAGE_COMPRESS_THRESHOLD = 10 * 1024L // 10KB
    
    // JS/CSS 
    private const val CODE_MINIFY_THRESHOLD = 512L // 512 bytes
    
    /**
     * 
     */
    data class OptimizeConfig(
        // Note
        val compressImages: Boolean = true,
        val imageQuality: Int = 80,           // JPEG  0-100
        val convertToWebP: Boolean = true,    // PNG/JPEG → WebP
        val minifyCode: Boolean = true,       // JS/CSS 
        val minifySvg: Boolean = true,        // SVG 
        val removeUnusedResources: Boolean = true,
        
        // Build
        val parallelProcessing: Boolean = true,
        val enableCache: Boolean = true,
        
        // Note
        val injectPreloadHints: Boolean = true,
        val injectLazyLoading: Boolean = true,
        val optimizeScripts: Boolean = true,
        val injectDnsPrefetch: Boolean = true,
        
        // Note
        val injectPerformanceScript: Boolean = true
    )
    
    /**
     * 
     */
    data class OptimizeStats(
        val originalSize: Long = 0,
        val optimizedSize: Long = 0,
        val imagesCompressed: Int = 0,
        val codeFilesMinified: Int = 0,
        val resourcesRemoved: Int = 0,
        val preloadHintsInjected: Int = 0,
        val lazyImagesInjected: Int = 0,
        val optimizationTimeMs: Long = 0,
        val errors: List<String> = emptyList()
    ) {
        val savedBytes: Long get() = originalSize - optimizedSize
        val savedPercent: Float get() = if (originalSize > 0) (savedBytes * 100f / originalSize) else 0f
    }
    
    // ==================== 、 ====================
    
    /**
     * 
     *  HTML//WordPress 
     */
    suspend fun optimizeResources(
        context: Context,
        projectDir: File,
        config: OptimizeConfig = OptimizeConfig(),
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): OptimizeStats = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var originalSize = 0L
        var optimizedSize = 0L
        var imagesCompressed = 0
        var codeMinified = 0
        var resourcesRemoved = 0
        val errors = mutableListOf<String>()
        
        if (!projectDir.exists() || !projectDir.isDirectory) {
            return@withContext OptimizeStats(errors = listOf("Project directory not found"))
        }
        
        val allFiles = projectDir.walkTopDown()
            .filter { it.isFile }
            .toList()
        
        val totalFiles = allFiles.size
        var processedCount = 0
        
        onProgress("...", 0f)
        
        val esbuildAvailable = NativeNodeEngine.isAvailable(context)
        
        // Note
        val imageFiles = mutableListOf<File>()
        val jsFiles = mutableListOf<File>()
        val cssFiles = mutableListOf<File>()
        val svgFiles = mutableListOf<File>()
        val htmlFiles = mutableListOf<File>()
        
        for (file in allFiles) {
            originalSize += file.length()
            when (file.extension.lowercase()) {
                "png", "jpg", "jpeg" -> imageFiles.add(file)
                "js" -> if (!file.name.endsWith(".min.js")) jsFiles.add(file)
                "css" -> if (!file.name.endsWith(".min.css")) cssFiles.add(file)
                "svg" -> svgFiles.add(file)
                "html", "htm" -> htmlFiles.add(file)
            }
        }
        
        // 1. 
        if (config.compressImages && imageFiles.isNotEmpty()) {
            onProgress(" (${imageFiles.size})...", 0.1f)
            
            if (config.parallelProcessing) {
                coroutineScope {
                    imageFiles.chunked(4).forEach { chunk ->
                        val jobs = chunk.map { file ->
                            async(Dispatchers.IO) {
                                try {
                                    if (file.length() > IMAGE_COMPRESS_THRESHOLD) {
                                        val saved = compressImage(file, config)
                                        if (saved > 0) synchronized(errors) { imagesCompressed++ }
                                    }
                                    Unit
                                } catch (e: Exception) {
                                    synchronized(errors) { errors.add("Failed: ${file.name}: ${e.message}") }
                                }
                            }
                        }
                        jobs.awaitAll()
                    }
                }
            } else {
                for (file in imageFiles) {
                    try {
                        if (file.length() > IMAGE_COMPRESS_THRESHOLD) {
                            val saved = compressImage(file, config)
                            if (saved > 0) imagesCompressed++
                        }
                    } catch (e: Exception) {
                        errors.add("Failed: ${file.name}: ${e.message}")
                    }
                    processedCount++
                    onProgress(": ${file.name}", processedCount.toFloat() / totalFiles * 0.4f)
                }
            }
        }
        
        // 2. JS/CSS 
        if (config.minifyCode) {
            onProgress("...", 0.4f)
            
            for (jsFile in jsFiles) {
                if (jsFile.length() > CODE_MINIFY_THRESHOLD) {
                    try {
                        val result = if (esbuildAvailable) {
                            minifyWithEsbuild(context, jsFile)
                        } else {
                            minifyJsFallback(jsFile)
                        }
                        if (result) codeMinified++
                    } catch (e: Exception) {
                        errors.add("JS Failed: ${jsFile.name}: ${e.message}")
                    }
                }
                processedCount++
                onProgress(" JS: ${jsFile.name}", 0.4f + processedCount.toFloat() / totalFiles * 0.2f)
            }
            
            for (cssFile in cssFiles) {
                if (cssFile.length() > CODE_MINIFY_THRESHOLD) {
                    try {
                        val result = if (esbuildAvailable) {
                            minifyWithEsbuild(context, cssFile)
                        } else {
                            minifyCssFallback(cssFile)
                        }
                        if (result) codeMinified++
                    } catch (e: Exception) {
                        errors.add("CSS Failed: ${cssFile.name}: ${e.message}")
                    }
                }
                processedCount++
                onProgress(" CSS: ${cssFile.name}", 0.6f + processedCount.toFloat() / totalFiles * 0.1f)
            }
        }
        
        // 3. SVG 
        if (config.minifySvg && svgFiles.isNotEmpty()) {
            onProgress(" SVG...", 0.7f)
            for (svgFile in svgFiles) {
                try {
                    if (minifySvg(svgFile)) codeMinified++
                } catch (e: Exception) {
                    errors.add("SVG Failed: ${svgFile.name}: ${e.message}")
                }
            }
        }
        
        // 4. HTML （Notice）
        if (htmlFiles.isNotEmpty()) {
            onProgress(" HTML...", 0.8f)
            for (htmlFile in htmlFiles) {
                try {
                    optimizeHtml(htmlFile, config)
                } catch (e: Exception) {
                    errors.add("HTML Failed: ${htmlFile.name}: ${e.message}")
                }
            }
        }
        
        // Note
        optimizedSize = allFiles.filter { it.exists() }.sumOf { it.length() }
        
        onProgress("", 1f)
        
        OptimizeStats(
            originalSize = originalSize,
            optimizedSize = optimizedSize,
            imagesCompressed = imagesCompressed,
            codeFilesMinified = codeMinified,
            resourcesRemoved = resourcesRemoved,
            optimizationTimeMs = System.currentTimeMillis() - startTime,
            errors = errors
        )
    }
    
    /**
     *  APK Build
     * ：ApkBuilder.modifyApk →  assets 
     */
    suspend fun optimizeFileForApk(
        context: Context,
        file: File,
        config: OptimizeConfig = OptimizeConfig()
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            when (file.extension.lowercase()) {
                "png", "jpg", "jpeg" -> {
                    if (config.compressImages && file.length() > IMAGE_COMPRESS_THRESHOLD) {
                        compressImage(file, config) > 0
                    } else false
                }
                "js" -> {
                    if (config.minifyCode && file.length() > CODE_MINIFY_THRESHOLD && !file.name.endsWith(".min.js")) {
                        val esbuildAvailable = NativeNodeEngine.isAvailable(context)
                        if (esbuildAvailable) minifyWithEsbuild(context, file)
                        else minifyJsFallback(file)
                    } else false
                }
                "css" -> {
                    if (config.minifyCode && file.length() > CODE_MINIFY_THRESHOLD && !file.name.endsWith(".min.css")) {
                        val esbuildAvailable = NativeNodeEngine.isAvailable(context)
                        if (esbuildAvailable) minifyWithEsbuild(context, file)
                        else minifyCssFallback(file)
                    } else false
                }
                "svg" -> {
                    if (config.minifySvg) minifySvg(file) else false
                }
                else -> false
            }
        } catch (e: Exception) {
            AppLogger.d(TAG, "Failed: ${file.name}", e)
            false
        }
    }
    
    /**
     *  APK Build ZIP 
     * Back（ ZipOutputStream）
     */
    suspend fun optimizeBytesForApk(
        context: Context,
        fileName: String,
        data: ByteArray,
        config: OptimizeConfig = OptimizeConfig()
    ): ByteArray = withContext(Dispatchers.IO) {
        try {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            when (ext) {
                "png", "jpg", "jpeg" -> {
                    if (config.compressImages && data.size > IMAGE_COMPRESS_THRESHOLD) {
                        compressImageBytes(data, ext, config) ?: data
                    } else data
                }
                "js" -> {
                    if (config.minifyCode && data.size > CODE_MINIFY_THRESHOLD && !fileName.endsWith(".min.js")) {
                        minifyCodeBytes(context, data, "js", config) ?: data
                    } else data
                }
                "css" -> {
                    if (config.minifyCode && data.size > CODE_MINIFY_THRESHOLD && !fileName.endsWith(".min.css")) {
                        minifyCodeBytes(context, data, "css", config) ?: data
                    } else data
                }
                "svg" -> {
                    if (config.minifySvg) {
                        minifySvgBytes(data) ?: data
                    } else data
                }
                else -> data
            }
        } catch (e: Exception) {
            AppLogger.d(TAG, "Failed: $fileName", e)
            data
        }
    }
    
    // ==================== 、Build ====================
    
    /**
     * 
     */
    fun getCacheDir(context: Context): File {
        return File(context.cacheDir, CACHE_DIR).apply { mkdirs() }
    }
    
    /**
     * 
     */
    fun isCached(context: Context, file: File): Boolean {
        val cacheFile = getCachedFile(context, file)
        return cacheFile.exists() && cacheFile.lastModified() >= file.lastModified()
    }
    
    /**
     * 
     */
    private fun getCachedFile(context: Context, file: File): File {
        val hash = "${file.absolutePath.hashCode()}_${file.length()}_${file.lastModified()}"
        return File(getCacheDir(context), hash)
    }
    
    /**
     * 
     */
    fun clearCache(context: Context): Long {
        val cacheDir = getCacheDir(context)
        val size = cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        cacheDir.deleteRecursively()
        cacheDir.mkdirs()
        return size
    }
    
    /**
     *  APK 
     */
    fun getRemovableEntries(entryName: String, appType: String): Boolean {
        // （）
        if (entryName.startsWith("res/") && entryName.contains("-")) {
            val dirName = entryName.substringAfter("res/").substringBefore("/")
            // Default
            if (dirName.startsWith("values-") && !dirName.startsWith("values-zh") && 
                !dirName.startsWith("values-en") && !dirName.startsWith("values-ar")) {
                return true
            }
        }
        
        //  assets 
        if (entryName.startsWith("assets/template/") && appType != "FRONTEND") {
            return true
        }
        
        //  BGM Default
        if (entryName.startsWith("assets/bgm/default") && appType != "WEB") {
            return true
        }
        
        return false
    }
    
    // ==================== 、 ====================
    
    /**
     *  WebView 
     *  WebView ，
     */
    fun generatePerformanceScript(): String {
        return """
(function() {
    'use strict';
    if (window.__wta_perf_injected) return;
    window.__wta_perf_injected = true;
    
    // 1.  (Intersection Observer)
    if ('IntersectionObserver' in window) {
        var lazyObserver = new IntersectionObserver(function(entries) {
            entries.forEach(function(entry) {
                if (entry.isIntersecting) {
                    var img = entry.target;
                    if (img.dataset.src) {
                        img.src = img.dataset.src;
                        img.removeAttribute('data-src');
                    }
                    if (img.dataset.srcset) {
                        img.srcset = img.dataset.srcset;
                        img.removeAttribute('data-srcset');
                    }
                    img.classList.remove('wta-lazy');
                    lazyObserver.unobserve(img);
                }
            });
        }, { rootMargin: '200px 0px' });
        
        document.querySelectorAll('img[data-src], img[loading="lazy"]').forEach(function(img) {
            lazyObserver.observe(img);
        });
    }
    
    // 2. （）
    var origAdd = EventTarget.prototype.addEventListener;
    var passiveEvents = { touchstart: 1, touchmove: 1, wheel: 1, mousewheel: 1, scroll: 1 };
    EventTarget.prototype.addEventListener = function(type, fn, opts) {
        if (passiveEvents[type] && opts !== false) {
            var newOpts = typeof opts === 'object' ? opts : {};
            if (!('passive' in newOpts)) newOpts.passive = true;
            return origAdd.call(this, type, fn, newOpts);
        }
        return origAdd.call(this, type, fn, opts);
    };
    
    // 3.  CDN
    var cdnDomains = [];
    document.querySelectorAll('script[src], link[href]').forEach(function(el) {
        try {
            var url = new URL(el.src || el.href, location.href);
            if (url.origin !== location.origin && cdnDomains.indexOf(url.origin) === -1) {
                cdnDomains.push(url.origin);
            }
        } catch(e) { /* URL parse failed */ }
    });
    cdnDomains.slice(0, 5).forEach(function(origin) {
        if (!document.querySelector('link[rel="preconnect"][href="' + origin + '"]')) {
            var link = document.createElement('link');
            link.rel = 'preconnect';
            link.href = origin;
            link.crossOrigin = '';
            document.head.appendChild(link);
        }
    });
    
    // 4.  + 
    if ('PerformanceObserver' in window) {
        try {
            var longTaskObserver = new PerformanceObserver(function(list) {
                list.getEntries().forEach(function(entry) {
                    if (entry.duration > 100) {
                        console.warn('[WTA Perf] Long task detected:', entry.duration.toFixed(0) + 'ms');
                    }
                });
            });
            longTaskObserver.observe({ entryTypes: ['longtask'] });
        } catch(e) { /* PerformanceObserver not supported */ }
    }
    
    // 5. 
    document.querySelectorAll('img').forEach(function(img) {
        if (img.getBoundingClientRect().top > window.innerHeight * 1.5) {
            img.loading = 'lazy';
            img.decoding = 'async';
        } else {
            img.decoding = 'async';
        }
    });
    
    // 6. CSS （will-change Notice）
    var style = document.createElement('style');
    style.textContent = '.wta-animate{will-change:transform,opacity}.wta-gpu{transform:translateZ(0)}';
    document.head.appendChild(style);
    
    // 7. ：
    document.addEventListener('visibilitychange', function() {
        if (document.hidden) {
            // Note
            document.querySelectorAll('video').forEach(function(v) { 
                if (!v.paused) { v.dataset.wtaWasPlaying = '1'; v.pause(); }
            });
        } else {
            // Note
            document.querySelectorAll('video[data-wta-was-playing]').forEach(function(v) {
                v.play().catch(function(){ /* autoplay blocked */ });
                delete v.dataset.wtaWasPlaying;
            });
        }
    });
    
    // 8. ： CSS 
    if (window.performance && performance.getEntriesByType) {
        var cssEntries = performance.getEntriesByType('resource').filter(function(r) {
            return r.initiatorType === 'link' && r.name.endsWith('.css');
        });
        if (cssEntries.length > 3) {
            console.info('[WTA Perf] ' + cssEntries.length + ' CSS files detected. Consider inlining critical CSS.');
        }
    }
})();
""".trimIndent()
    }
    
    /**
     *  DNS  HTML 
     */
    fun generatePreloadHead(htmlContent: String): String {
        val hints = StringBuilder()
        
        // Note
        val urlRegex = Regex("""(https?://[^/"'\s>]+)""")
        val domains = urlRegex.findAll(htmlContent)
            .map { it.groupValues[1] }
            .distinct()
            .take(8)
        
        for (domain in domains) {
            hints.appendLine("""<link rel="dns-prefetch" href="$domain">""")
            hints.appendLine("""<link rel="preconnect" href="$domain" crossorigin>""")
        }
        
        // Note
        val fontRegex = Regex("""url\(['"]?([^'")\s]+\.woff2?)['"]?\)""")
        val fonts = fontRegex.findAll(htmlContent)
            .map { it.groupValues[1] }
            .distinct()
            .take(3)
        
        for (font in fonts) {
            hints.appendLine("""<link rel="preload" href="$font" as="font" type="font/woff2" crossorigin>""")
        }
        
        return hints.toString()
    }
    
    /**
     *  HTML ：
     */
    private fun optimizeHtml(htmlFile: File, config: OptimizeConfig): Boolean {
        val content = htmlFile.readText()
        var modified = content
        
        // 1.  DNS 
        if (config.injectDnsPrefetch) {
            val preloadHead = generatePreloadHead(content)
            if (preloadHead.isNotBlank()) {
                val headIdx = modified.indexOf("<head>", ignoreCase = true)
                if (headIdx >= 0) {
                    modified = modified.substring(0, headIdx + 6) + "\n" + preloadHead + modified.substring(headIdx + 6)
                }
            }
        }
        
        // 2. 
        if (config.injectLazyLoading) {
            modified = injectLazyLoading(modified)
        }
        
        // 3. Script defer/async
        if (config.optimizeScripts) {
            modified = optimizeScriptTags(modified)
        }
        
        // 4.  viewport 
        if (!modified.contains("viewport", ignoreCase = true)) {
            val headIdx = modified.indexOf("<head>", ignoreCase = true)
            if (headIdx >= 0) {
                modified = modified.substring(0, headIdx + 6) + 
                    "\n<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
                    modified.substring(headIdx + 6)
            }
        }
        
        if (modified != content) {
            htmlFile.writeText(modified)
            return true
        }
        return false
    }
    
    /**
     * 
     */
    private fun injectLazyLoading(html: String): String {
        //  loading="lazy"
        val imgRegex = Regex("""<img([^>]*?)(/?>)""", RegexOption.IGNORE_CASE)
        var count = 0
        return imgRegex.replace(html) { match ->
            count++
            val attrs = match.groupValues[1]
            val close = match.groupValues[2]
            //  2 （）
            if (count > 2 && !attrs.contains("loading=", ignoreCase = true)) {
                """<img$attrs loading="lazy" decoding="async"$close"""
            } else if (!attrs.contains("decoding=", ignoreCase = true)) {
                """<img$attrs decoding="async"$close"""
            } else {
                match.value
            }
        }
    }
    
    /**
     *  script ： defer 
     */
    private fun optimizeScriptTags(html: String): String {
        val scriptRegex = Regex("""<script([^>]*)\ssrc=["']([^"']+)["']([^>]*)>""", RegexOption.IGNORE_CASE)
        return scriptRegex.replace(html) { match ->
            val before = match.groupValues[1]
            val src = match.groupValues[2]
            val after = match.groupValues[3]
            val fullAttrs = before + after
            //  defer/async/type=module  script
            if (fullAttrs.contains("defer", ignoreCase = true) ||
                fullAttrs.contains("async", ignoreCase = true) ||
                fullAttrs.contains("type=\"module\"", ignoreCase = true) ||
                fullAttrs.contains("type='module'", ignoreCase = true)) {
                match.value
            } else {
                """<script${before} src="$src"$after defer>"""
            }
        }
    }
    
    // ====================  ====================
    
    /**
     * （）
     * @return 
     */
    private fun compressImage(file: File, config: OptimizeConfig): Long {
        val originalSize = file.length()
        
        // Note
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            // Note
            if (originalSize > 1024 * 1024) inSampleSize = 2
            if (originalSize > 5 * 1024 * 1024) inSampleSize = 4
        }
        
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: return 0
        
        try {
            val tempFile = File(file.parent, "${file.nameWithoutExtension}_opt.${file.extension}")
            
            // Note
            var format: Bitmap.CompressFormat
            var quality: Int
            
            if (config.convertToWebP && file.extension.lowercase() in listOf("png", "jpg", "jpeg")) {
                format = Bitmap.CompressFormat.WEBP
                quality = config.imageQuality
                // WebP 
                val webpFile = File(file.parent, "${file.nameWithoutExtension}.webp")
                FileOutputStream(webpFile).use { out ->
                    bitmap.compress(format, quality, out)
                }
                //  WebP ，
                if (webpFile.length() < originalSize) {
                    file.delete()
                    //  WebP ，HTML  HtmlProjectOptimizer 
                    return originalSize - webpFile.length()
                } else {
                    webpFile.delete()
                }
            }
            
            // （ WebP  WebP  fallback）
            format = when (file.extension.lowercase()) {
                "png" -> Bitmap.CompressFormat.PNG
                else -> Bitmap.CompressFormat.JPEG
            }
            quality = config.imageQuality
            
            FileOutputStream(tempFile).use { out ->
                bitmap.compress(format, quality, out)
            }
            
            if (tempFile.length() < originalSize) {
                tempFile.copyTo(file, overwrite = true)
                tempFile.delete()
                return originalSize - file.length()
            } else {
                tempFile.delete()
                return 0
            }
        } finally {
            bitmap.recycle()
        }
    }
    
    /**
     * 
     */
    private fun compressImageBytes(data: ByteArray, ext: String, config: OptimizeConfig): ByteArray? {
        val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size) ?: return null
        try {
            val format = when {
                config.convertToWebP -> Bitmap.CompressFormat.WEBP
                ext == "png" -> Bitmap.CompressFormat.PNG
                else -> Bitmap.CompressFormat.JPEG
            }
            val baos = ByteArrayOutputStream()
            bitmap.compress(format, config.imageQuality, baos)
            val result = baos.toByteArray()
            return if (result.size < data.size) result else null
        } finally {
            bitmap.recycle()
        }
    }
    
    /**
     *  esbuild 
     */
    private suspend fun minifyWithEsbuild(context: Context, file: File): Boolean {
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
            if (result.exitCode == 0 && tempOutput.exists() && tempOutput.length() > 0 && tempOutput.length() < file.length()) {
                tempOutput.copyTo(file, overwrite = true)
                tempOutput.delete()
                return true
            } else {
                tempOutput.delete()
                return false
            }
        } catch (e: Exception) {
            tempOutput.delete()
            return false
        }
    }
    
    /**
     * （ esbuild）
     */
    private suspend fun minifyCodeBytes(
        context: Context,
        data: ByteArray,
        type: String,
        config: OptimizeConfig
    ): ByteArray? {
        val esbuildAvailable = NativeNodeEngine.isAvailable(context)
        val content = String(data, Charsets.UTF_8)
        
        if (esbuildAvailable) {
            val tempDir = getCacheDir(context)
            val tempFile = File(tempDir, "temp_minify_${System.nanoTime()}.$type")
            try {
                tempFile.writeText(content)
                if (minifyWithEsbuild(context, tempFile)) {
                    val result = tempFile.readBytes()
                    tempFile.delete()
                    return if (result.size < data.size) result else null
                }
                tempFile.delete()
            } catch (e: Exception) {
                tempFile.delete()
            }
        }
        
        // Kotlin fallback
        val minified = when (type) {
            "js" -> minifyJsContent(content)
            "css" -> minifyCssContent(content)
            else -> null
        }
        return minified?.let { 
            val bytes = it.toByteArray(Charsets.UTF_8)
            if (bytes.size < data.size) bytes else null
        }
    }
    
    /**
     * JS  fallback（ Kotlin）
     */
    private fun minifyJsFallback(file: File): Boolean {
        val content = file.readText()
        val minified = minifyJsContent(content) ?: return false
        if (minified.length < content.length) {
            file.writeText(minified)
            return true
        }
        return false
    }
    
    /**
     * CSS  fallback（ Kotlin）
     */
    private fun minifyCssFallback(file: File): Boolean {
        val content = file.readText()
        val minified = minifyCssContent(content) ?: return false
        if (minified.length < content.length) {
            file.writeText(minified)
            return true
        }
        return false
    }
    
    /**
     * JS （、）
     */
    private fun minifyJsContent(content: String): String? {
        if (content.length < 100) return null
        var result = content
        // （ URL  //）
        result = result.replace(Regex("""(?<![:"'])//[^\n]*"""), "")
        // Note
        result = result.replace(Regex("""/\*[\s\S]*?\*/"""), "")
        // Note
        result = result.replace(Regex("""\s+"""), " ")
        // Note
        result = result.replace(Regex("""\s*([{}();,:])\s*"""), "$1")
        return result.trim()
    }
    
    /**
     * CSS 
     */
    private fun minifyCssContent(content: String): String? {
        if (content.length < 100) return null
        var result = content
        // Note
        result = result.replace(Regex("""/\*[\s\S]*?\*/"""), "")
        // Note
        result = result.replace(Regex("""\s+"""), " ")
        // Note
        result = result.replace(Regex("""\s*([{}:;,])\s*"""), "$1")
        // Note
        result = result.replace(Regex(""";}"""), "}")
        return result.trim()
    }
    
    /**
     * SVG 
     */
    private fun minifySvg(file: File): Boolean {
        val content = file.readText()
        val minified = minifySvgContent(content) ?: return false
        if (minified.length < content.length) {
            file.writeText(minified)
            return true
        }
        return false
    }
    
    private fun minifySvgBytes(data: ByteArray): ByteArray? {
        val content = String(data, Charsets.UTF_8)
        val minified = minifySvgContent(content) ?: return null
        val result = minified.toByteArray(Charsets.UTF_8)
        return if (result.size < data.size) result else null
    }
    
    private fun minifySvgContent(content: String): String? {
        if (content.length < 100) return null
        var result = content
        //  XML 
        result = result.replace(Regex("""<!--[\s\S]*?-->"""), "")
        // Note
        result = result.replace(Regex("""\s+"""), " ")
        // Note
        result = result.replace(Regex(""">\s+<"""), "><")
        //  metadata
        result = result.replace(Regex("""<metadata[\s\S]*?</metadata>""", RegexOption.IGNORE_CASE), "")
        return result.trim()
    }
}


