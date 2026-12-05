package com.webtoapp.core.auth

import android.os.Build
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.webtoapp.core.shell.EndpointVault
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Cloud auth API client
 * 
 * API paths: /api/v1/auth/ and /api/v1/user/
 */
class AuthApiClient(private val tokenManager: TokenManager) {

    companion object {
        // Dynamically decoded runtime API URL (not stored as plain DEX string)
        @JvmField
        val BASE_URL: String = EndpointVault.apiBaseUrl()
        private const val TAG = "AuthApiClient"
    }

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain -> EndpointVault.attachSignedHeaders(chain) }
        .build()

    // ─── Auth API ───

    /**
     * Send email verification code
     */
    suspend fun sendVerificationCode(email: String): AuthResult<String> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("email", email)
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/auth/send-code")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                AuthResult.Success(json.get("message")?.asString ?: "Verification CodeSend")
            } else {
                val errorMsg = parseErrorMessage(responseBody)
                AuthResult.Error(errorMsg)
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Send verification code failed", e)
            AuthResult.Error("Failed，")
        }
    }

    /**
     * User registration
     */
    suspend fun register(
        email: String,
        username: String,
        password: String,
        verificationCode: String,
        referralCode: String? = null
    ): AuthResult<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("email", email)
                addProperty("username", username)
                addProperty("password", password)
                addProperty("verification_code", verificationCode)
                if (!referralCode.isNullOrBlank()) {
                    addProperty("referral_code", referralCode.trim().uppercase())
                }
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/auth/register")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                val user = parseUserProfile(data.getAsJsonObject("user"))
                val tokens = data.getAsJsonObject("tokens")
                val loginResponse = LoginResponse(
                    user = user,
                    accessToken = tokens?.safeString("access_token") ?: "",
                    refreshToken = tokens?.safeString("refresh_token") ?: "",
                    expiresIn = tokens?.safeInt("expires_in", 604800) ?: 604800
                )
                AuthResult.Success(loginResponse)
            } else {
                val errorMsg = parseErrorMessage(responseBody)
                AuthResult.Error(errorMsg)
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Register failed", e)
            AuthResult.Error(e.localizedMessage ?: "Registration failed")
        }
    }

    /**
     * User login (username or email)
     */
    suspend fun login(
        account: String,
        password: String
    ): AuthResult<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val deviceId = tokenManager.getDeviceId()
            val body = JsonObject().apply {
                addProperty("account", account)
                addProperty("password", password)
                addProperty("device_id", deviceId)
                addProperty("device_name", "${Build.MANUFACTURER} ${Build.MODEL}")
                addProperty("device_os", "Android ${Build.VERSION.RELEASE}")
                addProperty("app_version", getAppVersion())
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/auth/login")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                val user = parseUserProfile(data.getAsJsonObject("user"))
                val tokens = data.getAsJsonObject("tokens")
                val loginResponse = LoginResponse(
                    user = user,
                    accessToken = tokens?.safeString("access_token") ?: "",
                    refreshToken = tokens?.safeString("refresh_token") ?: "",
                    expiresIn = tokens?.safeInt("expires_in", 604800) ?: 604800
                )
                AuthResult.Success(loginResponse)
            } else {
                val errorMsg = parseErrorMessage(responseBody)
                AuthResult.Error(errorMsg)
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Login failed", e)
            AuthResult.Error(e.localizedMessage ?: "Login failed")
        }
    }

    /**
     * Refresh token
     */
    suspend fun refreshToken(refreshToken: String): AuthResult<TokenPair> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("refresh_token", refreshToken)
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/auth/refresh")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                val tokenPair = TokenPair(
                    accessToken = data?.safeString("access_token") ?: "",
                    refreshToken = data?.safeString("refresh_token") ?: "",
                    expiresIn = data?.safeInt("expires_in", 604800) ?: 604800
                )
                AuthResult.Success(tokenPair)
            } else {
                AuthResult.Error("Token refresh failed")
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Refresh token failed", e)
            AuthResult.Error(e.localizedMessage ?: "Token refresh failed")
        }
    }

    // ─── User API ───

    /**
     * Get user profile (token required)
     */
    suspend fun getProfile(): AuthResult<UserProfile> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Login")

            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/profile")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                val profile = parseUserProfile(data)
                AuthResult.Success(profile)
            } else if (response.code == 401) {
                // Token ，
                val refreshResult = tryRefreshAndRetry { getProfile() }
                refreshResult
            } else {
                AuthResult.Error("Failed")
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Get profile failed", e)
            AuthResult.Error("Failed，")
        }
    }

    /**
     * Update user profile
     */
    suspend fun updateProfile(
        username: String? = null,
        avatarUrl: String? = null
    ): AuthResult<UserProfile> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Login")

            val body = JsonObject().apply {
                username?.let { addProperty("username", it) }
                avatarUrl?.let { addProperty("avatar_url", it) }
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/profile")
                .header("Authorization", "Bearer $token")
                .put(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                val profile = parseUserProfile(data)
                AuthResult.Success(profile)
            } else {
                val errorMsg = parseErrorMessage(responseBody)
                AuthResult.Error(errorMsg)
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Update profile failed", e)
            AuthResult.Error("Failed，")
        }
    }

    /**
     * Get Pro status
     */
    suspend fun getProStatus(): AuthResult<ProStatus> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Login")

            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/pro-status")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                val proStatus = ProStatus(
                    isPro = data.get("is_pro")?.asBoolean ?: false,
                    proPlan = data.get("pro_plan")?.asString ?: "free",
                    isActive = data.get("is_active")?.asBoolean ?: false,
                    daysRemaining = data.get("days_remaining")?.asInt
                )
                AuthResult.Success(proStatus)
            } else {
                AuthResult.Error("Failed")
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Get pro status failed", e)
            AuthResult.Error("Failed，")
        }
    }

    // ─── Logout (Server-side) ───

    /**
     * Logout (invalidate token on server)
     */
    suspend fun logout(deviceId: String? = null): AuthResult<String> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken()
            val body = JsonObject().apply {
                deviceId?.let { addProperty("device_id", it) }
            }
            val reqBuilder = Request.Builder()
                .url("$BASE_URL/api/v1/auth/logout")
                .post(body.toString().toRequestBody(jsonMediaType))
            token?.let { reqBuilder.header("Authorization", "Bearer $it") }

            val response = client.newCall(reqBuilder.build()).execute()
            // Always clear local tokens regardless of server response
            tokenManager.clearTokens()
            AuthResult.Success("Logout")
        } catch (e: Exception) {
            tokenManager.clearTokens()
            AuthResult.Success("Logout")
        }
    }

    /**
     * Logout all devices
     */
    suspend fun logoutAll(): AuthResult<String> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken()
            val reqBuilder = Request.Builder()
                .url("$BASE_URL/api/v1/auth/logout-all")
                .post("".toRequestBody(jsonMediaType))
            token?.let { reqBuilder.header("Authorization", "Bearer $it") }

            client.newCall(reqBuilder.build()).execute()
            tokenManager.clearTokens()
            AuthResult.Success("")
        } catch (e: Exception) {
            tokenManager.clearTokens()
            AuthResult.Success("")
        }
    }

    // ─── Password Management ───

    /**
     * Change password
     */
    suspend fun changePassword(
        currentPassword: String,
        newPassword: String
    ): AuthResult<String> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Login")

            val body = JsonObject().apply {
                addProperty("current_password", currentPassword)
                addProperty("new_password", newPassword)
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/password")
                .header("Authorization", "Bearer $token")
                .put(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                // Password changed → tokens invalidated, need re-login
                tokenManager.clearTokens()
                AuthResult.Success("PasswordSuccess，Login")
            } else {
                AuthResult.Error(parseErrorMessage(responseBody))
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Change password failed", e)
            AuthResult.Error("Failed，")
        }
    }

    /**
     * Forgot password - request reset code
     */
    suspend fun forgotPassword(email: String): AuthResult<String> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("email", email)
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/auth/forgot-password")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                AuthResult.Success(json.get("message")?.asString ?: "Verification CodeSend")
            } else {
                AuthResult.Error(parseErrorMessage(responseBody))
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Forgot password failed", e)
            AuthResult.Error("Failed，")
        }
    }

    /**
     * Reset password with code
     */
    suspend fun resetPassword(
        email: String,
        code: String,
        newPassword: String
    ): AuthResult<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("email", email)
                addProperty("code", code)
                addProperty("new_password", newPassword)
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/auth/reset-password")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                val user = parseUserProfile(data.getAsJsonObject("user"))
                val tokens = data.getAsJsonObject("tokens")
                val loginResponse = LoginResponse(
                    user = user,
                    accessToken = tokens?.safeString("access_token") ?: "",
                    refreshToken = tokens?.safeString("refresh_token") ?: "",
                    expiresIn = tokens?.safeInt("expires_in", 604800) ?: 604800
                )
                AuthResult.Success(loginResponse)
            } else {
                AuthResult.Error(parseErrorMessage(responseBody))
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Reset password failed", e)
            AuthResult.Error(e.localizedMessage ?: "Reset password failed")
        }
    }

    // ─── Account Deletion (Google Play Compliance) ───

    /**
     * Permanently delete account
     */
    suspend fun deleteAccount(
        password: String,
        reason: String = ""
    ): AuthResult<String> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Login")

            val body = JsonObject().apply {
                addProperty("password", password)
                addProperty("reason", reason)
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/account")
                .header("Authorization", "Bearer $token")
                .delete(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                tokenManager.clearTokens()
                val json = JsonParser.parseString(responseBody).asJsonObject
                AuthResult.Success(json.get("message")?.asString ?: "Delete")
            } else {
                AuthResult.Error(parseErrorMessage(responseBody))
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Delete account failed", e)
            AuthResult.Error("Failed，")
        }
    }

    // ─── Google OAuth ───

    /**
     * Google login
     */
    suspend fun googleLogin(
        idToken: String,
        deviceId: String? = null,
        deviceName: String? = null,
        deviceOs: String? = null,
        appVersion: String? = null
    ): AuthResult<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val body = JsonObject().apply {
                addProperty("id_token", idToken)
                deviceId?.let { addProperty("device_id", it) }
                deviceName?.let { addProperty("device_name", it) }
                deviceOs?.let { addProperty("device_os", it) }
                appVersion?.let { addProperty("app_version", it) }
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/auth/google")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                val user = parseUserProfile(data.getAsJsonObject("user"))
                val tokens = data.getAsJsonObject("tokens")
                val loginResponse = LoginResponse(
                    user = user,
                    accessToken = tokens?.safeString("access_token") ?: "",
                    refreshToken = tokens?.safeString("refresh_token") ?: "",
                    expiresIn = tokens?.safeInt("expires_in", 604800) ?: 604800
                )
                AuthResult.Success(loginResponse)
            } else {
                val errorMsg = parseErrorMessage(responseBody)
                AuthResult.Error(errorMsg)
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Google login failed", e)
            AuthResult.Error(e.localizedMessage ?: "Google login failed")
        }
    }

    // ─── Avatar Upload ───

    /**
     * Upload avatar
     */
    suspend fun uploadAvatar(imageBytes: ByteArray, mimeType: String = "image/jpeg"): AuthResult<AvatarUploadResult> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Login")

            val ext = when (mimeType) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/gif" -> "gif"
                else -> "jpg"
            }
            val requestBody = okhttp3.MultipartBody.Builder()
                .setType(okhttp3.MultipartBody.FORM)
                .addFormDataPart(
                    "file", "avatar.$ext",
                    imageBytes.toRequestBody(mimeType.toMediaType())
                )
                .build()

            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/avatar")
                .header("Authorization", "Bearer $token")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                val data = json.getAsJsonObject("data")
                AuthResult.Success(AvatarUploadResult(
                    avatarUrl = data?.get("avatar_url")?.asString ?: "",
                    avatarUrlGithub = data?.get("avatar_url_github")?.asString,
                    avatarUrlGitee = data?.get("avatar_url_gitee")?.asString
                ))
            } else {
                AuthResult.Error(parseErrorMessage(responseBody))
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Upload avatar failed", e)
            AuthResult.Error("Failed，")
        }
    }

    // ─── Helper ───

    private suspend fun <T> tryRefreshAndRetry(retry: suspend () -> AuthResult<T>): AuthResult<T> {
        val refresh = tokenManager.getRefreshToken() ?: return AuthResult.Error("Login，Login")
        return when (val result = refreshToken(refresh)) {
            is AuthResult.Success -> {
                tokenManager.saveTokens(result.data.accessToken, result.data.refreshToken)
                retry()
            }
            is AuthResult.Error -> {
                tokenManager.clearTokens()
                AuthResult.Error("Login，Login")
            }
        }
    }

    // ── Safe JSON accessors (JsonNull is NOT Kotlin null, so ?. doesn't help) ──

    private fun JsonObject.safeString(key: String): String? {
        val el = get(key) ?: return null
        return if (el.isJsonPrimitive) el.asString else null
    }

    private fun JsonObject.safeLong(key: String, default: Long = 0): Long {
        val el = get(key) ?: return default
        return if (el.isJsonPrimitive) el.asLong else default
    }

    private fun JsonObject.safeInt(key: String, default: Int = 0): Int {
        val el = get(key) ?: return default
        return if (el.isJsonPrimitive) el.asInt else default
    }

    private fun JsonObject.safeBoolean(key: String, default: Boolean = false): Boolean {
        val el = get(key) ?: return default
        return if (el.isJsonPrimitive) el.asBoolean else default
    }

    private fun parseUserProfile(json: JsonObject): UserProfile {
        return UserProfile(
            id = json.safeLong("id"),
            email = json.safeString("email") ?: "",
            username = json.safeString("username") ?: "",
            avatarUrl = json.safeString("avatar_url"),
            isPro = json.safeBoolean("is_pro"),
            proPlan = json.safeString("pro_plan") ?: "free",
            maxDevices = json.safeInt("max_devices", 2),
            appsCreated = json.safeInt("apps_created"),
            apksBuilt = json.safeInt("apks_built"),
            referralCode = json.safeString("referral_code"),
            referralCount = json.safeInt("referral_count"),
            referralRewardDays = json.safeInt("referral_reward_days"),
            hasClaimedReferral = json.safeBoolean("has_claimed_referral")
        )
    }

    private fun parseErrorMessage(responseBody: String): String {
        return try {
            val json = JsonParser.parseString(responseBody).asJsonObject
            // Check detail first, then message — must verify isJsonPrimitive
            // because json.get() can return JsonNull which is non-null but not a string
            val detail = json.get("detail")
            if (detail != null && detail.isJsonPrimitive) return detail.asString
            val message = json.get("message")
            if (message != null && message.isJsonPrimitive) return message.asString
            "Failed"
        } catch (e: Exception) {
            "Failed"
        }
    }

    private fun getAppVersion(): String {
        return "1.9.5"
    }

    /**
     * Heartbeat called every 60s for online duration
     */
    suspend fun heartbeat(): Unit = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/heartbeat")
                .post("{}".toRequestBody(jsonMediaType))
                .addHeader("Authorization", "Bearer ${tokenManager.getAccessToken()}")
                .build()
            client.newCall(request).execute().close()
        } catch (_: Exception) {
            // Heartbeat failures are non-critical
        }
    }

    suspend fun getReferralInfo(): AuthResult<ReferralInfo> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Please log in first")
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/referral")
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val data = JsonParser.parseString(responseBody).asJsonObject.getAsJsonObject("data")
                    AuthResult.Success(parseReferralInfo(data))
                } else {
                    AuthResult.Error(parseErrorMessage(responseBody))
                }
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Fetch referral info failed", e)
            AuthResult.Error(e.localizedMessage ?: "Failed to load referral info")
        }
    }

    suspend fun applyReferralCode(code: String): AuthResult<ReferralApplyResult> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Please log in first")
            val body = JsonObject().apply {
                addProperty("code", code.trim().uppercase())
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/referral/apply")
                .header("Authorization", "Bearer $token")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JsonParser.parseString(responseBody).asJsonObject
                    val data = json.getAsJsonObject("data")
                    val user = parseUserProfile(data.getAsJsonObject("user"))
                    val referral = parseReferralInfo(data.getAsJsonObject("referral"))
                    val msg = json.safeString("message") ?: "Referral applied!"
                    AuthResult.Success(ReferralApplyResult(msg, user, referral))
                } else {
                    AuthResult.Error(parseErrorMessage(responseBody))
                }
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Apply referral failed", e)
            AuthResult.Error(e.localizedMessage ?: "Failed to apply referral code")
        }
    }

    private fun parseReferralInfo(data: JsonObject): ReferralInfo {
        val tiers = mutableListOf<ReferralTier>()
        data.getAsJsonArray("tiers")?.forEach { el ->
            val obj = el.asJsonObject
            tiers.add(
                ReferralTier(
                    invitesRequired = obj.safeInt("invites_required", 1),
                    title = obj.safeString("title") ?: "",
                    rewardDays = obj.safeInt("reward_days", 0),
                    plan = obj.safeString("plan") ?: "pro",
                    description = obj.safeString("description") ?: ""
                )
            )
        }
        val history = mutableListOf<ReferralHistoryItem>()
        data.getAsJsonArray("history")?.forEach { el ->
            val obj = el.asJsonObject
            history.add(
                ReferralHistoryItem(
                    username = obj.safeString("username") ?: "user",
                    joinedAt = obj.safeString("joined_at"),
                    bonusDays = obj.safeInt("bonus_days", 15)
                )
            )
        }
        return ReferralInfo(
            referralCode = data.safeString("referral_code") ?: "",
            referralCount = data.safeInt("referral_count", 0),
            referralRewardDays = data.safeInt("referral_reward_days", 0),
            hasClaimedReferral = data.safeBoolean("has_claimed_referral", false),
            inviteeBonusDays = data.safeInt("invitee_bonus_days", 7),
            referrerBonusDays = data.safeInt("referrer_bonus_days", 15),
            nextMilestoneTarget = data.safeInt("next_milestone_target", 3),
            nextMilestoneReward = data.safeString("next_milestone_reward") ?: "",
            tiers = tiers,
            history = history
        )
    }

    /**
     * （Google login）
     */
    suspend fun bindEmail(email: String, verificationCode: String): AuthResult<String> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAccessToken() ?: return@withContext AuthResult.Error("Login")

            val body = JsonObject().apply {
                addProperty("email", email)
                addProperty("verification_code", verificationCode)
            }
            val request = Request.Builder()
                .url("$BASE_URL/api/v1/user/bind-email")
                .header("Authorization", "Bearer $token")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JsonParser.parseString(responseBody).asJsonObject
                AuthResult.Success(json.get("message")?.asString ?: "EmailSuccess")
            } else {
                AuthResult.Error(parseErrorMessage(responseBody))
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Bind email failed", e)
            AuthResult.Error("Failed，")
        }
    }
}

