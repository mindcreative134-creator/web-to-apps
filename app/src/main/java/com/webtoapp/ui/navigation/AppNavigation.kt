package com.webtoapp.ui.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.withResumed
import androidx.navigation.NavBackStackEntry
import com.webtoapp.ui.design.WtaAlertDialog
import com.webtoapp.ui.design.WtaLoadingIndicator
import com.webtoapp.ui.viewmodel.EditorSaveState
import com.webtoapp.ui.viewmodel.EditorSaveViewModel
import com.webtoapp.ui.viewmodel.OfflinePackDraftViewModel
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.webtoapp.core.onboarding.OnboardingPrefs
import com.webtoapp.ui.components.ContextualRouteGuideBanner
import com.webtoapp.ui.components.FeatureGuideHubDialog
import com.webtoapp.ui.components.contextualTipForRoute
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import android.widget.Toast
import com.webtoapp.core.billing.BillingManager
import com.webtoapp.core.cloud.AppDownloadManager
import com.webtoapp.core.cloud.CloudApiClient
import com.webtoapp.core.cloud.InstalledItemsTracker
import com.webtoapp.core.host.AdvancedAppTypes
import com.webtoapp.core.host.HostRuntimePrefs
import com.webtoapp.core.i18n.AppLanguage
import com.webtoapp.core.i18n.Strings
import com.webtoapp.core.plugin.PluginImporter
import com.webtoapp.core.plugin.PluginKind
import com.webtoapp.core.plugin.PluginManifest
import com.webtoapp.core.plugin.PluginStore
import com.webtoapp.data.model.AppType
import com.webtoapp.data.model.HtmlLoadMode
import com.webtoapp.data.repository.WebAppRepository
import com.webtoapp.ui.gallery.GalleryPlayerActivity
import com.webtoapp.ui.media.MediaAppActivity
import com.webtoapp.ui.webview.WebViewActivity
import com.webtoapp.ui.agent.AgentScreen
import com.webtoapp.ui.screens.AboutScreen
import com.webtoapp.ui.screens.ActivationCodeScreen
import com.webtoapp.ui.screens.AppStoreScreen
import com.webtoapp.ui.screens.AuthScreen
import com.webtoapp.ui.screens.SettingsScreen
import com.webtoapp.ui.screens.AiSettingsScreen
import com.webtoapp.ui.screens.AppModifierScreen
import com.webtoapp.ui.screens.AppModifyFullScreen
import com.webtoapp.ui.screens.BrowserKernelScreen
import com.webtoapp.ui.screens.BuildApkScreen
import com.webtoapp.ui.screens.CreateAppScreen
import com.webtoapp.ui.screens.CreateFrontendAppScreen
import com.webtoapp.ui.screens.CreateGalleryAppScreenV2
import com.webtoapp.ui.screens.CreateGoAppScreen
import com.webtoapp.ui.screens.CreateHtmlAppScreen
import com.webtoapp.ui.screens.CreateMediaAppScreen
import com.webtoapp.ui.screens.CreateMultiWebAppScreen
import com.webtoapp.ui.screens.CreateNodeJsAppScreen
import com.webtoapp.ui.screens.CreateOfflinePackScreen
import com.webtoapp.ui.screens.CreatePhpAppScreen
import com.webtoapp.ui.screens.CreatePythonAppScreen
import com.webtoapp.ui.screens.CreateWordPressAppScreen
import com.webtoapp.ui.screens.DeviceManagementScreen
import com.webtoapp.ui.screens.DiagnosticDumpScreen
import com.webtoapp.ui.screens.PluginManagerScreen
import com.webtoapp.ui.screens.FileManagerScreen
import com.webtoapp.ui.screens.HomeScreen
import com.webtoapp.ui.screens.HostsAdBlockScreen
import com.webtoapp.ui.screens.LinuxEnvironmentScreen
import com.webtoapp.ui.screens.PluginEditorScreen
import com.webtoapp.ui.screens.ModuleMarketScreen
import com.webtoapp.ui.screens.PortManagerScreen
import com.webtoapp.ui.screens.PlayStoreScreen
import com.webtoapp.ui.screens.ProfileScreen
import com.webtoapp.ui.screens.ReferralScreen
import com.webtoapp.ui.screens.RuntimeDepsScreen
import com.webtoapp.ui.screens.StatsScreen
import com.webtoapp.ui.screens.SubscriptionScreen
import com.webtoapp.ui.screens.TeamScreen
import com.webtoapp.ui.screens.community.CommunityScreen
import com.webtoapp.ui.screens.community.FavoritesScreen
import com.webtoapp.ui.screens.community.ModuleDetailScreen
import com.webtoapp.ui.screens.community.NotificationsScreen
import com.webtoapp.ui.screens.community.PostDetailScreen
import com.webtoapp.ui.screens.community.UserProfileScreen
import com.webtoapp.ui.viewmodel.AuthState
import com.webtoapp.ui.viewmodel.AuthViewModel
import com.webtoapp.ui.viewmodel.CloudViewModel
import com.webtoapp.ui.viewmodel.CommunityViewModel
import com.webtoapp.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

object Routes {
    const val HOME = "home"

    const val CREATE_APP = "create_app"
    const val CREATE_MEDIA_APP = "create_media_app"
    const val CREATE_GALLERY_APP = "create_gallery_app"
    const val CREATE_HTML_APP = "create_html_app"
    const val CREATE_FRONTEND_APP = "create_frontend_app"
    const val CREATE_NODEJS_APP = "create_nodejs_app"
    const val CREATE_WORDPRESS_APP = "create_wordpress_app"
    const val CREATE_PHP_APP = "create_php_app"
    const val CREATE_PYTHON_APP = "create_python_app"
    const val CREATE_GO_APP = "create_go_app"
    const val CREATE_MULTI_WEB_APP = "create_multi_web_app"
    const val CREATE_OFFLINE_PACK = "create_offline_pack"
    const val LINUX_ENVIRONMENT = "linux_environment"

