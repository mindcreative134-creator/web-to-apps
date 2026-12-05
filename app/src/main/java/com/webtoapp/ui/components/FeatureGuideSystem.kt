package com.webtoapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.webtoapp.core.i18n.AppLanguage
import com.webtoapp.core.i18n.Strings

/**
 * Normalize a Jetpack Navigation route pattern/instance into a stable guide key.
 */
fun normalizeGuideRouteKey(route: String?): String? {
    if (route.isNullOrBlank()) return null
    val base = route.substringBefore("?").substringBefore("/")
    return when {
        base.startsWith("edit_web_app") || base.startsWith("edit_app") -> "create_app"
        base.startsWith("edit_html_app") -> "create_html_app"
        base.startsWith("edit_frontend_app") -> "create_frontend_app"
        base.startsWith("edit_nodejs_app") -> "create_nodejs_app"
        base.startsWith("edit_php_app") -> "create_php_app"
        base.startsWith("edit_python_app") -> "create_python_app"
        base.startsWith("edit_go_app") -> "create_go_app"
        base.startsWith("edit_multi_web_app") -> "create_multi_web_app"
        base.startsWith("edit_gallery_app") -> "create_gallery_app"
        base.startsWith("edit_media_app") -> "create_media_app"
        base.startsWith("plugin_editor") -> "plugins"
        base.startsWith("app_modifier") -> "app_modifier"
        else -> base
    }
}

data class ContextualRouteTip(
    val key: String,
    val title: String,
    val instruction: String,
    val nextActionHint: String,
    val articleIndex: Int,
    val icon: ImageVector
)

