package com.webtoapp.core.disguise

import com.google.gson.annotations.SerializedName

/**
 * App disguise feature configuration.
 *
 * Core mechanism: Uses AndroidManifest activity-alias to create additional
 * launcher icons. This is a native Android feature. Max 10 icons enforced
 * to comply with Google Play Store policies.
 */
data class DisguiseConfig(
    @SerializedName("enabled")
    val enabled: Boolean = false,

    // Multiple launcher icons (via activity-alias, takes effect at build time)
    @SerializedName("multiLauncherIcons")
    val multiLauncherIcons: Int = 1,    // 1 = main icon only, max MAX_ICONS

    @SerializedName("iconStormMode")
    val iconStormMode: IconStormMode = IconStormMode.NORMAL,

    @SerializedName("randomizeNames")
    val randomizeNames: Boolean = false,

    @SerializedName("customNamePrefix")
    val customNamePrefix: String = ""
) {
    /**
     * Number of activity-aliases to add (always capped at MAX_ICONS).
     */
    fun getAliasCount(): Int {
        if (!enabled || multiLauncherIcons <= 1) return 0
        return multiLauncherIcons.coerceAtMost(MAX_ICONS) - 1
    }

    fun getEffectiveIconCount(): Int = multiLauncherIcons.coerceIn(1, MAX_ICONS)

    /**
     * Icon Storm modes - simplified for Play Store compliance.
     */
    enum class IconStormMode(val displayName: String, val suggestedCount: Int) {
        NORMAL("Normal", 2),
        SUBTLE("Subtle", 3),
        FLOOD("Balanced", 5),
        STORM("Max", 10),
        CUSTOM("Custom", 0)
    }

    companion object {
        /** Maximum allowed launcher icons — enforced for Play Store compliance */
        const val MAX_ICONS = 10

        val DISABLED = DisguiseConfig(enabled = false)

        val MULTI_ICON_2 = DisguiseConfig(enabled = true, multiLauncherIcons = 2)
        val MULTI_ICON_3 = DisguiseConfig(enabled = true, multiLauncherIcons = 3)
        val MULTI_ICON_5 = DisguiseConfig(enabled = true, multiLauncherIcons = 5)

        /**
         * Custom count preset — capped at MAX_ICONS for policy compliance.
         */
        fun custom(
            count: Int,
            randomNames: Boolean = false,
            prefix: String = ""
        ) = DisguiseConfig(
            enabled = true,
            multiLauncherIcons = count.coerceIn(2, MAX_ICONS),
            randomizeNames = randomNames,
            customNamePrefix = prefix
        )

        /**
         * Assess the impact level of the icon count.
         */
        fun assessImpactLevel(count: Int): Int = when {
            count <= 1 -> 0
            count <= 3 -> 1
            count <= 5 -> 2
            count <= 8 -> 3
            else -> 4
        }

        /**
         * Estimate the manifest overhead in bytes.
         */
        fun estimateManifestOverhead(count: Int): Int {
            if (count <= 1) return 0
            // Each activity-alias adds roughly 500-800 bytes to the compiled manifest
            return (count - 1) * 650
        }
    }
}

/**
 * Browser disguise configuration.
 *
 * Makes WebView less detectable — intended for use with websites
 * the app builder owns.
 *
 * ⚠️ Note: Only use with websites you own or have permission to configure.
 */
