package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartStudyApp
import com.example.alarm.AlarmHealthStatus
import com.example.alarm.AlarmPlaybackService
import com.example.alarm.NotificationHelper
import com.example.alarm.PlaybackState
import com.example.alarm.TtsStatus
import com.example.data.local.AppSettings
import com.example.data.local.NotificationLogEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.local.SleepLogEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.TimeUtils
import com.example.data.model.AppLanguage
import com.example.data.model.SoundPreset
import com.example.data.model.StudySubject
import com.example.data.model.ThemeMode
import com.example.data.model.VoiceGender
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudyTimerState(
    val selectedSubject: StudySubject = StudySubject.MATHEMATICS,
    val targetSeconds: Int = 45 * 60,
    val remainingSeconds: Int = 45 * 60,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val endTimestampMillis: Long = 0L,
    val elapsedSeconds: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SmartStudyApp
    private val repo = app.container.repository
    private val scheduler = app.container.alarmScheduler
    private val voiceManager = app.container.voiceManager

    val settings: StateFlow<AppSettings> = repo.appSettings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppSettings()
    )

    val routineItems: StateFlow<List<RoutineItemEntity>> = repo.routineItems.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val recentStudySessions: StateFlow<List<StudySessionEntity>> = repo.recentStudySessions.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val todayStudySeconds: StateFlow<Int> = repo.todayStudySeconds().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        0
    )

    val recentSleepLogs: StateFlow<List<SleepLogEntity>> = repo.recentSleepLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val activeSleep: StateFlow<SleepLogEntity?> = repo.activeSleep.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null
    )

    val notificationLogs: StateFlow<List<NotificationLogEntity>> = repo.recentNotificationLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val ttsStatus: StateFlow<TtsStatus> = voiceManager.status
    val playbackState: StateFlow<PlaybackState> = AlarmPlaybackService.playbackState

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _timerState = MutableStateFlow(StudyTimerState())
    val timerState: StateFlow<StudyTimerState> = _timerState.asStateFlow()

    private val _alarmHealth = MutableStateFlow(
        AlarmHealthStatus(
            canScheduleExactAlarms = scheduler.canScheduleExact(),
            notificationsGranted = NotificationHelper.hasNotificationPermission(application),
            scheduledCount = 0,
            nextWakeUpMillis = null
        )
    )
    val alarmHealth: StateFlow<AlarmHealthStatus> = _alarmHealth.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            rescheduleAndRefreshHealth()
            checkMissedRemindersOnce()
        }
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun postBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun refreshPermissions() {
        viewModelScope.launch {
            val items = repo.getAllRoutineItems()
            val wake = items.firstOrNull { it.isWakeUpAlarm && it.isEnabled }
            val nextWake = wake?.let { TimeUtils.nextOccurrenceMillis(it.startMinutes) }
            _alarmHealth.value = AlarmHealthStatus(
                canScheduleExactAlarms = scheduler.canScheduleExact(),
                notificationsGranted = NotificationHelper.hasNotificationPermission(app),
                scheduledCount = _alarmHealth.value.scheduledCount,
                nextWakeUpMillis = nextWake
            )
        }
    }

    fun rescheduleAndRefreshHealth(showToastMessage: Boolean = false) {
        viewModelScope.launch {
            val items = repo.getAllRoutineItems()
            val s = repo.settings.current()
            val count = scheduler.rescheduleAll(items, s)
            val wake = items.firstOrNull { it.isWakeUpAlarm && it.isEnabled }
            _alarmHealth.value = AlarmHealthStatus(
                canScheduleExactAlarms = scheduler.canScheduleExact(),
                notificationsGranted = NotificationHelper.hasNotificationPermission(app),
                scheduledCount = count,
                nextWakeUpMillis = wake?.let { TimeUtils.nextOccurrenceMillis(it.startMinutes) }
            )
            if (showToastMessage) {
                postBanner("Rescheduled $count daily alarms & notifications.")
            }
        }
    }

    private suspend fun checkMissedRemindersOnce() {
        val s = repo.settings.current()
        if (!s.notificationsEnabled || !s.missedReminderEnabled) return
        val now = System.currentTimeMillis()
        val nowMin = TimeUtils.minutesOfDay(now)
        val items = repo.getAllRoutineItems().filter { it.isEnabled }
        val missed = items.filter { item ->
            val diff = nowMin - item.startMinutes
            diff in 15..180 && !repo.hasLoggedEventToday(item.id, "START") && !repo.hasLoggedEventToday(item.id, "MISSED")
        }
        if (missed.isNotEmpty()) {
            NotificationHelper.showMissedRemindersSummary(app, missed, s)
            missed.forEach {
                repo.logNotification(
                    routineId = it.id,
                    eventType = "MISSED",
                    title = "Missed: ${it.titleEn}",
                    message = "Scheduled for ${TimeUtils.formatMinutesTo12Hour(it.startMinutes)}",
                    scheduledTimeMillis = TimeUtils.todayOccurrenceMillis(it.startMinutes, now)
                )
            }
        }
    }

    // ---- Settings mutations ----
    fun setLanguage(language: AppLanguage) = viewModelScope.launch { repo.settings.setLanguage(language) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repo.settings.setThemeMode(mode) }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.settings.setNotificationsEnabled(enabled)
        rescheduleAndRefreshHealth()
    }
    fun setVoiceEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.settings.setVoiceEnabled(enabled)
        rescheduleAndRefreshHealth()
    }
    fun setSingingAlarmEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.settings.setSingingAlarmEnabled(enabled)
        rescheduleAndRefreshHealth()
    }
    fun setCompletionReminderEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.settings.setCompletionReminderEnabled(enabled)
        rescheduleAndRefreshHealth()
    }
    fun setMissedReminderEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.settings.setMissedReminderEnabled(enabled)
    }
    fun setVoiceLanguage(language: AppLanguage) = viewModelScope.launch { repo.settings.setVoiceLanguage(language) }
    fun setVoiceGender(gender: VoiceGender) = viewModelScope.launch {
        repo.settings.setVoiceGender(gender)
        repo.settings.setSelectedVoiceName("")
    }
    fun setSelectedVoiceName(name: String) = viewModelScope.launch { repo.settings.setSelectedVoiceName(name) }
    fun setVoiceSpeed(speed: Float) = viewModelScope.launch { repo.settings.setVoiceSpeed(speed) }
    fun setVoiceVolume(volume: Float) = viewModelScope.launch { repo.settings.setVoiceVolume(volume) }
    fun setAlarmVolume(volume: Float) = viewModelScope.launch { repo.settings.setAlarmVolume(volume) }
    fun setAlarmRepeat(repeat: Boolean) = viewModelScope.launch { repo.settings.setAlarmRepeat(repeat) }
    fun setWakeUpSound(preset: SoundPreset) = viewModelScope.launch { repo.settings.setWakeUpSound(preset) }
    fun setStudySound(preset: SoundPreset) = viewModelScope.launch { repo.settings.setStudySound(preset) }
    fun setBedtimeSound(preset: SoundPreset) = viewModelScope.launch { repo.settings.setBedtimeSound(preset) }
    fun setBedtimeMusicEnabled(enabled: Boolean) = viewModelScope.launch { repo.settings.setBedtimeMusicEnabled(enabled) }
    fun setMorningSingingAlarmEnabled(enabled: Boolean) = viewModelScope.launch { repo.settings.setMorningSingingAlarmEnabled(enabled) }

    fun handleCustomAudioSelected(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var displayName = "Custom Audio"
            runCatching {
                app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        displayName = c.getString(0) ?: "Custom Audio"
                    }
                }
            }
            repo.settings.setCustomAudio(uri.toString(), displayName)
            repo.settings.setWakeUpSound(SoundPreset.CUSTOM)
            postBanner("Custom audio saved: $displayName")
        }
    }

    // ---- PIN & Timetable Lock ----
    suspend fun verifyAdminPin(pin: String): Boolean = repo.settings.verifyPin(pin)

    fun setTimetableLocked(locked: Boolean) = viewModelScope.launch {
        repo.settings.setTimetableLocked(locked)
        postBanner(if (locked) "Timetable locked." else "Timetable unlocked for editing.")
    }

    fun updateAdminPin(newPin: String) = viewModelScope.launch {
        if (newPin.length >= 4) {
            repo.settings.setPin(newPin)
            postBanner("Admin PIN updated securely.")
        }
    }

    fun toggleRoutineEnabled(item: RoutineItemEntity, enabled: Boolean) = viewModelScope.launch {
        val updated = item.copy(isEnabled = enabled)
        repo.updateRoutineItem(updated)
        rescheduleAndRefreshHealth()
    }

    fun saveRoutineItem(item: RoutineItemEntity) = viewModelScope.launch {
        repo.saveRoutineItem(item)
        rescheduleAndRefreshHealth()
        postBanner("Routine item saved and alarms updated.")
    }

    fun deleteRoutineItem(id: Int) = viewModelScope.launch {
        repo.deleteRoutineItem(id)
        scheduler.cancelItem(id)
        rescheduleAndRefreshHealth()
        postBanner("Routine item removed.")
    }

    fun restoreDefaultTimetable() = viewModelScope.launch {
        repo.restoreDefaultTimetable()
        repo.settings.setTimetableLocked(true)
        rescheduleAndRefreshHealth()
        postBanner("Default 23-item timetable restored & locked.")
    }

    fun updateSleepSchedule(bedtimeMinutes: Int, wakeUpMinutes: Int) = viewModelScope.launch {
        repo.syncSleepTimesIntoRoutine(bedtimeMinutes, wakeUpMinutes)
        rescheduleAndRefreshHealth()
        postBanner("Sleep schedule updated to ${TimeUtils.formatMinutesTo12Hour(bedtimeMinutes)} → ${TimeUtils.formatMinutesTo12Hour(wakeUpMinutes)}.")
    }

    fun startSleepSession() = viewModelScope.launch {
        val s = repo.settings.current()
        val target = TimeUtils.sleepDurationMinutes(s.bedtimeMinutes, s.wakeUpMinutes)
        repo.startSleepNow(target)
        postBanner("Sleep tracking started. Alarm set for ${TimeUtils.formatMinutesTo12Hour(s.wakeUpMinutes)}.")
    }

    fun endSleepSession() = viewModelScope.launch {
        repo.finishSleepNow()
        postBanner("Good morning! Sleep session saved.")
    }

    // ---- Notifications, Voice & Audio Actions ----
    fun sendTestNotification(item: RoutineItemEntity) = viewModelScope.launch {
        val s = repo.settings.current()
        NotificationHelper.showRoutineStartNotification(app, item, s)
        repo.logNotification(
            routineId = item.id,
            eventType = "START",
            title = "Preview: ${item.titleEn}",
            message = item.notificationEn,
            scheduledTimeMillis = System.currentTimeMillis()
        )
        postBanner("Notification sent to your device.")
    }

    fun speakPhrase(text: String) = viewModelScope.launch {
        val s = repo.settings.current()
        voiceManager.speak(text, s)
    }

    fun speakCurrentItem(item: RoutineItemEntity) = viewModelScope.launch {
        val s = repo.settings.current()
        val text = if (s.voiceLanguage == AppLanguage.NEPALI) item.voiceNe else item.voiceEn
        voiceManager.speak(text, s)
    }

    fun playSoundPreview(preset: SoundPreset, title: String, loop: Boolean = true) {
        AlarmPlaybackService.startPlayback(
            context = app,
            routineId = -1,
            title = title,
            voiceText = "",
            preset = preset,
            playMusic = true,
            playVoice = false,
            loop = loop,
            autoStopSeconds = if (loop) 90 else 20
        )
    }

    fun stopAudio() {
        AlarmPlaybackService.stopPlayback(app)
        voiceManager.stop()
    }

    fun openExactAlarmSettings() = scheduler.openExactAlarmSettings()
    fun openBatterySettings() = scheduler.openBatteryOptimizationSettings()
    fun openTtsInstallSettings() = voiceManager.openInstallTtsDataSettings(app)
    fun clearNotificationLogs() = viewModelScope.launch { repo.clearNotificationLogs() }

    // ---- Study Timer ----
    fun selectTimerSubject(subject: StudySubject) {
        if (_timerState.value.isRunning) return
        val target = subject.defaultMinutes * 60
        _timerState.value = StudyTimerState(
            selectedSubject = subject,
            targetSeconds = target,
            remainingSeconds = target
        )
    }

    fun setTimerDurationMinutes(minutes: Int) {
        if (_timerState.value.isRunning) return
        val sec = minutes.coerceIn(5, 180) * 60
        _timerState.value = _timerState.value.copy(
            targetSeconds = sec,
            remainingSeconds = sec,
            elapsedSeconds = 0,
            isPaused = false
        )
    }

    fun startOrResumeTimer() {
        val current = _timerState.value
        if (current.isRunning || current.remainingSeconds <= 0) return
        val endAt = System.currentTimeMillis() + current.remainingSeconds * 1_000L
        _timerState.value = current.copy(isRunning = true, isPaused = false, endTimestampMillis = endAt)
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val st = _timerState.value
                if (!st.isRunning) break
                val rem = ((st.endTimestampMillis - System.currentTimeMillis()) / 1_000L).toInt().coerceAtLeast(0)
                val elapsed = (st.targetSeconds - rem).coerceAtLeast(0)
                _timerState.value = st.copy(remainingSeconds = rem, elapsedSeconds = elapsed)
                if (rem <= 0) {
                    completeTimer(autoFinished = true)
                    break
                }
                delay(500L)
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        val st = _timerState.value
        if (!st.isRunning) return
        _timerState.value = st.copy(isRunning = false, isPaused = true)
    }

    fun completeTimer(autoFinished: Boolean = false) {
        timerJob?.cancel()
        val st = _timerState.value
        val loggedSeconds = if (autoFinished) st.targetSeconds else st.elapsedSeconds.coerceAtLeast(0)
        viewModelScope.launch {
            if (loggedSeconds > 0) {
                repo.logStudySession(
                    subjectKey = st.selectedSubject.key,
                    durationSeconds = loggedSeconds,
                    targetSeconds = st.targetSeconds,
                    completed = autoFinished || loggedSeconds >= st.targetSeconds
                )
            }
            val s = repo.settings.current()
            if (autoFinished && s.voiceEnabled) {
                val msg = if (s.voiceLanguage == AppLanguage.NEPALI) {
                    "${st.selectedSubject.labelNe} अध्ययन सत्र सम्पन्न भयो। स्याबास!"
                } else {
                    "${st.selectedSubject.labelEn} study session completed. Great job!"
                }
                voiceManager.speak(msg, s)
            }
            postBanner("${st.selectedSubject.labelEn} session saved (${loggedSeconds / 60}m ${loggedSeconds % 60}s).")
        }
        val reset = st.selectedSubject.defaultMinutes * 60
        _timerState.value = StudyTimerState(
            selectedSubject = st.selectedSubject,
            targetSeconds = reset,
            remainingSeconds = reset
        )
    }

    fun resetTimer() {
        timerJob?.cancel()
        val st = _timerState.value
        _timerState.value = StudyTimerState(
            selectedSubject = st.selectedSubject,
            targetSeconds = st.targetSeconds,
            remainingSeconds = st.targetSeconds
        )
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
