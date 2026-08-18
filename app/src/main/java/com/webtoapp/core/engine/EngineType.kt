package com.webtoapp.core.engine

/**
 * Note.
 */
enum class EngineType(
    val displayName: String,
    val description: String,
    /** MB. */
    val estimatedSizeMb: Int,
    /** download. */
    val requiresDownload: Boolean
) {
    /** default system. */
    SYSTEM_WEBVIEW(
        displayName = "System WebView",
        description = " Android WebView ",
        estimatedSizeMb = 0,
        requiresDownload = false
    ),

    /** Mozilla GeckoView Firefox. */
    GECKOVIEW(
        displayName = "GeckoView (Firefox)",
        description = " Firefox ，Ad",
        estimatedSizeMb = 55,
        requiresDownload = true
    );

    companion object {
        fun fromString(value: String): EngineType {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: SYSTEM_WEBVIEW
        }
    }
}
