package com.webtoapp.ui.screens.create.webview.cards.system

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.webtoapp.core.ads.AdConstants
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.data.model.webapp.config.AdConfig
import com.webtoapp.ui.animation.CardCollapseTransition
import com.webtoapp.ui.animation.CardExpandTransition
import com.webtoapp.ui.components.EnhancedElevatedCard
import com.webtoapp.ui.components.PremiumSwitch
import com.webtoapp.ui.components.PremiumTextField
import com.webtoapp.ui.viewmodel.EditState

@Composable
private fun SystemCardFeatureIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (enabled) activeColor.copy(alpha = 0.1f)
                else MaterialTheme.colorScheme.surfaceVariant
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun AdMobCard(
    editState: EditState,
    onEnabledChange: (Boolean) -> Unit,
    onConfigChange: (AdConfig) -> Unit
) {
    val adConfig = editState.adConfig
    val strings = AppStringsProvider.current()
    val isDark = com.webtoapp.ui.theme.LocalIsDarkTheme.current
    val clipboard = LocalClipboardManager.current

    EnhancedElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    SystemCardFeatureIcon(
                        icon = Icons.Outlined.AdsClick,
                        enabled = editState.adsEnabled
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.admobSettings,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = strings.admobHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
                PremiumSwitch(
                    checked = editState.adsEnabled,
                    onCheckedChange = onEnabledChange
                )
            }

            // Expandable content
            AnimatedVisibility(
                visible = editState.adsEnabled,
                enter = CardExpandTransition,
                exit = CardCollapseTransition
            ) {
                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Safe Test Mode Toggle + 1-Tap Official Test IDs Fill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Science,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.admobTestMode,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        PremiumSwitch(
                            checked = adConfig.testMode,
                            onCheckedChange = { onConfigChange(adConfig.copy(testMode = it)) }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            onConfigChange(
                                adConfig.copy(
                                    appId = AdConstants.APP_ID,
                                    bannerId = AdConstants.BANNER_ID,
                                    interstitialId = AdConstants.INTERSTITIAL_ID,
                                    splashId = AdConstants.SPLASH_ID,
                                    rewardedId = AdConstants.REWARDED_ID
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = strings.admobFillTestIds)
                    }

                    // AdMob App ID (always required for real ads)
                    PremiumTextField(
                        value = adConfig.appId,
                        onValueChange = { onConfigChange(adConfig.copy(appId = it.trim())) },
                        label = { Text(strings.admobAppId) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX") }
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    // Banner Ad Section
                    AdTypeSection(
                        icon = Icons.Outlined.ViewCarousel,
                        title = strings.enableBannerAds,
                        enabled = adConfig.bannerEnabled,
                        isDark = isDark,
                        onToggle = { onConfigChange(adConfig.copy(bannerEnabled = it)) }
                    ) {
                        PremiumTextField(
                            value = adConfig.bannerId,
                            onValueChange = { onConfigChange(adConfig.copy(bannerId = it.trim())) },
                            label = { Text(strings.admobBannerId) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("ca-app-pub-XXXXXXXX/XXXXXXXXXX") }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.admobBannerPosition,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            listOf("BOTTOM" to strings.admobBannerBottom, "TOP" to strings.admobBannerTop).forEach { (pos, label) ->
                                FilterChip(
                                    selected = adConfig.bannerPosition.equals(pos, ignoreCase = true),
                                    onClick = { onConfigChange(adConfig.copy(bannerPosition = pos)) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    // Interstitial Ad Section
                    AdTypeSection(
                        icon = Icons.Outlined.OpenInFull,
                        title = strings.enableInterstitialAds,
                        enabled = adConfig.interstitialEnabled,
                        isDark = isDark,
                        onToggle = { onConfigChange(adConfig.copy(interstitialEnabled = it)) }
                    ) {
                        PremiumTextField(
                            value = adConfig.interstitialId,
                            onValueChange = { onConfigChange(adConfig.copy(interstitialId = it.trim())) },
                            label = { Text(strings.admobInterstitialId) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("ca-app-pub-XXXXXXXX/XXXXXXXXXX") }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PremiumTextField(
                            value = if (adConfig.interstitialCooldownSeconds == 0) "" else adConfig.interstitialCooldownSeconds.toString(),
                            onValueChange = { input ->
                                val sec = if (input.isEmpty()) 0 else input.toIntOrNull()?.coerceIn(0, 3600) ?: adConfig.interstitialCooldownSeconds
                                onConfigChange(adConfig.copy(interstitialCooldownSeconds = sec))
                            },
                            label = { Text(strings.admobInterstitialCooldown) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = { Text("0") }
                        )
                    }

                    // Rewarded Ad Section (NEW)
                    AdTypeSection(
                        icon = Icons.Outlined.CardGiftcard,
                        title = strings.enableRewardedAds,
                        enabled = adConfig.rewardedEnabled,
                        isDark = isDark,
                        onToggle = { onConfigChange(adConfig.copy(rewardedEnabled = it)) }
                    ) {
                        PremiumTextField(
                            value = adConfig.rewardedId,
                            onValueChange = { onConfigChange(adConfig.copy(rewardedId = it.trim())) },
                            label = { Text(strings.admobRewardedId) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("ca-app-pub-XXXXXXXX/XXXXXXXXXX") }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val jsSnippet = "window.NativeBridge.showRewardedAd('onReward')"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.admobRewardedJsHint,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(jsSnippet)) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy JS trigger",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Splash (App Open) Ad Section
                    AdTypeSection(
                        icon = Icons.Outlined.Campaign,
                        title = strings.enableSplashAds,
                        enabled = adConfig.splashEnabled,
                        isDark = isDark,
                        onToggle = { onConfigChange(adConfig.copy(splashEnabled = it)) }
                    ) {
                        PremiumTextField(
                            value = adConfig.splashId,
                            onValueChange = { onConfigChange(adConfig.copy(splashId = it.trim())) },
                            label = { Text(strings.admobSplashId) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("ca-app-pub-XXXXXXXX/XXXXXXXXXX") }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PremiumTextField(
                            value = if (adConfig.splashDuration == 0) "" else adConfig.splashDuration.toString(),
                            onValueChange = { input ->
                                val dur = input.toIntOrNull() ?: 3
                                onConfigChange(adConfig.copy(splashDuration = dur))
                            },
                            label = { Text(strings.admobSplashDuration) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = { Text("3") }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Individual ad type row with toggle + animated ID field.
 */
@Composable
private fun AdTypeSection(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    enabled: Boolean,
    isDark: Boolean,
    onToggle: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    val sectionBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(sectionBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (enabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            PremiumSwitch(
                checked = enabled,
                onCheckedChange = onToggle
            )
        }

        // Animated expand for ID input field
        AnimatedVisibility(
            visible = enabled,
            enter = CardExpandTransition,
            exit = CardCollapseTransition
        ) {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                content()
            }
        }
    }
}
