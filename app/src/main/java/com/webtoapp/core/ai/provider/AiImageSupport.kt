package com.webtoapp.core.ai.provider

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import okhttp3.Request

internal class AiImageSupport(
    private val gson: Gson,
    private val client: OkHttpClient
) {
    fun buildIconPrompt(userPrompt: String): String = """
AppIcon：
- ：1024x1024，
- ：
- ：
- ：，

：$userPrompt

Icon。
    """.trimIndent()

    fun parseImageFromGeminiResponse(body: String): Result<String> {
        return try {
            val json = gson.fromJson(body, JsonObject::class.java)
            val parts = json.getAsJsonArray("candidates")
                ?.get(0)?.asJsonObject
                ?.getAsJsonObject("content")
                ?.getAsJsonArray("parts")

            parts?.forEach { part ->
                val inlineData = part.asJsonObject.getAsJsonObject("inlineData")
                if (inlineData != null) {
                    val data = inlineData.get("data")?.asString
                    if (data != null) return Result.success(data)
                }
            }
            Result.failure(Exception(""))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseImageFromChatResponse(body: String): Result<String> {
        return try {
            val json = gson.fromJson(body, JsonObject::class.java)
            val content = json.getAsJsonArray("choices")
                ?.get(0)?.asJsonObject
                ?.getAsJsonObject("message")
                ?.get("content")?.asString ?: ""

            val base64Regex = "data:image/[^;]+;base64,([A-Za-z0-9+/=]+)".toRegex()
            val match = base64Regex.find(content)
            if (match != null) {
                Result.success(match.groupValues[1])
            } else {
                Result.failure(Exception(""))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseImageFromDallEResponse(body: String): Result<String> {
        return try {
            val json = gson.fromJson(body, JsonObject::class.java)
            val data = json.getAsJsonArray("data")?.get(0)?.asJsonObject
            val b64Json = data?.get("b64_json")?.asString

            if (b64Json != null) {
                Result.success(b64Json)
            } else {
                val url = data?.get("url")?.asString
                if (url != null) {
                    downloadImageAsBase64(url)
                } else {
                    Result.failure(Exception(""))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseImageFromGeminiImageResponse(body: String): Result<String> {
        return try {
            val json = gson.fromJson(body, JsonObject::class.java)
            val parts = json.getAsJsonArray("candidates")
                ?.get(0)?.asJsonObject
                ?.getAsJsonObject("content")
                ?.getAsJsonArray("parts")

            parts?.forEach { part ->
                val inlineData = part.asJsonObject.getAsJsonObject("inlineData")
                    ?: part.asJsonObject.getAsJsonObject("inline_data")
                if (inlineData != null) {
                    val data = inlineData.get("data")?.asString
                    if (data != null) return Result.success(data)
                }
            }
            Result.failure(Exception(""))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun downloadImageAsBase64(url: String): Result<String> {
        return try {
            val request = Request.Builder().url(url).get().build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val bytes = response.body?.bytes()
                if (bytes != null) {
                    Result.success(Base64.encodeToString(bytes, Base64.NO_WRAP))
                } else {
                    Result.failure(Exception("Failed"))
                }
            } else {
                Result.failure(Exception("Failed: ${response.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