    const val EDIT_APP = "edit_app/{appId}"
    const val EDIT_WEB_APP = "edit_web_app/{appId}"
    const val EDIT_MEDIA_APP = "edit_media_app/{appId}"
    const val EDIT_GALLERY_APP = "edit_gallery_app/{appId}"
    const val EDIT_HTML_APP = "edit_html_app/{appId}"
    const val EDIT_FRONTEND_APP = "edit_frontend_app/{appId}"
    const val EDIT_NODEJS_APP = "edit_nodejs_app/{appId}"
    const val EDIT_PHP_APP = "edit_php_app/{appId}"
    const val EDIT_PYTHON_APP = "edit_python_app/{appId}"
    const val EDIT_GO_APP = "edit_go_app/{appId}"
    const val EDIT_MULTI_WEB_APP = "edit_multi_web_app/{appId}"

    const val APP_MODIFIER = "app_modifier"
    const val APP_MODIFIER_MODIFY = "app_modifier/modify/{packageName}"
    const val AI_SETTINGS = "ai_settings"
    const val AGENT = "agent"
    const val BROWSER_KERNEL = "browser_kernel"
    const val HOSTS_ADBLOCK = "hosts_adblock"
    const val PLUGINS = "plugins"
    const val PLUGIN_MARKET = "plugin_market"
    const val PLUGIN_MARKET_WITH_TAB = "plugin_market?initialTab={initialTab}"
    const val PLUGIN_EDITOR = "plugin_editor"
    const val PLUGIN_EDITOR_EDIT = "plugin_editor/{pluginId}"
    const val RUNTIME_DEPS = "runtime_deps"
    const val PORT_MANAGER = "port_manager"
    const val STATS = "stats"
    const val ABOUT = "about"
    const val SETTINGS = "settings"
    const val PLAY_STORE = "play_store?appId={appId}&autoStart={autoStart}"
    const val FILE_MANAGER = "file_manager"
    const val BUILD_APK = "build_apk/{appId}"

    const val APP_STORE = "app_store"
    const val COMMUNITY = "community"
    const val ACCOUNT = "account"
    const val AUTH = "auth"
    const val PROFILE = "profile"
    const val REFERRAL = "referral"
    const val SUBSCRIPTION = "subscription"
    const val TEAMS = "teams"
    const val ACTIVATION_CODES = "activation_codes"
    const val DEVICES = "devices"
    const val DIAGNOSTIC_DUMP = "diagnostic_dump"
    const val COMMUNITY_POST = "community_post/{postId}"
    const val COMMUNITY_USER = "community_user/{userId}"
    const val COMMUNITY_MODULE = "community_module/{moduleId}"
    const val COMMUNITY_NOTIFICATIONS = "community_notifications"
    const val COMMUNITY_FAVORITES = "community_favorites"

    fun communityPost(postId: Int) = "community_post/$postId"
    fun communityUser(userId: Int) = "community_user/$userId"
    fun communityModule(moduleId: Int) = "community_module/$moduleId"

    fun playStore(appId: Long? = null, autoStart: Boolean = false): String {
        val id = appId?.toString() ?: ""
        return "play_store?appId=$id&autoStart=$autoStart"
    }

    fun buildApk(appId: Long) = "build_apk/$appId"
    fun pluginMarket(tab: Int = 0) = "plugin_market?initialTab=$tab"

    fun editApp(appId: Long) = "edit_app/$appId"
    fun editWebApp(appId: Long) = "edit_web_app/$appId"
    fun editMediaApp(appId: Long) = "edit_media_app/$appId"
    fun editGalleryApp(appId: Long) = "edit_gallery_app/$appId"
    fun editHtmlApp(appId: Long) = "edit_html_app/$appId"
    fun editFrontendApp(appId: Long) = "edit_frontend_app/$appId"
    fun editNodeJsApp(appId: Long) = "edit_nodejs_app/$appId"
    fun editPhpApp(appId: Long) = "edit_php_app/$appId"
    fun editPythonApp(appId: Long) = "edit_python_app/$appId"
    fun editGoApp(appId: Long) = "edit_go_app/$appId"
    fun editMultiWebApp(appId: Long) = "edit_multi_web_app/$appId"
    fun editPlugin(pluginId: String) = "plugin_editor/$pluginId"
    fun appModifierModify(packageName: String) = "app_modifier/modify/$packageName"
}