fun contextualTipForRoute(route: String?, isHindi: Boolean): ContextualRouteTip? {
    val key = normalizeGuideRouteKey(route) ?: return null
    return when (key) {
        "home" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "माय ऐप्स वर्कस्पेस" else "My Apps Workspace",
            instruction = if (isHindi)
                "नीचे '+ Create App' दबाकर किसी भी वेबसाइट, HTML, React या सर्वर प्रोजेक्ट को तुरंत APK/AAB में बदलें।"
            else
                "Tap '+ Create App' to turn any website, HTML, React or backend project into an installable APK/AAB.",
            nextActionHint = if (isHindi) "टिप: किसी भी ऐप कार्ड पर टैप करके लाइव प्रीव्यू या APK बिल्ड खोलें।" else "Tip: Tap any app card for live preview or APK export.",
            articleIndex = 0,
            icon = Icons.Outlined.Web
        )
        "app_store" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "ऐप्स और प्लगइन मार्केट" else "Apps & Module Market",
            instruction = if (isHindi)
                "यहाँ से कम्युनिटी द्वारा पब्लिश ऐप्स डाउनलोड करें या ऊपर 'Modules' टैब से AdBlock व स्क्रिप्ट मॉड्यूल 1-क्लिक में इंस्टॉल करें।"
            else
                "Browse community APKs or switch to the Modules pill at the top to install 1-click AdBlock & automation scripts.",
            nextActionHint = if (isHindi) "टिप: ऊपर सर्च आइकन से किसी भी नाम या टैग से तुरंत खोजें।" else "Tip: Use the top search bar to filter by name or tag.",
            articleIndex = 4,
            icon = Icons.Outlined.Extension
        )
        "community" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "क्रिएटर कम्युनिटी" else "Creator Community",
            instruction = if (isHindi)
                "अन्य डेवलपर्स की रेसिपी इम्पोर्ट करें, सवाल पूछें और अपने ऐप टेम्पलेट एक ही टैप में शेयर करें।"
            else
                "Import shared recipes into your project, ask technical questions, and share showcase builds with creators.",
            nextActionHint = if (isHindi) "टिप: पेंसिल बटन से नई पोस्ट या शोकेस प्रकाशित करें।" else "Tip: Tap the compose button to publish a post or recipe.",
            articleIndex = 6,
            icon = Icons.Outlined.CloudSync
        )
        "account", "auth" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "क्लाउड अकाउंट और सिंक" else "Cloud Account & Pro Sync",
            instruction = if (isHindi)
                "Google या ईमेल से लॉगिन करके अपने प्रोजेक्ट्स सिंक करें, एक्टिवेशन कोड जनरेट करें और डिवाइस बाइंडिंग मैनेज करें।"
            else
                "Sign in with Google or email to sync cloud projects, manage up to 3 devices, and generate activation codes.",
            nextActionHint = if (isHindi) "टिप: फ्री और प्रो प्लान सभी डिवाइस स्टेटस प्रोफ़ाइल में दिखते हैं।" else "Tip: Pro status and linked devices sync live in your profile.",
            articleIndex = 6,
            icon = Icons.Outlined.CloudSync
        )
        "create_app", "create_multi_web_app" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "वेब-टू-ऐप बिल्डर गाइड" else "Web-to-App Builder Guide",
            instruction = if (isHindi)
                "1) वेबसाइट URL डालें, 2) आइकन व स्प्लैश चुनें, 3) सिक्योरिटी शील्ड और AdMob सेट करके Build APK दबाएँ।"
            else
                "1) Enter your website URL, 2) Customize icon & splash screen, 3) Enable hardening & AdMob before exporting APK/AAB.",
            nextActionHint = if (isHindi) "टिप: पब्लिश करने से पहले हमेशा Live Preview जांचें।" else "Tip: Test with Live Preview before exporting a signed APK.",
            articleIndex = 0,
            icon = Icons.Outlined.Web
        )
        "create_html_app", "create_frontend_app", "create_offline_pack" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "HTML / ऑफ़लाइन ऐप गाइड" else "HTML & Offline Pack Guide",
            instruction = if (isHindi)
                "लोकल index.html, ZIP पैकेज या React/Vue डिस्ट फ़ोल्डर चुनें — ऐप बिना इंटरनेट के तेज़ी से चलेगा।"
            else
                "Select index.html, a ZIP bundle, or a React/Vue build folder — served offline at native speed with zero network latency.",
            nextActionHint = if (isHindi) "टिप: फ़ोल्डर में index.html रूट पर होना सुनिश्चित करें।" else "Tip: Keep index.html at the root of your selected folder.",
            articleIndex = 1,
            icon = Icons.Outlined.Code
        )
        "create_nodejs_app", "create_php_app", "create_python_app", "create_go_app", "create_wordpress_app", "linux_environment" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "ऑन-डिवाइस सर्वर रनटाइम" else "On-Device Server Runtime",
            instruction = if (isHindi)
                "यह स्क्रीन सीधे आपके Android फ़ोन पर असली सर्वर (Node/Python/PHP/Go/WordPress) चलाकर पोर्ट फॉरवर्ड करती है।"
            else
                "This mode boots a real local backend server inside your Android app with automatic localhost port routing.",
            nextActionHint = if (isHindi) "टिप: Port Manager और Runtime Deps से रनटाइम पैकेज कंट्रोल करें।" else "Tip: Manage ports and dependencies via Port Manager.",
            articleIndex = 2,
            icon = Icons.Outlined.Terminal
        )
        "agent", "ai_settings" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "AI ऐप स्टूडियो और एजेंट" else "AI App Studio & Coding Agent",
            instruction = if (isHindi)
                "अपना प्रॉम्प्ट लिखें — AI एजेंट अपने आप HTML/CSS/JS पेज, मॉड्यूल स्क्रिप्ट और आइकन कॉन्फ़िगरेशन तैयार करता है।"
            else
                "Describe what you want to build — the AI Agent generates full interactive pages, extension scripts, and configs.",
            nextActionHint = if (isHindi) "टिप: पहले AI Settings में अपना प्रोवाइडर मॉडल चुनें।" else "Tip: Configure your preferred AI model in AI Settings first.",
            articleIndex = 3,
            icon = Icons.Outlined.AutoAwesome
        )
        "plugins", "plugin_market" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "एक्सटेंशन और यूज़रस्क्रिप्ट" else "Extensions & Userscripts",
            instruction = if (isHindi)
                "किसी भी वेबसाइट में कस्टम JavaScript/CSS इंजेक्ट करें, पॉपअप हटाएँ, या स्वतः डार्क मोड व वीडियो डाउनलोडर जोड़ें।"
            else
                "Inject custom JavaScript/CSS into any page to block ads, add floating tools, or enable video downloads.",
            nextActionHint = if (isHindi) "टिप: शेयर कोड से कोई भी प्लगइन एक टैप में इम्पोर्ट हो जाता है।" else "Tip: Paste a Share Code to install any community plugin.",
            articleIndex = 4,
            icon = Icons.Outlined.Extension
        )
        "build_apk", "play_store" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "रिलीज़ APK और Play Store AAB" else "Release APK & Play Store AAB",
            instruction = if (isHindi)
                "सीधे साइन किया हुआ APK बनाएँ या Google Play Console अपलोड के लिए .aab बंडल और कीस्टोर एक्सपोर्ट करें।"
            else
                "Export signed release APKs for direct install, or generate Play Store .aab bundles with custom signing keys.",
            nextActionHint = if (isHindi) "टिप: हमेशा अपने कीस्टोर पासवर्ड का सुरक्षित बैकअप रखें।" else "Tip: Back up your keystore and alias credentials safely.",
            articleIndex = 5,
            icon = Icons.Outlined.Security
        )
        "app_modifier", "hosts_adblock", "browser_kernel", "stats", "settings", "about" -> ContextualRouteTip(
            key = key,
            title = if (isHindi) "प्रो टूल्स व कस्टमाइज़ेशन" else "Pro Tools & Customization",
            instruction = if (isHindi)
                "यहाँ से आप थीम (डार्क/लाइट), ब्राउज़र इंजन, होस्ट एडब्लॉकर और ऐप हेल्थ व सुरक्षा सेटिंग्स कंट्रोल कर सकते हैं।"
            else
                "Control theme contrast, WebView engine behavior, Hosts AdBlocker rules, and live diagnostic health metrics here.",
            nextActionHint = if (isHindi) "टिप: सभी गाइड और आर्टिकल आप About व Home मेनू से कभी भी खोल सकते हैं।" else "Tip: Reopen all guides & demos anytime from More Menu or About.",
            articleIndex = 5,
            icon = Icons.Outlined.Info
        )
        else -> null
    }
}

