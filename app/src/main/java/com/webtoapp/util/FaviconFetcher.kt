package com.webtoapp.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.network.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URLEncoder

object FaviconFetcher {

    private const val TAG = "FaviconFetcher"
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private const val MIN_ICON_SIZE = 16
    private const val PREFERRED_ICON_SIZE = 192

    private val ICON_SIZE_REGEX = Regex("(\\d+)x(\\d+)")
    private val LINK_ICON_REGEX = Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val REL_ICON_REGEX = Regex("""rel\s*=\s*["'][^"']*(?:icon|apple-touch-icon|fluid-icon)[^"']*["']""", RegexOption.IGNORE_CASE)
    private val HREF_REGEX = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val SIZES_REGEX = Regex("""sizes\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val OG_IMAGE_REGEX = Regex(
        """<meta[^>]*property\s*=\s*["']og:image["'][^>]*content\s*=\s*["']([^"']+)["'][^>]*>|<meta[^>]*content\s*=\s*["']([^"']+)["'][^>]*property\s*=\s*["']og:image["'][^>]*>""",
        RegexOption.IGNORE_CASE
    )

    private val client get() = NetworkModule.defaultClient

    suspend fun fetchFavicon(context: Context, url: String): String? = withContext(Dispatchers.IO) {
        try {
            val trimmedUrl = url.trim()
            if (trimmedUrl.isBlank()) return@withContext null

            val normalizedUrl = normalizeUrl(trimmedUrl)
            val baseUrl = getBaseUrl(normalizedUrl)
            val host = extractHost(baseUrl)

            AppLogger.d(TAG, "Fetching favicon for: $baseUrl")

            val htmlIcons = tryParseHtmlForIcons(normalizedUrl)
            if (htmlIcons.isNotEmpty()) {
                val sortedIcons = htmlIcons.sortedByDescending { it.size }
                for (iconInfo in sortedIcons) {
                    val iconUrl = resolveIconUrl(baseUrl, iconInfo.href)
                    if (iconUrl.substringBefore('?').endsWith(".svg", ignoreCase = true)) continue
                    val savedPath = downloadAndSaveIcon(context, iconUrl)
                    if (savedPath != null) {
                        AppLogger.d(TAG, "Fetched favicon from HTML: ${iconInfo.href}")
                        return@withContext savedPath
                    }
                }
            }

            for (directUrl in listOf("$baseUrl/apple-touch-icon.png", "$baseUrl/favicon.png", "$baseUrl/favicon.ico")) {
                downloadAndSaveIcon(context, directUrl)?.let {
                    AppLogger.d(TAG, "Fetched favicon from $directUrl")
                    return@withContext it
                }
            }

            if (!host.isNullOrBlank()) {
                val encodedPageUrl = URLEncoder.encode(normalizedUrl, "UTF-8")
                val encodedBaseUrl = URLEncoder.encode(baseUrl, "UTF-8")
                val encodedHost = URLEncoder.encode(host, "UTF-8")
                val fallbacks = listOf(
                    "https://t1.gstatic.com/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&url=$encodedPageUrl&size=128",
                    "https://www.google.com/s2/favicons?sz=128&domain_url=$encodedBaseUrl",
                    "https://icons.duckduckgo.com/ip3/$encodedHost.ico",
                    "https://favicon.yandex.net/favicon/$encodedHost"
                )
                for (serviceUrl in fallbacks) {
                    downloadAndSaveIcon(context, serviceUrl)?.let {
                        AppLogger.d(TAG, "Fetched favicon from fallback: $serviceUrl")
                        return@withContext it
                    }
                }
            }

            AppLogger.w(TAG, "Unable to fetch favicon for: $url")
            null
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to fetch favicon: $url", e)
            null
        }
    }

    private data class IconInfo(
        val href: String,
        val size: Int = 0
    )

    private fun tryParseHtmlForIcons(url: String): List<IconInfo> {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()

                val html = response.body?.string() ?: return emptyList()
                val icons = mutableListOf<IconInfo>()

                LINK_ICON_REGEX.findAll(html).forEach { linkMatch ->
                    val linkTag = linkMatch.value
                    if (!REL_ICON_REGEX.containsMatchIn(linkTag)) return@forEach

                    val hrefMatch = HREF_REGEX.find(linkTag) ?: return@forEach
                    val href = hrefMatch.groupValues[1]
                        .replace("&amp;", "&")
                        .trim()
                        .takeIf { it.isNotBlank() } ?: return@forEach
                    if (href.startsWith("data:image/svg", ignoreCase = true)) return@forEach

                    var size = 0
                    SIZES_REGEX.find(linkTag)?.let { sizesMatch ->
                        ICON_SIZE_REGEX.find(sizesMatch.groupValues[1])?.let { sizeMatch ->
                            size = sizeMatch.groupValues[1].toIntOrNull() ?: 0
                        }
                    }
                    if (linkTag.contains("apple-touch-icon", ignoreCase = true) && size == 0) {
                        size = PREFERRED_ICON_SIZE
                    }
                    if (size == 0 || size >= MIN_ICON_SIZE) {
                        icons.add(IconInfo(href, size))
                    }
                }

                OG_IMAGE_REGEX.find(html)?.let { ogMatch ->
                    val ogImage = (ogMatch.groupValues[1].ifBlank { ogMatch.groupValues[2] })
                        .replace("&amp;", "&")
                        .trim()
                    if (ogImage.isNotBlank()) {
                        icons.add(IconInfo(ogImage, 64))
                    }
                }

                icons
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Failed parsing HTML icons: ${e.message}")
            emptyList()
        }
    }

    private fun downloadAndSaveIcon(context: Context, iconUrl: String): String? {
        return try {
            val request = Request.Builder()
                .url(iconUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "image/png,image/webp,image/jpeg,image/x-icon,image/*,*/*;q=0.8")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null

                val contentType = response.header("Content-Type").orEmpty()
                if (contentType.contains("svg", ignoreCase = true) ||
                    contentType.contains("text/html", ignoreCase = true)
                ) {
                    return null
                }

                val bytes = response.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null

                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                if (options.outWidth <= 0 || options.outHeight <= 0) return null
                if (options.outWidth < MIN_ICON_SIZE && options.outHeight < MIN_ICON_SIZE) return null

                val iconsDir = File(context.filesDir, "website_icons")
                iconsDir.mkdirs()

                val fileName = "favicon_${System.currentTimeMillis()}.png"
                val outputFile = File(iconsDir, fileName)

                val bitmap = BoundedBitmaps.decodeBoundedBitmapBytes(bytes, BoundedBitmaps.ICON_MAX_DIMENSION)
                    ?: return null
                val savedW = bitmap.width
                val savedH = bitmap.height

                FileOutputStream(outputFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bitmap.recycle()

                AppLogger.d(TAG, "Saved favicon: ${outputFile.absolutePath} (${savedW}x$savedH)")
                outputFile.absolutePath
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Download favicon failed: $iconUrl (${e.message})")
            null
        }
    }

    private fun extractHost(baseUrl: String): String? {
        return try {
            URI(baseUrl).host?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            baseUrl.substringAfter("://", baseUrl).substringBefore("/").substringBefore(":").takeIf { it.isNotBlank() }
        }
    }

    private fun normalizeUrl(url: String): String {
        var normalized = url.trim()
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "https://$normalized"
        }
        return upgradeRemoteHttpToHttps(normalized)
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
        } catch (_: Exception) {
            url.substringBefore("/", url).let {
                if (it.contains("://")) it.substringBefore("/", it) else url
            }
        }
    }

    private fun resolveIconUrl(baseUrl: String, href: String): String {
        val resolved = when {
            href.startsWith("http://") || href.startsWith("https://") -> href
            href.startsWith("//") -> "https:$href"
            href.startsWith("/") -> "$baseUrl$href"
            else -> "$baseUrl/$href"
        }
        return upgradeRemoteHttpToHttps(resolved)
    }

    private fun upgradeRemoteHttpToHttps(url: String): String {
        if (!url.startsWith("http://")) return url
        return try {
            val uri = URI(url)
            val host = uri.host ?: return url
            if (host == "localhost" || host == "127.0.0.1" || host == "0.0.0.0" ||
                host.startsWith("192.168.") || host.startsWith("10.") || host.endsWith(".local")
            ) {
                url
            } else {
                url.replaceFirst("http://", "https://")
            }
        } catch (_: Exception) {
            url
        }
    }
}
