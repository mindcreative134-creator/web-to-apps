package com.webtoapp.core.shell

import com.google.gson.annotations.SerializedName

/**
 * Cloud SDK  — Export APK  SDK 
 *
 * App，Build APK  app_config.json。
 * Shell  CloudSdkManager 。
 *
 * SDK :
 * 1.  — /Version，
 * 2. Announcement — Announcement
 * 3.  — （、URL ）
 * 4. Activation Code — 
 * 5.  — 、、
 * 6. FCM  — (Ultra) 
 */
data class CloudSdkConfig(
    /** Enable SDK */
    @SerializedName("enabled")
    val enabled: Boolean = false,

    /**  (UUID) —  */
    @SerializedName("projectKey")
    val projectKey: String = "",

    /** API  URL */
    @SerializedName("apiBaseUrl")
    val apiBaseUrl: String = DEFAULT_API_BASE_URL,

    // ───  ───

    /** EnableApp Update */
    @SerializedName("updateCheckEnabled")
    val updateCheckEnabled: Boolean = true,

    /** EnableAnnouncement */
    @SerializedName("announcementEnabled")
    val announcementEnabled: Boolean = true,

    /** Enable */
    @SerializedName("remoteConfigEnabled")
    val remoteConfigEnabled: Boolean = true,

    /** EnableActivation Code（Activation Code） */
    @SerializedName("activationCodeEnabled")
    val activationCodeEnabled: Boolean = false,

    /** Enable */
    @SerializedName("statsReportEnabled")
    val statsReportEnabled: Boolean = true,

    /** Enable FCM （ Ultra） */
    @SerializedName("fcmPushEnabled")
    val fcmPushEnabled: Boolean = false,

    /** Enable（） */
    @SerializedName("remoteScriptEnabled")
    val remoteScriptEnabled: Boolean = false,

    // ───  ───

    /** （），Default 1  */
    @SerializedName("updateCheckInterval")
    val updateCheckInterval: Int = 3600,

    /** Enable */
    @SerializedName("forceUpdateEnabled")
    val forceUpdateEnabled: Boolean = false,

    /** （Default） */
    @SerializedName("updateDialogTitle")
    val updateDialogTitle: String = "",

    /**  */
    @SerializedName("updateDialogButtonText")
    val updateDialogButtonText: String = "",

    // ─── Announcement ───

    /** Announcement */
    @SerializedName("announcementTemplate")
    val announcementTemplate: String = "MATERIAL",

    /** Announcement */
    @SerializedName("announcementShowOnce")
    val announcementShowOnce: Boolean = true,

    // ───  ───

    /** （），Default 1  */
    @SerializedName("statsReportInterval")
    val statsReportInterval: Int = 3600,

    /**  */
    @SerializedName("reportCrashes")
    val reportCrashes: Boolean = true,

    // ─── Activation Code ───

    /** Activation Code */
    @SerializedName("activationBindDevice")
    val activationBindDevice: Boolean = true,

    /** Activation Code */
    @SerializedName("activationDialogTitle")
    val activationDialogTitle: String = "",

    /** Activation Code */
    @SerializedName("activationDialogSubtitle")
    val activationDialogSubtitle: String = "",

    // ─── FCM  ───

    /** FCM  Sender ID */
    @SerializedName("fcmSenderId")
    val fcmSenderId: String = "",

    /** FCM  ID */
    @SerializedName("fcmChannelId")
    val fcmChannelId: String = "cloud_push",

    /** FCM  */
    @SerializedName("fcmChannelName")
    val fcmChannelName: String = "",

    // ─── OTA App ───

    /** EnableApp（） */
    @SerializedName("inAppDownload")
    val inAppDownload: Boolean = true,

    /**  */
    @SerializedName("showDownloadNotification")
    val showDownloadNotification: Boolean = true,

    /** Download complete */
    @SerializedName("autoInstallAfterDownload")
    val autoInstallAfterDownload: Boolean = true
) {
    companion object {
        const val DEFAULT_API_BASE_URL = "https://api-server-production-61044307.up.railway.app"

        /** DisableDefault */
        val DISABLED = CloudSdkConfig(enabled = false)
    }

    /**  */
    fun isValid(): Boolean = enabled && projectKey.isNotBlank()

    /**  SDK API URL */
    fun getSdkApiUrl(endpoint: String): String {
        val base = apiBaseUrl.trimEnd('/')
        return "$base/api/v1/sdk/$projectKey/$endpoint"
    }
}
