package com.webtoapp.ui.screens

import android.app.DownloadManager
import com.webtoapp.ui.components.PremiumButton
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.webtoapp.R
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.ui.components.EnhancedElevatedCard
import com.webtoapp.ui.theme.AppColors
import com.webtoapp.ui.theme.LocalAppTheme
import com.webtoapp.util.AppUpdateChecker
import com.webtoapp.util.openUrl
import kotlinx.coroutines.launch
import com.webtoapp.ui.components.ThemedBackgroundBox

/**
 * About Screen - Information about the app and developer
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    webAppRepository: com.webtoapp.data.repository.WebAppRepository,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // currentversion
    val (currentVersionName, currentVersionCode) = remember {
        AppUpdateChecker.getCurrentVersionInfo(context)
    }
    
    // Checkupdatestate
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<AppUpdateChecker.UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var checkError by remember { mutableStateOf<String?>(null) }
    
    // Downloadstate
    var isDownloading by remember { mutableStateOf(false) }
    // APK download listener removed for Play Store compliance

    // Theme- current gradient
    val theme = LocalAppTheme.current
    val primaryGradient = theme.gradients.primary.ifEmpty { listOf(Color(0xFF667eea), Color(0xFF764ba2)) }
    val accentColor = primaryGradient.first()
    
    // animation
    val infiniteTransition = rememberInfiniteTransition(label = "about")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(AppStringsProvider.current().about, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, AppStringsProvider.current().back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                )
            )
        }
    ) { padding ->
        ThemedBackgroundBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header Background Gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                // ========== Header Section ==========
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Profile Picture Section
                        Box(
                            modifier = Modifier
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFF667eea).copy(alpha = glowAlpha),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.minDimension / 2 + 14.dp.toPx()
                                    )
                                }
                        ) {
                            Image(
                                painter = coil.compose.rememberAsyncImagePainter(R.mipmap.ic_launcher),
                                contentDescription = AppStringsProvider.current().authorAvatar,
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.5.dp,
                                        brush = Brush.linearGradient(primaryGradient),
                                        shape = CircleShape
                                    ),
                                contentScale = ContentScale.Crop
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Developer Name
                        Text(
                            text = "Creative Mind Studios",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        // Developer Tagline
                        Text(
                            text = AppStringsProvider.current().authorTagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // App
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "WebToApp Pro",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.clickable {
                                    // version checkupdate
                                    scope.launch {
                                        isCheckingUpdate = true
                                        checkError = null
                                        val result = AppUpdateChecker.checkUpdate(currentVersionName, currentVersionCode)
                                        isCheckingUpdate = false
                                        result.onSuccess { info ->
                                            updateInfo = info
                                            showUpdateDialog = true
                                        }.onFailure { e ->
                                            checkError = e.message
                                            Toast.makeText(context, "${AppStringsProvider.current().checkUpdateFailed}: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "v$currentVersionName",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    if (isCheckingUpdate) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                // ========== Check for Updates Section ==========
                EnhancedElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(enabled = !isCheckingUpdate && !isDownloading) {
                            scope.launch {
                                isCheckingUpdate = true
                                checkError = null
                                val result = AppUpdateChecker.checkUpdate(currentVersionName, currentVersionCode)
                                isCheckingUpdate = false
                                result.onSuccess { info ->
                                    updateInfo = info
                                    showUpdateDialog = true
                                }.onFailure { e ->
                                    checkError = e.message
                                    Toast.makeText(context, "${AppStringsProvider.current().checkUpdateFailed}: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF2196F3).copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Update,
                                    null,
                                    tint = Color(0xFF2196F3),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    AppStringsProvider.current().checkUpdate,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (isDownloading) AppStringsProvider.current().downloading 
                                    else if (isCheckingUpdate) AppStringsProvider.current().checking
                                    else "${AppStringsProvider.current().currentVersion} v$currentVersionName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        if (isCheckingUpdate || isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Outlined.ChevronRight,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // ========== Auto-Update Settings Section ==========
                var autoCheckEnabled by remember {
                    mutableStateOf(AppUpdateChecker.isAutoCheckEnabled(context))
                }
                EnhancedElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF4CAF50).copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Autorenew,
                                    null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    AppStringsProvider.current().autoCheckUpdate,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    AppStringsProvider.current().autoCheckUpdateDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = autoCheckEnabled,
                            onCheckedChange = { enabled ->
                                autoCheckEnabled = enabled
                                AppUpdateChecker.setAutoCheckEnabled(context, enabled)
                            }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // ========== Data Management Section ==========
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    com.webtoapp.ui.components.DataBackupCard(repository = webAppRepository)
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // ========== About Content Section ==========
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // card
                    EnhancedElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFE91E63).copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Favorite,
                                        null,
                                        tint = Color(0xFFE91E63),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    AppStringsProvider.current().aboutThisApp,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                AppStringsProvider.current().aboutAppDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 24.sp
                            )
                        }
                    }
                    
                    // ========== Creative Mind Studios Card ==========
                    EnhancedElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accentColor.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Business,
                                        null,
                                        tint = accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Creative Mind Studios",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Text(
                                "At Creative Mind Studios, we are dedicated to pushing the boundaries of mobile innovation. WebToApp Pro is our flagship utility, crafted to empower creators by turning digital visions into high-performance Android applications. Our focus is on quality, stability, and providing a seamless development experience for our global community of users.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 22.sp
                            )
                        }
                    }
                    
                    // ========== Privacy & Terms Section ==========
                    EnhancedElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF2196F3).copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Policy,
                                        null,
                                        tint = Color(0xFF2196F3),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    AppStringsProvider.current().legalInfo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Privacy Policy Button
                                OutlinedButton(
                                    onClick = { context.openUrl("https://creativemindstudios.in/privacy") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(vertical = 12.dp)
                                ) {
                                    Icon(Icons.Outlined.Shield, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(AppStringsProvider.current().privacyPolicy)
                                }
                                
                                // Terms of Service Button
                                OutlinedButton(
                                    onClick = { context.openUrl("https://creativemindstudios.in/terms") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(vertical = 12.dp)
                                ) {
                                    Icon(Icons.Outlined.Description, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(AppStringsProvider.current().termsOfService)
                                }
                            }
                        }
                    }
                    
                    // ========== Release Notes Section ==========
                    EnhancedElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AppColors.Success.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.History,
                                        null,
                                        tint = AppColors.Success,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    AppStringsProvider.current().changelog,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // v1.9.5
                            VersionSection(
                                version = "v1.9.5",
                                isLatest = true
                            ) {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().cookiesPersistenceFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().multiApiKeyManagement)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().modelNameSearchFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().hideUrlPreviewFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().popupBlockerFeature)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeCustomApiEndpoint)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeModelNameDisplay)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeMultiLanguageAdaptation)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixGalleryBuildPath)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixMicrophonePermission)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixZoomPropertyNotWorking)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixActivationCodeLanguage)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixFrontendGalleryFilename)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixCoreConfigEditAppType)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixKeyboardInitIssue)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.9.0
                            VersionSection(
                                version = "v1.9.0"
                            ) {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().browserEngineFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().browserSpoofingFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().hostsBlockFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().longPressMenuFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().apkArchitectureFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().mediaGalleryFeature)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeExtensionModule)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeEnglishArabicTranslation)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeThemeInteraction)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeApiConfigTest)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixAppNameSpaces)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixAnnouncementJump)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixExternalBrowserCrash)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixDownloadError)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixModuleEditCrash)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixAiImageInvalid)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixDownloaderPlayerCooperation)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.8.5
                            VersionSection(
                                version = "v1.8.5"
                            ) {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().appCategoryFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().faviconFetchFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().randomAppNameFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().multiAppIconFeature)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeDataBackup)
                                ChangeItem(emoji = "improve", text = AppStringsProvider.current().optimizeBlackTech)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixElementBlocker)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixBackgroundRunCrash)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixI18nStringAdaptation)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.8.0
                            VersionSection(
                                version = "v1.8.0"
                            ) {
                                ChangeItem(emoji = "i18n", text = AppStringsProvider.current().multiLanguageSupport)
                                ChangeItem(emoji = "upload", text = AppStringsProvider.current().shareApkFeature)
                                ChangeItem(emoji = "module", text = AppStringsProvider.current().elementBlockerModule)
                                ChangeItem(emoji = "lock", text = AppStringsProvider.current().forcedRunFeature)
                                ChangeItem(emoji = "linux", text = AppStringsProvider.current().linuxOneClickBuild)
                                ChangeItem(emoji = "framework", text = AppStringsProvider.current().frontendFrameworkToApk)
                                ChangeItem(emoji = "design", text = AppStringsProvider.current().optimizeThemeFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().optimizeAboutPageUi)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixFullscreenStatusBarIssue)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixDeviceCrashIssue)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.8.0
                            VersionSection(
                                version = "v1.8.0"
                            ) {
                                ChangeItem(emoji = "web", text = AppStringsProvider.current().isolatedBrowserEnvironment)
                                ChangeItem(emoji = "play", text = AppStringsProvider.current().backgroundRunFeature)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.7.7
                            VersionSection(
                                version = "v1.7.7"
                            ) {
                                ChangeItem(emoji = "design", text = AppStringsProvider.current().statusBarStyleConfig)
                                ChangeItem(emoji = "security", text = AppStringsProvider.current().apkEncryptionProtection)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.7.6
                            VersionSection(
                                version = "v1.7.6"
                            ) {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().bootAutoStartAndScheduled)
                                ChangeItem(emoji = "save", text = AppStringsProvider.current().dataBackupExportImport)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().fullscreenStatusBarOverlay)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.7.5
                            VersionSection(
                                version = "v1.7.5"
                            ) {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().fullscreenShowStatusBar)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixHtmlLongPressCopy)
                                ChangeItem(emoji = "mobile", text = AppStringsProvider.current().supportAndroid6)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.7.4
                            VersionSection(
                                version = "v1.7.4"
                            ) {
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixHtmlStatusBar)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixEmptyAppName)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixAiModuleCodeOverlay)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixAiHtmlToolCallFailed)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().optimizeAiHtmlPrompt)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.7.3
                            VersionSection(
                                version = "v1.7.3"
                            ) {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().statusBarFollowTheme)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().customStatusBarBgColor)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixStatusBarTextVisibility)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.7.2
                            VersionSection(version = "v1.7.2") {
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixJsFileSelectorCompat)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixVideoFullscreenRotation)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.7.1
                            VersionSection(version = "v1.7.1") {
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixXhsImageSave)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().newXhsImageDownloader)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixBlobExportFailed)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixHtmlCssJsNotWorking)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixTaskListDuplicateName)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.7.0
                            VersionSection(version = "v1.7.0") {
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixKnownIssues)
                                ChangeItem(emoji = "ai", text = AppStringsProvider.current().optimizeAiAgentArch)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.6.0
                            VersionSection(version = "v1.6.0") {
                                ChangeItem(emoji = "extension", text = AppStringsProvider.current().extensionModuleSystem)
                                ChangeItem(emoji = "ai", text = AppStringsProvider.current().aiModuleDeveloperAgent)
                                ChangeItem(emoji = "design", text = AppStringsProvider.current().aiIconGeneration)
                                ChangeItem(emoji = "library", text = AppStringsProvider.current().iconLibrary)
                                ChangeItem(emoji = "music", text = AppStringsProvider.current().onlineMusicSearch)
                                ChangeItem(emoji = "announce", text = AppStringsProvider.current().announcementTemplates)
                                ChangeItem(emoji = "web", text = AppStringsProvider.current().webAutoTranslate)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.5.0
                            VersionSection(version = "v1.5.0") {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().aiHtmlCodingFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().htmlAppFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().themeSystemFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().bgmLrcFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().aiSettingsFeature)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.3.0
                            VersionSection(version = "v1.3.0") {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().mediaAppFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().userScriptInjection)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().splashScreenFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().videoTrimFeature)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixShortcutIconError)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.2.x
                            VersionSection(version = "v1.2.x") {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().fullscreenModeFeature)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixApkIconCrop)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixReleaseIconNotWorking)
                                ChangeItem(emoji = "bugfix", text = AppStringsProvider.current().fixApkPackageConflict)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.1.0
                            VersionSection(version = "v1.1.0") {
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().oneClickBuildApk)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().appModifierFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().cloneInstallFeature)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().desktopModeFeature)
                                ChangeItem(emoji = "design", text = AppStringsProvider.current().materialDesign3UI)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // v1.0.0
                            VersionSection(version = "v1.0.0") {
                                ChangeItem(emoji = "celebrate", text = AppStringsProvider.current().initialVersionRelease)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().urlToShortcutBasic)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().activationCodeAnnouncementAdBlock)
                                ChangeItem(emoji = "feature", text = AppStringsProvider.current().projectTemplateExport)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // ========== Legal Section ==========
                    EnhancedElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFF5722).copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Gavel,
                                        null,
                                        tint = Color(0xFFFF5722),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    AppStringsProvider.current().legalDisclaimer,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // Disclaimer Warning Hint
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Outlined.Warning,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        AppStringsProvider.current().disclaimerWarningText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // 1. Purpose
                            LegalSection(
                                title = AppStringsProvider.current().legalDisclaimerTitle1,
                                content = "WebToApp Pro is a premium utility developed by Creative Mind Studios for technical research and professional application development. It allows users to create high-performance Android applications using standard web technologies."
                            )
                            
                            // 2. Permitted Use
                            LegalSection(
                                title = AppStringsProvider.current().legalDisclaimerTitle2,
                                content = "Users are responsible for ensuring that the applications they create comply with all local laws and platform policies. Creative Mind Studios provides the tools, but the content and use of the resulting apps are the sole responsibility of the user."
                            )
                            
                            // 3. Terms
                            LegalSection(
                                title = AppStringsProvider.current().legalDisclaimerTitle3,
                                content = "This software is provided to simplify mobile development. Users should not use this tool for creating applications that infringe on intellectual property or privacy rights."
                            )
                            
                            // 4. Liability
                            LegalSection(
                                title = AppStringsProvider.current().legalDisclaimerTitle4,
                                content = "Creative Mind Studios is not liable for any damages or legal issues arising from the use of this software or the apps generated by it. By using WebToApp Pro, you agree to these terms."
                            )
                            
                            // 5. Compliance Recommendations
                            LegalSection(
                                title = AppStringsProvider.current().legalDisclaimerTitle5,
                                content = "To ensure lawful and compliant use, it is recommended that users:\n" +
                                        "• Obtain written or electronic consent from the actual device user before use\n" +
                                        "• Establish appropriate usage policies and management procedures in enterprise scenarios\n" +
                                        "• Ensure compliance with relevant education laws and regulations in educational scenarios\n" +
                                        "• Regularly review and comply with the latest applicable local laws and regulations"
                            )
                            
                            // 6. License
                            LegalSection(
                                title = AppStringsProvider.current().legalDisclaimerTitle6,
                                content = "This software is released under The Unlicense and dedicated to the public domain. Anyone may use, modify, distribute, or sell it for any purpose. " +
                                    "The software is provided \"as is\", without warranty of any kind."
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Note
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        AppStringsProvider.current().finalUserAgreementConfirmation,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "By continuing to use this software, you acknowledge that:\n" +
                                        "• You are at least 18 years old or have obtained consent from your legal guardian\n" +
                                        "• You have fully read and understood all terms above\n" +
                                        "• You agree to comply with all terms of use and applicable local laws and regulations\n" +
                                        "• You voluntarily assume all risks and liabilities that may arise from using this software",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Text(
                                "This statement takes effect on the date of publication. Creative Mind Studios reserves the right to modify this statement at any time.\nLast updated: Apr 2026",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    
                    // bottom
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    // bottom
                    Text(
                        text = AppStringsProvider.current().madeWithLove,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
    
    // ========== updatedialog ==========
    if (showUpdateDialog && updateInfo != null) {
        UpdateDialog(
            updateInfo = updateInfo!!,
            currentVersion = currentVersionName,
            isDownloading = isDownloading,
            onDismiss = { showUpdateDialog = false },
            onDownload = {
                AppUpdateChecker.openPlayStore(context)
                showUpdateDialog = false
            }
        )
    }
        }
}

/**
 * updatedialog
 */
