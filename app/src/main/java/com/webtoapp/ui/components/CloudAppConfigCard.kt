package com.webtoapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webtoapp.core.cloud.model.CloudProject
import com.webtoapp.core.i18n.AppStringsProvider
import com.webtoapp.data.model.CloudAppConfig
import com.webtoapp.ui.viewmodel.CloudViewModel

@Composable
fun CloudAppConfigCard(
    config: CloudAppConfig?,
    cloudViewModel: CloudViewModel,
    onConfigChange: (CloudAppConfig?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val projects by cloudViewModel.projects.collectAsStateWithLifecycle()
    val projectsLoading by cloudViewModel.projectsLoading.collectAsStateWithLifecycle()

    var expanded by remember { mutableStateOf(config?.enabled == true) }
    var enabled by remember(config) { mutableStateOf(config?.enabled == true) }
    var selectedProjectId by remember(config) { mutableStateOf(config?.projectId?.takeIf { it > 0 }) }

    LaunchedEffect(Unit) {
        cloudViewModel.loadProjects()
    }

    fun selectedProject(): CloudProject? = projects.firstOrNull { it.id == selectedProjectId }

    fun pushConfig() {
        if (!enabled) {
            onConfigChange(null)
            return
        }

        val project = selectedProject()
        onConfigChange(
            CloudAppConfig(
                enabled = true,
                projectId = project?.id ?: 0,
                projectKey = project?.projectKey ?: "",
                projectName = project?.name ?: "",
                updateCheckEnabled = config?.updateCheckEnabled ?: true,
                announcementEnabled = config?.announcementEnabled ?: true,
                remoteConfigEnabled = config?.remoteConfigEnabled ?: true,
                activationCodeEnabled = config?.activationCodeEnabled ?: false,
                statsReportEnabled = config?.statsReportEnabled ?: true,
                fcmPushEnabled = config?.fcmPushEnabled ?: false,
                remoteScriptEnabled = config?.remoteScriptEnabled ?: false,
                reportCrashes = config?.reportCrashes ?: true,
                updateCheckInterval = config?.updateCheckInterval ?: 3600,
                forceUpdateEnabled = config?.forceUpdateEnabled ?: false,
                statsReportInterval = config?.statsReportInterval ?: 3600,
            )
        )
    }

    EnhancedElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(12.dp))
                    Column {
                        Text(
                            text = "",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = selectedProject()?.name?.ifBlank { "" } ?: if (enabled) "" else "Enable",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                PremiumSwitch(
                    checked = enabled,
                    onCheckedChange = {
                        enabled = it
                        if (!it) selectedProjectId = null
                        pushConfig()
                    }
                )
            }

            AnimatedVisibility(
                visible = expanded && enabled,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "，、Announcement、Export APK。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (projectsLoading) {
                        Text(
                            text = "…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (projects.isEmpty()) {
                        Text(
                            text = "Current。Create。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        SettingsSection(title = "") {
                            projects.forEach { project ->
                                val selected = selectedProjectId == project.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedProjectId = project.id
                                            pushConfig()
                                        }
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                            else Color.Transparent
                                        )
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = project.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        project.description?.takeIf { it.isNotBlank() }?.let {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Key: ${project.projectKey}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (selected) {
                                        androidx.compose.material3.Icon(
                                            imageVector = Icons.Outlined.Link,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val effectiveConfig = config?.takeIf { enabled } ?: CloudAppConfig(enabled = true)

                    SettingsSection(title = "Enable") {
                        SettingsSwitch(
                            title = "",
                            subtitle = "VersionNotice",
                            checked = effectiveConfig.updateCheckEnabled,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(updateCheckEnabled = it)) }
                        )
                        SettingsSwitch(
                            title = "Announcement",
                            subtitle = "AnnouncementApp",
                            checked = effectiveConfig.announcementEnabled,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(announcementEnabled = it)) }
                        )
                        SettingsSwitch(
                            title = "",
                            subtitle = "ExportApp",
                            checked = effectiveConfig.remoteConfigEnabled,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(remoteConfigEnabled = it)) }
                        )
                        SettingsSwitch(
                            title = "Activation Code",
                            subtitle = "",
                            checked = effectiveConfig.activationCodeEnabled,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(activationCodeEnabled = it)) }
                        )
                        SettingsSwitch(
                            title = "",
                            subtitle = "、、",
                            checked = effectiveConfig.statsReportEnabled,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(statsReportEnabled = it)) }
                        )
                        SettingsSwitch(
                            title = "",
                            subtitle = "Enable FCM ",
                            checked = effectiveConfig.fcmPushEnabled,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(fcmPushEnabled = it)) }
                        )
                        SettingsSwitch(
                            title = "",
                            subtitle = "",
                            checked = effectiveConfig.remoteScriptEnabled,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(remoteScriptEnabled = it)) }
                        )
                        SettingsSwitch(
                            title = "",
                            subtitle = "",
                            checked = effectiveConfig.reportCrashes,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(reportCrashes = it)) }
                        )
                        SettingsSwitch(
                            title = "",
                            subtitle = "EnableVersion",
                            checked = effectiveConfig.forceUpdateEnabled,
                            onCheckedChange = { onConfigChange(effectiveConfig.copy(forceUpdateEnabled = it)) }
                        )
                    }

                    SettingsSection(title = "Current") {
                        val project = selectedProject()
                        Text(
                            text = "：${project?.name ?: effectiveConfig.projectName.ifBlank { "" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Project Key：${project?.projectKey ?: effectiveConfig.projectKey.ifBlank { "" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}



