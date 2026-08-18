package com.webtoapp.core.webview

import android.annotation.SuppressLint
import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.port.PortManager
import java.io.*
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 *  HTTP 
 * 
 *  HTML ，：
 * - 
 * -  MIME 
 * -  CDN （ HTTP  file://）
 */
@SuppressLint("StaticFieldLeak")
class LocalHttpServer(
    private val context: Context,
    private val port: Int = 0  // 0 
) {
    companion object {
        private const val TAG = "LocalHttpServer"
        
        @Volatile
        private var instance: LocalHttpServer? = null
        
        fun getInstance(context: Context): LocalHttpServer {
            return instance ?: synchronized(this) {
                instance ?: LocalHttpServer(context.applicationContext).also { instance = it }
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
    
    private var serverSocket: ServerSocket? = null
    // Bounded thread pool to prevent DoS via unlimited thread creation
    private val executor = ThreadPoolExecutor(
        2, 16, 60L, TimeUnit.SECONDS, LinkedBlockingQueue(64)
    )
    private val isRunning = AtomicBoolean(false)
    
    // Current
    private var rootDirectory: File? = null
    
    // Note
    var actualPort: Int = 0
        private set
    
    /**
     * 
     * @param rootDir 
     * @return  URL ( http://localhost:8080)
     */
    @Synchronized
    fun start(rootDir: File): String {
        if (isRunning.get() && rootDirectory == rootDir) {
            // Note
            return "http://localhost:$actualPort"
        }
        
        // Stop
        stop()
        
        rootDirectory = rootDir
        
        try {
            //  PortManager 
            val allocatedPort = if (port > 0) {
                PortManager.allocateForLocalHttp(rootDir.name, port)
            } else {
                PortManager.allocateForLocalHttp(rootDir.name)
            }
            
            // SECURITY: Bind to loopback only — prevent other devices on the same
            // network from accessing the local file server.
            serverSocket = ServerSocket(allocatedPort, 50, InetAddress.getLoopbackAddress())
            actualPort = serverSocket?.localPort ?: allocatedPort
            isRunning.set(true)
            
            AppLogger.i(TAG, " $actualPort, : ${rootDir.absolutePath}")
            
            // Start
            executor.execute {
                while (isRunning.get()) {
                    try {
                        val clientSocket = serverSocket?.accept() ?: break
                        executor.execute { handleClient(clientSocket) }
                    } catch (e: Exception) {
                        if (isRunning.get()) {
                            AppLogger.e(TAG, "Failed", e)
                        }
                    }
                }
            }
            
            return "http://localhost:$actualPort"
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
            throw e
        }
    }
    
    /**
     * 
     */
    @Synchronized
    fun stop() {
        if (!isRunning.get()) return
        
        isRunning.set(false)
        try {
            // Note
            if (actualPort > 0) {
                PortManager.release(actualPort)
            }
            serverSocket?.close()
            serverSocket = null
            actualPort = 0
            executor.shutdownNow()
            AppLogger.i(TAG, "")
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
        }
    }
    
    /**
     * 
     */
    private fun handleClient(socket: Socket) {
        try {
            socket.soTimeout = 30000  // 30
            
            val input = BufferedReader(InputStreamReader(socket.getInputStream()))
            val output = socket.getOutputStream()
            
            // Note
            val requestLine = input.readLine() ?: return
            AppLogger.d(TAG, ": $requestLine")
            
            // Parse
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            
            val method = parts[0]
            var path = parts[1]
            
            //  GET 
            if (method != "GET") {
                sendError(output, 405, "Method Not Allowed")
                return
            }
            
            // Note
            while (true) {
                val line = input.readLine()
                if (line.isNullOrEmpty()) break
            }
            
            //  URL
            path = URLDecoder.decode(path, "UTF-8")
            
            // Note
            val queryIndex = path.indexOf('?')
            if (queryIndex > 0) {
                path = path.substring(0, queryIndex)
            }
            
            // Default
            if (path == "/" || path.isEmpty()) {
                path = "/index.html"
            }
            
            // Find
            val file = File(rootDirectory, path.removePrefix("/"))
            
            // SECURITY: Validate resolved path is within rootDirectory using canonicalPath.
            // This prevents path traversal via "..", symlinks, URL-encoded sequences, etc.
            val rootCanonical = (rootDirectory ?: return).canonicalPath
            val fileCanonical = file.canonicalPath
            if (!fileCanonical.startsWith(rootCanonical + File.separator) && fileCanonical != rootCanonical) {
                AppLogger.w(TAG, "Path traversal blocked: $path -> $fileCanonical")
                sendError(output, 403, "Forbidden")
                return
            }
            
            if (!file.exists()) {
                // SPA fallback: when route has no file extension, return index.html.
                // This avoids blank screens on React/Vue history mode routes.
                val requestPath = path.removePrefix("/")
                val hasFileExtension = requestPath.substringAfterLast('/', requestPath).contains('.')
                if (!hasFileExtension) {
                    val indexFile = File(rootDirectory, "index.html")
                    if (indexFile.exists()) {
                        AppLogger.d(TAG, "SPA fallback to index.html for path: $path")
                        sendFile(output, indexFile)
                        return
                    }
                }

                AppLogger.w(TAG, ": ${file.absolutePath}")
                sendError(output, 404, "Not Found")
                return
            }
            
            if (file.isDirectory) {
                //  index.html
                val indexFile = File(file, "index.html")
                if (indexFile.exists()) {
                    sendFile(output, indexFile)
                } else {
                    sendError(output, 403, "Forbidden")
                }
            } else {
                sendFile(output, file)
            }
            
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed", e)
        } finally {
            try {
                socket.close()
            } catch (e: Exception) {
                // ignore
            }
        }
    }
    
    /**
     * Send
     */
    /**
     * Streaming file size threshold (1 MB). Files larger than this are streamed
     * instead of being read entirely into memory to avoid OOM on large media.
     */
    private val STREAM_THRESHOLD = 1 * 1024 * 1024L
    
    private fun sendFile(output: OutputStream, file: File) {
        val mimeType = getMimeType(file.name)
        val fileLength = file.length()
        
        val headers = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: $mimeType\r\n")
            append("Content-Length: $fileLength\r\n")
            // Only allow same-origin requests (server is localhost-only anyway)
            append("Access-Control-Allow-Origin: http://localhost:$actualPort\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        
        output.write(headers.toByteArray())
        
        // Stream large files to avoid OOM
        if (fileLength > STREAM_THRESHOLD) {
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    output.write(buffer, 0, bytesRead)
                }
            }
        } else {
            output.write(file.readBytes())
        }
        output.flush()
        
        AppLogger.d(TAG, "Send: ${file.name} ($fileLength bytes, $mimeType)")
    }
    
    /**
     * SendError
     */
    private fun sendError(output: OutputStream, code: Int, message: String) {
        val body = "<html><body><h1>$code $message</h1></body></html>"
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $code $message\r\n")
            append("Content-Type: text/html; charset=utf-8\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        
        output.write(headers.toByteArray())
        output.write(bodyBytes)
        output.flush()
    }
    
    /**
     *  MIME 
     */
    private fun getMimeType(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "html", "htm" -> "text/html; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "js", "mjs" -> "application/javascript; charset=utf-8"
            "json" -> "application/json; charset=utf-8"
            "xml" -> "application/xml; charset=utf-8"
            "txt" -> "text/plain; charset=utf-8"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "svg" -> "image/svg+xml"
            "ico" -> "image/x-icon"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            "otf" -> "font/otf"
            "eot" -> "application/vnd.ms-fontobject"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            else -> "application/octet-stream"
        }
    }
}


