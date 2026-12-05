package com.webtoapp.core.cloud

import com.webtoapp.core.auth.AuthApiClient
import com.webtoapp.core.auth.GoogleSignInHelper
import com.webtoapp.core.shell.EndpointVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EndpointVaultTest {
    @Test
    fun `runtime endpoint vault decodes api url and oauth client cleanly`() {
        val url = EndpointVault.apiBaseUrl()
        assertTrue(url.startsWith("https://"))
        assertTrue(url.endsWith(".up.railway.app"))
        assertEquals(url, AuthApiClient.BASE_URL)
        assertEquals(url, CloudApiClient.BASE_URL)

        val clientId = EndpointVault.oauthClientId()
        assertTrue(clientId.endsWith(".apps.googleusercontent.com"))
        assertTrue(clientId.startsWith("581388901609-"))
        assertEquals(clientId, GoogleSignInHelper.WEB_CLIENT_ID)
    }

    @Test
    fun `signed headers contain non-empty signature and nonce`() {
        val headers = EndpointVault.signHeaders("POST", "/api/v1/telemetry/heartbeat")
        assertEquals("wta-android-v2", headers["X-WTA-Client"])
        assertEquals(64, headers["X-WTA-Sig"]?.length)
        assertEquals(16, headers["X-WTA-Nonce"]?.length)
        assertTrue((headers["X-WTA-Ts"]?.toLongOrNull() ?: 0L) > 0L)
    }
}