data class BrowserDisguiseConfig(
    @SerializedName("enabled")
    val enabled: Boolean = false,

    @SerializedName("preset")
    val preset: BrowserDisguisePreset = BrowserDisguisePreset.STEALTH,

    // Level 1: Basic anti-detection
    @SerializedName("removeXRequestedWith")
    val removeXRequestedWith: Boolean = true,
    @SerializedName("sanitizeUserAgent")
    val sanitizeUserAgent: Boolean = true,
    @SerializedName("hideWebdriver")
    val hideWebdriver: Boolean = true,
    @SerializedName("emulateWindowChrome")
    val emulateWindowChrome: Boolean = true,
    @SerializedName("fakePlugins")
    val fakePlugins: Boolean = true,
    @SerializedName("fakeVendor")
    val fakeVendor: Boolean = true,

    // Level 2: Fingerprint vector spoofing
    @SerializedName("canvasNoise")
    val canvasNoise: Boolean = false,
    @SerializedName("canvasNoiseIntensity")
    val canvasNoiseIntensity: Float = 0.001f,
    @SerializedName("webglSpoof")
    val webglSpoof: Boolean = false,
    @SerializedName("webglRenderer")
    val webglRenderer: WebGLRenderer = WebGLRenderer.INTEGRATED_INTEL,
    @SerializedName("audioNoise")
    val audioNoise: Boolean = false,
    @SerializedName("screenSpoof")
    val screenSpoof: Boolean = false,
    @SerializedName("screenProfile")
    val screenProfile: ScreenProfile = ScreenProfile.FHD_1080P,
    @SerializedName("clientRectsNoise")
    val clientRectsNoise: Boolean = false,

    // Level 3: Environment spoofing
    @SerializedName("timezoneSpoof")
    val timezoneSpoof: Boolean = false,
    @SerializedName("targetTimezone")
    val targetTimezone: String = "America/New_York",
    @SerializedName("languageSpoof")
    val languageSpoof: Boolean = false,
    @SerializedName("targetLanguages")
    val targetLanguages: List<String> = listOf("en-US", "en"),
    @SerializedName("platformSpoof")
    val platformSpoof: Boolean = false,
    @SerializedName("targetPlatform")
    val targetPlatform: String = "Win32",
    @SerializedName("hardwareConcurrencySpoof")
    val hardwareConcurrencySpoof: Boolean = false,
    @SerializedName("targetConcurrency")
    val targetConcurrency: Int = 8,
    @SerializedName("deviceMemorySpoof")
    val deviceMemorySpoof: Boolean = false,
    @SerializedName("targetMemoryGB")
    val targetMemoryGB: Int = 8,

    // Level 4: Deep spoofing
    @SerializedName("mediaDevicesSpoof")
    val mediaDevicesSpoof: Boolean = false,
    @SerializedName("webrtcIpShield")
    val webrtcIpShield: Boolean = false,
    @SerializedName("fontEnumerationBlock")
    val fontEnumerationBlock: Boolean = false,
    @SerializedName("batteryShield")
    val batteryShield: Boolean = false,
    @SerializedName("connectionSpoof")
    val connectionSpoof: Boolean = false,
    @SerializedName("permissionsSpoof")
    val permissionsSpoof: Boolean = false,
    @SerializedName("performanceTimingNoise")
    val performanceTimingNoise: Boolean = false,
    @SerializedName("storageEstimateSpoof")
    val storageEstimateSpoof: Boolean = false,
    @SerializedName("notificationSpoof")
    val notificationSpoof: Boolean = false,
    @SerializedName("cssMediaSpoof")
    val cssMediaSpoof: Boolean = false,

    // Level 5: Prototype chain protection
    @SerializedName("nativeToStringProtection")
    val nativeToStringProtection: Boolean = false,
    @SerializedName("iframeDisguisePropagation")
    val iframeDisguisePropagation: Boolean = false,
    @SerializedName("errorStackCleaning")
    val errorStackCleaning: Boolean = true
) {
    fun getDisguiseLevel(): String = calculateCoverage(this).let { getDisguiseLevel(it) }

    companion object {
        val DISABLED = BrowserDisguiseConfig(enabled = false)

        fun calculateCoverage(config: BrowserDisguiseConfig): Float {
            if (!config.enabled) return 0f
            // Based on 22 vectors tracked in UI
            var count = 0
            if (config.removeXRequestedWith) count++
            if (config.sanitizeUserAgent) count++
            if (config.hideWebdriver) count++
            if (config.emulateWindowChrome) count++
            if (config.fakePlugins) count++
            if (config.fakeVendor) count++
            if (config.canvasNoise) count++
            if (config.webglSpoof) count++
            if (config.audioNoise) count++
            if (config.screenSpoof) count++
            if (config.clientRectsNoise) count++
            if (config.timezoneSpoof) count++
            if (config.languageSpoof) count++
            if (config.platformSpoof) count++
            if (config.hardwareConcurrencySpoof) count++
            if (config.deviceMemorySpoof) count++
            if (config.mediaDevicesSpoof) count++
            if (config.webrtcIpShield) count++
            if (config.fontEnumerationBlock) count++
            if (config.batteryShield) count++
            if (config.nativeToStringProtection) count++
            if (config.iframeDisguisePropagation) count++
            return count.toFloat() / 22f
        }

        fun getDisguiseLevel(coverage: Float): String = when {
            coverage <= 0f -> "NONE"
            coverage < 0.3f -> "BASIC"
            coverage < 0.5f -> "STEALTH"
            coverage < 0.75f -> "GHOST"
            coverage < 0.95f -> "PHANTOM"
            else -> "ULTRA"
        }

        fun fromPreset(preset: BrowserDisguisePreset): BrowserDisguiseConfig = when (preset) {
            BrowserDisguisePreset.OFF -> DISABLED

            BrowserDisguisePreset.STEALTH -> BrowserDisguiseConfig(
                enabled = true, preset = preset,
                removeXRequestedWith = true, sanitizeUserAgent = true,
                hideWebdriver = true, emulateWindowChrome = true,
                fakePlugins = true, fakeVendor = true, errorStackCleaning = true
            )

            BrowserDisguisePreset.GHOST -> BrowserDisguiseConfig(
                enabled = true, preset = preset,
                removeXRequestedWith = true, sanitizeUserAgent = true,
                hideWebdriver = true, emulateWindowChrome = true,
                fakePlugins = true, fakeVendor = true,
                canvasNoise = true, webglSpoof = true, audioNoise = true,
                screenSpoof = true, clientRectsNoise = true,
                errorStackCleaning = true, nativeToStringProtection = true
            )

            BrowserDisguisePreset.PHANTOM -> BrowserDisguiseConfig(
                enabled = true, preset = preset,
                removeXRequestedWith = true, sanitizeUserAgent = true,
                hideWebdriver = true, emulateWindowChrome = true,
                fakePlugins = true, fakeVendor = true,
                canvasNoise = true, webglSpoof = true, audioNoise = true,
                screenSpoof = true, clientRectsNoise = true,
                timezoneSpoof = true, languageSpoof = true,
                platformSpoof = true, hardwareConcurrencySpoof = true, deviceMemorySpoof = true,
                mediaDevicesSpoof = true, webrtcIpShield = true,
                fontEnumerationBlock = true, batteryShield = true,
                nativeToStringProtection = true, iframeDisguisePropagation = true,
                errorStackCleaning = true, connectionSpoof = true,
                permissionsSpoof = true, performanceTimingNoise = true,
                storageEstimateSpoof = true, notificationSpoof = true, cssMediaSpoof = true
            )

            BrowserDisguisePreset.CUSTOM -> BrowserDisguiseConfig(enabled = true, preset = preset)
        }
    }
}