@Composable
private fun UpdateDialog(
    updateInfo: AppUpdateChecker.UpdateInfo,
    currentVersion: String,
    isDownloading: Boolean,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                if (updateInfo.hasUpdate) Icons.Outlined.SystemUpdate else Icons.Outlined.CheckCircle,
                null,
                tint = if (updateInfo.hasUpdate) Color(0xFF2196F3) else AppColors.Success,
                modifier = Modifier.size(48.dp)
            )
        },
        title = {
            Text(
                if (updateInfo.hasUpdate) AppStringsProvider.current().newVersionFound else AppStringsProvider.current().latestVersion,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (updateInfo.hasUpdate) {
                    // Version
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                "v$currentVersion",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AppColors.Success
                        ) {
                            Text(
                                updateInfo.versionName,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace,
                                color = Color.White
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Update
                    if (updateInfo.releaseNotes.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = if (com.webtoapp.ui.theme.LocalIsDarkTheme.current) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.72f)
                        ) {
                            Text(
                                updateInfo.releaseNotes,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        AppStringsProvider.current().updateRecommendation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        AppStringsProvider.current().currentVersionIs.replace("%s", currentVersion),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            if (updateInfo.hasUpdate) {
                PremiumButton(
                    onClick = onDownload,
                    enabled = !isDownloading
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isDownloading) AppStringsProvider.current().downloading else AppStringsProvider.current().updateNow)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(AppStringsProvider.current().btnOk)
                }
            }
        },
        dismissButton = {
            if (updateInfo.hasUpdate) {
                TextButton(onClick = onDismiss) {
                    Text(AppStringsProvider.current().updateLater)
                }
            }
        }
    )
}

