package com.webtoapp.core.frontend

/**
 * 
 */
enum class FrontendFramework {
    VUE,        // Vue.js 
    REACT,      // React 
    NEXT,       // Next.js 
    NUXT,       // Nuxt.js 
    ANGULAR,    // Angular 
    SVELTE,     // Svelte 
    VITE,       // Vite （）
    UNKNOWN     // Unknown
}

/**
 * 
 */
enum class DatabaseType {
    SQLITE,     // SQLite
    MYSQL,      // MySQL
    POSTGRESQL, // PostgreSQL
    MONGODB,    // MongoDB
    REDIS,      // Redis
    NONE        // None
}

/**
 * 
 */
data class ProjectDetectionResult(
    val framework: FrontendFramework,
    val frameworkVersion: String?,
    val packageManager: PackageManager,
    val hasTypeScript: Boolean,
    val databases: List<DatabaseType>,
    val dependencies: List<DependencyInfo>,
    val devDependencies: List<DependencyInfo>,
    val scripts: Map<String, String>,
    val buildCommand: String?,
    val devCommand: String?,
    val outputDir: String,
    val issues: List<ProjectIssue>,
    val suggestions: List<String>,
    val runtimeRequirement: ProjectRuntimeRequirement = ProjectRuntimeRequirement()
)


/**
 * 
 */
data class DependencyInfo(
    val name: String,
    val version: String,
    val isDevDependency: Boolean = false,
    val category: DependencyCategory = DependencyCategory.OTHER
)

/**
 * 
 */
enum class DependencyCategory {
    FRAMEWORK,      // 
    UI_LIBRARY,     // UI 
    STATE_MANAGEMENT, // 
    ROUTER,         // 
    HTTP_CLIENT,    // HTTP 
    DATABASE,       // Database
    BUILD_TOOL,     // Build
    TESTING,        // 
    OTHER           // 
}

/**
 * 
 */
enum class PackageManager {
    NPM,
    YARN,
    PNPM,
    BUN
}

/**
 * 
 */
data class ProjectIssue(
    val severity: IssueSeverity,
    val type: IssueType,
    val message: String,
    val suggestion: String? = null
)

enum class IssueSeverity {
    ERROR,
    WARNING,
    INFO
}

enum class IssueType {
    MISSING_DEPENDENCY,
    INCOMPATIBLE_VERSION,
    MISSING_CONFIG,
    UNSUPPORTED_FEATURE,
    DATABASE_CONFIG,
    BUILD_ERROR,
    NO_DIST_FOLDER
}

/**
 * 
 */
enum class BackendFramework {
    EXPRESS,        // Express.js
    FASTIFY,        // Fastify
    KOA,            // Koa.js
    NESTJS,         // Nest.js
    HAPI,           // Hapi.js
    NONE            // None
}

/**
 * 
 */
data class FrontendProjectConfig(
    val projectPath: String,
    val framework: FrontendFramework,
    val outputDir: String,
    val hasDistFolder: Boolean = false
)

/**
 * 
 */
data class ProjectRuntimeRequirement(
    val needsNodeRuntime: Boolean = false,       //  Node.js 
    val backendFramework: BackendFramework = BackendFramework.NONE,  // 
    val backendEntryFile: String? = null,         // 
    val isSSR: Boolean = false,                  //  SSR 
    val canStaticExport: Boolean = false,         // Export
    val envVars: Map<String, String> = emptyMap(), // 
    val envVarHints: Map<String, String> = emptyMap() // Notice（key=, value=）
)

/**
 * Build
 */
sealed class BuildState {
    object Idle : BuildState()
    object Scanning : BuildState()
    data class Importing(val progress: Float, val message: String) : BuildState()
    data class Success(val outputPath: String, val fileCount: Int) : BuildState()
    data class Error(val message: String) : BuildState()
    
    // Build
    object CheckingEnvironment : BuildState()
    object InitializingEnvironment : BuildState()
    data class DownloadingEnvironment(val component: String, val progress: Float) : BuildState()
    data class CopyingProject(val progress: Float) : BuildState()
    data class InstallingDependencies(val progress: Float, val currentPackage: String) : BuildState()
    data class BuildingProject(val progress: Float, val stage: String) : BuildState()
    object ProcessingOutput : BuildState()
}

/**
 * Build
 */
enum class BuildMode {
    IMPORT_DIST,    // ImportBuild dist 
    FULL_BUILD      // Build（ Linux ）
}

/**
 * Build
 */
data class BuildLogEntry(
    val timestamp: Long,
    val level: LogLevel,
    val message: String
)

enum class LogLevel {
    DEBUG,
    INFO,
    WARNING,
    ERROR
}
