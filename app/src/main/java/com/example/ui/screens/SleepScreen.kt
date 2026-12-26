package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.alarm.PlaybackState
import com.example.data.local.AppSettings
import com.example.data.local.SleepLogEntity
import com.example.data.local.TimeUtils
import com.example.data.model.AppLanguage
import com.example.data.model.SoundPreset
import com.example.ui.components.AdminPinDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.SimpleTimePickerDialog

@Composable
fun SleepScreen(
    settings: AppSettings,
    activeSleep: SleepLogEntity?,
    recentLogs: List<SleepLogEntity>,
    playbackState: PlaybackState,
    verifyPin: suspend (String) -> Boolean,
    onUpdateSleepSchedule: (bedtimeMinutes: Int, wakeUpMinutes: Int) -> Unit,
    onToggleBedtimeMusic: (Boolean) -> Unit,
    onToggleMorningAlarm: (Boolean) -> Unit,
    onPlayBedtimeMusic: () -> Unit,
    onStopAudio: () -> Unit,
    onStartSleep: () -> Unit,
    onFinishSleep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nepali = settings.language == AppLanguage.NEPALI
    val targetMin = TimeUtils.sleepDurationMinutes(settings.bedtimeMinutes, settings.wakeUpMinutes)
    val prepMin = ((settings.bedtimeMinutes - settings.sleepPrepOffsetMinutes) + 1440) % 1440
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_sleep_night) else null

    var pendingEditTarget by remember { mutableStateOf<String?>(null) } // "bed" or "wake"
    var showPinPromptFor by remember { mutableStateOf<String?>(null) }

    showPinPromptFor?.let { target ->
        AdminPinDialog(
            title = "Unlock Sleep Schedule",
            subtitle = "Enter Admin PIN (default: 1234) to adjust the protected bedtime or wake-up alarm.",
            verifyPin = verifyPin,
            onVerified = {
                showPinPromptFor = null
                pendingEditTarget = target
            },
            onDismiss = { showPinPromptFor = null }
        )
    }

    pendingEditTarget?.let { target ->
        val isBed = target == "bed"
        SimpleTimePickerDialog(
            title = if (isBed) "Set Bedtime" else "Set Wake-Up Alarm",
            initialMinutes = if (isBed) settings.bedtimeMinutes else settings.wakeUpMinutes,
            onConfirm = { newMin ->
                if (isBed) onUpdateSleepSchedule(newMin, settings.wakeUpMinutes)
                else onUpdateSleepSchedule(settings.bedtimeMinutes, newMin)
                pendingEditTarget = null
            },
            onDismiss = { pendingEditTarget = null }
        )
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
            // Night Hero Banner
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 8.8f)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_sleep_night,
                            contentDescription = "Peaceful starry Himalayan night sky",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x330B1424), Color(0xCC0B1424))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (nepali) "निद्रा व्यवस्थापन" else "Sleep Management",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color(0xFFFBF8F3),
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = Color(0xFFF2A65A))
                            }
                            Column {
                                Text(
                                    text = TimeUtils.formatDurationMinutes(targetMin, nepali),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color(0xFFFBF8F3),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (nepali) {
                                        "लक्ष्य निद्रा समय • तयारी ${TimeUtils.formatMinutesTo12Hour(prepMin, true)}"
                                    } else {
                                        "Target sleep duration • Wind-down at ${TimeUtils.formatMinutesTo12Hour(prepMin)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD5DCE6)
                                )
                            }
                        }
                    }
                }
            }

            // Bedtime & Wake-Up Schedule Pickers
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (settings.isTimetableLocked) showPinPromptFor = "bed"
                                else pendingEditTarget = "bed"
                            }
                            .testTag("sleep_bedtime_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Bedtime", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = TimeUtils.formatMinutesTo12Hour(settings.bedtimeMinutes, nepali),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Tap to adjust", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (settings.isTimetableLocked) showPinPromptFor = "wake"
                                else pendingEditTarget = "wake"
                            }
                            .testTag("sleep_wakeup_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Wake-Up Alarm", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = TimeUtils.formatMinutesTo12Hour(settings.wakeUpMinutes, nepali),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Auto-repeats daily", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            // Sleep Session Tracking & Bedtime Music Actions
            item {
                val isPlayingBedtime = playbackState.isPlaying && playbackState.activePreset == SoundPreset.RELAXING_BEDTIME
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { if (activeSleep == null) onStartSleep() else onFinishSleep() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeSleep == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("sleep_track_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (activeSleep == null) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (activeSleep == null) {
                                    "Good Night — Start Sleep Log"
                                } else {
                                    "I'm Awake — Save Sleep Duration"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = { if (isPlayingBedtime) onStopAudio() else onPlayBedtimeMusic() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sleep_music_preview_button")
                        ) {
                            Icon(
                                imageVector = if (isPlayingBedtime) Icons.Rounded.Stop else Icons.Rounded.MusicNote,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isPlayingBedtime) "Stop Bedtime Music" else "Play Relaxing Bedtime Music")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Automatic bedtime music (09:30 PM)", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = settings.bedtimeMusicEnabled, onCheckedChange = onToggleBedtimeMusic)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Morning singing wake-up alarm", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = settings.morningSingingAlarmEnabled, onCheckedChange = onToggleMorningAlarm)
                        }
                    }
                }
            }

            item {
                SectionHeader(title = if (nepali) "दैनिक निद्रा इतिहास" else "Sleep Duration Log")
            }

            if (recentLogs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "No sleep sessions logged yet. Tap 'Good Night' before sleeping to track your 8-hour rest.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(recentLogs.take(14), key = { it.id }) { log ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.dateKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (log.wakeEndMillis != null) {
                                        "${TimeUtils.formatShortTime(log.sleepStartMillis)} → ${TimeUtils.formatShortTime(log.wakeEndMillis)}"
                                    } else {
                                        "Started ${TimeUtils.formatShortTime(log.sleepStartMillis)} (Sleeping...)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (log.wakeEndMillis != null) {
                                    TimeUtils.formatDurationMinutes(log.durationMinutes)
                                } else "Active",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (log.durationMinutes >= log.targetMinutes) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
