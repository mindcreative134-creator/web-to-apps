package com.webtoapp.core.cloud.telemetry

import android.content.Context
import android.os.Build
import com.google.gson.JsonObject
import com.webtoapp.BuildConfig
import com.webtoapp.core.auth.TokenManager
import com.webtoapp.core.shell.EndpointVault
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Lightweight, non-blocking install, open, live-session heartbeat, and action tracker.
 */
object AppTelemetryTracker {

    private const val TAG = "AppTelemetryTracker"
    private const val PREFS_NAME = "wta_telemetry_prefs"
    private const val KEY_DEVICE_ID = "telemetry_device_id"
    private const val HEARTBEAT_INTERVAL_MS = 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .addInterceptor { chain -> EndpointVault.attachSignedHeaders(chain) }
            .build()
    }

    @Volatile
    private var heartbeatJob: Job? = null

    @Volatile
    private var currentScreen: String = "MainActivity"

    @Volatile
    private var lastAction: String = "app_open"

    @Volatile
    private var appOpenSent: Boolean = false

    private fun getOrCreateDeviceId(context: Context): String {
        val tokenDevId = runCatching { TokenManager.getInstance(context).getDeviceId() }.getOrNull()
        if (!tokenDevId.isNullOrBlank()) return tokenDevId
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DEVICE_ID, null) ?: UUID.randomUUID().toString().also { id ->
            prefs.edit().putString(KEY_DEVICE_ID, id).apply()
        }
    }

    @JvmStatic
    fun trackAppOpen(context: Context) {
        if (appOpenSent) return
        appOpenSent = true
        trackAction(context.applicationContext, "app_open", "Splash/Main")
    }

    @JvmStatic
    fun onForeground(context: Context, screen: String = "MainActivity") {
        val appCtx = context.applicationContext
        currentScreen = screen
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            sendHeartbeat(appCtx, intervalSeconds = 0)
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MS)
                sendHeartbeat(appCtx, intervalSeconds = 60)
            }
        }
    }

    @JvmStatic
    fun onBackground() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    @JvmStatic
    fun trackAction(
        context: Context,
        eventName: String,
        screenName: String? = null,
        metadata: Map<String, Any?>? = null,
    ) {
        val appCtx = context.applicationContext
        lastAction = eventName
        if (!screenName.isNullOrBlank()) {
            currentScreen = screenName
        }
        scope.launch {
            runCatching {
                val payload = JsonObject().apply {
                    addProperty("device_id", getOrCreateDeviceId(appCtx))
                    addProperty("event_name", eventName)
                    addProperty("screen_name", screenName ?: currentScreen)
                    addProperty("app_version", BuildConfig.VERSION_NAME)
                    addProperty("device_model", "${Build.MANUFACTURER} ${Build.MODEL}")
                    addProperty("os_version", "Android ${Build.VERSION.RELEASE}")
                    if (!metadata.isNullOrEmpty()) {
                        val metaObj = JsonObject()
                        for ((k, v) in metadata) {
                            when (v) {
                                is Number -> metaObj.addProperty(k, v)
                                is Boolean -> metaObj.addProperty(k, v)
                                else -> metaObj.addProperty(k, v?.toString() ?: "")
                            }
                        }
                        add("metadata", metaObj)
                    }
                }
                postJson(appCtx, "/api/v1/telemetry/event", payload)
            }.onFailure {
                AppLogger.d(TAG, "Telemetry event skipped: ${it.message}")
            }
        }
    }

    private fun sendHeartbeat(appCtx: Context, intervalSeconds: Int) {
        runCatching {
            val payload = JsonObject().apply {
                addProperty("device_id", getOrCreateDeviceId(appCtx))
                addProperty("app_version", BuildConfig.VERSION_NAME)
                addProperty("device_model", "${Build.MANUFACTURER} ${Build.MODEL}")
                addProperty("os_version", "Android ${Build.VERSION.RELEASE}")
                addProperty("current_screen", currentScreen)
                addProperty("last_action", lastAction)
                addProperty("interval_seconds", intervalSeconds)
            }
            postJson(appCtx, "/api/v1/telemetry/heartbeat", payload)
        }.onFailure {
            AppLogger.d(TAG, "Telemetry heartbeat skipped: ${it.message}")
        }
    }

    private fun postJson(appCtx: Context, path: String, payload: JsonObject) {
        val builder = Request.Builder()
            .url("${EndpointVault.apiBaseUrl()}$path")
            .post(payload.toString().toRequestBody(jsonMedia))
        val token = runCatching { TokenManager.getInstance(appCtx).getAccessToken() }.getOrNull()
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        client.newCall(builder.build()).execute().close()
    }
}
