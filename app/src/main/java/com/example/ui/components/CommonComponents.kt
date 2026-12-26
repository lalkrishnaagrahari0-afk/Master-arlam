package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BreakfastDining
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.alarm.PlaybackState
import com.example.data.local.RoutineItemEntity
import com.example.data.local.TimeUtils
import com.example.data.model.RoutineCategory
import com.example.data.model.SoundPreset
import kotlinx.coroutines.launch

fun categoryIcon(category: RoutineCategory): ImageVector = when (category) {
    RoutineCategory.WAKE_UP -> Icons.Rounded.WbSunny
    RoutineCategory.STUDY -> Icons.Rounded.MenuBook
    RoutineCategory.REVISION -> Icons.Rounded.AutoStories
    RoutineCategory.HOMEWORK -> Icons.Rounded.EditNote
    RoutineCategory.SCHOOL -> Icons.Rounded.School
    RoutineCategory.MEAL -> Icons.Rounded.BreakfastDining
    RoutineCategory.BREAK -> Icons.Rounded.Coffee
    RoutineCategory.PREP -> Icons.Rounded.Workspaces
    RoutineCategory.SLEEP -> Icons.Rounded.Bedtime
}

@Composable
fun categoryTint(category: RoutineCategory): Color = when (category) {
    RoutineCategory.WAKE_UP -> MaterialTheme.colorScheme.secondary
    RoutineCategory.STUDY -> MaterialTheme.colorScheme.tertiary
    RoutineCategory.REVISION -> Color(0xFF4A78B8)
    RoutineCategory.HOMEWORK -> Color(0xFF9C5FA6)
    RoutineCategory.SCHOOL -> MaterialTheme.colorScheme.primary
    RoutineCategory.MEAL -> Color(0xFFC98A2C)
    RoutineCategory.BREAK -> Color(0xFF569A87)
    RoutineCategory.PREP -> Color(0xFF6B778D)
    RoutineCategory.SLEEP -> Color(0xFF5366A8)
}

