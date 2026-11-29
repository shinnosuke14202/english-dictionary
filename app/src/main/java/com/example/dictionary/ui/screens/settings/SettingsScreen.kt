package com.example.dictionary.ui.screens.settings

import android.app.TimePickerDialog
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.preferences.SettingsManager
import com.example.dictionary.ui.components.AppCard
import com.example.dictionary.utils.HISTORY_LIST
import com.example.dictionary.utils.HISTORY_PREFS
import com.example.dictionary.utils.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }

    var isAutoAddEnabled by remember { mutableStateOf(settingsManager.isAutoAddEnabled) }
    var isNotificationEnabled by remember { mutableStateOf(settingsManager.isDailyNotificationEnabled) }
    var isCambridgeEnabled by remember { mutableStateOf(settingsManager.isCambridgeEnabled) }
    var notificationHour by remember { mutableIntStateOf(settingsManager.notificationHour) }
    var notificationMinute by remember { mutableIntStateOf(settingsManager.notificationMinute) }
    var batchSize by remember { mutableIntStateOf(settingsManager.studyBatchSize) }

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showResetProgressDialog by remember { mutableStateOf(false) }
    var showBatchSizeMenu by remember { mutableStateOf(false) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateDialogInfo by remember { mutableStateOf<com.example.dictionary.utils.UpdateInfo?>(null) }
    var showUpToDateDialog by remember { mutableStateOf(false) }

    // Launcher for Android 13+ Notification Permission
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            settingsManager.isDailyNotificationEnabled = true
            isNotificationEnabled = true
            NotificationHelper.scheduleDailyNotification(context, notificationHour, notificationMinute)
        } else {
            settingsManager.isDailyNotificationEnabled = false
            isNotificationEnabled = false
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear Search History") },
            text = { Text("Are you sure you want to remove all search history entries?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val prefs = context.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE)
                        prefs.edit().remove(HISTORY_LIST).apply()
                        showClearHistoryDialog = false
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetProgressDialog) {
        AlertDialog(
            onDismissRequest = { showResetProgressDialog = false },
            title = { Text("Reset Study Progress") },
            text = { Text("Are you sure you want to reset learning levels for all flashcards?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        CoroutineScope(Dispatchers.IO).launch {
                            val db = AppDatabase.getInstance(context)
                            val cards = db.flashcardDao().getAllFlashcards().firstOrNull()
                            cards?.forEach { card ->
                                db.flashcardDao().updateFlashcard(card.copy(repetitions = 0, interval = 0, easeFactor = 2.5))
                            }
                        }
                        showResetProgressDialog = false
                    }
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetProgressDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (updateDialogInfo != null) {
        val info = updateDialogInfo!!
        AlertDialog(
            onDismissRequest = { updateDialogInfo = null },
            title = { Text("New Version Available! 🎉") },
            text = {
                Column {
                    Text("Version ${info.versionTag} is available on GitHub Releases.", fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Release notes:\n${info.releaseNotes}", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        com.example.dictionary.utils.AppUpdateManager.openDownloadUrl(context, info.downloadUrl)
                        updateDialogInfo = null
                    }
                ) {
                    Text("Download APK")
                }
            },
            dismissButton = {
                TextButton(onClick = { updateDialogInfo = null }) { Text("Later") }
            }
        )
    }

    if (showUpToDateDialog) {
        AlertDialog(
            onDismissRequest = { showUpToDateDialog = false },
            title = { Text("App Up to Date") },
            text = { Text("You are using the latest version (${com.example.dictionary.utils.AppUpdateManager.CURRENT_VERSION_TAG}).") },
            confirmButton = {
                TextButton(onClick = { showUpToDateDialog = false }) { Text("OK") }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Section 1: Study Preferences
            Text(
                text = "Study Preferences",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            AppCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Add Searched Words", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                "Automatically add searched or viewed words to study list",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Switch(
                            checked = isAutoAddEnabled,
                            onCheckedChange = {
                                isAutoAddEnabled = it
                                settingsManager.isAutoAddEnabled = it
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Study Session Batch Size", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                "Number of cards reviewed per study round",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        Box {
                            TextButton(onClick = { showBatchSizeMenu = true }) {
                                Text("$batchSize words", fontWeight = FontWeight.Bold)
                            }

                            DropdownMenu(
                                expanded = showBatchSizeMenu,
                                onDismissRequest = { showBatchSizeMenu = false }
                            ) {
                                listOf(5, 10, 15, 20).forEach { size ->
                                    DropdownMenuItem(
                                        text = { Text("$size words") },
                                        onClick = {
                                            batchSize = size
                                            settingsManager.studyBatchSize = size
                                            showBatchSizeMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Cambridge Scraping (Deprecated)", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                "Use Cambridge Dictionary web scraping as fallback (Disabled by default due to Cloudflare)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Switch(
                            checked = isCambridgeEnabled,
                            onCheckedChange = {
                                isCambridgeEnabled = it
                                settingsManager.isCambridgeEnabled = it
                            }
                        )
                    }
                }
            }

            // Section 2: Appearance & Theme
            var currentThemeMode by remember { mutableStateOf(settingsManager.themeMode) }
            var currentColorAccent by remember { mutableStateOf(settingsManager.colorAccent) }
            var currentVoiceAccent by remember { mutableStateOf(settingsManager.voiceAccent) }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Appearance & Voice",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            AppCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Theme Mode", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (modeKey, modeName) ->
                            FilterChip(
                                selected = currentThemeMode == modeKey,
                                onClick = {
                                    currentThemeMode = modeKey
                                    settingsManager.themeMode = modeKey
                                },
                                label = { Text(modeName) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Text("Color Accent", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "INDIGO" to "Indigo",
                            "EMERALD_GREEN" to "Emerald Green",
                            "SUNSET_ORANGE" to "Sunset Orange",
                            "BERRY_VIOLET" to "Berry Violet"
                        ).forEach { (accentKey, accentName) ->
                            FilterChip(
                                selected = currentColorAccent == accentKey,
                                onClick = {
                                    currentColorAccent = accentKey
                                    settingsManager.colorAccent = accentKey
                                },
                                label = { Text(accentName) }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice Accent", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                "Default TTS pronunciation voice accent",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("US" to "US", "UK" to "UK").forEach { (accentKey, accentName) ->
                                FilterChip(
                                    selected = currentVoiceAccent == accentKey,
                                    onClick = {
                                        currentVoiceAccent = accentKey
                                        settingsManager.voiceAccent = accentKey
                                    },
                                    label = { Text(accentName) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 3: Daily Word Notification
            Text(
                text = "Daily Word Reminders",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            AppCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Word Notification", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                "Receive a daily reminder notification with a vocabulary word and definition",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Switch(
                            checked = isNotificationEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        settingsManager.isDailyNotificationEnabled = true
                                        isNotificationEnabled = true
                                        NotificationHelper.scheduleDailyNotification(context, notificationHour, notificationMinute)
                                    }
                                } else {
                                    settingsManager.isDailyNotificationEnabled = false
                                    isNotificationEnabled = false
                                    NotificationHelper.cancelDailyNotification(context)
                                }
                            }
                        )
                    }

                    if (isNotificationEnabled) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Reminder Time", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)

                            TextButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            notificationHour = hourOfDay
                                            notificationMinute = minute
                                            settingsManager.notificationHour = hourOfDay
                                            settingsManager.notificationMinute = minute
                                            NotificationHelper.scheduleDailyNotification(context, hourOfDay, minute)
                                        },
                                        notificationHour,
                                        notificationMinute,
                                        false
                                    ).show()
                                }
                            ) {
                                val timeText = String.format("%02d:%02d", notificationHour, notificationMinute)
                                Text(timeText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 3: Data Management
            Text(
                text = "Data & Storage",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            AppCard {
                Column {
                    TextButton(
                        onClick = {
                            CoroutineScope(Dispatchers.IO).launch {
                                val jsonText = com.example.dictionary.utils.BackupManager.exportVocabularyJson(context)
                                com.example.dictionary.utils.BackupManager.shareVocabularyText(context, jsonText)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Export & Share Vocabulary Backup", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    TextButton(
                        onClick = { showClearHistoryDialog = true },
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Clear Search History", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 4: About
            Text(
                text = "About",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            AppCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("English Dictionary", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Version ${com.example.dictionary.utils.AppUpdateManager.CURRENT_VERSION_TAG}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }

                        if (isCheckingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            TextButton(
                                onClick = {
                                    isCheckingUpdate = true
                                    CoroutineScope(Dispatchers.IO).launch {
                                        val info = com.example.dictionary.utils.AppUpdateManager.checkForUpdates()
                                        withContext(Dispatchers.Main) {
                                            isCheckingUpdate = false
                                            if (info != null && info.isUpdateAvailable) {
                                                updateDialogInfo = info
                                            } else {
                                                showUpToDateDialog = true
                                            }
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Check for Updates")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
