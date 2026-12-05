package com.webtoapp.data.model.webapp.config

data class AdConfig(
    val bannerEnabled: Boolean = false,
    val bannerId: String = "",
    val bannerPosition: String = "BOTTOM", // "BOTTOM" or "TOP"
    val interstitialEnabled: Boolean = false,
    val interstitialId: String = "",
    val interstitialCooldownSeconds: Int = 60,
    val splashEnabled: Boolean = false,
    val splashId: String = "",
    val splashDuration: Int = 3,
    val rewardedEnabled: Boolean = false,
    val rewardedId: String = "",
    val testMode: Boolean = false,
    val appId: String = ""
)