data class FeatureArticle(
    val id: String,
    val title: String,
    val summary: String,
    val steps: List<String>,
    val proTip: String,
    val icon: ImageVector
)

fun buildFeatureArticles(isHindi: Boolean): List<FeatureArticle> = listOf(
    FeatureArticle(
        id = "web_to_app",
        title = if (isHindi) "1. वेबसाइट से असली APK / AAB कैसे बनाएँ" else "1. Website to Installable APK & AAB",
        summary = if (isHindi)
            "किसी भी रिस्पॉन्सिव वेबसाइट, वेब-स्टोर या डैशबोर्ड को मिनटों में कस्टम आइकन, स्प्लैश स्क्रीन और नेविगेशन बार वाले नेटिव Android ऐप में बदलें।"
        else
            "Convert any responsive website or SaaS dashboard into a full native Android app with custom launcher icon, splash screen, and toolbar.",
        steps = if (isHindi) listOf(
            "होम स्क्रीन पर '+ Create App' पर टैप करें और 'Web App' चुनें।",
            "वेबसाइट का पूरा HTTPS URL (जैसे https://example.com) व ऐप नाम डालें।",
            "आइकन पिकल से लोगो लगाएँ और स्टेटस बार, ओरिएंटेशन व एडब्लॉक सेट करें।",
            "Live Preview में टेस्ट करने के बाद Build APK या Play Store AAB एक्सपोर्ट करें।"
        ) else listOf(
            "Tap '+ Create App' on Home and select 'Web App'.",
            "Enter the full HTTPS URL, app name, and package identifier.",
            "Customize icon, splash screen, orientation, AdMob, and adblock.",
            "Verify inside Live Preview, then build a signed APK or .aab bundle."
        ),
        proTip = if (isHindi) "प्रो टिप: Google OAuth लॉगिन वाली साइट्स के लिए WebView OAuth Compat मोड ऑन रखें।" else "Pro Tip: Enable OAuth Compatibility mode when wrapping sites with Google/social login.",
        icon = Icons.Outlined.Web
    ),
    FeatureArticle(
        id = "html_frontend",
        title = if (isHindi) "2. HTML, React, Vue और ऑफ़लाइन पैक" else "2. HTML, React, Vue & Offline Packages",
        summary = if (isHindi)
            "आपके स्टैटिक HTML/CSS/JS या Vite/React बिल्ड प्रोजेक्ट्स लोकल एम्बेडेड सर्वर से बिना इंटरनेट के सुपर-फ़ास्ट चलते हैं।"
        else
            "Package static HTML/CSS/JS or compiled React/Vue dist folders using the built-in local HTTP engine — works 100% offline.",
        steps = if (isHindi) listOf(
            "'HTML App' या 'Frontend Project' चुनें और index.html या ZIP आयात करें।",
            "सभी एसेट पाथ (relative paths) ऑटो-सर्व हो जाएँगे।",
            "ऑफ़लाइन पैक फ़ीचर से पूरी वेबसाइट को लोकल कैश ऐप बना सकते हैं।"
        ) else listOf(
            "Choose 'HTML App' or 'Frontend Project' and import your folder or ZIP.",
            "Keep entry index.html at root so relative assets load instantaneously.",
            "Use Offline Pack to snapshot live websites for zero-internet access."
        ),
        proTip = if (isHindi) "प्रो टिप: सिंगल-पेज ऐप (SPA) राउटिंग के लिए Local HTTP मोड हमेशा श्रेष्ठ रहता है।" else "Pro Tip: Local HTTP mode guarantees proper SPA routing and ES module loading.",
        icon = Icons.Outlined.Code
    ),
    FeatureArticle(
        id = "backend_runtimes",
        title = if (isHindi) "3. फ़ोन पर Node.js, Python, PHP, Go और WordPress" else "3. Real Node.js, Python, PHP, Go & WordPress",
        summary = if (isHindi)
            "सिर्फ फ्रंटएंड ही नहीं — WebToApp आपके Android फ़ोन पर असली बैकएंड रनटाइम चलाकर पोर्ट को WebView से जोड़ता है।"
        else
            "Run genuine server runtimes locally inside Android without external VPS hosting, automatically mapped to WebView.",
        steps = if (isHindi) listOf(
            "About -> Advanced Features चालू करें ताकि सभी सर्वर टेम्पलेट दिखें।",
            "अपना Node.js, Python Flask/FastAPI, PHP या Go प्रोजेक्ट इम्पोर्ट करें।",
            "स्टार्टअप कमांड और पोर्ट सेट करें — पोर्ट मैनेजर लाइव लॉग दिखाता है।"
        ) else listOf(
            "Enable Advanced Features in About preferences to unlock runtime templates.",
            "Import your Node.js, Python, PHP, Go or WordPress source folder.",
            "Configure entry command & port; monitor live logs from Port Manager."
        ),
        proTip = if (isHindi) "प्रो टिप: Runtime Deps स्क्रीन से आवश्यक डिपेंडेंसी पहले से जाँच लें।" else "Pro Tip: Check Runtime Deps before building to verify binaries & packages.",
        icon = Icons.Outlined.Terminal
    ),
    FeatureArticle(
        id = "ai_studio",
        title = if (isHindi) "4. AI ऐप स्टूडियो और कोडिंग एजेंट" else "4. AI App Studio & Autonomous Agent",
        summary = if (isHindi)
            "बिना कोडिंग लिखे प्रॉम्प्ट से इंटरैक्टिव ऐप पेज, UI थीम और एक्सटेंशन स्क्रिप्ट तैयार करें।"
        else
            "Generate functional mini-apps, custom UI widgets, and injection scripts using natural-language prompts.",
        steps = if (isHindi) listOf(
            "More Menu -> AI Settings में जाकर अपना API Key और मॉडल सेव करें।",
            "AI Agent खोलकर विस्तार से बताएँ कि आपको कैसा ऐप या टूल चाहिए।",
            "जनरेट हुए प्रीव्यू को तुरंत Edit या Export HTML/APK में सेव करें।"
        ) else listOf(
            "Open More Menu -> AI Settings and add your API key & preferred model.",
            "Launch AI Agent and describe the app layout or userscript to build.",
            "Preview live output and export directly into an installable project."
        ),
        proTip = if (isHindi) "प्रो टिप: किसी भी प्रोजेक्ट के लिए कस्टम डार्क/लाइट CSS स्निपेट भी एजेंट बना सकता है।" else "Pro Tip: Ask the Agent to write adaptive Light/Dark mode CSS rules for wrapped sites.",
        icon = Icons.Outlined.AutoAwesome
    ),
    FeatureArticle(
        id = "plugins_modules",
        title = if (isHindi) "5. एक्सटेंशन प्लगइन, एडब्लॉक और स्क्रिप्ट मार्केट" else "5. Extension Plugins, AdBlock & Market",
        summary = if (isHindi)
            "बिल्ड किए गए ऐप में पॉपअप ब्लॉक करना, वीडियो डाउनलोड बटन जोड़ना या ऑटो-ट्रांसलेशन चालू करना बेहद आसान है।"
        else
            "Enhance any wrapped web app with Tampermonkey-style userscripts, Hosts AdBlockers, video catchers, and translators.",
        steps = if (isHindi) listOf(
            "Market टैब में ऊपर 'Modules' पर जाएँ या More Menu -> Plugins खोलें।",
            "तैयार मॉड्यूल 1-टैप में जोड़ें या Plugin Editor से खुद JS/CSS लिखें।",
            "ऐप एडिट करते समय 'Extension Modules' कार्ड में मॉड्यूल टिक करें।"
        ) else listOf(
            "Open the Market tab -> Modules pill, or visit Plugins Manager.",
            "Install ready-made modules in one tap or author your own JS/CSS.",
            "Attach enabled modules inside your project's Extension Modules section."
        ),
        proTip = if (isHindi) "प्रो टिप: कम्युनिटी से मिले WTA_PLUGIN शेयर कोड तुरंत इम्पोर्ट किए जा सकते हैं।" else "Pro Tip: Shareable module codes can be installed cleanly in one click.",
        icon = Icons.Outlined.Extension
    ),
    FeatureArticle(
        id = "security_shield",
        title = if (isHindi) "6. एंटी-स्क्रैपिंग, ओब्फ़स्केशन और हार्डनिंग शील्ड" else "6. Security Hardening & Anti-Scraping Shield",
        summary = if (isHindi)
            "आपका बैकएंड URL, OAuth क्रेडेंशियल और सोर्स कोड रिवर्स-इंजीनियरिंग से सुरक्षित रहते हैं।"
        else
            "Keep endpoints, OAuth identifiers, and packaged assets protected against decompilation, scraping, and tampering.",
        steps = if (isHindi) listOf(
            "End-to-end R8 कोड मिनिफ़िकेशन और XOR वॉल्ट एन्कोडिंग सक्रिय है।",
            "हर API रिक्वेस्ट HMAC-SHA256 टाइमस्टैम्प सिग्नेचर के साथ साइन होती है।",
            "ऐप सेटिंग्स में स्क्रीनशॉट ब्लॉक, रूट/फ़्रिडा जाँच और एडब्लॉक चालू कर सकते हैं।"
        ) else listOf(
            "Release builds apply R8 shrinking and obfuscated vault storage.",
            "Requests include HMAC-SHA256 signatures and runtime timestamp nonces.",
            "Enable root detection, screenshot blocking, and host filtering per app."
        ),
        proTip = if (isHindi) "प्रो टिप: हमेशा Release वेरिएंट शेयर करें — Debug बिल्ड में ओब्फ़स्केशन बंद रहता है।" else "Pro Tip: Always distribute Release APK/AAB builds for full R8 obfuscation.",
        icon = Icons.Outlined.Security
    ),
    FeatureArticle(
        id = "cloud_analytics",
        title = if (isHindi) "7. क्लाउड सिंक, एक्टिवेशन कोड और लाइव ट्रैकिंग" else "7. Cloud Sync, Activation & Live Telemetry",
        summary = if (isHindi)
            "अपने पब्लिश किए गए ऐप्स की लाइव इंस्टॉल स्थिति, सक्रिय यूज़र, एक्टिवेशन कोड और क्रैश/इवेंट्स रियल-टाइम में ट्रैक करें।"
        else
            "Monitor active app installations, manage user activation keys, and view real-time usage inside the WebToApp Admin Console.",
        steps = if (isHindi) listOf(
            "Account टैब से क्लाउड अकाउंट में साइन-इन करें।",
            "Pro/Ultra में एक्टिवेशन कोड जनरेट करें और अधिकतम 3 डिवाइस लिंक करें।",
            "ऐप खुलते ही सुरक्षित सेशन व लाइव एनालिटिक्स सिंक होते रहते हैं।"
        ) else listOf(
            "Sign in via Account tab to connect your project workspace to Cloud.",
            "Create time-limited activation keys and monitor bound devices.",
            "Track installs, active foreground heartbeats, and versions in real time."
        ),
        proTip = if (isHindi) "प्रो टिप: एडमिन पैनल और Android ऐप दोनों एक ही लाइव सर्वर पर सिंक होते हैं।" else "Pro Tip: Your Android app and Web Admin Console stay synced with live database telemetry.",
        icon = Icons.Outlined.CloudSync
    )
)