@Composable
fun ActivePlaybackBanner(
    state: PlaybackState,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isPlaying) return
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.GraphicEq,
                    contentDescription = "Playing audio",
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title.ifBlank { "Alarm Audio Playing" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = state.activePreset?.titleEn ?: "Voice Announcement",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier.testTag("stop_active_audio_button")
            ) {
                Icon(
                    Icons.Rounded.Stop,
                    contentDescription = "Stop playback",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
fun AdminPinDialog(
    title: String,
    subtitle: String,
    confirmLabel: String = "Unlock",
    isSettingNewPin: Boolean = false,
    verifyPin: suspend (String) -> Boolean = { true },
    onVerified: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it; errorText = null },
                    label = { Text(if (isSettingNewPin) "New PIN (4–6 digits)" else "Admin PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_input_field")
                )
                if (isSettingNewPin) {
                    OutlinedTextField(
                        value = confirmInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmInput = it; errorText = null },
                        label = { Text("Confirm new PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSettingNewPin) {
                        when {
                            pinInput.length < 4 -> errorText = "Enter at least 4 digits."
                            pinInput != confirmInput -> errorText = "PINs do not match."
                            else -> onVerified(pinInput)
                        }
                    } else {
                        scope.launch {
                            if (verifyPin(pinInput)) {
                                onVerified(pinInput)
                            } else {
                                errorText = "Incorrect PIN. Try again."
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("pin_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorDialog(
    initialItem: RoutineItemEntity?,
    onSave: (RoutineItemEntity) -> Unit,
    onDelete: ((Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isNew = initialItem == null
    var titleEn by remember { mutableStateOf(initialItem?.titleEn ?: "") }
    var titleNe by remember { mutableStateOf(initialItem?.titleNe ?: "") }
    var subjectEn by remember { mutableStateOf(initialItem?.subjectEn ?: "") }
    var startMin by remember { mutableIntStateOf(initialItem?.startMinutes ?: (16 * 60)) }
    var endMin by remember { mutableIntStateOf(initialItem?.endMinutes ?: (16 * 60 + 30)) }
    var notifNe by remember { mutableStateOf(initialItem?.notificationNe ?: "") }
    var notifEn by remember { mutableStateOf(initialItem?.notificationEn ?: "") }
    var selectedCategory by remember {
        mutableStateOf(initialItem?.let { RoutineCategory.fromKey(it.categoryKey) } ?: RoutineCategory.STUDY)
    }
    var playSinging by remember { mutableStateOf(initialItem?.playSingingAlarm ?: false) }
    var catMenuExpanded by remember { mutableStateOf(false) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    if (pickingStart || pickingEnd) {
        val current = if (pickingStart) startMin else endMin
        val tpState = rememberTimePickerState(
            initialHour = current / 60,
            initialMinute = current % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { pickingStart = false; pickingEnd = false },
            title = { Text(if (pickingStart) "Start Time" else "End Time") },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                Button(onClick = {
                    val chosen = tpState.hour * 60 + tpState.minute
                    if (pickingStart) startMin = chosen else endMin = chosen
                    pickingStart = false
                    pickingEnd = false
                }) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = false; pickingEnd = false }) { Text("Cancel") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Add Routine Activity" else "Edit Routine Activity") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it },
                    label = { Text("Activity Name (English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = titleNe,
                    onValueChange = { titleNe = it },
                    label = { Text("Activity Name (नेपाली)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subjectEn,
                    onValueChange = { subjectEn = it },
                    label = { Text("Subject (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Start: ${TimeUtils.formatMinutesTo12Hour(startMin)}")
                    }
                    OutlinedButton(
                        onClick = { pickingEnd = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("End: ${TimeUtils.formatMinutesTo12Hour(endMin)}")
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = catMenuExpanded,
                    onExpandedChange = { catMenuExpanded = !catMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory.labelEn,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = catMenuExpanded,
                        onDismissRequest = { catMenuExpanded = false }
                    ) {
                        RoutineCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text("${cat.labelEn} (${cat.labelNe})") },
                                onClick = {
                                    selectedCategory = cat
                                    catMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notifNe,
                    onValueChange = { notifNe = it },
                    label = { Text("Nepali Notification") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notifEn,
                    onValueChange = { notifEn = it },
                    label = { Text("English Notification") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Play singing alarm", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = playSinging, onCheckedChange = { playSinging = it })
                }

                if (!isNew && onDelete != null && initialItem?.isDefault == false) {
                    TextButton(
                        onClick = { onDelete(initialItem.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete custom activity")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTitleEn = titleEn.trim().ifEmpty { "Study Activity" }
                    val safeTitleNe = titleNe.trim().ifEmpty { safeTitleEn }
                    val entity = (initialItem ?: RoutineItemEntity(
                        id = 0,
                        titleEn = safeTitleEn,
                        titleNe = safeTitleNe,
                        subjectEn = subjectEn.trim(),
                        subjectNe = subjectEn.trim(),
                        startMinutes = startMin,
                        endMinutes = endMin,
                        categoryKey = selectedCategory.key,
                        notificationEn = notifEn.trim().ifEmpty { "Time for $safeTitleEn." },
                        notificationNe = notifNe.trim().ifEmpty { "अब $safeTitleNe को समय भयो।" },
                        voiceEn = notifEn.trim().ifEmpty { "It is time for $safeTitleEn." },
                        voiceNe = notifNe.trim().ifEmpty { "अब $safeTitleNe को समय भयो।" },
                        motivationEn = "Stay consistent and focused.",
                        motivationNe = "नियमित अभ्यास गर, सफलता पक्का छ।",
                        soundPresetKey = SoundPreset.MOTIVATIONAL.key,
                        playSingingAlarm = playSinging,
                        isDefault = false
                    )).copy(
                        titleEn = safeTitleEn,
                        titleNe = safeTitleNe,
                        subjectEn = subjectEn.trim(),
                        startMinutes = startMin,
                        endMinutes = endMin,
                        categoryKey = selectedCategory.key,
                        notificationEn = notifEn.trim().ifEmpty { initialItem?.notificationEn ?: "Time for $safeTitleEn." },
                        notificationNe = notifNe.trim().ifEmpty { initialItem?.notificationNe ?: "अब $safeTitleNe को समय भयो।" },
                        playSingingAlarm = playSinging
                    )
                    onSave(entity)
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = ((initialMinutes / 60) % 24 + 24) % 24,
        initialMinute = ((initialMinutes % 60) + 60) % 60,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = {
            Button(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun SmallStatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .let { if (onClick != null) it.clickable { onClick() } else it }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun AlarmBadgeIcon(isWake: Boolean, isSleep: Boolean) {
    val icon = when {
        isWake -> Icons.Rounded.WbSunny
        isSleep -> Icons.Rounded.Bedtime
        else -> Icons.Rounded.Alarm
    }
    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
}
