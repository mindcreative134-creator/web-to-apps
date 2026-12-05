package com.webtoapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureGuideSystemTest {

    @Test
    fun `route normalization maps edit and query routes cleanly`() {
        assertEquals("home", normalizeGuideRouteKey("home"))
        assertEquals("create_app", normalizeGuideRouteKey("edit_app/42"))
        assertEquals("create_app", normalizeGuideRouteKey("edit_web_app/{appId}"))
        assertEquals("plugin_market", normalizeGuideRouteKey("plugin_market?initialTab=1"))
        assertEquals("play_store", normalizeGuideRouteKey("play_store?appId=5&autoStart=true"))
        assertEquals("plugins", normalizeGuideRouteKey("plugin_editor/abc"))
    }

    @Test
    fun `contextual tips cover all primary tabs and key builders in hindi and english`() {
        val routes = listOf(
            "home", "app_store", "community", "account",
            "create_app", "create_html_app", "create_nodejs_app",
            "agent", "plugins", "build_apk/{appId}", "settings"
        )
        routes.forEach { route ->
            val hi = contextualTipForRoute(route, isHindi = true)
            val en = contextualTipForRoute(route, isHindi = false)
            assertNotNull("Expected Hindi tip for $route", hi)
            assertNotNull("Expected English tip for $route", en)
            assertTrue(hi!!.instruction.isNotBlank())
            assertTrue(en!!.instruction.isNotBlank())
            assertFalse(hi.instruction == en.instruction)
        }
    }

    @Test
    fun `feature articles populate structured steps and pro tips for both locales`() {
        val hiArticles = buildFeatureArticles(isHindi = true)
        val enArticles = buildFeatureArticles(isHindi = false)

        assertEquals(7, hiArticles.size)
        assertEquals(7, enArticles.size)
        hiArticles.forEach {
            assertTrue(it.title.isNotBlank())
            assertTrue(it.steps.isNotEmpty())
            assertTrue(it.proTip.isNotBlank())
        }
        enArticles.forEach {
            assertTrue(it.title.isNotBlank())
            assertTrue(it.steps.isNotEmpty())
            assertTrue(it.proTip.isNotBlank())
        }
    }
}
