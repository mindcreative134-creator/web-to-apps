package com.webtoapp.core.pwa

/**
 * PWA Web App Manifest 
 * : https://developer.mozilla.org/en-US/docs/Web/Manifest
 */
data class PwaManifest(
    val name: String? = null,
    val shortName: String? = null,
    val startUrl: String? = null,
    val scope: String? = null,
    val display: String? = null,           // standalone, fullscreen, minimal-ui, browser
    val themeColor: String? = null,        // #RRGGBB
    val backgroundColor: String? = null,
    val icons: List<PwaIcon> = emptyList(),
    val orientation: String? = null,       // portrait, landscape, any
    val description: String? = null,
    val lang: String? = null,
    val dir: String? = null                // ltr, rtl, auto
)

/**
 * PWA Icon
 */
data class PwaIcon(
    val src: String,
    val sizes: String? = null,     // "192x192", "512x512"
    val type: String? = null,      // "image/png"
    val purpose: String? = null    // "any", "maskable", "monochrome"
) {
    /**
     * 
     *  "192x192" → 192, "48x48 96x96" → 96
     */
    val maxSizePixels: Int
        get() {
            if (sizes.isNullOrBlank() || sizes == "any") return Int.MAX_VALUE
            return sizes.split(" ")
                .mapNotNull { sizeStr ->
                    sizeStr.split("x", "X").firstOrNull()?.toIntOrNull()
                }
                .maxOrNull() ?: 0
        }
}

/**
 * PWA 
 */
data class PwaAnalysisResult(
    /**  PWA （ manifest.json  meta ） */
    val isPwa: Boolean = false,
    /**  App  */
    val suggestedName: String? = null,
    /** Icon URL（ URL） */
    val suggestedIconUrl: String? = null,
    /** Theme Color (HEX,  #FF5722) */
    val suggestedThemeColor: String? = null,
    /**  (HEX) */
    val suggestedBackgroundColor: String? = null,
    /**  */
    val suggestedDisplay: String? = null,
    /**  */
    val suggestedOrientation: String? = null,
    /** PWA  start_url */
    val startUrl: String? = null,
    /** PWA  scope（ Deep Link ） */
    val scope: String? = null,
    /**  manifest  */
    val manifest: PwaManifest? = null,
    /**  */
    val source: PwaDataSource = PwaDataSource.NONE,
    /** Error（） */
    val errorMessage: String? = null
)

/**
 * PWA 
 */
enum class PwaDataSource {
    MANIFEST,   //  manifest.json
    META_TAGS,  //  HTML meta 
    NONE        // None PWA 
}

/**
 * PWA （UI ）
 */
sealed class PwaAnalysisState {
    data object Idle : PwaAnalysisState()
    data object Analyzing : PwaAnalysisState()
    data class Success(val result: PwaAnalysisResult) : PwaAnalysisState()
    data class Error(val message: String) : PwaAnalysisState()
}
