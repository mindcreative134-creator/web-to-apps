package com.webtoapp.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.webtoapp.core.i18n.AppLanguage
import com.webtoapp.core.i18n.Strings
import com.webtoapp.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class DumpFilter { ALL, ERRORS_WARN, NETWORK_CRASH }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticDumpScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isHindi = Strings.lang == AppLanguage.HINDI

    var refreshTick by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(DumpFilter.ALL) }
    var health by remember { mutableStateOf<AppLogger.LogHealthSummary?>(null) }
    var fullDump by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(refreshTick) {
        isLoading = true
        val (h, d) = withContext(Dispatchers.IO) {
            AppLogger.analyzeLogHealth() to AppLogger.buildDiagnosticDump(context)
        }
        health = h
        fullDump = d
        isLoading = false
    }

    val displayedText = remember(fullDump, filter) {
        if (fullDump.isBlank()) return@remember ""
        when (filter) {
            DumpFilter.ALL -> fullDump
            DumpFilter.ERRORS_WARN -> fullDump.lines().filter { line ->
                line.startsWith("[") || line.startsWith("=") || line.startsWith("Overall:") ||
                    line.startsWith("Fatal") || line.startsWith("Errors:") ||
                    line.contains("[E/") || line.contains("[W/") || line.contains("[F/") ||
                    line.contains("FATAL") || line.contains("Exception") || line.contains("!! ")
            }.joinToString("\n")
            DumpFilter.NETWORK_CRASH -> fullDump.lines().filter { line ->
                line.startsWith("[") || line.startsWith("=") || line.startsWith("API ") ||
                    line.startsWith("Auth ") || line.startsWith("OAuth ") ||
                    line.contains("/NETWORK]") || line.contains("[F/") || line.contains("[E/") ||
                    line.contains("OAuth", ignoreCase = true) || line.contains("HTTP", ignoreCase = true) ||
                    line.contains("!! ") || line.contains("Exception")
            }.joinToString("\n")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isHindi) "डायग्नोस्टिक डंप लॉग" else "Diagnostic Dump Log",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back)
                    }
                },
                actions = {
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = if (isHindi) "रीफ़्रेश" else "Refresh"
                        )
                    }
                    IconButton(
                        onClick = {
                            if (fullDump.isNotBlank()) {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("WebToApp Dump", fullDump))
                                Toast.makeText(
                                    context,
                                    if (isHindi) "डंप लॉग कॉपी हो गया" else "Dump log copied",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = if (isHindi) "कॉपी करें" else "Copy"
                        )
                    }
                    IconButton(
                        onClick = {
                            if (fullDump.isNotBlank()) {
                                scope.launch {
                                    val file = withContext(Dispatchers.IO) {
                                        AppLogger.exportDumpFile(context, fullDump)
                                    }
                                    if (file != null) {
                                        runCatching {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "WebToApp Diagnostic Dump")
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(
                                                    intent,
                                                    if (isHindi) "डंप लॉग शेयर करें" else "Share Dump Log"
                                                )
                                            )
                                        }.onFailure {
                                            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, fullDump.take(40_000))
                                            }
                                            context.startActivity(Intent.createChooser(fallbackIntent, "Share Dump"))
                                        }
                                    }
                                }
                            }
                        }
                    ) {
                        Icon(
                            Icons.Outlined.Share,
                            contentDescription = if (isHindi) "शेयर करें" else "Share"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            health?.let { summary ->
                val statusColor = if (summary.isHealthy) {
                    Color(0xFF10B981)
                } else if (summary.fatalCount > 0 || summary.crashFilesCount > 0) {
                    MaterialTheme.colorScheme.error
                } else {
                    Color(0xFFF59E0B)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (summary.isHealthy) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = statusColor
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    summary.isHealthy -> if (isHindi) "सब ठीक है — कोई क्रैश या एरर नहीं मिला" else "Healthy — No crash or error detected"
                                    summary.crashFilesCount > 0 || summary.fatalCount > 0 ->
                                        if (isHindi) "क्रैश या गंभीर त्रुटि मिली — नीचे विवरण देखें" else "Crash or fatal error detected — inspect below"
                                    else ->
                                        if (isHindi) "${summary.errorCount} एरर और ${summary.warnCount} चेतावनी मिली" else "${summary.errorCount} errors and ${summary.warnCount} warnings found"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isHindi) {
                                    "एरर: ${summary.errorCount} • चेतावनी: ${summary.warnCount} • क्रैश फ़ाइलें: ${summary.crashFilesCount} • लाइनें: ${summary.totalLines}"
                                } else {
                                    "Errors: ${summary.errorCount} • Warnings: ${summary.warnCount} • Crash logs: ${summary.crashFilesCount} • Lines: ${summary.totalLines}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { AppLogger.clearLogs() }
                                    refreshTick++
                                }
                            }
                        ) {
                            Text(if (isHindi) "साफ़ करें" else "Clear")
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = filter == DumpFilter.ALL,
                    onClick = { filter = DumpFilter.ALL },
                    label = { Text(if (isHindi) "पूरा डंप" else "Full Dump") }
                )
                FilterChip(
                    selected = filter == DumpFilter.ERRORS_WARN,
                    onClick = { filter = DumpFilter.ERRORS_WARN },
                    label = { Text(if (isHindi) "एरर/क्रैश" else "Errors/Crash") }
                )
                FilterChip(
                    selected = filter == DumpFilter.NETWORK_CRASH,
                    onClick = { filter = DumpFilter.NETWORK_CRASH },
                    label = { Text(if (isHindi) "नेटवर्क/OAuth" else "Network/OAuth") }
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    val vScroll = rememberScrollState()
                    val hScroll = rememberScrollState()
                    SelectionContainer {
                        Text(
                            text = displayedText.ifBlank {
                                if (isHindi) "इस फ़िल्टर के लिए कोई लॉग एंट्री नहीं मिली।" else "No log entries match this filter."
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(vScroll)
                                .horizontalScroll(hScroll)
                                .padding(12.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
