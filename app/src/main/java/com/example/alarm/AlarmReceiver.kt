package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.SmartStudyApp
import com.example.data.model.AppLanguage
import com.example.data.model.SoundPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val routineId = intent.getIntExtra(EXTRA_ROUTINE_ID, -1)
        val scheduledMillis = intent.getLongExtra(EXTRA_SCHEDULED_MILLIS, System.currentTimeMillis())
        val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as SmartStudyApp
                val repo = app.container.repository
                val scheduler = app.container.alarmScheduler
                val settings = repo.settings.current()

                when (action) {
                    ACTION_STOP_ALARM -> {
                        AlarmPlaybackService.stopPlayback(context)
                        if (routineId > 0) {
                            runCatching {
                                NotificationManagerCompat.from(context).cancel(1000 + routineId)
                            }
                        }
                    }

                    ACTION_SNOOZE_ALARM -> {
                        AlarmPlaybackService.stopPlayback(context)
                        if (routineId > 0) {
                            scheduler.scheduleSnooze(routineId, delayMinutes = 5)
                            runCatching {
                                NotificationManagerCompat.from(context).cancel(1000 + routineId)
                            }
                            repo.logNotification(
                                routineId = routineId,
                                eventType = "SNOOZE",
                                title = "Snoozed 5 minutes",
                                message = "Alarm rescheduled for 5 minutes later.",
                                scheduledTimeMillis = scheduledMillis
                            )
                        }
                    }

                    ACTION_START_ROUTINE -> {
                        val item = repo.getRoutineById(routineId) ?: return@launch
                        // Always reschedule next day's alarm for non-snooze triggers
                        if (!isSnooze && item.isEnabled) {
                            scheduler.scheduleStart(item)
                        }
                        if (!item.isEnabled && !isSnooze) return@launch

                        val nepali = settings.voiceLanguage == AppLanguage.NEPALI
                        val title = if (settings.language == AppLanguage.NEPALI) item.titleNe else item.titleEn
                        val notifMsg = if (settings.language == AppLanguage.NEPALI) item.notificationNe else item.notificationEn
                        val voiceText = if (nepali) item.voiceNe else item.voiceEn

                        if (settings.notificationsEnabled) {
                            NotificationHelper.showRoutineStartNotification(context, item, settings)
                        }

                        repo.logNotification(
                            routineId = item.id,
                            eventType = "START",
                            title = title,
                            message = notifMsg,
                            scheduledTimeMillis = scheduledMillis
                        )

                        val shouldPlayMusic = settings.singingAlarmEnabled && (
                            (item.isWakeUpAlarm && settings.morningSingingAlarmEnabled) ||
                                (item.isSleepAlarm && settings.bedtimeMusicEnabled) ||
                                item.playSingingAlarm
                            )
                        val shouldSpeak = settings.voiceEnabled

                        if (shouldPlayMusic || shouldSpeak) {
                            val preset = when {
                                item.isWakeUpAlarm -> settings.wakeUpSound
                                item.isSleepAlarm -> settings.bedtimeSound
                                item.playSingingAlarm -> settings.studySound
                                else -> SoundPreset.fromKey(item.soundPresetKey)
                            }
                            val autoStopSec = if (item.isWakeUpAlarm) 240 else if (item.isSleepAlarm) 60 else 35
                            AlarmPlaybackService.startPlayback(
                                context = context,
                                routineId = item.id,
                                title = title,
                                voiceText = voiceText,
                                preset = preset,
                                playMusic = shouldPlayMusic,
                                playVoice = shouldSpeak,
                                loop = item.isWakeUpAlarm && settings.alarmRepeat,
                                autoStopSeconds = autoStopSec
                            )
                        }

                        if (item.isWakeUpAlarm) {
                            val alertIntent = Intent(context, AlarmAlertActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(EXTRA_ROUTINE_ID, item.id)
                            }
                            runCatching { context.startActivity(alertIntent) }
                        }
                    }

                    ACTION_END_ROUTINE -> {
                        val item = repo.getRoutineById(routineId) ?: return@launch
                        if (item.isEnabled) scheduler.scheduleEnd(item)
                        if (settings.notificationsEnabled && settings.completionReminderEnabled) {
                            NotificationHelper.showRoutineCompletionNotification(context, item, settings)
                            repo.logNotification(
                                routineId = item.id,
                                eventType = "END",
                                title = "${item.titleEn} completed",
                                message = "Session finished cleanly.",
                                scheduledTimeMillis = scheduledMillis
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_START_ROUTINE = "com.example.smartstudy.ACTION_START_ROUTINE"
        const val ACTION_END_ROUTINE = "com.example.smartstudy.ACTION_END_ROUTINE"
        const val ACTION_SNOOZE_ALARM = "com.example.smartstudy.ACTION_SNOOZE_ALARM"
        const val ACTION_STOP_ALARM = "com.example.smartstudy.ACTION_STOP_ALARM"
        const val ACTION_DISMISS_NOTIFICATION = "com.example.smartstudy.ACTION_DISMISS_NOTIFICATION"

        const val EXTRA_ROUTINE_ID = "extra_routine_id"
        const val EXTRA_SCHEDULED_MILLIS = "extra_scheduled_millis"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    }
}
