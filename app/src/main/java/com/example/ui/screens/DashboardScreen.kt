package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.alarm.AlarmHealthStatus
import com.example.data.local.AppSettings
import com.example.data.local.RoutineItemEntity
import com.example.data.local.TimeUtils
import com.example.data.model.AppLanguage
import com.example.data.model.RoutineCategory
import com.example.ui.components.AdminPinDialog
import com.example.ui.components.RoutineEditorDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.SmallStatusPill
import com.example.ui.components.categoryIcon
import com.example.ui.components.categoryTint

private enum class RoutineFilter(val labelEn: String, val labelNe: String) {
    ALL("All", "सबै"),
    STUDY("Study & Homework", "पढाइ"),
    SCHOOL("School", "विद्यालय"),
    REST("Meals & Breaks", "खाजा/विश्राम")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    nowMillis: Long,
    items: List<RoutineItemEntity>,
    settings: AppSettings,
    todayStudySeconds: Int,
    alarmHealth: AlarmHealthStatus,
    verifyPin: suspend (String) -> Boolean,
    onToggleLock: (Boolean) -> Unit,
    onToggleItemEnabled: (RoutineItemEntity, Boolean) -> Unit,
    onSaveItem: (RoutineItemEntity) -> Unit,
    onDeleteItem: (Int) -> Unit,
    onSpeakItem: (RoutineItemEntity) -> Unit,
    onTestNotification: (RoutineItemEntity) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onNavigateToSleep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nepali = settings.language == AppLanguage.NEPALI
    val nowMin = TimeUtils.minutesOfDay(nowMillis)
    val nowSec = TimeUtils.secondsOfDay(nowMillis)

    // Determine current active activity and next upcoming activity
    val activeItem = remember(items, nowMin) {
        items.firstOrNull {
            it.isEnabled && it.durationMinutes > 0 && nowMin >= it.startMinutes && nowMin < it.endMinutes
        } ?: items.lastOrNull { it.isEnabled && it.startMinutes <= nowMin }
            ?: items.firstOrNull()
    }

    val nextItem = remember(items, nowMin) {
        items.firstOrNull { it.isEnabled && it.startMinutes > nowMin }
            ?: items.firstOrNull { it.isEnabled }
    }

    val secondsToNext = remember(nextItem, nowSec) {
        if (nextItem == null) 0L
        else {
            val targetSec = nextItem.startMinutes * 60
            val diff = targetSec - nowSec
            if (diff >= 0) diff.toLong() else (86_400 + diff).toLong()
        }
    }

    val totalRoutineStudyMinutes = remember(items) {
        items.filter {
            val cat = RoutineCategory.fromKey(it.categoryKey)
            cat == RoutineCategory.STUDY || cat == RoutineCategory.REVISION || cat == RoutineCategory.HOMEWORK
        }.sumOf { it.durationMinutes }.coerceAtLeast(1)
    }

    val completedRoutineStudyMinutes = remember(items, nowMin) {
        items.filter {
            val cat = RoutineCategory.fromKey(it.categoryKey)
            (cat == RoutineCategory.STUDY || cat == RoutineCategory.REVISION || cat == RoutineCategory.HOMEWORK) &&
                it.endMinutes <= nowMin && it.durationMinutes > 0
        }.sumOf { it.durationMinutes }
    }

    val timerMinutesLogged = todayStudySeconds / 60
    val combinedCompletedMinutes = (completedRoutineStudyMinutes + timerMinutesLogged).coerceAtMost(totalRoutineStudyMinutes)
    val dailyStudyProgress = (combinedCompletedMinutes.toFloat() / totalRoutineStudyMinutes.toFloat()).coerceIn(0f, 1f)

