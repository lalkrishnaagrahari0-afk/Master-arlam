package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alarm.AlarmHealthStatus
import com.example.data.local.AppSettings
import com.example.data.local.NotificationLogEntity
import com.example.data.local.TimeUtils
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.ui.components.AdminPinDialog
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    alarmHealth: AlarmHealthStatus,
    notificationLogs: List<NotificationLogEntity>,
    verifyPin: suspend (String) -> Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onVoiceToggle: (Boolean) -> Unit,
    onSingingToggle: (Boolean) -> Unit,
    onCompletionToggle: (Boolean) -> Unit,
    onMissedToggle: (Boolean) -> Unit,
    onAlarmVolumeChange: (Float) -> Unit,
    onToggleLock: (Boolean) -> Unit,
    onChangePin: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onRescheduleNow: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsInstallSettings: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nepali = settings.language == AppLanguage.NEPALI

    var showUnlockDialog by remember { mutableStateOf(false) }
    var showVerifyOldPinForChange by remember { mutableStateOf(false) }
    var showNewPinDialog by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    if (showUnlockDialog) {
        AdminPinDialog(
            title = "Unlock Timetable",
            subtitle = "Enter Admin PIN (default: 1234) to allow timetable edits. This protects against accidental in-app changes only.",
            verifyPin = verifyPin,
            onVerified = {
                onToggleLock(false)
                showUnlockDialog = false
            },
            onDismiss = { showUnlockDialog = false }
        )
    }

    if (showVerifyOldPinForChange) {
        AdminPinDialog(
            title = "Verify Current PIN",
            subtitle = "Enter your current Admin PIN to set a new one.",
            confirmLabel = "Next",
            verifyPin = verifyPin,
            onVerified = {
                showVerifyOldPinForChange = false
                showNewPinDialog = true
            },
            onDismiss = { showVerifyOldPinForChange = false }
        )
    }

    if (showNewPinDialog) {
        AdminPinDialog(
            title = "Set New Admin PIN",
            subtitle = "Choose a 4–6 digit PIN to protect your daily timetable.",
            confirmLabel = "Save PIN",
            isSettingNewPin = true,
            onVerified = { newPin ->
                onChangePin(newPin)
                showNewPinDialog = false
            },
            onDismiss = { showNewPinDialog = false }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            icon = { Icon(Icons.Rounded.Restore, contentDescription = null) },
            title = { Text("Restore Default Timetable?") },
            text = { Text("This resets all 23 daily activities back to the original 05:30 AM – 09:30 PM student schedule and locks the timetable.") },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreDefaults()
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.testTag("confirm_restore_default_button")
                ) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { showRestoreConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notification History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (notificationLogs.isNotEmpty()) {
                        TextButton(onClick = onClearLogs) { Text("Clear") }
                    }
                }
                if (notificationLogs.isEmpty()) {
                    Text(
                        "No notifications triggered yet. Alarms will log here as they fire.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(notificationLogs.take(25), key = { it.id }) { log ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${log.eventType} • ${TimeUtils.formatShortTime(log.triggeredAtMillis)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(log.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(log.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = if (nepali) "सेटिङहरू" else "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Alarm Reliability & Permissions Health Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Alarm Reliability & Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        PermissionRow(
                            title = "Notifications Permission",
                            ok = alarmHealth.notificationsGranted,
                            actionLabel = "Grant",
                            onAction = onRequestNotificationPermission
                        )
                        PermissionRow(
                            title = "Exact Alarms Permission",
                            ok = alarmHealth.canScheduleExactAlarms,
                            actionLabel = "Allow",
                            onAction = onOpenExactAlarmSettings
                        )
                        Text(
                            text = "Scheduled offline alarms active: ${alarmHealth.scheduledCount} (restores automatically on reboot).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onRescheduleNow,
                                modifier = Modifier.weight(1f).testTag("settings_reschedule_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reschedule")
                            }
                            OutlinedButton(
                                onClick = onOpenBatterySettings,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.BatterySaver, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Battery")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenTtsInstallSettings,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("TTS Voice Packs")
                            }
                            OutlinedButton(
                                onClick = { showHistorySheet = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Log (${notificationLogs.size})")
                            }
                        }
                    }
                }
            }

            // Language & Theme
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Language & Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    label = { Text(lang.label) },
                                    modifier = Modifier.testTag("lang_chip_${lang.code}")
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                    modifier = Modifier.testTag("theme_chip_${mode.key}")
                                )
                            }
                        }
                    }
                }
            }

            // Reminders & Audio Toggles
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Notifications & Audio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ToggleRow("Daily Notifications", settings.notificationsEnabled, onNotificationsToggle)
                        ToggleRow("Nepali / English Voice", settings.voiceEnabled, onVoiceToggle)
                        ToggleRow("Singing Alarm Music", settings.singingAlarmEnabled, onSingingToggle)
                        ToggleRow("Session Completion Alerts", settings.completionReminderEnabled, onCompletionToggle)
                        ToggleRow("Missed Reminder Summary", settings.missedReminderEnabled, onMissedToggle)
                        Column(Modifier.padding(top = 4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Alarm Volume", style = MaterialTheme.typography.labelLarge)
                                Text("${(settings.alarmVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                            }
                            Slider(value = settings.alarmVolume, onValueChange = onAlarmVolumeChange, valueRange = 0.1f..1f)
                        }
                    }
                }
            }

            // Fixed Timetable Lock & Admin PIN
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (settings.isTimetableLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Timetable Lock & Admin PIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Default PIN is 1234. Protects the original timetable from accidental in-app edits only (cannot block Android system-level changes or uninstalling).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (settings.isTimetableLocked) showUnlockDialog = true
                                    else onToggleLock(true)
                                },
                                modifier = Modifier.weight(1f).testTag("settings_lock_toggle_button")
                            ) {
                                Text(if (settings.isTimetableLocked) "Unlock" else "Lock Now")
                            }
                            OutlinedButton(
                                onClick = { showVerifyOldPinForChange = true },
                                modifier = Modifier.weight(1f).testTag("settings_change_pin_button")
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Change PIN")
                            }
                        }
                        OutlinedButton(
                            onClick = { showRestoreConfirm = true },
                            modifier = Modifier.fillMaxWidth().testTag("settings_restore_default_button")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Restore Default Timetable")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PermissionRow(
    title: String,
    ok: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(title, style = MaterialTheme.typography.bodyMedium)
        }
        if (ok) {
            Text("Granted", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
        } else {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
