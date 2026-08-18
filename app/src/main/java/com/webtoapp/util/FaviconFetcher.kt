package com.webtoapp.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.webtoapp.core.network.NetworkModule
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI

/**
 * Favicon Fetcher
 *
 * High-performance, resilient website icon fetcher supporting multiple strategies:
 * 1. HTML head parsing (link rel="icon", apple-touch-icon, og:image, msapplication-TileImage)
 * 2. Root /favicon.ico direct fetch
 * 3. Google Favicon v2 Service
 * 4. DuckDuckGo Icon Service
 * 5. Unavatar Icon Fallback
 * 
 * Automatically upscales small icons to high-resolution 192x192 PNG for crisp display.
 */
object FaviconFetcher {
    
    private const val TAG = "FaviconFetcher"
    
    private const val PREFERRED_ICON_SIZE = 192
    
    private val ICON_SIZE_REGEX = Regex("(\\d+)x(\\d+)")
    
    private val LINK_ICON_REGEX = Regex("""<link[^>]*rel\s*=\s*["'](?:icon|shortcut icon|apple-touch-icon|apple-touch-icon-precomposed|mask-icon|fluid-icon)["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val HREF_REGEX = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val SIZES_REGEX = Regex("""sizes\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val OG_IMAGE_REGEX = Regex("""<meta[^>]*property\s*=\s*["']og:image["'][^>]*content\s*=\s*["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val OG_IMAGE_REGEX_2 = Regex("""<meta[^>]*content\s*=\s*["']([^"']+)["'][^>]*property\s*=\s*["']og:image["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val MS_TILE_REGEX = Regex("""<meta[^>]*name\s*=\s*["']msapplication-TileImage["'][^>]*content\s*=\s*["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    
    private val client get() = NetworkModule.defaultClient
    
    /**
     * Fetches the best available favicon for the given URL and saves it as a PNG file.
     *
     * @param context Application context
     * @param url Website URL
     * @return Absolute file path of the saved PNG icon, or null if fetch failed.
     */
    suspend fun fetchFavicon(context: Context, url: String): String? = withContext(Dispatchers.IO) {
        try {
            val normalizedUrl = normalizeUrl(url)
            val baseUrl = getBaseUrl(normalizedUrl)
            val host = getHost(normalizedUrl)
            
            AppLogger.d(TAG, "Fetching favicon for: $baseUrl (host: $host)")
            
            // Strategy 1: HTML link tags & og:image parsing
            val htmlIcons = tryParseHtmlForIcons(normalizedUrl)
            if (htmlIcons.isNotEmpty()) {
                val sortedIcons = htmlIcons.sortedByDescending { it.size }
                for (iconInfo in sortedIcons) {
                    val iconUrl = resolveIconUrl(baseUrl, iconInfo.href)
                    val savedPath = downloadAndSaveIcon(context, iconUrl)
                    if (savedPath != null) {
                        AppLogger.d(TAG, "Successfully fetched icon from HTML tag: ${iconInfo.href}")
                        return@withContext savedPath
                    }
                }
            }
            
            // Strategy 2: Direct /favicon.ico
            val faviconUrl = "$baseUrl/favicon.ico"
            val faviconPath = downloadAndSaveIcon(context, faviconUrl)
            if (faviconPath != null) {
                AppLogger.d(TAG, "Successfully fetched icon from direct /favicon.ico")
                return@withContext faviconPath
            }
            
            // Strategy 3: Google Favicon v2 API (High Quality)
            if (host.isNotBlank()) {
                val googleV2Url = "https://t1.gstatic.com/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&url=$normalizedUrl&size=128"
                val googleV2Path = downloadAndSaveIcon(context, googleV2Url)
                if (googleV2Path != null) {
                    AppLogger.d(TAG, "Successfully fetched icon from Google Favicon v2")
                    return@withContext googleV2Path
                }

                // Strategy 4: Standard Google Favicon API
                val googleFaviconUrl = "https://www.google.com/s2/favicons?domain=$host&sz=128"
                val googlePath = downloadAndSaveIcon(context, googleFaviconUrl)
                if (googlePath != null) {
                    AppLogger.d(TAG, "Successfully fetched icon from Google Favicons")
                    return@withContext googlePath
                }
                
                // Strategy 5: DuckDuckGo Icons API
                val ddgUrl = "https://icons.duckduckgo.com/ip3/$host.ico"
                val ddgPath = downloadAndSaveIcon(context, ddgUrl)
                if (ddgPath != null) {
                    AppLogger.d(TAG, "Successfully fetched icon from DuckDuckGo")
                    return@withContext ddgPath
                }

                // Strategy 6: Unavatar API Fallback
                val unavatarUrl = "https://unavatar.io/$host"
                val unavatarPath = downloadAndSaveIcon(context, unavatarUrl)
                if (unavatarPath != null) {
                    AppLogger.d(TAG, "Successfully fetched icon from Unavatar")
                    return@withContext unavatarPath
                }
            }
            
            AppLogger.w(TAG, "Could not fetch favicon for: $url")
            null
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to fetch favicon for: $url", e)
            null
        }
    }
    
    private data class IconInfo(
        val href: String,
        val size: Int = 0,
        val type: String = ""
    )
    
    private fun tryParseHtmlForIcons(url: String): List<IconInfo> {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return emptyList()
            
            val html = response.body?.string() ?: return emptyList()
            val icons = mutableListOf<IconInfo>()
            
            // link rel icon
            LINK_ICON_REGEX.findAll(html).forEach { linkMatch ->
                val linkTag = linkMatch.value
                val hrefMatch = HREF_REGEX.find(linkTag)
                if (hrefMatch != null) {
                    val href = hrefMatch.groupValues[1].trim().takeIf { it.isNotBlank() } ?: return@forEach
                    var size = 0
                    SIZES_REGEX.find(linkTag)?.let { sizesMatch ->
                        val sizesStr = sizesMatch.groupValues[1]
                        ICON_SIZE_REGEX.find(sizesStr)?.let { sizeMatch ->
                            size = sizeMatch.groupValues[1].toIntOrNull() ?: 0
                        }
                    }
                    if (linkTag.contains("apple-touch-icon", ignoreCase = true) && size == 0) {
                        size = 180
                    }
                    icons.add(IconInfo(href, size))
                }
            }
            
            // og:image
            val ogMatch = OG_IMAGE_REGEX.find(html) ?: OG_IMAGE_REGEX_2.find(html)
            ogMatch?.let {
                val ogImage = it.groupValues[1].trim()
                if (ogImage.isNotBlank()) {
                    icons.add(IconInfo(ogImage, PREFERRED_ICON_SIZE))
                }
            }

            // msapplication-TileImage
            MS_TILE_REGEX.find(html)?.let {
                val tileImage = it.groupValues[1].trim()
                if (tileImage.isNotBlank()) {
                    icons.add(IconInfo(tileImage, 144))
                }
            }
            
            icons
            
        } catch (e: Exception) {
            AppLogger.w(TAG, "Error parsing HTML for icons: ${e.message}")
            emptyList()
        }
    }
    
    private fun downloadAndSaveIcon(context: Context, iconUrl: String): String? {
        return try {
            val request = Request.Builder()
                .url(iconUrl)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")
                .build()
            
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return null
            
            val bytes = response.body?.bytes() ?: return null
            if (bytes.isEmpty()) return null
            
            // Decode bitmap from bytes
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap == null) {
                AppLogger.w(TAG, "BitmapFactory could not decode image: $iconUrl")
                return null
            }
            
            if (bitmap.width <= 0 || bitmap.height <= 0) {
                bitmap.recycle()
                return null
            }
            
            // Upscale small icons to PREFERRED_ICON_SIZE (192x192) for crisp quality
            val finalBitmap = if (bitmap.width < PREFERRED_ICON_SIZE || bitmap.height < PREFERRED_ICON_SIZE) {
                try {
                    val scaled = Bitmap.createScaledBitmap(bitmap, PREFERRED_ICON_SIZE, PREFERRED_ICON_SIZE, true)
                    if (scaled != bitmap) {
                        bitmap.recycle()
                    }
                    scaled
                } catch (e: Exception) {
                    bitmap
                }
            } else {
                bitmap
            }
            
            val iconsDir = File(context.filesDir, "website_icons")
            if (!iconsDir.exists()) {
                iconsDir.mkdirs()
            }
            
            val fileName = "favicon_${System.currentTimeMillis()}.png"
            val outputFile = File(iconsDir, fileName)
            
            FileOutputStream(outputFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            finalBitmap.recycle()
            
            AppLogger.d(TAG, "Favicon saved: ${outputFile.absolutePath} (${finalBitmap.width}x${finalBitmap.height})")
            outputFile.absolutePath
            
        } catch (e: Exception) {
            AppLogger.w(TAG, "Failed downloading icon: $iconUrl", e)
            null
        }
    }
    
    private fun normalizeUrl(url: String): String {
        var normalized = url.trim()
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "https://$normalized"
        }
        return normalized
    }
    
    private fun getBaseUrl(url: String): String {
        return try {
            val uri = URI(url)
            val port = uri.port
            val host = uri.host ?: return url
            if (port != -1 && port != 80 && port != 443) {
                "${uri.scheme}://$host:$port"
            } else {
                "${uri.scheme}://$host"
            }
        } catch (e: Exception) {
            url.substringBefore("/", url).let {
                if (it.contains("://")) it.substringBefore("/", it)
                else url
            }
        }
    }

    private fun getHost(url: String): String {
        return try {
            val uri = URI(url)
            uri.host ?: ""
        } catch (e: Exception) {
            url.removePrefix("https://").removePrefix("http://").substringBefore("/")
        }
    }
    
    private fun resolveIconUrl(baseUrl: String, href: String): String {
        return when {
            href.startsWith("http://") || href.startsWith("https://") -> href
            href.startsWith("//") -> "https:$href"
            href.startsWith("/") -> "$baseUrl$href"
            else -> "$baseUrl/$href"
        }
    }
}
