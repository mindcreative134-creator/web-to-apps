package com.webtoapp.ui.screens

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webtoapp.core.i18n.AppLanguage
import com.webtoapp.core.i18n.Strings
import com.webtoapp.ui.design.WtaCard
import com.webtoapp.ui.design.WtaCardTone
import com.webtoapp.ui.design.WtaChip
import com.webtoapp.ui.design.WtaRadius
import com.webtoapp.ui.design.WtaScreen
import com.webtoapp.ui.design.WtaSection
import com.webtoapp.ui.design.WtaSectionDivider
import com.webtoapp.ui.design.WtaSettingCard
import com.webtoapp.ui.design.WtaSettingRow
import com.webtoapp.ui.design.WtaSpacing
import com.webtoapp.ui.design.WtaToggleRow
import com.webtoapp.ui.theme.AppAccent
import com.webtoapp.ui.theme.AppThemeType
import com.webtoapp.ui.theme.LocalThemeRevealState
import com.webtoapp.ui.theme.ThemeManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val themeManager = remember { ThemeManager.getInstance(context) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val revealState = LocalThemeRevealState.current

    val themeType by themeManager.themeTypeFlow.collectAsStateWithLifecycle()
    val accent by themeManager.accentFlow.collectAsStateWithLifecycle()
    val darkMode by themeManager.darkModeFlow.collectAsStateWithLifecycle()
    val fontSize by themeManager.fontSizeFlow.collectAsStateWithLifecycle()
    val cornerStyle by themeManager.cornerStyleFlow.collectAsStateWithLifecycle()
    val enableAnimations by themeManager.enableAnimationsFlow.collectAsStateWithLifecycle()
    val enableHaptics by themeManager.enableHapticsFlow.collectAsStateWithLifecycle()
    val animSpeed by themeManager.animationSpeedFlow.collectAsStateWithLifecycle()

    val accentOptions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AppAccent.entries.toList()
        } else {
            AppAccent.entries.filter { it != AppAccent.DYNAMIC }
        }
    }

    val systemDark = isSystemInDarkTheme()
    val swatchDark = when (darkMode) {
        ThemeManager.DarkModeSettings.SYSTEM -> systemDark
        ThemeManager.DarkModeSettings.LIGHT -> false
        ThemeManager.DarkModeSettings.DARK -> true
    }
    val dynamicSwatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val scheme = if (swatchDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        scheme.primary to scheme.tertiary
    } else {
        null
    }

    WtaScreen(title = Strings.uiConfig, onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = WtaSpacing.ScreenHorizontal,
                    vertical = WtaSpacing.ScreenVertical
                ),
            verticalArrangement = Arrangement.spacedBy(WtaSpacing.SectionGap)
        ) {
            val isHindi = Strings.lang == AppLanguage.HINDI
            WtaSection(
                title = if (isHindi) "स्टूडियो थीम गैलरी" else "CreativeMind Studio Themes",
                description = if (isHindi) "ऐप का पूरा लुक, ग्रेडिएंट बैकग्राउंड और कार्ड स्टाइल चुनें" else "Choose the signature visual style, ambient mesh, and palette"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppThemeType.entries.forEach { preset ->
                        var cardCenter by remember { mutableStateOf(Offset.Zero) }
                        val selected = themeType == preset
                        StudioThemePreviewCard(
                            preset = preset,
                            selected = selected,
                            isDarkPreview = swatchDark,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                cardCenter = Offset(
                                    pos.x + coords.size.width / 2f,
                                    pos.y + coords.size.height / 2f
                                )
                            },
                            onClick = {
                                val activity = context as? Activity
                                if (revealState != null && enableAnimations && cardCenter != Offset.Zero) {
                                    revealState.triggerReveal(
                                        center = cardCenter,
                                        switchToDark = swatchDark,
                                        view = view,
                                        window = activity?.window
                                    ) {
                                        scope.launch {
                                            themeManager.setThemeType(preset)
                                            themeManager.setAccent(AppAccent.THEME_DEFAULT)
                                        }
                                    }
                                } else {
                                    scope.launch {
                                        themeManager.setThemeType(preset)
                                        themeManager.setAccent(AppAccent.THEME_DEFAULT)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            WtaSection(
                title = Strings.settingsThemeColor,
                description = Strings.settingsThemeColorDesc
            ) {
                WtaSettingCard {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = WtaSpacing.RowHorizontal,
                                vertical = WtaSpacing.RowVertical
                            ),
                        horizontalArrangement = Arrangement.spacedBy(WtaSpacing.Medium),
                        verticalArrangement = Arrangement.spacedBy(WtaSpacing.Medium)
                    ) {
                        accentOptions.forEach { option ->
                            AccentSwatch(
                                accent = option,
                                selected = accent == option,
                                dynamicColors = if (option == AppAccent.DYNAMIC) dynamicSwatch else null,
                                onClick = {
                                    scope.launch { themeManager.setAccent(option) }
                                }
                            )
                        }
                    }
                }
            }

            WtaSection(title = Strings.settingsDarkMode) {
                WtaSettingCard {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = WtaSpacing.RowHorizontal,
                                vertical = WtaSpacing.RowVertical
                            ),
                        horizontalArrangement = Arrangement.spacedBy(WtaSpacing.Small),
                        verticalArrangement = Arrangement.spacedBy(WtaSpacing.Small)
                    ) {
                        ThemeManager.DarkModeSettings.entries.forEach { mode ->
                            WtaChip(
                                selected = darkMode == mode,
                                onClick = {
                                    scope.launch { themeManager.setDarkMode(mode) }
                                },
                                label = mode.getDisplayName()
                            )
                        }
                    }
                }
            }

            WtaSection(title = Strings.settingsInterface) {
                WtaSettingCard {
                    WtaSettingRow(title = Strings.fontSizeTitle) {
                    }
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = WtaSpacing.RowHorizontal,
                                vertical = WtaSpacing.Small
                            ),
                        horizontalArrangement = Arrangement.spacedBy(WtaSpacing.Small),
                        verticalArrangement = Arrangement.spacedBy(WtaSpacing.Small)
                    ) {
                        ThemeManager.FontSize.entries.forEach { size ->
                            WtaChip(
                                selected = fontSize == size,
                                onClick = {
                                    scope.launch { themeManager.setFontSize(size) }
                                },
                                label = size.getDisplayName()
                            )
                        }
                    }
                    WtaSectionDivider()
                    WtaSettingRow(title = Strings.cornerStyleTitle) {
                    }
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = WtaSpacing.RowHorizontal,
                                vertical = WtaSpacing.Small
                            ),
                        horizontalArrangement = Arrangement.spacedBy(WtaSpacing.Small),
                        verticalArrangement = Arrangement.spacedBy(WtaSpacing.Small)
                    ) {
                        ThemeManager.CornerStyle.entries.forEach { style ->
                            WtaChip(
                                selected = cornerStyle == style,
                                onClick = {
                                    scope.launch { themeManager.setCornerStyle(style) }
                                },
                                label = style.getDisplayName()
                            )
                        }
                    }
                }
            }

            WtaSection(title = Strings.settingsAnimation) {
                WtaSettingCard {
                    WtaToggleRow(
                        title = Strings.animEnableAll,
                        checked = enableAnimations,
                        onCheckedChange = {
                            scope.launch { themeManager.setEnableAnimations(it) }
                        }
                    )
                    WtaSectionDivider()
                    WtaSettingRow(
                        title = Strings.animSpeedTitle,
                        enabled = enableAnimations
                    ) {
                    }
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = WtaSpacing.RowHorizontal,
                                vertical = WtaSpacing.Small
                            ),
                        horizontalArrangement = Arrangement.spacedBy(WtaSpacing.Small),
                        verticalArrangement = Arrangement.spacedBy(WtaSpacing.Small)
                    ) {
                        ThemeManager.AnimationSpeed.entries.forEach { speed ->
                            WtaChip(
                                selected = animSpeed == speed,
                                onClick = {
                                    scope.launch { themeManager.setAnimationSpeed(speed) }
                                },
                                label = speed.getDisplayName(),
                                enabled = enableAnimations
                            )
                        }
                    }
                    WtaSectionDivider()
                    WtaToggleRow(
                        title = Strings.animHaptics,
                        checked = enableHaptics,
                        enabled = enableAnimations,
                        onCheckedChange = {
                            scope.launch { themeManager.setEnableHaptics(it) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AccentSwatch(
    accent: AppAccent,
    selected: Boolean,
    dynamicColors: Pair<Color, Color>?,
    onClick: () -> Unit
) {
    val ringColor = MaterialTheme.colorScheme.primary
    val swatchPrimary = dynamicColors?.first ?: accent.swatchPrimary
    val swatchSecondary = dynamicColors?.second ?: accent.swatchSecondary
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = WtaSpacing.Tiny),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .then(
                        if (selected) {
                            Modifier.border(2.5.dp, ringColor, CircleShape)
                        } else {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        }
                    )
            ) {
                drawArc(
                    color = swatchPrimary,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true
                )
                drawArc(
                    color = swatchSecondary,
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = true
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(color = Color.Black.copy(alpha = 0.45f))
                    }
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = Color.White
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(WtaSpacing.Tiny))
        Text(
            text = accent.getDisplayName(),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StudioThemePreviewCard(
    preset: AppThemeType,
    selected: Boolean,
    isDarkPreview: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = if (isDarkPreview) preset.previewSurfaceDark else preset.previewSurfaceLight
    val cardBg = if (isDarkPreview) Color(0xFF1A192B) else Color.White
    val onText = if (isDarkPreview) Color(0xFFF3F4F6) else Color(0xFF151226)
    val rimColor = if (selected) preset.previewPrimary else MaterialTheme.colorScheme.outlineVariant
    WtaCard(
        onClick = onClick,
        modifier = modifier.width(142.dp),
        tone = if (selected) WtaCardTone.Highlighted else WtaCardTone.Surface,
        shape = RoundedCornerShape(WtaRadius.Card),
        border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, rimColor),
        contentPadding = PaddingValues(10.dp),
        pressScale = 0.96f
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(preset.previewPrimary, preset.previewSecondary)
                                    )
                                )
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(preset.previewPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(cardBg)
                            .border(
                                1.dp,
                                preset.previewPrimary.copy(alpha = 0.25f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(preset.previewPrimary)
                            )
                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(onText.copy(alpha = 0.28f))
                            )
                        }
                    }
                }
            }
            Text(
                text = preset.getDisplayName(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.getDescription(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
