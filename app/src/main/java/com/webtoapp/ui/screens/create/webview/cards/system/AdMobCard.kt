package com.webtoapp.ui.screens.create.webview.cards.system

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.data.model.webapp.config.AdConfig
import com.webtoapp.ui.components.EnhancedElevatedCard
import com.webtoapp.ui.components.PremiumSwitch
import com.webtoapp.ui.components.PremiumTextField
import com.webtoapp.ui.viewmodel.EditState

@Composable
fun AdMobCard(
    editState: EditState,
    onEnabledChange: (Boolean) -> Unit,
    onConfigChange: (AdConfig) -> Unit
) {
    val adConfig = editState.adConfig
    val strings = AppStringsProvider.current()

    EnhancedElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SystemCardFeatureIcon(
                        icon = Icons.Outlined.AdsClick,
                        enabled = editState.adsEnabled
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.admobSettings,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                PremiumSwitch(
                    checked = editState.adsEnabled,
                    onCheckedChange = onEnabledChange
                )
            }

            SystemCardExpandContent(visible = editState.adsEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = strings.admobHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PremiumTextField(
                        value = adConfig.appId,
                        onValueChange = { onConfigChange(adConfig.copy(appId = it.trim())) },
                        label = { Text(strings.admobAppId) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // Banner
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.enableBannerAds,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            PremiumSwitch(
                                checked = adConfig.bannerEnabled,
                                onCheckedChange = { onConfigChange(adConfig.copy(bannerEnabled = it)) }
                            )
                        }
                        if (adConfig.bannerEnabled) {
                            PremiumTextField(
                                value = adConfig.bannerId,
                                onValueChange = { onConfigChange(adConfig.copy(bannerId = it.trim())) },
                                label = { Text(strings.admobBannerId) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                    }

                    // Interstitial
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.enableInterstitialAds,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            PremiumSwitch(
                                checked = adConfig.interstitialEnabled,
                                onCheckedChange = { onConfigChange(adConfig.copy(interstitialEnabled = it)) }
                            )
                        }
                        if (adConfig.interstitialEnabled) {
                            PremiumTextField(
                                value = adConfig.interstitialId,
                                onValueChange = { onConfigChange(adConfig.copy(interstitialId = it.trim())) },
                                label = { Text(strings.admobInterstitialId) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                    }

                    // Splash (App Open)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.enableSplashAds,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            PremiumSwitch(
                                checked = adConfig.splashEnabled,
                                onCheckedChange = { onConfigChange(adConfig.copy(splashEnabled = it)) }
                            )
                        }
                        if (adConfig.splashEnabled) {
                            PremiumTextField(
                                value = adConfig.splashId,
                                onValueChange = { onConfigChange(adConfig.copy(splashId = it.trim())) },
                                label = { Text(strings.admobSplashId) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            PremiumTextField(
                                value = adConfig.splashDuration.toString(),
                                onValueChange = { val dur = it.toIntOrNull() ?: 0; onConfigChange(adConfig.copy(splashDuration = dur)) },
                                label = { Text(strings.admobSplashDuration) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                    }
                }
            }
        }
    }
}