enum class BrowserDisguisePreset(val displayName: String, val description: String, val level: Int) {
    OFF("Off", "No browser disguise", 0),
    STEALTH("🥷 Stealth", "Remove WebView traces, basic anti-detection", 1),
    GHOST("👻 Ghost", "Canvas/WebGL/Audio fingerprint spoofing", 2),
    PHANTOM("🔮 Phantom", "Full environment spoofing: timezone, language, hardware", 3),
    CUSTOM("⚙️ Custom", "Manual fine-grained control", 4)
}

enum class WebGLRenderer(val displayName: String, val renderer: String, val vendor: String) {
    INTEGRATED_INTEL(
        "Intel HD (Most Common)",
        "ANGLE (Intel, Intel(R) UHD Graphics 630 Direct3D11 vs_5_0 ps_5_0, D3D11)",
        "Google Inc. (Intel)"
    ),
    INTEGRATED_INTEL_IRIS(
        "Intel Iris Xe",
        "ANGLE (Intel, Intel(R) Iris(R) Xe Graphics Direct3D11 vs_5_0 ps_5_0, D3D11)",
        "Google Inc. (Intel)"
    ),
    DISCRETE_NVIDIA(
        "NVIDIA GeForce RTX",
        "ANGLE (NVIDIA, NVIDIA GeForce RTX 3060 Direct3D11 vs_5_0 ps_5_0, D3D11)",
        "Google Inc. (NVIDIA)"
    ),
    DISCRETE_AMD(
        "AMD Radeon RX",
        "ANGLE (AMD, AMD Radeon RX 6600 XT Direct3D11 vs_5_0 ps_5_0, D3D11)",
        "Google Inc. (AMD)"
    ),
    QUALCOMM_ADRENO("Qualcomm Adreno (Mobile)", "Adreno (TM) 730", "Qualcomm")
}

enum class ScreenProfile(
    val displayName: String, val width: Int, val height: Int,
    val colorDepth: Int, val pixelRatio: Double
) {
    HD_720P("720p HD", 1366, 768, 24, 1.0),
    FHD_1080P("1080p Full HD", 1920, 1080, 24, 1.0),
    QHD_1440P("1440p QHD", 2560, 1440, 24, 1.0),
    PIXEL_8("Pixel 8", 1080, 2400, 24, 2.625)
}
