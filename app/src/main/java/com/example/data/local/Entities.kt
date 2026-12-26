package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routine_items")
data class RoutineItemEntity(
    @PrimaryKey val id: Int,
    val titleEn: String,
    val titleNe: String,
    val subjectEn: String = "",
    val subjectNe: String = "",
    val startMinutes: Int, // 0..1439
    val endMinutes: Int,   // 0..1439 (may equal startMinutes for point alarms)
    val categoryKey: String,
    val notificationEn: String,
    val notificationNe: String,
    val voiceEn: String,
    val voiceNe: String,
    val motivationEn: String,
    val motivationNe: String,
    val soundPresetKey: String,
    val isEnabled: Boolean = true,
    val isDefault: Boolean = true,
    val isWakeUpAlarm: Boolean = false,
    val isSleepAlarm: Boolean = false,
    val playSingingAlarm: Boolean = false,
    val sortOrder: Int = 0
) {
    val durationMinutes: Int
        get() {
            if (endMinutes == startMinutes) return 0
            return if (endMinutes > startMinutes) endMinutes - startMinutes
            else (1440 - startMinutes) + endMinutes
        }
}

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectKey: String,
    val durationSeconds: Int,
    val targetSeconds: Int,
    val completed: Boolean,
    val timestampMillis: Long,
    val dateKey: String // YYYY-MM-DD
)

@Entity(tableName = "sleep_logs")
data class SleepLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val sleepStartMillis: Long,
    val wakeEndMillis: Long? = null,
    val targetMinutes: Int = 480,
    val durationMinutes: Int = 0
)

@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Int,
    val eventType: String, // START, END, MISSED, SNOOZE
    val title: String,
    val message: String,
    val scheduledTimeMillis: Long,
    val triggeredAtMillis: Long,
    val dateKey: String
)
