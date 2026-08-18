package com.webtoapp.core.isolation

import java.util.UUID

/**
 * App/
 * 
 * ，：
 * - 
 * -  HTTP Headers
 * -  IP Disguise
 * - 
 */
data class IsolationConfig(
    val enabled: Boolean = false,
    
    // Note
    val fingerprintConfig: FingerprintConfig = FingerprintConfig(),
    
    // Header 
    val headerConfig: HeaderConfig = HeaderConfig(),
    
    // IP Disguise
    val ipSpoofConfig: IpSpoofConfig = IpSpoofConfig(),
    
    // Storage
    val storageIsolation: Boolean = true,
    
    // WebRTC 
    val blockWebRTC: Boolean = true,
    
    // Canvas 
    val protectCanvas: Boolean = true,
    
    // AudioContext 
    val protectAudio: Boolean = true,
    
    // WebGL 
    val protectWebGL: Boolean = true,
    
    // Note
    val protectFonts: Boolean = true,
    
    // Disguise
    val spoofTimezone: Boolean = false,
    val customTimezone: String? = null,
    
    // Disguise
    val spoofLanguage: Boolean = false,
    val customLanguage: String? = null,
    
    // Disguise
    val spoofScreen: Boolean = false,
    val customScreenWidth: Int? = null,
    val customScreenHeight: Int? = null
) {
    companion object {
        private val gson = com.webtoapp.util.GsonProvider.gson
        val DISABLED = IsolationConfig(enabled = false)
        
        /**  -  */
        val BASIC = IsolationConfig(
            enabled = true,
            storageIsolation = true,
            blockWebRTC = true,
            protectCanvas = true,
            protectAudio = false,
            protectWebGL = false,
            protectFonts = false
        )
        
        /**  -  */
        val STANDARD = IsolationConfig(
            enabled = true,
            fingerprintConfig = FingerprintConfig(randomize = true),
            headerConfig = HeaderConfig(enabled = true),
            storageIsolation = true,
            blockWebRTC = true,
            protectCanvas = true,
            protectAudio = true,
            protectWebGL = true,
            protectFonts = false
        )
        
        /**  -  */
        val MAXIMUM = IsolationConfig(
            enabled = true,
            fingerprintConfig = FingerprintConfig(randomize = true, regenerateOnLaunch = true),
            headerConfig = HeaderConfig(enabled = true, randomizeOnRequest = true),
            ipSpoofConfig = IpSpoofConfig(enabled = true),
            storageIsolation = true,
            blockWebRTC = true,
            protectCanvas = true,
            protectAudio = true,
            protectWebGL = true,
            protectFonts = true,
            spoofTimezone = true,
            spoofLanguage = true,
            spoofScreen = true
        )
        
        fun fromJson(json: String): IsolationConfig? {
            return try {
                gson.fromJson(json, IsolationConfig::class.java)
            } catch (e: Exception) {
                null
            }
        }
    }
    
    fun toJson(): String = gson.toJson(this)
}

/**
 * 
 */
data class FingerprintConfig(
    val randomize: Boolean = true,
    val regenerateOnLaunch: Boolean = false,
    
    // Custom User-Agent
    val customUserAgent: String? = null,
    val randomUserAgent: Boolean = true,
    
    // Note
    val platform: String? = null,
    val vendor: String? = null,
    
    // Note
    val hardwareConcurrency: Int? = null,
    val deviceMemory: Int? = null,
    
    // ID（）
    val fingerprintId: String = UUID.randomUUID().toString()
)

/**
 * HTTP Header 
 */
data class HeaderConfig(
    val enabled: Boolean = false,
    val randomizeOnRequest: Boolean = false,
    
    // Custom Headers
    val customHeaders: Map<String, String> = emptyMap(),
    
    // Accept-Language
    val acceptLanguage: String? = null,
    
    // Accept-Encoding
    val acceptEncoding: String? = null,
    
    // DNT (Do Not Track)
    val dnt: Boolean = true,
    
    // Sec-CH-UA (Client Hints)
    val spoofClientHints: Boolean = true,
    
    // Referer 
    val refererPolicy: RefererPolicy = RefererPolicy.STRICT_ORIGIN
)

/**
 * Referer 
 */
enum class RefererPolicy(val value: String, val displayName: String) {
    NO_REFERRER("no-referrer", "Send"),
    ORIGIN("origin", ""),
    STRICT_ORIGIN("strict-origin", ""),
    SAME_ORIGIN("same-origin", ""),
    STRICT_ORIGIN_WHEN_CROSS_ORIGIN("strict-origin-when-cross-origin", "")
}

/**
 * IP Disguise
 */
data class IpSpoofConfig(
    val enabled: Boolean = false,
    
    // Disguise
    val spoofMethod: IpSpoofMethod = IpSpoofMethod.HEADER,
    
    // Custom IP（ Header Disguise）
    val customIp: String? = null,
    
    // IP 
    val randomIpRange: IpRange = IpRange.USA,
    
    // Search（）
    val searchKeyword: String? = null,
    
    // X-Forwarded-For Header
    val xForwardedFor: Boolean = true,
    
    // X-Real-IP Header
    val xRealIp: Boolean = true,
    
    // Client-IP Header
    val clientIp: Boolean = true
)

/**
 * IP Disguise
 */
enum class IpSpoofMethod(val displayName: String) {
    HEADER("Header "),
    // PROXY("")  // Note
}

/**
 * IP 
 */
enum class IpRange(val displayName: String) {
    USA(""),
    SEARCH(""),
    GLOBAL("")
}
