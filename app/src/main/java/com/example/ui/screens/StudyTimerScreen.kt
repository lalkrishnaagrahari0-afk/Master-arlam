package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.StudySessionEntity
import com.example.data.local.TimeUtils
import com.example.data.model.AppLanguage
import com.example.data.model.StudySubject
import com.example.ui.StudyTimerState
import com.example.ui.components.SectionHeader

@Composable
fun StudyTimerScreen(
    timerState: StudyTimerState,
    settings: AppSettings,
    todayStudySeconds: Int,
    recentSessions: List<StudySessionEntity>,
    onSelectSubject: (StudySubject) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onComplete: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nepali = settings.language == AppLanguage.NEPALI
    val progressRaw = if (timerState.targetSeconds > 0) {
        1f - (timerState.remainingSeconds.toFloat() / timerState.targetSeconds.toFloat())
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressRaw.coerceIn(0f, 1f),
        animationSpec = tween(350),
        label = "timer_arc"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.tertiary
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_study_desk) else null

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 6.2f)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_study_desk,
                            contentDescription = "Focused study desk",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xCC162235), Color(0x44162235))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (nepali) "अध्ययन टाइमर" else "Study Timers",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFFBF8F3),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (nepali) {
                                    "आज कुल: ${TimeUtils.formatDurationMinutes(todayStudySeconds / 60, true)}"
                                } else {
                                    "Today logged: ${TimeUtils.formatDurationMinutes(todayStudySeconds / 60)}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFF2A65A),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Subject Selector Chips (all 7 required subjects)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (nepali) "विषय छान्नुहोस्" else "Select Subject",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudySubject.entries) { subject ->
                            FilterChip(
                                selected = timerState.selectedSubject == subject,
                                onClick = { onSelectSubject(subject) },
                                enabled = !timerState.isRunning,
                                label = { Text(if (nepali) subject.labelNe else subject.labelEn) },
                                modifier = Modifier.testTag("subject_chip_${subject.key}")
                            )
                        }
                    }
                }
            }

            // Main Circular Timer Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = if (nepali) timerState.selectedSubject.labelNe else timerState.selectedSubject.labelEn,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Box(
                            modifier = Modifier.size(224.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = activeColor,
                                    startAngle = -90f,
                                    sweepAngle = animatedProgress * 360f,
                                    useCenter = false,
                                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = TimeUtils.formatCountdownSeconds(timerState.remainingSeconds.toLong()),
                                    style = MaterialTheme.typography.displayLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        timerState.isRunning -> if (nepali) "चलिरहेको छ..." else "Focusing..."
                                        timerState.isPaused -> if (nepali) "रोकिएको" else "Paused"
                                        else -> if (nepali) "सुरु गर्न तयार" else "Ready"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = activeColor
                                )
                            }
                        }

                        // Duration Quick Presets
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 45, 60).forEach { mins ->
                                FilterChip(
                                    selected = timerState.targetSeconds == mins * 60,
                                    onClick = { onSelectDuration(mins) },
                                    enabled = !timerState.isRunning,
                                    label = { Text("${mins}m") },
                                    modifier = Modifier.testTag("timer_duration_${mins}m")
                                )
                            }
                        }

                        // Primary Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReset,
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("timer_reset_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                            }

                            Button(
                                onClick = { if (timerState.isRunning) onPause() else onStartOrResume() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (timerState.isRunning) {
                                        MaterialTheme.colorScheme.secondary
                                    } else MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("timer_start_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        timerState.isRunning -> if (nepali) "रोक्नुहोस्" else "Pause"
                                        timerState.isPaused -> if (nepali) "फेरि सुरु" else "Resume"
                                        else -> if (nepali) "सुरु गर्नुहोस्" else "Start"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = onComplete,
                                enabled = timerState.elapsedSeconds > 0 || timerState.isRunning || timerState.isPaused,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("timer_complete_button")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = "Complete session")
                                Spacer(Modifier.width(4.dp))
                                Text(if (nepali) "सम्पन्न" else "Done")
                            }
                        }
                    }
                }
            }

            // Recent Study History
            item {
                SectionHeader(title = if (nepali) "हालका अध्ययन सत्रहरू" else "Recent Study Sessions")
            }

            if (recentSessions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (nepali) "अहिलेसम्म कुनै सत्र सुरक्षित गरिएको छैन।" else "No study sessions logged yet.",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (nepali) "विषय छान्नुहोस् र Start थिचेर पढाइ सुरु गर्नुहोस्।" else "Pick a subject above and tap Start to record progress.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(recentSessions.take(15), key = { it.id }) { session ->
                    val subject = StudySubject.fromKey(session.subjectKey)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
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
                                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (nepali) subject.labelNe else subject.labelEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${session.dateKey} • ${TimeUtils.formatShortTime(session.timestampMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${session.durationSeconds / 60}m ${session.durationSeconds % 60}s",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}
