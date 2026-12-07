package com.webtoapp.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webtoapp.BuildConfig
import com.webtoapp.core.auth.AuthResult
import com.webtoapp.core.cloud.CloudApiClient
import com.webtoapp.core.cloud.model.AnnouncementData
import com.webtoapp.core.i18n.AppLanguage
import com.webtoapp.core.i18n.Strings
import com.webtoapp.core.logging.AppLogger
import com.webtoapp.core.notification.NotificationFcmManager
import com.webtoapp.core.notification.NotificationFcmService
import com.webtoapp.core.notification.PushNotificationHelper
import com.webtoapp.ui.design.WtaAlertDialog
import com.webtoapp.ui.viewmodel.AuthState
import com.webtoapp.ui.viewmodel.CloudViewModel
import com.webtoapp.ui.viewmodel.CommunityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFS_CLOUD_SYNC = "studio_cloud_sync_prefs"
private const val KEY_DISMISSED_ANNOUNCEMENTS = "dismissed_announcement_ids"
private const val KEY_NOTIFIED_PUSH_IDS = "notified_push_ids"
private const val RESUME_SYNC_DEBOUNCE_MS = 15_000L

@Composable
fun StartupCloudSync(
    cloudViewModel: CloudViewModel,
    communityViewModel: CommunityViewModel,
    cloudApiClient: CloudApiClient,
    authState: AuthState,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val versionInfo = remember(appContext) { com.webtoapp.core.host.AppVersionInfo.read(appContext) }
    val prefs = remember(appContext) {
        appContext.getSharedPreferences(PREFS_CLOUD_SYNC, Context.MODE_PRIVATE)
    }

    var lastSyncAt by remember { mutableLongStateOf(0L) }
    var dismissedIds by remember {
        mutableStateOf(loadIdSet(prefs, KEY_DISMISSED_ANNOUNCEMENTS))
    }

    val announcements by cloudViewModel.announcements.collectAsStateWithLifecycle()

    fun triggerSync(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastSyncAt < RESUME_SYNC_DEBOUNCE_MS) return
        lastSyncAt = now
        AppLogger.i("StartupCloudSync", "triggerSync: version=${versionInfo.name}, force=$force, auth=${authState::class.simpleName}")
        cloudViewModel.loadAnnouncements(versionInfo.name)

        if (authState is AuthState.LoggedIn) {
            communityViewModel.loadUnreadCount()
            scope.launch {
                val unreadResult = withContext(Dispatchers.IO) {
                    cloudApiClient.listNotifications(page = 1, size = 10, unreadOnly = true)
                }
                if (unreadResult is AuthResult.Success) {
                    val items = unreadResult.data.first
                    val seenIds = loadIdSet(prefs, KEY_NOTIFIED_PUSH_IDS).toMutableSet()
                    var addedNew = false
                    items.forEach { item ->
                        if (item.id > 0 && item.id !in seenIds) {
                            seenIds.add(item.id)
                            addedNew = true
                            val isBroadcastPush = item.type in setOf("system", "info", "announcement", "update", "promotion")
                            if (isBroadcastPush) {
                                PushNotificationHelper.ensureChannel(
                                    context = appContext,
                                    channelId = NotificationFcmService.CHANNEL_ID,
                                    channelName = Strings.fcmNotificationChannelName,
                                    channelDescription = Strings.fcmNotificationChannelDescription
                                )
                                PushNotificationHelper.show(
                                    context = appContext,
                                    channelId = NotificationFcmService.CHANNEL_ID,
                                    title = item.title?.ifBlank { null } ?: Strings.genericNotificationLabel,
                                    body = item.content.orEmpty(),
                                    notificationId = 50_000 + item.id
                                )
                            }
                        }
                    }
                    if (addedNew) {
                        saveIdSet(prefs, KEY_NOTIFIED_PUSH_IDS, seenIds.toList().takeLast(100).toSet())
                        communityViewModel.loadNotifications()
                    }
                }
            }
        }
    }

    LaunchedEffect(authState) {
        triggerSync(force = true)
        if (!BuildConfig.FDROID && authState is AuthState.LoggedIn) {
            val topics = buildList {
                add("all_users")
                val plan = authState.user.proPlan.lowercase()
                when {
                    authState.user.isPro && plan.startsWith("ultra") -> {
                        add("tier_pro")
                        add("tier_ultra")
                    }
                    authState.user.isPro -> add("tier_pro")
                    else -> add("tier_free")
                }
            }
            NotificationFcmManager.registerStudioFcm(
                context = appContext,
                config = NotificationFcmManager.FcmConfig(
                    projectId = BuildConfig.STUDIO_FCM_PROJECT_ID,
                    applicationId = BuildConfig.STUDIO_FCM_APP_ID,
                    apiKey = BuildConfig.STUDIO_FCM_API_KEY,
                    senderId = BuildConfig.STUDIO_FCM_SENDER_ID,
                    appName = "WebToApp"
                ),
                topics = topics
            ) { token ->
                scope.launch(Dispatchers.IO) {
                    runCatching { cloudApiClient.registerUserFcmToken(token) }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, authState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                triggerSync(force = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeAnnouncement = remember(announcements, dismissedIds) {
        announcements.firstOrNull { it.id !in dismissedIds }
    }

    LaunchedEffect(announcements, dismissedIds, activeAnnouncement) {
        AppLogger.i(
            "StartupCloudSync",
            "announcements=${announcements.size} ids=${announcements.map { "${it.id}:${it.type}" }} dismissed=$dismissedIds active=${activeAnnouncement?.id}"
        )
    }

    if (activeAnnouncement != null) {
        val dismissAnnouncement: () -> Unit = {
            if (activeAnnouncement.dismissible) {
                val updated = dismissedIds + activeAnnouncement.id
                dismissedIds = updated
                saveIdSet(prefs, KEY_DISMISSED_ANNOUNCEMENTS, updated)
            }
        }
        val openAction: ((String) -> Unit)? = activeAnnouncement.actionUrl
            ?.trim()
            ?.takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            ?.let { safeUrl ->
                { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
            }
        val openActionLabel = activeAnnouncement.actionText
            ?: if (Strings.lang == AppLanguage.HINDI) "खोलें" else "Open Link"
        val bodyText = resolveAnnouncementBody(activeAnnouncement)

        when (activeAnnouncement.type.lowercase()) {
            "banner" -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visible = true,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        enter = fadeIn() + slideInVertically { -it / 2 },
                        exit = fadeOut() + slideOutVertically { -it / 2 }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 6.dp,
                            shadowElevation = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Campaign,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    if (activeAnnouncement.title.isNotBlank()) {
                                        Text(
                                            text = activeAnnouncement.title.trim(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (bodyText.isNotBlank()) {
                                        Text(
                                            text = bodyText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (openAction != null && !activeAnnouncement.actionUrl.isNullOrBlank()) {
                                    TextButton(onClick = {
                                        openAction(activeAnnouncement.actionUrl)
                                        dismissAnnouncement()
                                    }) {
                                        Text(openActionLabel)
                                    }
                                }
                                if (activeAnnouncement.dismissible) {
                                    IconButton(onClick = dismissAnnouncement, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.Close, contentDescription = Strings.close, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "fullscreen" -> {
                Dialog(
                    onDismissRequest = { if (activeAnnouncement.dismissible) dismissAnnouncement() },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false,
                        dismissOnBackPress = activeAnnouncement.dismissible,
                        dismissOnClickOutside = activeAnnouncement.dismissible
                    )
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .heightIn(max = 560.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Campaign,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = activeAnnouncement.title.trim(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = bodyText,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (openAction != null && !activeAnnouncement.actionUrl.isNullOrBlank()) {
                                    TextButton(onClick = {
                                        openAction(activeAnnouncement.actionUrl)
                                        dismissAnnouncement()
                                    }) {
                                        Icon(Icons.Outlined.OpenInNew, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(openActionLabel)
                                    }
                                }
                                if (activeAnnouncement.dismissible) {
                                    Button(onClick = dismissAnnouncement) {
                                        Text(Strings.close)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                WtaAlertDialog(
                    onDismissRequest = { if (activeAnnouncement.dismissible) dismissAnnouncement() },
                    icon = Icons.Outlined.Campaign,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = activeAnnouncement.title.trim().ifBlank {
                        if (Strings.lang == AppLanguage.HINDI) "घोषणा" else "Announcement"
                    },
                    content = {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            if (bodyText.isNotBlank()) {
                                Text(
                                    text = bodyText,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    },
                    confirmButton = {
                        if (activeAnnouncement.dismissible) {
                            TextButton(onClick = dismissAnnouncement) {
                                Text(Strings.close)
                            }
                        }
                    },
                    dismissButton = if (openAction != null && !activeAnnouncement.actionUrl.isNullOrBlank()) {
                        {
                            TextButton(onClick = {
                                openAction(activeAnnouncement.actionUrl)
                                dismissAnnouncement()
                            }) {
                                Text(openActionLabel)
                            }
                        }
                    } else null
                )
            }
        }
    }
}

private fun resolveAnnouncementBody(item: AnnouncementData): String {
    val primary = item.content.trim()
    val english = item.contentEn?.trim().orEmpty()
    val hasCjk = primary.any { it.code in 0x4E00..0x9FFF }
    return when {
        primary.isBlank() && english.isNotBlank() -> english
        hasCjk && Strings.lang != AppLanguage.CHINESE && english.isNotBlank() -> english
        else -> primary
    }
}

private fun loadIdSet(prefs: android.content.SharedPreferences, key: String): Set<Int> {
    return prefs.getStringSet(key, emptySet())
        .orEmpty()
        .mapNotNull { it.toIntOrNull() }
        .toSet()
}

private fun saveIdSet(prefs: android.content.SharedPreferences, key: String, ids: Set<Int>) {
    prefs.edit().putStringSet(key, ids.map { it.toString() }.toSet()).apply()
}