// ─── Data Classes ───

sealed class AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>()
    data class Error(val message: String) : AuthResult<Nothing>()
}

data class UserProfile(
    val id: Long,
    val email: String,
    val username: String,
    val avatarUrl: String? = null,
    val isPro: Boolean = false,
    val proPlan: String = "free",
    val maxDevices: Int = 2,
    val appsCreated: Int = 0,
    val apksBuilt: Int = 0,
    val referralCode: String? = null,
    val referralCount: Int = 0,
    val referralRewardDays: Int = 0,
    val hasClaimedReferral: Boolean = false
)

data class ReferralTier(
    val invitesRequired: Int,
    val title: String,
    val rewardDays: Int,
    val plan: String,
    val description: String
)

data class ReferralHistoryItem(
    val username: String,
    val joinedAt: String?,
    val bonusDays: Int
)

data class ReferralInfo(
    val referralCode: String,
    val referralCount: Int,
    val referralRewardDays: Int,
    val hasClaimedReferral: Boolean,
    val inviteeBonusDays: Int,
    val referrerBonusDays: Int,
    val nextMilestoneTarget: Int,
    val nextMilestoneReward: String,
    val tiers: List<ReferralTier>,
    val history: List<ReferralHistoryItem>
)

data class ReferralApplyResult(
    val message: String,
    val user: UserProfile,
    val referral: ReferralInfo
)

data class LoginResponse(
    val user: UserProfile,
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Int
)

data class TokenPair(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Int
)

data class ProStatus(
    val isPro: Boolean,
    val proPlan: String,
    val isActive: Boolean,
    val daysRemaining: Int?
)

data class AvatarUploadResult(
    val avatarUrl: String,
    val avatarUrlGithub: String?,
    val avatarUrlGitee: String?
)

