package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.MainActivity
import com.example.data.local.AppSettings
import com.example.data.local.RoutineItemEntity
import com.example.data.local.TimeUtils

data class AlarmHealthStatus(
    val canScheduleExactAlarms: Boolean,
    val notificationsGranted: Boolean,
    val scheduledCount: Int,
    val nextWakeUpMillis: Long?
)

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun openBatteryOptimizationSettings() {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun rescheduleAll(items: List<RoutineItemEntity>, settings: AppSettings): Int {
        // Cancel existing deterministic slots first to prevent any duplicates
        items.forEach { cancelItem(it.id) }
        if (!settings.notificationsEnabled && !settings.singingAlarmEnabled && !settings.voiceEnabled) {
            return 0
        }

        var count = 0
        items.filter { it.isEnabled }.forEach { item ->
            scheduleStart(item)
            count++
            if (settings.completionReminderEnabled && item.durationMinutes > 0) {
                scheduleEnd(item)
                count++
            }
        }
        return count
    }

    fun scheduleStart(item: RoutineItemEntity) {
        val triggerAt = TimeUtils.nextOccurrenceMillis(item.startMinutes)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_START_ROUTINE
            putExtra(AlarmReceiver.EXTRA_ROUTINE_ID, item.id)
            putExtra(AlarmReceiver.EXTRA_SCHEDULED_MILLIS, triggerAt)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            startRequestCode(item.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleTrigger(triggerAt, pending, isAlarmClock = item.isWakeUpAlarm)
    }

    fun scheduleEnd(item: RoutineItemEntity) {
        if (item.durationMinutes <= 0) return
        val triggerAt = TimeUtils.nextOccurrenceMillis(item.endMinutes)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_END_ROUTINE
            putExtra(AlarmReceiver.EXTRA_ROUTINE_ID, item.id)
            putExtra(AlarmReceiver.EXTRA_SCHEDULED_MILLIS, triggerAt)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            endRequestCode(item.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleTrigger(triggerAt, pending, isAlarmClock = false)
    }

    fun scheduleSnooze(routineId: Int, delayMinutes: Int = 5) {
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_START_ROUTINE
            putExtra(AlarmReceiver.EXTRA_ROUTINE_ID, routineId)
            putExtra(AlarmReceiver.EXTRA_SCHEDULED_MILLIS, triggerAt)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, true)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(routineId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleTrigger(triggerAt, pending, isAlarmClock = true)
    }

    fun cancelItem(routineId: Int) {
        listOf(
            startRequestCode(routineId) to AlarmReceiver.ACTION_START_ROUTINE,
            endRequestCode(routineId) to AlarmReceiver.ACTION_END_ROUTINE,
            snoozeRequestCode(routineId) to AlarmReceiver.ACTION_START_ROUTINE
        ).forEach { (code, action) ->
            val intent = Intent(context, AlarmReceiver::class.java).apply { this.action = action }
            val existing = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }

    private fun scheduleTrigger(
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        isAlarmClock: Boolean
    ) {
        runCatching {
            if (isAlarmClock && canScheduleExact()) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent
                )
            } else if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }.onFailure {
            // Last-resort safe fallback
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    companion object {
        private fun startRequestCode(id: Int) = 10_000 + id
        private fun endRequestCode(id: Int) = 20_000 + id
        private fun snoozeRequestCode(id: Int) = 30_000 + id
    }
}