/**
 * Note
 */
@Composable
private fun ContactItem(
    icon: ImageVector,
    label: String,
    value: String,
    description: String,
    onCopy: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (com.webtoapp.ui.theme.LocalIsDarkTheme.current) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(weight = 1f, fill = true)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            value,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
            
            FilledTonalIconButton(onClick = onCopy) {
                Icon(
                    Icons.Default.ContentCopy,
                    AppStringsProvider.current().copy,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Note
 */
@Composable
private fun ContactItemWithLink(
    context: Context,
    icon: ImageVector,
    label: String,
    value: String,
    description: String,
    link: String,
    onCopy: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // open
                try {
                    context.openUrl(link)
                } catch (e: Exception) {
                    Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = if (com.webtoapp.ui.theme.LocalIsDarkTheme.current) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(weight = 1f, fill = true)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            value,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
            
            Row {
                // Copybutton
                FilledTonalIconButton(onClick = onCopy) {
                    Icon(
                        Icons.Default.ContentCopy,
                        AppStringsProvider.current().copy,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                // open button
                FilledTonalIconButton(
                    onClick = {
                        try {
                            context.openUrl(link)
                        } catch (e: Exception) {
                            Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        AppStringsProvider.current().openAction,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * version
 */
@Composable
private fun VersionSection(
    version: String,
    isLatest: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                version,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            if (isLatest) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = AppColors.Success
                ) {
                    Text(
                        AppStringsProvider.current().latestTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        content()
    }
}

/**
 * update- emoji, Material Icon
 */
@Composable
private fun ChangeItem(emoji: String, text: String) {
    val iconMap = mapOf(
        "feature" to Icons.Outlined.AutoAwesome,
        "improve" to Icons.Outlined.FitnessCenter,
        "bugfix" to Icons.Outlined.BugReport,
        "design" to Icons.Outlined.Palette,
        "security" to Icons.Outlined.Lock,
        "save" to Icons.Outlined.Save,
        "mobile" to Icons.Outlined.PhoneAndroid,
        "celebrate" to Icons.Outlined.Celebration,
        "i18n" to Icons.Outlined.Language,
        "upload" to Icons.Outlined.Upload,
        "module" to Icons.Outlined.ViewModule,
        "lock" to Icons.Outlined.Lock,
        "linux" to Icons.Outlined.Terminal,
        "framework" to Icons.Outlined.Code,
        "web" to Icons.Outlined.Language,
        "play" to Icons.Filled.PlayArrow,
        "extension" to Icons.Outlined.Extension,
        "ai" to Icons.Outlined.SmartToy,
        "library" to Icons.AutoMirrored.Outlined.MenuBook,
        "music" to Icons.Outlined.MusicNote,
        "announce" to Icons.Outlined.Campaign,
    )
    val icon = iconMap[emoji] ?: Icons.Outlined.Circle
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Note
 */
private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "${label} ${AppStringsProvider.current().copied}", Toast.LENGTH_SHORT).show()
}

/**
 * button- card button( iconversion)
 */
@Composable
private fun SocialMediaButton(
    modifier: Modifier = Modifier,
    label: String,
    subtitle: String,
    backgroundColor: Color,
    iconText: String,
    link: String,
    context: Context
) {
    Surface(
        modifier = modifier
            .height(80.dp)
            .clickable {
                try {
                    context.openUrl(link)
                } catch (e: Exception) {
                    Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
                }
            },
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = iconText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

/**
 * button- card button( AIiconversion)
 */
@Composable
private fun SocialMediaButton(
    modifier: Modifier = Modifier,
    label: String,
    subtitle: String,
    backgroundColor: Color,
    iconRes: Int,
    link: String,
    context: Context
) {
    Surface(
        modifier = modifier
            .height(80.dp)
            .clickable {
                try {
                    context.openUrl(link)
                } catch (e: Exception) {
                    Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
                }
            },
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = coil.compose.rememberAsyncImagePainter(iconRes),
                    contentDescription = label,
                    modifier = Modifier.size(24.dp),
                    tint = Color.White
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

/**
 * Contact Card Component
 */
@Composable
private fun ContactCardCompact(
    context: Context,
    iconText: String,
    iconColor: Color,
    iconBgColor: Color,
    label: String,
    value: String,
    description: String,
    link: String,
    copyValue: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                try {
                    context.openUrl(link)
                } catch (e: Exception) {
                    Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
                }
            },
        shape = RoundedCornerShape(14.dp),
        color = if (com.webtoapp.ui.theme.LocalIsDarkTheme.current) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(weight = 1f, fill = true)
            ) {
                // Customicon
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = iconBgColor,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = iconText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = iconColor
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Copybutton
                FilledTonalIconButton(
                    onClick = { copyToClipboard(context, label, copyValue) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        AppStringsProvider.current().copy,
                        modifier = Modifier.size(16.dp)
                    )
                }
                // open button
                FilledTonalIconButton(
                    onClick = {
                        try {
                            context.openUrl(link)
                        } catch (e: Exception) {
                            Toast.makeText(context, AppStringsProvider.current().cannotOpenLink, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        AppStringsProvider.current().openAction,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Note
 */
@Composable
private fun LegalSection(
    title: String,
    content: String
) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
    }
}