@Composable
fun ContextualRouteGuideBanner(
    tip: ContextualRouteTip,
    modifier: Modifier = Modifier,
    onOpenGuide: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isHindi = Strings.lang == AppLanguage.HINDI

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.primary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tip.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = Strings.close,
                        modifier = Modifier.size(16.dp),
                        tint = colors.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                }
            }

            Text(
                text = tip.instruction,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onPrimaryContainer.copy(alpha = 0.92f)
            )

            Text(
                text = tip.nextActionHint,
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = colors.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                ) {
                    Text(
                        text = if (isHindi) "समझ गया" else "Got it",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = { onOpenGuide(tip.articleIndex) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isHindi) "डेमो और गाइड" else "Demo & Guide",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun FeatureGuideHubDialog(
    initialArticleIndex: Int = 0,
    onResetRouteHints: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isHindi = Strings.lang == AppLanguage.HINDI
    val colors = MaterialTheme.colorScheme
    val articles = remember(isHindi) { buildFeatureArticles(isHindi) }
    var expandedIndex by remember(initialArticleIndex) {
        mutableIntStateOf(initialArticleIndex.coerceIn(0, articles.lastIndex))
    }
    var demoStep by remember { mutableIntStateOf(0) }
    var hintsResetNotice by remember { mutableStateOf(false) }

    val demoSteps = remember(isHindi) {
        if (isHindi) listOf(
            "चरण 1/4: वेबसाइट URL या HTML/Node प्रोजेक्ट चुनें" to "https://your-site.com दर्ज करें या ZIP इम्पोर्ट करें — आइकन व नाम ऑटो-फ़ेच हो जाता है।",
            "चरण 2/4: थीम, स्प्लैश और नेविगेशन कस्टमाइज़ करें" to "डार्क/लाइट अनुकूली कलर्स, स्प्लैश स्क्रीन, और AdMob/बॉटम बार टॉगल चुनें।",
            "चरण 3/4: सुरक्षा शील्ड और एक्सटेंशन प्लगइन जोड़ें" to "AdBlocker, कस्टम Userscript और एंटी-स्क्रैपिंग/रूट शील्ड ऑन करें।",
            "चरण 4/4: साइन किया हुआ APK या Play Store AAB एक्सपोर्ट करें" to "1-टैप में APK बिल्ड करें और Admin Console पर लाइव इंस्टॉल मॉनिटर करें!"
        ) else listOf(
            "Step 1/4: Enter Website URL or Import HTML/Server" to "Paste https://your-site.com or import HTML/React/Node files with auto icon fetch.",
            "Step 2/4: Personalize Theme, Splash & Controls" to "Pick adaptive Light/Dark colors, splash screen, orientation, and AdMob slots.",
            "Step 3/4: Enable Security Shield & Plugins" to "Attach AdBlocker, custom JS/CSS plugins, screenshot block & R8 hardening.",
            "Step 4/4: Export Signed APK / Play Store AAB" to "Build installable packages on-device and track live users in your dashboard!"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.background,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHindi) "इंटरैक्टिव डेमो और फ़ीचर आर्टिकल्स" else "Interactive Demo & Feature Guides",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isHindi) "WebToApp Pro का संपूर्ण उपयोग गाइड" else "Complete walkthroughs for every feature",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = Strings.close)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Interactive Simulator Card
                    item(key = "interactive_demo") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceContainerHigh,
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircle,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isHindi) "लाइव इंटरैक्टिव बिल्ड डेमो" else "Interactive Build Walkthrough Demo",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { (demoStep + 1) / demoSteps.size.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = colors.primary,
                                    trackColor = colors.surfaceContainerHighest
                                )

                                // Step selector pills (horizontally scrollable for narrow screens / landscape)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    demoSteps.indices.forEach { idx ->
                                        val selected = demoStep == idx
                                        Surface(
                                            onClick = { demoStep = idx },
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (selected) colors.primary else colors.surfaceContainer,
                                            border = if (!selected) BorderStroke(1.dp, colors.outlineVariant) else null
                                        ) {
                                            Text(
                                                text = if (isHindi) "स्टेप ${idx + 1}" else "Step ${idx + 1}",
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                val (stepTitle, stepDesc) = demoSteps[demoStep]
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = stepTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.primary
                                        )
                                        Text(
                                            text = stepDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { demoStep = (demoStep - 1).coerceAtLeast(0) },
                                        enabled = demoStep > 0
                                    ) {
                                        Text(if (isHindi) "पिछला" else "Previous", maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            demoStep = if (demoStep < demoSteps.lastIndex) demoStep + 1 else 0
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                demoStep < demoSteps.lastIndex && isHindi -> "अगला डेमो स्टेप"
                                                demoStep < demoSteps.lastIndex -> "Next Demo Step"
                                                isHindi -> "फिर से देखें"
                                                else -> "Replay Demo"
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Expandable Feature Articles
                    itemsIndexed(articles, key = { _, item -> item.id }) { index, article ->
                        val isExpanded = expandedIndex == index
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isExpanded) colors.surfaceContainer else colors.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isExpanded) colors.primary.copy(alpha = 0.35f) else colors.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedIndex = if (isExpanded) -1 else index }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = article.icon,
                                            contentDescription = null,
                                            tint = colors.onPrimaryContainer,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = article.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(top = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = article.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurface
                                        )
                                        article.steps.forEach { stepText ->
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .size(14.dp),
                                                    tint = colors.primary
                                                )
                                                Text(
                                                    text = stepText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.primaryContainer.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = article.proTip,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onPrimaryContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (onResetRouteHints != null) {
                        item(key = "reset_hints") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = if (isHindi) "सभी टैब/पेज हिंट्स फिर से दिखाएँ" else "Re-enable Tab & Page Tips",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = if (hintsResetNotice) {
                                                if (isHindi) "सभी स्क्रीन निर्देश रीसेट हो गए हैं।" else "All screen instructions have been reset."
                                            } else {
                                                if (isHindi) "हर नए टैब या पेज पर गाइड कार्ड दोबारा दिखेगा।" else "Show first-visit guide cards on every tab again."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hintsResetNotice) colors.primary else colors.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = {
                                        onResetRouteHints()
                                        hintsResetNotice = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.Outlined.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isHindi) "रीसेट" else "Reset", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
}
