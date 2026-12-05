package com.webtoapp.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webtoapp.R
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.core.i18n.LanguageManager
import com.webtoapp.ui.components.EnhancedElevatedCard
import com.webtoapp.ui.components.GlassmorphicHeader
import com.webtoapp.ui.components.LanguageSelectionDialog
import com.webtoapp.ui.components.ThemeSelectorDialog
import com.webtoapp.ui.theme.ThemeManager
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * " " Tab- & settings
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    onOpenAiCoding: () -> Unit = {},
    onOpenAiSettings: () -> Unit = {},

    onOpenBrowserKernel: () -> Unit = {},
    onOpenHostsAdBlock: () -> Unit = {},
    onOpenAppModifier: () -> Unit = {},
    onOpenExtensionModules: () -> Unit = {},
    onOpenLinuxEnvironment: () -> Unit = {},
    onOpenRuntimeDeps: () -> Unit = {},
    onOpenPortManager: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
) {
    val languageManager: LanguageManager = koinInject()
    val themeManager: ThemeManager = koinInject()
    val currentThemeType by themeManager.themeTypeFlow.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = AppStringsProvider.currentLanguage,
            onLanguageSelected = { lang ->
                scope.launch {
                    languageManager.setLanguage(lang)
                    showLanguageDialog = false
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
    if (showThemeDialog) {
        ThemeSelectorDialog(
            onDismiss = { showThemeDialog = false },
            themeManager = themeManager
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        AppStringsProvider.current().tabMore,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                GlassmorphicHeader(
                    title = "Studio Tools & Engine",
                    subtitle = "Active Theme: ${currentThemeType.getDisplayName()}",
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = Color.White
                        )
                    },
                    action = {
                        FilledTonalIconButton(onClick = { showThemeDialog = true }) {
                            Icon(Icons.Outlined.Palette, contentDescription = "Theme Studio")
                        }
                    }
                )

                // AI
                MoreSectionTitle(AppStringsProvider.current().moreSectionAiTools)
                MoreMenuCard {
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuAiCoding,
                        icon = Icons.Outlined.Code,
                        badge = "AI",
                        onClick = onOpenAiCoding
                    )
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuAiSettings,
                        icon = Icons.Outlined.Settings,
                        onClick = onOpenAiSettings
                    )
                }

                // Note
                MoreSectionTitle(AppStringsProvider.current().moreSectionDevTools)
                MoreMenuCard {
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuExtensionModules,
                        icon = Icons.Outlined.Extension,
                        badge = "JS/CSS",
                        onClick = onOpenExtensionModules
                    )
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuAppModifier,
                        icon = Icons.Outlined.Build,
                        onClick = onOpenAppModifier
                    )
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuLinuxEnvironment,
                        icon = Icons.Outlined.Terminal,
                        onClick = onOpenLinuxEnvironment
                    )
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuRuntimeDeps,
                        icon = Icons.Outlined.Storage,
                        onClick = onOpenRuntimeDeps
                    )
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuPortManager,
                        icon = Icons.Outlined.Router,
                        onClick = onOpenPortManager
                    )
                }

                // & network
                MoreSectionTitle(AppStringsProvider.current().moreSectionBrowser)
                MoreMenuCard {
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuBrowserKernel,
                        icon = Icons.Outlined.Language,
                        badge = "Engine",
                        onClick = onOpenBrowserKernel
                    )
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuHostsAdBlock,
                        icon = Icons.Outlined.Security,
                        onClick = onOpenHostsAdBlock
                    )
                }

                // Appearance & Data
                MoreSectionTitle(AppStringsProvider.current().moreSectionAppearance)
                MoreMenuCard {
                    MoreMenuItem(
                        title = "Theme Studio",
                        icon = Icons.Outlined.Palette,
                        badge = currentThemeType.icon,
                        onClick = { showThemeDialog = true }
                    )
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuStats,
                        icon = Icons.Outlined.BarChart,
                        onClick = onOpenStats
                    )
                    MoreMenuItem(
                        title = stringResource(R.string.language_settings),
                        icon = Icons.Outlined.Translate,
                        onClick = { showLanguageDialog = true }
                    )
                }

                // Note
                MoreMenuCard {
                    MoreMenuItem(
                        title = AppStringsProvider.current().menuAbout,
                        icon = Icons.Outlined.Info,
                        onClick = onOpenAbout
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MoreSectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun MoreMenuCard(content: @Composable ColumnScope.() -> Unit) {
    EnhancedElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp),
            content = content
        )
    }
}

@Composable
private fun MoreMenuItem(
    title: String,
    icon: ImageVector,
    badge: String? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "menuItemScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(19.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        )
    }
}


