package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alarm.PlaybackState
import com.example.alarm.TtsStatus
import com.example.data.local.AppSettings
import com.example.data.model.AppLanguage
import com.example.data.model.SoundPreset
import com.example.data.model.VoiceGender
import com.example.ui.components.SectionHeader

@Composable
fun AlarmStudioScreen(
    settings: AppSettings,
    ttsStatus: TtsStatus,
    playbackState: PlaybackState,
    onSelectWakeSound: (SoundPreset) -> Unit,
    onSelectStudySound: (SoundPreset) -> Unit,
    onCustomAudioPicked: (Uri) -> Unit,
    onPlayPreview: (SoundPreset, String) -> Unit,
    onStopAudio: () -> Unit,
    onAlarmVolumeChange: (Float) -> Unit,
    onAlarmRepeatChange: (Boolean) -> Unit,
    onSingingAlarmToggle: (Boolean) -> Unit,
    onVoiceEnabledToggle: (Boolean) -> Unit,
    onVoiceLanguageChange: (AppLanguage) -> Unit,
    onVoiceGenderChange: (VoiceGender) -> Unit,
    onSelectVoiceName: (String) -> Unit,
    onVoiceSpeedChange: (Float) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onSpeakPhrase: (String) -> Unit,
    onOpenTtsInstall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nepali = settings.language == AppLanguage.NEPALI
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onCustomAudioPicked)
    }

    val samplePhrases = listOf(
        "Wake Up (05:30 AM)" to "बिहानको ५ बजेर ३० मिनेट भयो। शुभ प्रभात! अब उठ्ने समय भयो।",
        "Math & Science" to "अब गणित र विज्ञान पढ्ने समय सुरु भएको छ।",
        "Homework" to "अब गृहकार्य गर्ने समय भयो।",
        "Dinner / Meal" to "अब खाना खाने समय भयो।",
        "Bedtime (09:30 PM)" to "अब सुत्ने समय भयो। मोबाइल बन्द गर र आराम गर।"
    )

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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (nepali) "संगीतमय अलार्म र नेपाली आवाज" else "Singing Alarms & Voice",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (nepali) {
                            "अफलाइन मौलिक धुनहरू, आफ्नै अडियो र नेपाली वा अंग्रेजी आवाज घोषणा।"
                        } else {
                            "Original offline music loops, custom audio files, and Nepali/English voice alerts."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Singing Alarm Controls
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Singing Alarm Music", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Play melody on wake-up & study alerts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = settings.singingAlarmEnabled,
                                onCheckedChange = onSingingAlarmToggle,
                                modifier = Modifier.testTag("studio_singing_toggle")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Repeat wake-up alarm", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = settings.alarmRepeat, onCheckedChange = onAlarmRepeatChange)
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Alarm Volume", style = MaterialTheme.typography.labelLarge)
                                Text("${(settings.alarmVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            }
                            Slider(
                                value = settings.alarmVolume,
                                onValueChange = onAlarmVolumeChange,
                                valueRange = 0.1f..1f
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = if (nepali) "अलार्म संगीत छान्नुहोस्" else "Alarm Sound Library",
                    actionLabel = "Pick Audio",
                    onAction = { audioPicker.launch(arrayOf("audio/*")) }
                )
            }

            items(SoundPreset.entries) { preset ->
                val isWakeSelected = settings.wakeUpSound == preset
                val isStudySelected = settings.studySound == preset
                val isPlayingThis = playbackState.isPlaying && playbackState.activePreset == preset

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isWakeSelected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        } else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        isPlayingThis -> Icons.Rounded.GraphicEq
                                        preset == SoundPreset.CUSTOM -> Icons.Rounded.AudioFile
                                        else -> Icons.Rounded.MusicNote
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (nepali) preset.titleNe else preset.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (preset == SoundPreset.CUSTOM && settings.customAudioName.isNotBlank()) {
                                        settings.customAudioName
                                    } else {
                                        if (nepali) preset.subtitleNe else preset.subtitleEn
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isPlayingThis) onStopAudio()
                                    else if (preset == SoundPreset.CUSTOM && settings.customAudioUri.isBlank()) {
                                        audioPicker.launch(arrayOf("audio/*"))
                                    } else {
                                        onPlayPreview(preset, preset.titleEn)
                                    }
                                },
                                modifier = Modifier.testTag("preview_sound_${preset.key}")
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlayingThis) "Stop preview" else "Play preview"
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = isWakeSelected,
                                onClick = {
                                    if (preset == SoundPreset.CUSTOM && settings.customAudioUri.isBlank()) {
                                        audioPicker.launch(arrayOf("audio/*"))
                                    } else onSelectWakeSound(preset)
                                },
                                label = { Text("Wake-Up") }
                            )
                            FilterChip(
                                selected = isStudySelected,
                                onClick = {
                                    if (preset == SoundPreset.CUSTOM && settings.customAudioUri.isBlank()) {
                                        audioPicker.launch(arrayOf("audio/*"))
                                    } else onSelectStudySound(preset)
                                },
                                label = { Text("Study Alert") }
                            )
                            if (preset == SoundPreset.CUSTOM) {
                                OutlinedButton(
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                    modifier = Modifier.testTag("pick_custom_audio_button")
                                ) {
                                    Text("Browse")
                                }
                            }
                        }
                    }
                }
            }

            // Nepali & English Voice Announcement Studio
            item {
                SectionHeader(title = if (nepali) "नेपाली र अंग्रेजी आवाज" else "Voice Announcements (TTS)")
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Voice Announcements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = ttsStatus.statusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (ttsStatus.nepaliAvailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.voiceEnabled,
                                onCheckedChange = onVoiceEnabledToggle,
                                modifier = Modifier.testTag("studio_voice_toggle")
                            )
                        }

                        if (!ttsStatus.nepaliAvailable) {
                            OutlinedButton(
                                onClick = onOpenTtsInstall,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Install Nepali Voice Pack in Settings")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.voiceLanguage == lang,
                                    onClick = { onVoiceLanguageChange(lang) },
                                    label = { Text(lang.label) }
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Voice Style (device support)", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(VoiceGender.entries) { g ->
                                    FilterChip(
                                        selected = settings.voiceGender == g,
                                        onClick = { onVoiceGenderChange(g) },
                                        label = { Text(if (nepali) g.labelNe else g.labelEn) }
                                    )
                                }
                            }
                        }

                        if (ttsStatus.availableVoices.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Installed device voices", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ttsStatus.availableVoices.take(8)) { v ->
                                        FilterChip(
                                            selected = settings.selectedVoiceName == v.name,
                                            onClick = { onSelectVoiceName(v.name) },
                                            label = { Text("${v.localeTag} • ${v.genderHint}") }
                                        )
                                    }
                                }
                            }
                        }

                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Voice Speed", style = MaterialTheme.typography.labelLarge)
                                Text(String.format("%.2fx", settings.voiceSpeed), style = MaterialTheme.typography.labelLarge)
                            }
                            Slider(
                                value = settings.voiceSpeed,
                                onValueChange = onVoiceSpeedChange,
                                valueRange = 0.6f..1.4f
                            )
                        }

                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Voice Volume", style = MaterialTheme.typography.labelLarge)
                                Text("${(settings.voiceVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                            }
                            Slider(
                                value = settings.voiceVolume,
                                onValueChange = onVoiceVolumeChange,
                                valueRange = 0.1f..1f
                            )
                        }

                        Text("Tap to test Nepali voice phrases:", style = MaterialTheme.typography.labelLarge)
                        samplePhrases.forEach { (label, phrase) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable { onSpeakPhrase(phrase) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak phrase", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(phrase, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
