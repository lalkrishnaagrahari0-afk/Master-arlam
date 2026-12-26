package com.example.data

import com.example.data.local.AppSettings
import com.example.data.local.DefaultRoutineSeed
import com.example.data.local.NotificationLogDao
import com.example.data.local.NotificationLogEntity
import com.example.data.local.RoutineDao
import com.example.data.local.RoutineItemEntity
import com.example.data.local.SettingsRepository
import com.example.data.local.SleepLogDao
import com.example.data.local.SleepLogEntity
import com.example.data.local.StudySessionDao
import com.example.data.local.StudySessionEntity
import com.example.data.local.TimeUtils
import kotlinx.coroutines.flow.Flow

class SmartStudyRepository(
    private val routineDao: RoutineDao,
    private val studySessionDao: StudySessionDao,
    private val sleepLogDao: SleepLogDao,
    private val notificationLogDao: NotificationLogDao,
    val settings: SettingsRepository
) {
    val routineItems: Flow<List<RoutineItemEntity>> = routineDao.observeAll()
    val recentStudySessions: Flow<List<StudySessionEntity>> = studySessionDao.observeRecent()
    val recentSleepLogs: Flow<List<SleepLogEntity>> = sleepLogDao.observeRecent()
    val activeSleep: Flow<SleepLogEntity?> = sleepLogDao.observeActiveSleep()
    val recentNotificationLogs: Flow<List<NotificationLogEntity>> = notificationLogDao.observeRecent()
    val appSettings: Flow<AppSettings> = settings.settingsFlow

    fun todayStudySeconds(): Flow<Int> =
        studySessionDao.observeTotalSecondsForDate(TimeUtils.todayDateKey())

    suspend fun ensureSeeded() {
        settings.ensureDefaultPinInitialized()
        if (routineDao.count() == 0) {
            routineDao.insertAll(DefaultRoutineSeed.items())
            settings.markDatabaseSeeded()
        }
    }

    suspend fun getAllRoutineItems(): List<RoutineItemEntity> = routineDao.getAll()

    suspend fun getRoutineById(id: Int): RoutineItemEntity? = routineDao.getById(id)

    suspend fun saveRoutineItem(item: RoutineItemEntity) {
        val assigned = if (item.id == 0) {
            item.copy(id = routineDao.maxId() + 1, isDefault = false)
        } else {
            item
        }
        routineDao.insert(assigned)
    }

    suspend fun updateRoutineItem(item: RoutineItemEntity) {
        routineDao.update(item)
    }

    suspend fun deleteRoutineItem(id: Int) {
        routineDao.deleteById(id)
    }

    suspend fun restoreDefaultTimetable(): List<RoutineItemEntity> {
        val defaults = DefaultRoutineSeed.items()
        routineDao.deleteAll()
        routineDao.insertAll(defaults)
        settings.setSleepSchedule(21 * 60 + 30, 5 * 60 + 30)
        return defaults
    }

    suspend fun syncSleepTimesIntoRoutine(bedtimeMinutes: Int, wakeUpMinutes: Int) {
        val items = routineDao.getAll()
        val wake = items.firstOrNull { it.isWakeUpAlarm }
        if (wake != null) {
            routineDao.update(wake.copy(startMinutes = wakeUpMinutes, endMinutes = wakeUpMinutes))
        }
        val sleep = items.firstOrNull { it.isSleepAlarm }
        if (sleep != null) {
            routineDao.update(sleep.copy(startMinutes = bedtimeMinutes, endMinutes = bedtimeMinutes))
        }
        val prep = items.firstOrNull { it.id == 22 }
        if (prep != null) {
            val prepStart = ((bedtimeMinutes - 15) + 1440) % 1440
            routineDao.update(prep.copy(startMinutes = prepStart, endMinutes = bedtimeMinutes))
        }
        settings.setSleepSchedule(bedtimeMinutes, wakeUpMinutes)
    }

    suspend fun logStudySession(
        subjectKey: String,
        durationSeconds: Int,
        targetSeconds: Int,
        completed: Boolean
    ) {
        if (durationSeconds <= 0) return
        studySessionDao.insert(
            StudySessionEntity(
                subjectKey = subjectKey,
                durationSeconds = durationSeconds,
                targetSeconds = targetSeconds,
                completed = completed,
                timestampMillis = System.currentTimeMillis(),
                dateKey = TimeUtils.todayDateKey()
            )
        )
    }

    suspend fun startSleepNow(targetMinutes: Int) {
        if (sleepLogDao.getActiveSleep() != null) return
        sleepLogDao.insert(
            SleepLogEntity(
                dateKey = TimeUtils.todayDateKey(),
                sleepStartMillis = System.currentTimeMillis(),
                targetMinutes = targetMinutes
            )
        )
    }

    suspend fun finishSleepNow() {
        val active = sleepLogDao.getActiveSleep() ?: return
        val now = System.currentTimeMillis()
        val durationMin = ((now - active.sleepStartMillis) / 60_000L).toInt().coerceAtLeast(1)
        sleepLogDao.update(active.copy(wakeEndMillis = now, durationMinutes = durationMin))
    }

    suspend fun logNotification(
        routineId: Int,
        eventType: String,
        title: String,
        message: String,
        scheduledTimeMillis: Long
    ) {
        notificationLogDao.insert(
            NotificationLogEntity(
                routineId = routineId,
                eventType = eventType,
                title = title,
                message = message,
                scheduledTimeMillis = scheduledTimeMillis,
                triggeredAtMillis = System.currentTimeMillis(),
                dateKey = TimeUtils.todayDateKey()
            )
        )
    }

    suspend fun hasLoggedEventToday(routineId: Int, eventType: String): Boolean =
        notificationLogDao.countForEvent(routineId, eventType, TimeUtils.todayDateKey()) > 0

    suspend fun clearNotificationLogs() = notificationLogDao.clearAll()
}