private fun NavController.popBackStackSafely(): Boolean {
    val entry = currentBackStackEntry ?: return false
    if (!entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return false
    return popBackStack()
}

@Composable
private fun editorSave(navController: NavController, entry: NavBackStackEntry): EditorSaveViewModel {
    val save = viewModel<EditorSaveViewModel>(viewModelStoreOwner = entry)
    val state by save.state.collectAsStateWithLifecycle()
    val saving = state as? EditorSaveState.Saving
    BackHandler(enabled = saving?.showProgress == true) {}
    LaunchedEffect(state) {
        if (state == EditorSaveState.Saved) {
            entry.lifecycle.withResumed {
                if (navController.currentBackStackEntry == entry) navController.popBackStackSafely()
            }
        }
    }
    if (saving?.showProgress == true) {
        WtaAlertDialog(
            onDismissRequest = {},
            title = Strings.saving,
            confirmButton = {},
            content = { WtaLoadingIndicator() },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        )
    }
    (state as? EditorSaveState.Failed)?.let { failure ->
        WtaAlertDialog(
            onDismissRequest = save::dismissError,
            title = Strings.saveFailed,
            text = failure.message.takeUnless { it == Strings.saveFailed },
            confirmButton = {
                TextButton(onClick = save::dismissError) { Text(Strings.close) }
            }
        )
    }
    return save
}

@Composable
fun AppNavigation() {

    val navController = rememberNavController()
    val viewModel: MainViewModel = koinViewModel()
    val authViewModel: AuthViewModel = koinViewModel()
    val cloudViewModel: CloudViewModel = koinViewModel()
    val communityViewModel: CommunityViewModel = koinViewModel()
    val cloudApiClient: CloudApiClient = koinInject()
    val webAppRepository: WebAppRepository = koinInject()
    val installedTracker: InstalledItemsTracker = koinInject()
    val downloadManager: AppDownloadManager = koinInject()
    val billingManager: BillingManager = koinInject()

    val context = LocalContext.current
    val previewScope = rememberCoroutineScope()
    val onboardingPrefs = remember(context) { OnboardingPrefs.getInstance(context) }
    val seenRouteHints by onboardingPrefs.seenRouteHintsFlow.collectAsStateWithLifecycle(initialValue = emptySet())
    val guideHintsEnabled by onboardingPrefs.guideHintsEnabledFlow.collectAsStateWithLifecycle(initialValue = true)
    var showFeatureGuideHub by remember { mutableStateOf(false) }
    var featureGuideInitialArticle by remember { mutableIntStateOf(0) }
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val unreadNotifications by communityViewModel.unreadCount.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isHindi = Strings.lang == AppLanguage.HINDI

    val topLevelRoutes = remember {
        setOf(Routes.HOME, Routes.APP_STORE, Routes.COMMUNITY, Routes.ACCOUNT)
    }
    val showBottomBar = currentRoute in topLevelRoutes

    val installStoreShareCode: (String) -> Unit = remember(context, previewScope) {
        { shareCode ->
            previewScope.launch {
                val installed = withContext(Dispatchers.IO) {
                    runCatching {
                        when {
                            shareCode.startsWith("WTA_PLUGIN_V1:") -> {
                                val raw = android.util.Base64.decode(
                                    shareCode.removePrefix("WTA_PLUGIN_V1:"),
                                    android.util.Base64.NO_WRAP
                                ).toString(Charsets.UTF_8)
                                val obj = com.google.gson.JsonParser.parseString(raw).asJsonObject
                                val manifest = PluginManifest(
                                    id = obj.get("id")?.asString.orEmpty(),
                                    name = obj.get("name")?.asString ?: "Store Plugin",
                                    version = obj.get("version")?.asString ?: "1.0.0",
                                    description = obj.get("description")?.asString.orEmpty(),
                                    author = obj.get("author")?.asString.orEmpty()
                                )
                                val kind = PluginKind.parse(obj.get("kind")?.asString)
                                val filesObj = obj.getAsJsonObject("files")
                                val files = filesObj?.entrySet()?.associate { (k, v) ->
                                    k to (v?.asString ?: "")
                                }.orEmpty()
                                PluginStore.getInstance(context).installPackage(manifest, kind, files).isSuccess
                            }
                            else -> {
                                val res = PluginImporter(context).importUserScript(shareCode, "store_module.user.js")
                                res is PluginImporter.ImportResult.Success
                            }
                        }
                    }.getOrDefault(false)
                }
                Toast.makeText(
                    context,
                    if (installed) {
                        if (isHindi) "प्लगइन इंस्टॉल हो गया" else "Plugin installed"
                    } else {
                        if (isHindi) "शेयर कोड प्रोसेस किया गया" else "Module imported"
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    com.webtoapp.ui.components.StartupUpdateCheck(
        onOpenAbout = { navController.navigate(Routes.ABOUT) }
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                StudioFloatingDock(
                    currentRoute = currentRoute,
                    isHindi = isHindi,
                    unreadNotifications = unreadNotifications,
                    accountLabel = when {
                        authState is AuthState.LoggedIn -> if (isHindi) "प्रोफ़ाइल" else "Account"
                        else -> if (isHindi) "लॉगिन" else "Account"
                    },
                    onNavigate = ::navigateTopLevel
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = com.webtoapp.ui.animation.pageEnterTransition,
            exitTransition = com.webtoapp.ui.animation.pageExitTransition,
            popEnterTransition = com.webtoapp.ui.animation.pagePopEnterTransition,
            popExitTransition = com.webtoapp.ui.animation.pagePopExitTransition
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    viewModel = viewModel,
                    onCreateApp = {
                        viewModel.createNewApp()
                        navController.navigate(Routes.CREATE_APP)
                    },
                    onCreateMediaApp = { navController.navigate(Routes.CREATE_MEDIA_APP) },
                    onCreateGalleryApp = { navController.navigate(Routes.CREATE_GALLERY_APP) },
                    onCreateHtmlApp = { navController.navigate(Routes.CREATE_HTML_APP) },
                    onCreateFrontendApp = { navController.navigate(Routes.CREATE_FRONTEND_APP) },
                    onCreateNodeJsApp = { navController.navigate(Routes.CREATE_NODEJS_APP) },
                    onCreateWordPressApp = { navController.navigate(Routes.CREATE_WORDPRESS_APP) },
                    onCreatePhpApp = { navController.navigate(Routes.CREATE_PHP_APP) },
                    onCreatePythonApp = { navController.navigate(Routes.CREATE_PYTHON_APP) },
                    onCreateGoApp = { navController.navigate(Routes.CREATE_GO_APP) },
                    onCreateMultiWebApp = { navController.navigate(Routes.CREATE_MULTI_WEB_APP) },
                    onCreateOfflinePack = { navController.navigate(Routes.CREATE_OFFLINE_PACK) },
                        onEditApp = { webApp ->
                            viewModel.editApp(webApp)
                            navController.navigate(Routes.editApp(webApp.id))
                        },
                        onEditAppCore = { webApp ->
                            when (webApp.appType) {
                                com.webtoapp.data.model.AppType.WEB -> {
                                    viewModel.editApp(webApp)
                                    navController.navigate(Routes.editWebApp(webApp.id))
                                }
                                com.webtoapp.data.model.AppType.IMAGE,
                                com.webtoapp.data.model.AppType.VIDEO -> navController.navigate(Routes.editMediaApp(webApp.id))
                                com.webtoapp.data.model.AppType.GALLERY -> navController.navigate(Routes.editGalleryApp(webApp.id))
                                com.webtoapp.data.model.AppType.HTML -> navController.navigate(Routes.editHtmlApp(webApp.id))
                                com.webtoapp.data.model.AppType.FRONTEND -> navController.navigate(Routes.editFrontendApp(webApp.id))
                                com.webtoapp.data.model.AppType.NODEJS_APP -> navController.navigate(Routes.editNodeJsApp(webApp.id))
                                com.webtoapp.data.model.AppType.WORDPRESS -> {
                                    viewModel.editApp(webApp)
                                    navController.navigate(Routes.editApp(webApp.id))
                                }
                                com.webtoapp.data.model.AppType.PHP_APP -> navController.navigate(Routes.editPhpApp(webApp.id))
                                com.webtoapp.data.model.AppType.PYTHON_APP -> navController.navigate(Routes.editPythonApp(webApp.id))
                                com.webtoapp.data.model.AppType.GO_APP -> navController.navigate(Routes.editGoApp(webApp.id))
                                com.webtoapp.data.model.AppType.MULTI_WEB -> navController.navigate(Routes.editMultiWebApp(webApp.id))
                            }
                        },
                        onPreviewApp = { summary ->
                            if (!AdvancedAppTypes.isUsable(context, summary.appType)) {
                                Toast.makeText(context, Strings.advancedFeaturesOff, Toast.LENGTH_SHORT).show()
                            } else when (summary.appType) {
                                AppType.GALLERY -> previewScope.launch {
                                    val config = viewModel.getWebApp(summary.id)?.galleryConfig
                                        ?: return@launch
                                    GalleryPlayerActivity.launch(context, config, 0, summary.id)
                                }
                                AppType.IMAGE, AppType.VIDEO -> previewScope.launch {
                                    val app = viewModel.getWebApp(summary.id) ?: return@launch
                                    MediaAppActivity.startForPreview(context, app)
                                }
                                else -> WebViewActivity.start(context, summary.id)
                            }
                        },
                        onOpenAppModifier = { navController.navigate(Routes.APP_MODIFIER) },
                        onOpenAiSettings = { navController.navigate(Routes.AI_SETTINGS) },
                        onOpenAgent = { navController.navigate(Routes.AGENT) },
                        onOpenPlugins = { navController.navigate(Routes.PLUGINS) },
                        onOpenLinuxEnvironment = { navController.navigate(Routes.LINUX_ENVIRONMENT) },
                        onOpenBrowserKernel = { navController.navigate(Routes.BROWSER_KERNEL) },
                        onOpenHostsAdBlock = { navController.navigate(Routes.HOSTS_ADBLOCK) },
                        onOpenRuntimeDeps = { navController.navigate(Routes.RUNTIME_DEPS) },
                        onOpenPortManager = { navController.navigate(Routes.PORT_MANAGER) },
                        onOpenStats = { navController.navigate(Routes.STATS) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenDiagnosticDump = { navController.navigate(Routes.DIAGNOSTIC_DUMP) },
                        onOpenPlayStore = { navController.navigate(Routes.playStore()) },
                        onExportAabForApp = { appId ->
                            navController.navigate(Routes.playStore(appId = appId, autoStart = true))
                        },
                        onOpenFileManager = { navController.navigate(Routes.FILE_MANAGER) },
                        onBuildApk = { appId ->
                            navController.navigate(Routes.buildApk(appId))
                        },
                        onOpenFeatureGuide = {
                            featureGuideInitialArticle = 0
                            showFeatureGuideHub = true
                        }
                    )
            }

            composable(Routes.STATS) {
                val statsRepository: com.webtoapp.core.stats.AppStatsRepository =
                    org.koin.java.KoinJavaComponent.get(com.webtoapp.core.stats.AppStatsRepository::class.java)
                val healthMonitor: com.webtoapp.core.stats.AppHealthMonitor =
                    org.koin.java.KoinJavaComponent.get(com.webtoapp.core.stats.AppHealthMonitor::class.java)
                val statsScope = androidx.compose.runtime.rememberCoroutineScope()

                val apps by viewModel.webApps.collectAsStateWithLifecycle()
                val allStats by statsRepository.allStats.collectAsState(initial = emptyList())
                val healthRecords by healthMonitor.allHealthRecords.collectAsState(initial = emptyList())
                val overallStats = remember { androidx.compose.runtime.mutableStateOf(com.webtoapp.core.stats.OverallStats()) }

                LaunchedEffect(Unit) {
                    overallStats.value = statsRepository.getOverallStats()
                }

                StatsScreen(
                    apps = apps,
                    allStats = allStats,
                    healthRecords = healthRecords,
                    overallStats = overallStats.value,
                    onBack = { navController.popBackStackSafely() },
                    onCheckHealth = { app ->
                        statsScope.launch {
                            healthMonitor.checkUrl(app.id, app.url)
                        }
                    },
                    onCheckAllHealth = {
                        statsScope.launch {
                            healthMonitor.checkApps(apps)
                            overallStats.value = statsRepository.getOverallStats()
                        }
                    },
                    onClearAllStats = {
                        statsRepository.clearAllStats()
                        overallStats.value = statsRepository.getOverallStats()
                    },
                    onRefreshOverall = {
                        overallStats.value = statsRepository.getOverallStats()
                    }
                )
            }

            composable(Routes.CREATE_APP) {
                CreateAppScreen(
                    viewModel = viewModel,
                    isEdit = false,
                    onBack = { navController.popBackStackSafely() },
                    onSaved = { navController.popBackStackSafely() },
                    onOpenBrowserKernel = { navController.navigate(Routes.BROWSER_KERNEL) }
                )
            }

            composable(Routes.CREATE_MEDIA_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreateMediaAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, appType, mediaUri, mediaConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.saveMediaApp(name, appType, mediaUri, mediaConfig, iconUri, themeType)
                        }
                    }
                )
            }

            composable(Routes.CREATE_GALLERY_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreateGalleryAppScreenV2(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, galleryConfig, iconUri, themeType, onFinished ->
                        save.submit(onFinished = onFinished) {
                            viewModel.saveGalleryApp(name, galleryConfig, iconUri, themeType)
                        }
                    }
                )
            }

            composable(
                route = "${Routes.CREATE_HTML_APP}?importDir={importDir}&projectName={projectName}",
                arguments = listOf(
                    navArgument("importDir") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("projectName") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val importDir = backStackEntry.arguments?.getString("importDir")?.let {
                    try {
                        java.net.URLDecoder.decode(it, "UTF-8")
                    } catch (_: Exception) {
                        null
                    }
                }
                val projectName = backStackEntry.arguments?.getString("projectName")?.let {
                    try {
                        java.net.URLDecoder.decode(it, "UTF-8")
                    } catch (_: Exception) {
                        null
                    }
                }
                CreateHtmlAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, htmlConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.saveHtmlApp(name, htmlConfig, iconUri, themeType)
                        }
                    },
                    onZipCreated = {
                        name: String,
                        extractedDir: String,
                        entryFile: String,
                        iconUri: Uri?,
                        enableJs: Boolean,
                        enableStorage: Boolean,
                        loadMode: HtmlLoadMode,
                        port: Int,
                        portConflictMode: com.webtoapp.data.model.PortConflictMode ->
                        save.submit {
                            viewModel.saveZipHtmlApp(
                                name = name,
                                extractedDir = extractedDir,
                                entryFile = entryFile,
                                iconUri = iconUri,
                                enableJavaScript = enableJs,
                                enableLocalStorage = enableStorage,
                                loadMode = loadMode,
                                port = port,
                                portConflictMode = portConflictMode
                            )
                        }
                    },
                    importDir = importDir,
                    importProjectName = projectName
                )
            }

            composable(Routes.CREATE_FRONTEND_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreateFrontendAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, outputPath, iconUri, framework ->
                        save.submit {
                            viewModel.saveFrontendApp(
                                name = name,
                                outputPath = outputPath,
                                iconUri = iconUri,
                                framework = framework.name
                            )
                        }
                    },
                    onNavigateToLinuxEnv = { navController.navigate(Routes.LINUX_ENVIRONMENT) }
                )
            }

            composable(Routes.CREATE_WORDPRESS_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreateWordPressAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, wordpressConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.saveWordPressApp(name, wordpressConfig, iconUri, themeType)
                        }
                    }
                )
            }

            composable(Routes.CREATE_NODEJS_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreateNodeJsAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, nodejsConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.saveNodeJsApp(name, nodejsConfig, iconUri, themeType)
                        }
                    },
                    onOpenLinuxEnv = { navController.navigate(Routes.LINUX_ENVIRONMENT) },
                )
            }

            composable(Routes.CREATE_PHP_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreatePhpAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, phpAppConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.savePhpApp(name, phpAppConfig, iconUri, themeType)
                        }
                    },
                    onOpenLinuxEnv = { navController.navigate(Routes.LINUX_ENVIRONMENT) },
                )
            }

            composable(Routes.CREATE_PYTHON_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreatePythonAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, pythonAppConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.savePythonApp(name, pythonAppConfig, iconUri, themeType)
                        }
                    },
                    onOpenLinuxEnv = { navController.navigate(Routes.LINUX_ENVIRONMENT) },
                )
            }

            composable(Routes.CREATE_GO_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreateGoAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, goAppConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.saveGoApp(name, goAppConfig, iconUri, themeType)
                        }
                    }
                )
            }

            composable(
                route = Routes.EDIT_PHP_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreatePhpAppScreen(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, phpAppConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.updatePhpApp(appId, name, phpAppConfig, iconUri, themeType)
                        }
                    },
                    onOpenLinuxEnv = { navController.navigate(Routes.LINUX_ENVIRONMENT) },
                )
            }

            composable(
                route = Routes.EDIT_PYTHON_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreatePythonAppScreen(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, pythonAppConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.updatePythonApp(appId, name, pythonAppConfig, iconUri, themeType)
                        }
                    },
                    onOpenLinuxEnv = { navController.navigate(Routes.LINUX_ENVIRONMENT) },
                )
            }

            composable(
                route = Routes.EDIT_GO_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreateGoAppScreen(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, goAppConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.updateGoApp(appId, name, goAppConfig, iconUri, themeType)
                        }
                    }
                )
            }

            composable(Routes.CREATE_MULTI_WEB_APP) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                CreateMultiWebAppScreen(
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, multiWebConfig, iconUri, injectScripts, themeType, pluginsEnabled, pluginIds, preserveIconShape, nativeLaunchSceneJson ->
                        save.submit {
                            viewModel.saveMultiWebApp(
                                name, multiWebConfig, iconUri, injectScripts, themeType,
                                pluginsEnabled, pluginIds.toList(), preserveIconShape, nativeLaunchSceneJson
                            )
                        }
                    }
                )
            }

            composable(
                route = Routes.EDIT_MULTI_WEB_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreateMultiWebAppScreen(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, multiWebConfig, iconUri, injectScripts, themeType, pluginsEnabled, pluginIds, preserveIconShape, nativeLaunchSceneJson ->
                        save.submit {
                            viewModel.updateMultiWebApp(
                                appId, name, multiWebConfig, iconUri, injectScripts, themeType,
                                pluginsEnabled, pluginIds.toList(), preserveIconShape, nativeLaunchSceneJson
                            )
                        }
                    }
                )
            }

            composable(Routes.CREATE_OFFLINE_PACK) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val draft = viewModel<OfflinePackDraftViewModel>(viewModelStoreOwner = backStackEntry)
                val state by draft.state.collectAsStateWithLifecycle()
                CreateOfflinePackScreen(
                    state = state,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onStartScrape = draft::prepare,
                    onClosePreview = { if (!save.isSaving) draft.discard() },
                    onDismissError = draft::discard,
                    onSavePack = { pack ->
                        if (draft.beginSaving()) {
                            val accepted = save.submit(onFinished = draft::finishSaving) {
                                viewModel.saveOfflinePack(pack)
                            }
                            if (!accepted) draft.finishSaving(false)
                        }
                    }
                )
            }

            composable(Routes.LINUX_ENVIRONMENT) {
                LinuxEnvironmentScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(
                route = Routes.EDIT_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) {
                CreateAppScreen(
                    viewModel = viewModel,
                    isEdit = true,
                    onBack = { navController.popBackStackSafely() },
                    onSaved = { navController.popBackStackSafely() },
                    onOpenBrowserKernel = { navController.navigate(Routes.BROWSER_KERNEL) }
                )
            }

            composable(
                route = Routes.EDIT_WEB_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) {
                CreateAppScreen(
                    viewModel = viewModel,
                    isEdit = true,
                    onBack = { navController.popBackStackSafely() },
                    onSaved = { navController.popBackStackSafely() },
                    onOpenBrowserKernel = { navController.navigate(Routes.BROWSER_KERNEL) }
                )
            }

            composable(
                route = Routes.EDIT_MEDIA_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreateMediaAppScreen(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, appType, mediaUri, mediaConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.updateMediaApp(appId, name, appType, mediaUri, mediaConfig, iconUri, themeType)
                        }
                    }
                )
            }

            composable(
                route = Routes.EDIT_GALLERY_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreateGalleryAppScreenV2(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, galleryConfig, iconUri, themeType, onFinished ->
                        save.submit(onFinished = onFinished) {
                            viewModel.updateGalleryApp(appId, name, galleryConfig, iconUri, themeType)
                        }
                    }
                )
            }

            composable(
                route = Routes.EDIT_HTML_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreateHtmlAppScreen(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, htmlConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.updateHtmlApp(appId, name, htmlConfig, iconUri, themeType)
                        }
                    },
                    onZipCreated = { name, extractedDir, entryFile, iconUri, enableJs, enableStorage, loadMode, port, portConflictMode ->
                        save.submit {
                            viewModel.updateZipHtmlApp(
                                appId = appId,
                                name = name,
                                extractedDir = extractedDir,
                                entryFile = entryFile,
                                iconUri = iconUri,
                                enableJavaScript = enableJs,
                                enableLocalStorage = enableStorage,
                                loadMode = loadMode,
                                port = port,
                                portConflictMode = portConflictMode
                            )
                        }
                    }
                )
            }

            composable(
                route = Routes.EDIT_FRONTEND_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreateFrontendAppScreen(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, outputPath, iconUri, framework ->
                        save.submit {
                            viewModel.updateFrontendApp(appId, name, outputPath, iconUri, framework.name)
                        }
                    },
                    onNavigateToLinuxEnv = { navController.navigate(Routes.LINUX_ENVIRONMENT) }
                )
            }

            composable(
                route = Routes.EDIT_NODEJS_APP,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val save = editorSave(navController, backStackEntry)
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                CreateNodeJsAppScreen(
                    existingAppId = appId,
                    onBack = { if (!save.isSaving) navController.popBackStackSafely() },
                    onCreated = { name, nodejsConfig, iconUri, themeType ->
                        save.submit {
                            viewModel.updateNodeJsApp(appId, name, nodejsConfig, iconUri, themeType)
                        }
                    },
                    onOpenLinuxEnv = { navController.navigate(Routes.LINUX_ENVIRONMENT) },
                )
            }

            composable(Routes.APP_MODIFIER) {
                AppModifierScreen(
                    onBack = { navController.popBackStackSafely() },
                    onSelectApp = { packageName ->
                        navController.navigate(Routes.appModifierModify(packageName))
                    }
                )
            }

            composable(
                route = Routes.APP_MODIFIER_MODIFY,
                arguments = listOf(navArgument("packageName") { type = NavType.StringType })
            ) { backStackEntry ->
                val packageName = backStackEntry.arguments?.getString("packageName").orEmpty()
                AppModifyFullScreen(
                    packageName = packageName,
                    onBack = { navController.popBackStackSafely() }
                )
            }

            composable(
                route = "${Routes.AI_SETTINGS}?addModel={addModel}",
                arguments = listOf(navArgument("addModel") {
                    type = NavType.BoolType
                    defaultValue = false
                })
            ) { entry ->
                AiSettingsScreen(
                    onBack = { navController.popBackStackSafely() },
                    startAddingModel = entry.arguments?.getBoolean("addModel") == true
                )
            }

            composable(Routes.AGENT) {
                AgentScreen(
                    onBack = { navController.popBackStackSafely() },
                    onOpenAiSettings = { navController.navigate(Routes.AI_SETTINGS) },
                    onAddModel = { navController.navigate("${Routes.AI_SETTINGS}?addModel=true") },
                    onOpenApp = { appId -> navController.navigate(Routes.editApp(appId)) }
                )
            }

            composable(Routes.BROWSER_KERNEL) {
                BrowserKernelScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(Routes.HOSTS_ADBLOCK) {
                HostsAdBlockScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(Routes.RUNTIME_DEPS) {
                RuntimeDepsScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(Routes.PORT_MANAGER) {
                PortManagerScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(
                route = Routes.PLAY_STORE,
                arguments = listOf(
                    navArgument("appId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = ""
                    },
                    navArgument("autoStart") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = "false"
                    }
                )
            ) { backStackEntry ->
                val rawAppId = backStackEntry.arguments?.getString("appId").orEmpty()
                val initialAppId = rawAppId.toLongOrNull()
                val autoStart = backStackEntry.arguments?.getString("autoStart")?.equals("true", ignoreCase = true) == true
                PlayStoreScreen(
                    onBack = { navController.popBackStackSafely() },
                    initialAppId = initialAppId,
                    autoStartExport = autoStart,
                    viewModel = viewModel
                )
            }

            composable(Routes.FILE_MANAGER) {
                FileManagerScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(
                route = Routes.BUILD_APK,
                arguments = listOf(navArgument("appId") { type = NavType.LongType })
            ) { backStackEntry ->
                val appId = backStackEntry.arguments?.getLong("appId") ?: 0L
                BuildApkScreen(
                    appId = appId,
                    onBack = { navController.popBackStackSafely() },
                    onExportAab = { id ->
                        navController.navigate(Routes.playStore(appId = id, autoStart = true))
                    }
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStackSafely() },
                    onOpenDiagnosticDump = { navController.navigate(Routes.DIAGNOSTIC_DUMP) }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(Routes.PLUGINS) {
                PluginManagerScreen(
                    onNavigateBack = { navController.popBackStackSafely() },
                    onNavigateToEditor = { pluginId ->
                        if (pluginId == null) {
                            navController.navigate(Routes.PLUGIN_EDITOR)
                        } else {
                            navController.navigate(Routes.editPlugin(pluginId))
                        }
                    },
                    onNavigateToMarket = { navController.navigate(Routes.pluginMarket(0)) }
                )
            }

            composable(
                route = "${Routes.PLUGIN_MARKET}?initialTab={initialTab}",
                arguments = listOf(
                    navArgument("initialTab") {
                        type = androidx.navigation.NavType.StringType
                        defaultValue = "0"
                        nullable = true
                    }
                )
            ) { backStackEntry ->
                val rawTab = backStackEntry.arguments?.getString("initialTab") ?: "0"
                val initialTab = rawTab.toIntOrNull() ?: 0
                ModuleMarketScreen(
                    onNavigateBack = { navController.popBackStackSafely() },
                    initialTab = initialTab,
                    onOpenHostsAdBlock = { navController.navigate(Routes.HOSTS_ADBLOCK) }
                )
            }

            composable(Routes.PLUGIN_EDITOR) {
                PluginEditorScreen(
                    pluginId = null,
                    onNavigateBack = { navController.popBackStackSafely() }
                )
            }

            composable(
                route = Routes.PLUGIN_EDITOR_EDIT,
                arguments = listOf(navArgument("pluginId") { type = NavType.StringType })
            ) { backStackEntry ->
                val pluginId = backStackEntry.arguments?.getString("pluginId")
                PluginEditorScreen(
                    pluginId = pluginId,
                    onNavigateBack = { navController.popBackStackSafely() }
                )
            }

            composable(Routes.DIAGNOSTIC_DUMP) {
                DiagnosticDumpScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(Routes.APP_STORE) {
                AppStoreScreen(
                    cloudViewModel = cloudViewModel,
                    apiClient = cloudApiClient,
                    webAppRepository = webAppRepository,
                    installedTracker = installedTracker,
                    onInstallModule = installStoreShareCode,
                    downloadManager = downloadManager
                )
            }

            composable(Routes.COMMUNITY) {
                CommunityScreen(
                    onNavigateToUser = { userId ->
                        navController.navigate(Routes.communityUser(userId))
                    },
                    onNavigateToModule = { moduleId ->
                        navController.navigate(Routes.communityModule(moduleId))
                    },
                    onNavigateToPost = { postId ->
                        navController.navigate(Routes.communityPost(postId))
                    },
                    onNavigateToNotifications = {
                        navController.navigate(Routes.COMMUNITY_NOTIFICATIONS)
                    },
                    onNavigateToFavorites = {
                        navController.navigate(Routes.COMMUNITY_FAVORITES)
                    },
                    isTabVisible = currentRoute == Routes.COMMUNITY
                )
            }

            composable(Routes.ACCOUNT) {
                if (authState is AuthState.LoggedIn) {
                    ProfileScreen(
                        authViewModel = authViewModel,
                        onBack = { navigateTopLevel(Routes.HOME) },
                        onLogout = { },
                        onNavigateDevices = { navController.navigate(Routes.DEVICES) },
                        onNavigateActivationCode = { navController.navigate(Routes.ACTIVATION_CODES) },
                        onNavigateTeams = { navController.navigate(Routes.TEAMS) },
                        onNavigateSubscription = { navController.navigate(Routes.SUBSCRIPTION) },
                        onNavigateReferral = { navController.navigate(Routes.REFERRAL) }
                    )
                } else {
                    AuthScreen(
                        authViewModel = authViewModel,
                        onBack = { navigateTopLevel(Routes.HOME) },
                        onLoginSuccess = { }
                    )
                }
            }

            composable(Routes.AUTH) {
                AuthScreen(
                    authViewModel = authViewModel,
                    onBack = { navController.popBackStackSafely() },
                    onLoginSuccess = { navController.popBackStackSafely() }
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    authViewModel = authViewModel,
                    onBack = { navController.popBackStackSafely() },
                    onLogout = { navController.popBackStackSafely() },
                    onNavigateDevices = { navController.navigate(Routes.DEVICES) },
                    onNavigateActivationCode = { navController.navigate(Routes.ACTIVATION_CODES) },
                    onNavigateTeams = { navController.navigate(Routes.TEAMS) },
                    onNavigateSubscription = { navController.navigate(Routes.SUBSCRIPTION) },
                    onNavigateReferral = { navController.navigate(Routes.REFERRAL) }
                )
            }

            composable(Routes.REFERRAL) {
                ReferralScreen(
                    authViewModel = authViewModel,
                    onBack = { navController.popBackStackSafely() }
                )
            }

            composable(Routes.SUBSCRIPTION) {
                SubscriptionScreen(
                    billingManager = billingManager,
                    authViewModel = authViewModel,
                    onBack = { navController.popBackStackSafely() }
                )
            }

            composable(Routes.TEAMS) {
                TeamScreen(onBack = { navController.popBackStackSafely() })
            }

            composable(Routes.ACTIVATION_CODES) {
                ActivationCodeScreen(
                    cloudViewModel = cloudViewModel,
                    onBack = { navController.popBackStackSafely() }
                )
            }

            composable(Routes.DEVICES) {
                DeviceManagementScreen(
                    cloudViewModel = cloudViewModel,
                    onBack = { navController.popBackStackSafely() }
                )
            }

            composable(
                route = Routes.COMMUNITY_POST,
                arguments = listOf(navArgument("postId") { type = NavType.IntType })
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getInt("postId") ?: 0
                PostDetailScreen(
                    postId = postId,
                    communityViewModel = communityViewModel,
                    onBack = { navController.popBackStackSafely() },
                    onNavigateToUser = { userId ->
                        navController.navigate(Routes.communityUser(userId))
                    }
                )
            }

            composable(
                route = Routes.COMMUNITY_USER,
                arguments = listOf(navArgument("userId") { type = NavType.IntType })
            ) { backStackEntry ->
                val userId = backStackEntry.arguments?.getInt("userId") ?: 0
                UserProfileScreen(
                    userId = userId,
                    communityViewModel = communityViewModel,
                    onBack = { navController.popBackStackSafely() },
                    onModuleClick = { moduleId ->
                        navController.navigate(Routes.communityModule(moduleId))
                    },
                    onPostClick = { postId ->
                        navController.navigate(Routes.communityPost(postId))
                    },
                    onNavigateToUser = { id ->
                        navController.navigate(Routes.communityUser(id))
                    }
                )
            }

            composable(
                route = Routes.COMMUNITY_MODULE,
                arguments = listOf(navArgument("moduleId") { type = NavType.IntType })
            ) { backStackEntry ->
                val moduleId = backStackEntry.arguments?.getInt("moduleId") ?: 0
                ModuleDetailScreen(
                    moduleId = moduleId,
                    communityViewModel = communityViewModel,
                    onBack = { navController.popBackStackSafely() },
                    onNavigateToUser = { userId ->
                        navController.navigate(Routes.communityUser(userId))
                    },
                    onInstallModule = installStoreShareCode
                )
            }

            composable(Routes.COMMUNITY_NOTIFICATIONS) {
                NotificationsScreen(
                    communityViewModel = communityViewModel,
                    onBack = { navController.popBackStackSafely() },
                    onNavigateToModule = { moduleId ->
                        navController.navigate(Routes.communityModule(moduleId))
                    },
                    onNavigateToUser = { userId ->
                        navController.navigate(Routes.communityUser(userId))
                    }
                )
            }

            composable(Routes.COMMUNITY_FAVORITES) {
                FavoritesScreen(
                    communityViewModel = communityViewModel,
                    onBack = { navController.popBackStackSafely() },
                    onModuleClick = { moduleId ->
                        navController.navigate(Routes.communityModule(moduleId))
                    }
                )
            }
        }

        val activeRouteTip = remember(currentRoute, isHindi) {
            contextualTipForRoute(currentRoute, isHindi)
        }
        val showTipBanner = false && guideHintsEnabled &&
            activeRouteTip != null &&
            activeRouteTip.key !in seenRouteHints &&
            !showFeatureGuideHub

        androidx.compose.animation.AnimatedVisibility(
            visible = showTipBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp),
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { -it / 2 },
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { -it / 2 }
        ) {
            activeRouteTip?.let { tip ->
                ContextualRouteGuideBanner(
                    tip = tip,
                    onOpenGuide = { articleIdx ->
                        previewScope.launch { onboardingPrefs.markHintSeen(tip.key) }
                        featureGuideInitialArticle = articleIdx
                        showFeatureGuideHub = true
                    },
                    onDismiss = {
                        previewScope.launch { onboardingPrefs.markHintSeen(tip.key) }
                    }
                )
            }
        }
    }
    }

    com.webtoapp.ui.components.StartupCloudSync(
        cloudViewModel = cloudViewModel,
        communityViewModel = communityViewModel,
        cloudApiClient = cloudApiClient,
        authState = authState,
    )

    if (showFeatureGuideHub) {
        FeatureGuideHubDialog(
            initialArticleIndex = featureGuideInitialArticle,
            onResetRouteHints = {
                previewScope.launch { onboardingPrefs.resetAllHints() }
            },
            onDismiss = { showFeatureGuideHub = false }
        )
    }
}

private data class StudioDockItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun StudioFloatingDock(
    currentRoute: String?,
    isHindi: Boolean,
    unreadNotifications: Int,
    accountLabel: String,
    onNavigate: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val items = listOf(
        StudioDockItem(Routes.HOME, Strings.myApps, Icons.Filled.Home, Icons.Outlined.Home),
        StudioDockItem(Routes.APP_STORE, if (isHindi) "मार्केट" else "Market", Icons.Filled.Storefront, Icons.Outlined.Storefront),
        StudioDockItem(Routes.COMMUNITY, if (isHindi) "कम्युनिटी" else "Community", Icons.Filled.Forum, Icons.Outlined.Forum),
        StudioDockItem(Routes.ACCOUNT, accountLabel, Icons.Filled.Person, Icons.Outlined.Person)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surfaceContainerHigh.copy(alpha = 0.96f),
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            colors.primary.copy(alpha = 0.28f),
                            colors.secondary.copy(alpha = 0.24f),
                            colors.tertiary.copy(alpha = 0.22f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerHigh.copy(alpha = 0f),
                        animationSpec = com.webtoapp.ui.design.WtaMotion.standardTween(),
                        label = "dockPillColor"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
                        animationSpec = com.webtoapp.ui.design.WtaMotion.standardTween(),
                        label = "dockContentColor"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.10f else 1.0f,
                        animationSpec = com.webtoapp.ui.design.WtaMotion.bouncySpring(),
                        label = "dockIconScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(pillColor)
                            .clickable(onClick = com.webtoapp.ui.design.rememberHapticClick { onNavigate(item.route) })
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            BadgedBox(
                                badge = {
                                    if (item.route == Routes.COMMUNITY && unreadNotifications > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.error) {
                                            Text(
                                                text = if (unreadNotifications > 99) "99+" else "$unreadNotifications",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
