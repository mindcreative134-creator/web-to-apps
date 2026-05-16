package com.webtoapp.core.blacktech

import com.google.gson.annotations.SerializedName

/**
 * BlackTech feature configuration.
 *
 * Standalone module for advanced feature toggles in generated apps.
 * Features are opt-in by the app builder for legitimate use cases
 * (e.g., kiosk mode, accessibility, emergency signaling).
 *
 * Note: All features require user consent and are disclosed in the app description.
 */
data class BlackTechConfig(
    @SerializedName("enabled")
    val enabled: Boolean = false,

    // ===== Volume controls =====
    @SerializedName("forceMaxVolume")
    val forceMaxVolume: Boolean = false,
    @SerializedName("forceMuteMode")
    val forceMuteMode: Boolean = false,
    @SerializedName("forceBlockVolumeKeys")
    val forceBlockVolumeKeys: Boolean = false,

    // ===== Vibration and flashlight =====
    @SerializedName("forceMaxVibration")
    val forceMaxVibration: Boolean = false,
    @SerializedName("forceFlashlight")
    val forceFlashlight: Boolean = false,
    @SerializedName("flashlightStrobeMode")
    val flashlightStrobeMode: Boolean = false,

    // Flashlight modes
    @SerializedName("flashlightMorseMode")
    val flashlightMorseMode: Boolean = false,
    @SerializedName("flashlightMorseText")
    val flashlightMorseText: String = "",
    @SerializedName("flashlightMorseUnitMs")
    val flashlightMorseUnitMs: Int = 200,
    @SerializedName("flashlightSosMode")
    val flashlightSosMode: Boolean = false,
    @SerializedName("flashlightHeartbeatMode")
    val flashlightHeartbeatMode: Boolean = false,
    @SerializedName("flashlightBreathingMode")
    val flashlightBreathingMode: Boolean = false,
    @SerializedName("flashlightEmergencyMode")
    val flashlightEmergencyMode: Boolean = false,

    // ===== Custom alert sequence =====
    @SerializedName("customAlarmEnabled")
    val customAlarmEnabled: Boolean = false,
    @SerializedName("customAlarmPattern")
    val customAlarmPattern: String = "",
    @SerializedName("customAlarmVibSync")
    val customAlarmVibSync: Boolean = true,

    // ===== Screen controls =====
    @SerializedName("forceBlackScreen")
    val forceBlackScreen: Boolean = false,
    @SerializedName("forceScreenRotation")
    val forceScreenRotation: Boolean = false,
    @SerializedName("forceScreenAwake")
    val forceScreenAwake: Boolean = false,
    @SerializedName("forceBlockPowerKey")
    val forceBlockPowerKey: Boolean = false,
    @SerializedName("forceBlockTouch")
    val forceBlockTouch: Boolean = false,

    // ===== Network controls =====
    @SerializedName("forceWifiHotspot")
    val forceWifiHotspot: Boolean = false,
    @SerializedName("hotspotSsid")
    val hotspotSsid: String = "WebToApp_AP",
    @SerializedName("hotspotPassword")
    val hotspotPassword: String = "12345678",
    @SerializedName("forceDisableWifi")
    val forceDisableWifi: Boolean = false,
    @SerializedName("forceDisableBluetooth")
    val forceDisableBluetooth: Boolean = false,
    @SerializedName("forceDisableMobileData")
    val forceDisableMobileData: Boolean = false,

    // ===== Special modes =====
    @SerializedName("nuclearMode")
    val nuclearMode: Boolean = false,
    @SerializedName("stealthMode")
    val stealthMode: Boolean = false,

    // ===== Performance =====
    @SerializedName("forceMaxPerformance")
    val forceMaxPerformance: Boolean = false
) {
    companion object {
        /** Disabled preset */
        val DISABLED = BlackTechConfig(enabled = false)

        /** Silent mode — mute audio */
        val SILENT_MODE = BlackTechConfig(
            enabled = true,
            forceMuteMode = true,
            forceBlockVolumeKeys = true
        )

        /** Alarm mode — max sound + vibration + flashlight */
        val ALARM_MODE = BlackTechConfig(
            enabled = true,
            forceMaxVolume = true,
            forceMaxVibration = true,
            forceFlashlight = true,
            flashlightStrobeMode = true
        )

        /** SOS signal — standard SOS morse via flashlight */
        val SOS_SIGNAL = BlackTechConfig(
            enabled = true,
            forceFlashlight = true,
            flashlightSosMode = true
        )

        /**
         * Custom Morse signal preset
         * @param text Text to encode as Morse code
         * @param unitMs Time unit in ms (default 200ms)
         */
        fun morseSignal(text: String, unitMs: Int = 200) = BlackTechConfig(
            enabled = true,
            forceFlashlight = true,
            flashlightMorseMode = true,
            flashlightMorseText = text,
            flashlightMorseUnitMs = unitMs
        )

        /**
         * Custom alert mode
         * @param pattern Comma-separated on/off ms pattern e.g. "100,100,100,100,800"
         * @param withVibration Whether to sync vibration with flash
         */
        fun customAlarm(pattern: String, withVibration: Boolean = true) = BlackTechConfig(
            enabled = true,
            forceFlashlight = true,
            customAlarmEnabled = true,
            customAlarmPattern = pattern,
            customAlarmVibSync = withVibration
        )

        /**
         * Kiosk mode — keep screen awake, max performance
         */
        val KIOSK_MODE = BlackTechConfig(
            enabled = true,
            forceScreenAwake = true,
            forceMaxPerformance = true
        )
    }
}
