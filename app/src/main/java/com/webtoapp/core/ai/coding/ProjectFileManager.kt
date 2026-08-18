package com.webtoapp.core.ai.coding

import android.content.Context
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.util.threadLocalCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * 
 * 
 * ，AI Create。
 * Version：CreateVersion（v1, v2, v3...），Version。
 */
class ProjectFileManager(private val context: Context) {
    
    companion object {
        private const val TAG = "ProjectFileManager"
        private const val PROJECTS_ROOT = "AiCoding/projects"
        
        // extractVersion / getBaseName Loop
        private val VERSION_EXTRACT_REGEX = Regex("""_v(\d+)\.""")
        private val VERSION_SUFFIX_REGEX = Regex("""_v\d+$""")
    }
    
    /**
     * Get project root directory
     */
    fun getProjectsRoot(): File {
        val dir = File(context.getExternalFilesDir(null), PROJECTS_ROOT)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
    
    /**
     * 
     */
    fun getSessionProjectDir(sessionId: String): File {
        val dir = File(getProjectsRoot(), sessionId)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
    
    /**
     * Create（Version）
     * 
     * @param sessionId ID
     * @param filename （ index.html）
     * @param content 
     * @param createNewVersion CreateVersion（ true）
     * @return Create
     */
    fun createFile(
        sessionId: String,
        filename: String,
        content: String,
        createNewVersion: Boolean = false
    ): ProjectFileInfo {
        val projectDir = getSessionProjectDir(sessionId)
        
        // Parse
        val baseName = filename.substringBeforeLast(".")
        val extension = filename.substringAfterLast(".", "")
        
        // CheckCreateVersion
        val existingFile = File(projectDir, filename)
        val actualFilename: String
        val version: Int
        
        if (existingFile.exists() && createNewVersion) {
            // Version
            version = findNextVersion(projectDir, baseName, extension)
            actualFilename = "${baseName}_v${version}.${extension}"
        } else if (existingFile.exists()) {
            // ，Version
            version = extractVersion(filename) ?: 1
            actualFilename = filename
        } else {
            // Note
            version = 1
            actualFilename = filename
        }
        
        // Note
        val file = File(projectDir, actualFilename)
        file.writeText(content)
        
        AppLogger.d(TAG, "Created file: ${file.absolutePath}, version: $version")
        
        return ProjectFileInfo(
            name = actualFilename,
            path = file.absolutePath,
            relativePath = actualFilename,
            size = content.length.toLong(),
            version = version,
            type = getFileType(extension),
            createdAt = System.currentTimeMillis(),
            modifiedAt = System.currentTimeMillis()
        )
    }
    
    /**
     * 
     */
    fun readFile(sessionId: String, filename: String): String? {
        val file = File(getSessionProjectDir(sessionId), filename)
        return if (file.exists()) file.readText() else null
    }
    
    /**
     * （CreateVersion）
     */
    fun modifyFile(
        sessionId: String,
        filename: String,
        content: String
    ): ProjectFileInfo {
        return createFile(sessionId, filename, content, createNewVersion = true)
    }
    
    /**
     * 
     */
    fun listFiles(sessionId: String): List<ProjectFileInfo> {
        val projectDir = getSessionProjectDir(sessionId)
        if (!projectDir.exists()) return emptyList()
        
        return projectDir.listFiles()
            ?.filter { it.isFile }
            ?.map { file ->
                val extension = file.extension
                ProjectFileInfo(
                    name = file.name,
                    path = file.absolutePath,
                    relativePath = file.name,
                    size = file.length(),
                    version = extractVersion(file.name) ?: 1,
                    type = getFileType(extension),
                    createdAt = file.lastModified(),
                    modifiedAt = file.lastModified()
                )
            }
            ?.sortedWith(compareBy({ getBaseName(it.name) }, { -it.version }))
            ?: emptyList()
    }
    
    /**
     * Version
     */
    fun getFileVersions(sessionId: String, baseName: String): List<ProjectFileInfo> {
        return listFiles(sessionId).filter { 
            getBaseName(it.name) == baseName 
        }.sortedByDescending { it.version }
    }
    
    /**
     * Version
     */
    fun getLatestVersion(sessionId: String, baseName: String): ProjectFileInfo? {
        return getFileVersions(sessionId, baseName).firstOrNull()
    }
    
    /**
     * Delete
     */
    fun deleteFile(sessionId: String, filename: String): Boolean {
        val file = File(getSessionProjectDir(sessionId), filename)
        return if (file.exists()) {
            file.delete()
        } else {
            false
        }
    }
    
    /**
     * Delete
     */
    fun deleteProject(sessionId: String): Boolean {
        val projectDir = getSessionProjectDir(sessionId)
        return if (projectDir.exists()) {
            projectDir.deleteRecursively()
        } else {
            false
        }
    }
    
    /**
     * Copy
     */
    fun exportProject(sessionId: String, targetDir: File, includeAllVersions: Boolean = false): Boolean {
        val projectDir = getSessionProjectDir(sessionId)
        if (!projectDir.exists()) return false
        
        if (!targetDir.exists()) targetDir.mkdirs()
        
        val files = if (includeAllVersions) {
            projectDir.listFiles()?.toList() ?: emptyList()
        } else {
            // ExportVersion
            getLatestVersionFiles(sessionId)
        }
        
        files.forEach { file ->
            if (file.isFile) {
                file.copyTo(File(targetDir, file.name), overwrite = true)
            }
        }
        
        return true
    }
    
    /**
     * Version
     */
    private fun getLatestVersionFiles(sessionId: String): List<File> {
        val projectDir = getSessionProjectDir(sessionId)
        val allFiles = projectDir.listFiles()?.filter { it.isFile } ?: return emptyList()
        
        // ，Version
        return allFiles
            .groupBy { getBaseName(it.name) }
            .map { (_, files) ->
                files.maxBy { extractVersion(it.name) ?: 1 }
            }
    }
    
    /**
     * Version
     */
    private fun findNextVersion(projectDir: File, baseName: String, extension: String): Int {
        val existingVersions = projectDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith(baseName) && it.extension == extension }
            ?.mapNotNull { extractVersion(it.name) }
            ?: emptyList()
        
        return (existingVersions.maxOrNull() ?: 0) + 1
    }
    
    /**
     * Version
     * ：index_v2.html -> 2, index.html -> null
     */
    private fun extractVersion(filename: String): Int? {
        return VERSION_EXTRACT_REGEX.find(filename)?.groupValues?.get(1)?.toIntOrNull()
    }
    
    /**
     * （Version）
     */
    private fun getBaseName(filename: String): String {
        val withoutExt = filename.substringBeforeLast(".")
        return withoutExt.replace(VERSION_SUFFIX_REGEX, "")
    }
    
    /**
     * 
     */
    private fun getFileType(extension: String): ProjectFileType {
        return when (extension.lowercase()) {
            "html", "htm" -> ProjectFileType.HTML
            "css" -> ProjectFileType.CSS
            "js", "jsx", "ts", "tsx", "mjs", "cjs" -> ProjectFileType.JS
            "json" -> ProjectFileType.JSON
            "svg" -> ProjectFileType.SVG
            "png", "jpg", "jpeg", "gif", "webp", "ico" -> ProjectFileType.IMAGE
            else -> ProjectFileType.OTHER
        }
    }
}

// ProjectFileInfo.getBaseName() 
private val PROJECT_FILE_VERSION_SUFFIX_REGEX = Regex("""_v\d+$""")

/**
 * 
 */
private val FILE_INFO_DATE_FORMAT = threadLocalCompat {
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
}

data class ProjectFileInfo(
    val name: String,           // File（ index_v2.html）
    val path: String,           // 
    val relativePath: String,   // 
    val size: Long,             // File（）
    val version: Int,           // Version
    val type: ProjectFileType,  // File
    val createdAt: Long,        // Create
    val modifiedAt: Long        // 
) {
    /**
     * （Version）
     */
    fun getBaseName(): String {
        val withoutExt = name.substringBeforeLast(".")
        return withoutExt.replace(PROJECT_FILE_VERSION_SUFFIX_REGEX, "")
    }
    
    /**
     * 
     */
    fun getExtension(): String = name.substringAfterLast(".", "")
    
    /**
     * Version（）
     */
    var isLatest: Boolean = false
    
    /**
     * 
     */
    fun formatSize(): String {
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "${size / 1024} KB"
            else -> "${size / (1024 * 1024)} MB"
        }
    }
    
    /**
     * 
     */
    fun formatTime(): String {
        return FILE_INFO_DATE_FORMAT.get()!!.format(Date(modifiedAt))
    }
}