    var selectedFilter by remember { mutableStateOf(RoutineFilter.ALL) }
    var inspectedItem by remember { mutableStateOf<RoutineItemEntity?>(null) }
    var editingItem by remember { mutableStateOf<RoutineItemEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showUnlockPinDialog by remember { mutableStateOf(false) }

    val filteredItems = remember(items, selectedFilter) {
        when (selectedFilter) {
            RoutineFilter.ALL -> items
            RoutineFilter.STUDY -> items.filter {
                val c = RoutineCategory.fromKey(it.categoryKey)
                c == RoutineCategory.STUDY || c == RoutineCategory.REVISION || c == RoutineCategory.HOMEWORK
            }
            RoutineFilter.SCHOOL -> items.filter { RoutineCategory.fromKey(it.categoryKey) == RoutineCategory.SCHOOL }
            RoutineFilter.REST -> items.filter {
                val c = RoutineCategory.fromKey(it.categoryKey)
                c == RoutineCategory.MEAL || c == RoutineCategory.BREAK || c == RoutineCategory.PREP
            }
        }
    }

    if (showUnlockPinDialog) {
        AdminPinDialog(
            title = if (nepali) "तालिका अनलक गर्नुहोस्" else "Unlock Timetable",
            subtitle = if (nepali) {
                "सम्पादन गर्न Admin PIN प्रविष्ट गर्नुहोस् (डिफल्ट: 1234)। यसले एप भित्रका आकस्मिक परिवर्तन मात्र रोक्छ।"
            } else {
                "Enter Admin PIN to edit the protected routine (default: 1234). This prevents accidental in-app changes only."
            },
            confirmLabel = if (nepali) "अनलक" else "Unlock",
            verifyPin = verifyPin,
            onVerified = {
                onToggleLock(false)
                showUnlockPinDialog = false
            },
            onDismiss = { showUnlockPinDialog = false }
        )
    }

    if (editingItem != null || showAddDialog) {
        RoutineEditorDialog(
            initialItem = editingItem,
            onSave = {
                onSaveItem(it)
                editingItem = null
                showAddDialog = false
            },
            onDelete = { id ->
                onDeleteItem(id)
                editingItem = null
            },
            onDismiss = {
                editingItem = null
                showAddDialog = false
            }
        )
    }

    inspectedItem?.let { item ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedItem = null },
            sheetState = sheetState
        ) {
            RoutineDetailSheet(
                item = item,
                nepali = nepali,
                isLocked = settings.isTimetableLocked,
                onSpeak = { onSpeakItem(item) },
                onTestNotification = { onTestNotification(item) },
                onToggleEnabled = { onToggleItemEnabled(item, it) },
                onEditClick = {
                    inspectedItem = null
                    if (settings.isTimetableLocked) {
                        showUnlockPinDialog = true
                    } else {
                        editingItem = item
                    }
                }
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar with Date, Live Clock, and Lock Status
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (nepali) "स्मार्ट अध्ययन अलार्म" else "Smart Study Alarm",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = TimeUtils.currentDateLabel(nowMillis, nepali),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SmallStatusPill(
                        text = if (settings.isTimetableLocked) {
                            if (nepali) "लक्ड" else "Locked"
                        } else {
                            if (nepali) "अनलक्ड" else "Unlocked"
                        },
                        containerColor = if (settings.isTimetableLocked) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (settings.isTimetableLocked) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        icon = if (settings.isTimetableLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        onClick = {
                            if (settings.isTimetableLocked) showUnlockPinDialog = true
                            else onToggleLock(true)
                        }
                    )
                }
            }

            // Permission health alert strip if needed
            if (!alarmHealth.notificationsGranted || !alarmHealth.canScheduleExactAlarms) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!alarmHealth.notificationsGranted) {
                                        "Enable notifications for automatic reminders"
                                    } else {
                                        "Allow exact alarms for precise 05:30 AM wake-ups"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Button(
                                onClick = {
                                    if (!alarmHealth.notificationsGranted) onRequestNotificationPermission()
                                    else onOpenExactAlarmSettings()
                                },
                                modifier = Modifier.testTag("grant_permission_banner_button")
                            ) {
                                Text("Enable")
                            }
                        }
                    }
                }
            }

            // Hero Morning Card with Current Activity, Live Clock, and Next Countdown
            item {
                DashboardHeroCard(
                    nowMillis = nowMillis,
                    activeItem = activeItem,
                    nextItem = nextItem,
                    secondsToNext = secondsToNext,
                    nepali = nepali,
                    onSpeakCurrent = { activeItem?.let(onSpeakItem) },
                    onTestCurrent = { activeItem?.let(onTestNotification) }
                )
            }

            // Dual Summary Tiles: Daily Study Progress & Sleep/Wake Schedule
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (nepali) "दैनिक प्रगति" else "Study Progress",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${(dailyStudyProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            LinearProgressIndicator(
                                progress = { dailyStudyProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.tertiary,
                                trackColor = MaterialTheme.colorScheme.tertiaryContainer,
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "${TimeUtils.formatDurationMinutes(combinedCompletedMinutes, nepali)} / ${TimeUtils.formatDurationMinutes(totalRoutineStudyMinutes, nepali)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToSleep() }
                            .testTag("dashboard_sleep_summary_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (nepali) "सुत्ने र उठ्ने" else "Sleep Window",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = TimeUtils.formatMinutesTo12Hour(settings.bedtimeMinutes, nepali),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = TimeUtils.formatMinutesTo12Hour(settings.wakeUpMinutes, nepali),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${TimeUtils.formatDurationMinutes(TimeUtils.sleepDurationMinutes(settings.bedtimeMinutes, settings.wakeUpMinutes), nepali)} target",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Timetable Header & Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = if (nepali) "आजको पूर्ण दैनिक तालिका" else "Today's Timetable",
                        actionLabel = if (nepali) "${TimeUtils.toNepaliDigits(alarmHealth.scheduledCount.toString())} अलार्म" else "${alarmHealth.scheduledCount} alerts",
                        onAction = { }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RoutineFilter.entries) { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(if (nepali) filter.labelNe else filter.labelEn) },
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Complete Routine Timeline
            items(filteredItems, key = { it.id }) { item ->
                val isCurrent = activeItem?.id == item.id
                val isPast = item.durationMinutes > 0 && item.endMinutes <= nowMin ||
                    (item.durationMinutes == 0 && item.startMinutes < nowMin)
                RoutineTimelineRow(
                    item = item,
                    nepali = nepali,
                    isCurrent = isCurrent,
                    isPast = isPast && !isCurrent,
                    onClick = { inspectedItem = item }
                )
            }
        }

        // FAB to add custom activity (protected by Admin PIN)
        FloatingActionButton(
            onClick = {
                if (settings.isTimetableLocked) showUnlockPinDialog = true
                else showAddDialog = true
            },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_routine_fab")
        ) {
            Icon(
                imageVector = if (settings.isTimetableLocked) Icons.Rounded.Lock else Icons.Rounded.Add,
                contentDescription = if (settings.isTimetableLocked) "Unlock to add activity" else "Add routine activity"
            )
        }
    }
}

@Composable
private fun DashboardHeroCard(
    nowMillis: Long,
    activeItem: RoutineItemEntity?,
    nextItem: RoutineItemEntity?,
    secondsToNext: Long,
    nepali: Boolean,
    onSpeakCurrent: () -> Unit,
    onTestCurrent: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_morning)
    } else null

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9.2f)
        ) {
            AsyncImage(
                model = R.drawable.img_hero_morning,
                contentDescription = "Himalayan morning study banner",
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
                            listOf(
                                Color(0x66121C2D),
                                Color(0xCC121C2D)
                            )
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
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = TimeUtils.currentClockLabel(nowMillis, nepali),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFFBF8F3),
                            fontWeight = FontWeight.Bold
                        )
                        activeItem?.let {
                            Text(
                                text = if (nepali) "अहिलेको कार्य" else "NOW ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF2A65A),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = onSpeakCurrent,
                            modifier = Modifier.testTag("hero_speak_current_button")
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Announce current activity")
                        }
                        FilledTonalIconButton(
                            onClick = onTestCurrent,
                            modifier = Modifier.testTag("hero_test_notification_button")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = "Send test notification")
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = activeItem?.let { if (nepali) it.titleNe else it.titleEn }
                            ?: "Ready for today's routine",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFFBF8F3),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subject = activeItem?.let { if (nepali) it.subjectNe else it.subjectEn }.orEmpty()
                    if (subject.isNotBlank()) {
                        Text(
                            text = subject,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFF2A65A),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x3DFFFFFF))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFF2A65A),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = nextItem?.let {
                                    "Next: ${if (nepali) it.titleNe else it.titleEn}"
                                } ?: "All done",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFBF8F3),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = TimeUtils.formatCountdownSeconds(secondsToNext),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFF2A65A),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineTimelineRow(
    item: RoutineItemEntity,
    nepali: Boolean,
    isCurrent: Boolean,
    isPast: Boolean,
    onClick: () -> Unit
) {
    val category = RoutineCategory.fromKey(item.categoryKey)
    val tint = categoryTint(category)
    val borderMod = if (isCurrent) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(18.dp))
    } else Modifier

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(borderMod)
            .clickable { onClick() }
            .testTag("routine_item_${item.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCurrent) 2.dp else 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = if (item.isEnabled) 0.16f else 0.07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = category.labelEn,
                    tint = if (item.isEnabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = TimeUtils.formatTimeRange(item.startMinutes, item.endMinutes, nepali),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCurrent) MaterialTheme.colorScheme.secondary else tint,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (nepali) item.titleNe else item.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPast && !item.isWakeUpAlarm) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    } else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (nepali) item.notificationNe else item.titleNe
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isCurrent) {
                    SmallStatusPill(
                        text = if (nepali) "अहिले" else "NOW",
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                } else if (isPast) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Passed",
                        tint = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                } else if (item.durationMinutes > 0) {
                    Text(
                        text = TimeUtils.formatDurationMinutes(item.durationMinutes, nepali),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.playSingingAlarm) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = "Singing alarm enabled",
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineDetailSheet(
    item: RoutineItemEntity,
    nepali: Boolean,
    isLocked: Boolean,
    onSpeak: () -> Unit,
    onTestNotification: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onEditClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = TimeUtils.formatTimeRange(item.startMinutes, item.endMinutes, nepali),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = item.titleEn,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = item.titleNe,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "“${item.notificationNe}”",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = item.notificationEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = item.motivationEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (nepali) "स्वचालित अलार्म सक्रिय" else "Automatic reminder active",
                style = MaterialTheme.typography.titleSmall
            )
            Switch(checked = item.isEnabled, onCheckedChange = onToggleEnabled)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onSpeak,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sheet_speak_button")
            ) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Speak")
            }
            OutlinedButton(
                onClick = onTestNotification,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sheet_test_notif_button")
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Notify")
            }
        }

        Button(
            onClick = onEditClick,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sheet_edit_button")
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.Edit,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(if (isLocked) "Unlock with PIN to Edit" else "Edit Activity")
        }

        Spacer(Modifier.height(16.dp))
    }
}
