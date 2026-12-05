package com.webtoapp.core.shell

import okhttp3.Interceptor
import okhttp3.Response
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Runtime endpoint & client-integrity vault.
 * Lives under core.shell so both host app and exported shell runtime decode endpoints without plaintext literals.
 */
object EndpointVault {

    private const val SEED_API = 0x5A
    private const val SEED_OAUTH = 0xA7
    private const val SEED_SIGN = 0x3C

    private val API_CHUNKS = intArrayOf(
        50, 14, 238, 202, 169, 212, 65, 28, 52, 3, 252, 134, 194, 142, 126, 94, 49, 30,
        169, 220, 186, 138, 97, 88, 36, 25, 238, 246, 208, 241, 204, 45, 14, 114, 82, 164,
        135, 228, 221, 106, 71, 133, 2, 239, 201, 164, 159, 111, 89, 103, 10, 249, 217
    )

    private val OAUTH_CHUNKS = intArrayOf(
        146, 255, 214, 58, 31, 127, 94, 176, 175, 138, 240, 201, 59, 8, 104, 24, 255, 135,
        233, 150, 127, 88, 54, 4, 235, 225, 166, 226, 125, 71, 38, 96, 249, 156, 246, 210,
        109, 66, 122, 91, 33, 173, 215, 235, 141, 55, 92, 45, 13, 229, 156, 181, 159, 129,
        91, 66, 10, 252, 224, 172, 157, 110, 76, 38, 20, 229, 206, 180, 210, 103, 78, 46
    )

    private val SIGN_CHUNKS = intArrayOf(
        75, 48, 29, 201, 210, 234, 213, 45, 108, 50, 33, 252, 218, 167, 154, 83, 71, 40,
        34, 241, 213, 181, 144, 115, 96, 32, 85, 183, 146, 138
    )

    private val rng = SecureRandom()

    private val cachedApiBaseUrl: String by lazy { decode(API_CHUNKS, SEED_API) }
    private val cachedOauthClientId: String by lazy { decode(OAUTH_CHUNKS, SEED_OAUTH) }
    private val cachedSigningKey: ByteArray by lazy { decode(SIGN_CHUNKS, SEED_SIGN).toByteArray(Charsets.UTF_8) }

    private fun decode(chunks: IntArray, seed: Int): String {
        val out = ByteArray(chunks.size)
        for (i in chunks.indices) {
            val unshifted = chunks[i] - (i % 7)
            val mask = (seed + i * 31) and 0xFF
            out[i] = (unshifted xor mask).toByte()
        }
        return String(out, Charsets.UTF_8)
    }

    @JvmStatic
    fun apiBaseUrl(): String = cachedApiBaseUrl

    @JvmStatic
    fun oauthClientId(): String = cachedOauthClientId

    @JvmStatic
    fun signHeaders(method: String, path: String): Map<String, String> {
        val ts = (System.currentTimeMillis() / 1000L).toString()
        val nonceBytes = ByteArray(8).also { rng.nextBytes(it) }
        val nonce = nonceBytes.joinToString("") { "%02x".format(it) }
        val canonical = "${method.uppercase()}:$path:$ts:$nonce"
        val sig = runCatching {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(cachedSigningKey, "HmacSHA256"))
            mac.doFinal(canonical.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
        return mapOf(
            "X-WTA-Client" to "wta-android-v2",
            "X-WTA-Ts" to ts,
            "X-WTA-Nonce" to nonce,
            "X-WTA-Sig" to sig,
        )
    }

    fun attachSignedHeaders(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val headers = signHeaders(original.method, original.url.encodedPath)
        val builder = original.newBuilder()
        for ((k, v) in headers) {
            builder.header(k, v)
        }
        return chain.proceed(builder.build())
    }
}
