package com.webtoapp.core.errorpage

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ErrorPageManagerTest {

    @Test
    fun `default mode does not intercept system error page`() {
        val manager = ErrorPageManager(
            ErrorPageConfig(mode = ErrorPageMode.DEFAULT)
        )

        val html = manager.generateErrorPage(-2, "dns failed", "https://example.com")

        assertThat(html).isNull()
    }

    @Test
    fun `custom html mode returns configured html directly`() {
        val customHtml = "<html><body>My Custom Error</body></html>"
        val manager = ErrorPageManager(
            ErrorPageConfig(
                mode = ErrorPageMode.CUSTOM_HTML,
                customHtml = customHtml
            )
        )

        val html = manager.generateErrorPage(-2, "failed", "https://example.com")

        assertThat(html).isEqualTo(customHtml)
    }

    @Test
    fun `custom media mode renders video when path is mp4`() {
        val manager = ErrorPageManager(
            ErrorPageConfig(
                mode = ErrorPageMode.CUSTOM_MEDIA,
                customMediaPath = "/storage/error.mp4",
                retryButtonText = "Retry Loading"
            )
        )

        val html = manager.generateErrorPage(-6, "timeout", "https://example.com")

        assertThat(html).contains("<video")
        assertThat(html).contains("Retry Loading")
        assertThat(html).contains("/storage/error.mp4")
    }

    @Test
    fun `custom media mode renders image when path is not video`() {
        val manager = ErrorPageManager(
            ErrorPageConfig(
                mode = ErrorPageMode.CUSTOM_MEDIA,
                customMediaPath = "/storage/error.png"
            )
        )

        val html = manager.generateErrorPage(-6, "timeout", "https://example.com")

        assertThat(html).contains("<img")
        assertThat(html).contains("/storage/error.png")
    }

    @Test
    fun `builtin mode includes retry auto retry and game sections based on config`() {
        val manager = ErrorPageManager(
            ErrorPageConfig(
                mode = ErrorPageMode.BUILTIN_STYLE,
                builtInStyle = ErrorPageStyle.NEON,
                showMiniGame = true,
                miniGameType = MiniGameType.MAZE,
                retryButtonText = "Try Again",
                autoRetrySeconds = 5
            )
        )

        val html = manager.generateErrorPage(
            -2,
            "dns",
            "https://example.com/path?x='1'&y=\"2\""
        )

        assertThat(html).contains("Try Again")
        assertThat(html).contains("Retrying in ")
        assertThat(html).contains("showGame()")
        assertThat(html).contains("gameCanvas")
        assertThat(html).contains("\\'1\\'")
        assertThat(html).contains("&quot;2&quot;")
    }

    @Test
    fun `builtin mode supports hindi localization`() {
        val manager = ErrorPageManager(
            ErrorPageConfig(
                mode = ErrorPageMode.BUILTIN_STYLE,
                language = "HINDI",
                showMiniGame = true,
                autoRetrySeconds = 5
            )
        )

        val html = manager.generateErrorPage(-2, "dns", "https://example.com")

        assertThat(html).contains("यह साइट उपलब्ध नहीं है")
        assertThat(html).contains("पुनः प्रयास करें")
        assertThat(html).contains("पुनः प्रयास ")
    }

    @Test
    fun `builtin mode hides auto retry and game entry when disabled`() {
        val manager = ErrorPageManager(
            ErrorPageConfig(
                mode = ErrorPageMode.BUILTIN_STYLE,
                showMiniGame = false,
                autoRetrySeconds = 0
            )
        )

        val html = manager.generateErrorPage(-2, "dns", "https://example.com")

        assertThat(html).doesNotContain("id=\"autoRetry\"")
        assertThat(html).doesNotContain("showGame()")
        assertThat(html).doesNotContain("gameOverlay")
    }
}
