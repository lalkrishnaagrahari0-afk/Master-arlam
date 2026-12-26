package com.example.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.RoutineItemEntity
import com.example.data.local.TimeUtils
import com.example.data.model.AppLanguage

object NotificationHelper {

    const val CHANNEL_WAKE_UP = "wake_up_alarm_channel"
    const val CHANNEL_ROUTINE = "routine_reminder_channel"
    const val CHANNEL_COMPLETION = "study_completion_channel"
    const val CHANNEL_PLAYBACK = "alarm_playback_channel"

    const val PLAYBACK_NOTIFICATION_ID = 9001
    const val MISSED_SUMMARY_NOTIFICATION_ID = 9002

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val wakeChannel = NotificationChannel(
            CHANNEL_WAKE_UP,
            context.getString(R.string.channel_wake_up_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_wake_up_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 800)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, alarmAttrs) // Played by AlarmPlaybackService for full Stop/Snooze control
        }

        val routineChannel = NotificationChannel(
            CHANNEL_ROUTINE,
            context.getString(R.string.channel_routine_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_routine_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 200, 350)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val completionChannel = NotificationChannel(
            CHANNEL_COMPLETION,
            context.getString(R.string.channel_completion_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_completion_desc)
        }

        val playbackChannel = NotificationChannel(
            CHANNEL_PLAYBACK,
            context.getString(R.string.channel_playback_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_playback_desc)
            setSound(null, null)
            enableVibration(false)
        }

        nm.createNotificationChannels(
            listOf(wakeChannel, routineChannel, completionChannel, playbackChannel)
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun buildRoutineStartNotification(
        context: Context,
        item: RoutineItemEntity,
        settings: AppSettings
    ): Notification {
        val nepali = settings.language == AppLanguage.NEPALI
        val scheduledTime = TimeUtils.formatMinutesTo12Hour(item.startMinutes, nepali)
        val activity = if (nepali) item.titleNe else item.titleEn
        val subject = if (nepali) item.subjectNe else item.subjectEn
        val duration = TimeUtils.formatDurationMinutes(item.durationMinutes, nepali)
        val primaryMsg = if (nepali) item.notificationNe else item.notificationEn
        val motivation = if (nepali) item.motivationNe else item.motivationEn

        val title = "$scheduledTime • $activity"
        val bigText = buildString {
            appendLine(primaryMsg)
            if (subject.isNotBlank()) appendLine(if (nepali) "विषय: $subject" else "Subject: $subject")
            if (item.durationMinutes > 0) {
                appendLine(if (nepali) "बाँकी समय: $duration" else "Session duration: $duration")
            }
            append(motivation)
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            item.id * 10 + 1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("extra_routine_id", item.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            item.id * 10 + 2,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_STOP_ALARM
                putExtra(AlarmReceiver.EXTRA_ROUTINE_ID, item.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            item.id * 10 + 3,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_SNOOZE_ALARM
                putExtra(AlarmReceiver.EXTRA_ROUTINE_ID, item.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channel = if (item.isWakeUpAlarm) CHANNEL_WAKE_UP else CHANNEL_ROUTINE

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_study_notification)
            .setContentTitle(title)
            .setContentText(primaryMsg)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (item.isWakeUpAlarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, context.getString(R.string.action_snooze), snoozePendingIntent)
            .addAction(0, context.getString(R.string.action_stop), stopPendingIntent)

        if (item.isWakeUpAlarm) {
            val fullScreenIntent = PendingIntent.getActivity(
                context,
                item.id * 10 + 4,
                Intent(context, AlarmAlertActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AlarmReceiver.EXTRA_ROUTINE_ID, item.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(fullScreenIntent, true)
        }

        return builder.build()
    }

    fun showRoutineStartNotification(
        context: Context,
        item: RoutineItemEntity,
        settings: AppSettings
    ) {
        if (!hasNotificationPermission(context)) return
        val notification = buildRoutineStartNotification(context, item, settings)
        runCatching {
            NotificationManagerCompat.from(context).notify(1000 + item.id, notification)
        }
    }

    fun showRoutineCompletionNotification(
        context: Context,
        item: RoutineItemEntity,
        settings: AppSettings
    ) {
        if (!hasNotificationPermission(context)) return
        val nepali = settings.language == AppLanguage.NEPALI
        val endTime = TimeUtils.formatMinutesTo12Hour(item.endMinutes, nepali)
        val activity = if (nepali) item.titleNe else item.titleEn
        val subject = if (nepali) item.subjectNe else item.subjectEn
        val duration = TimeUtils.formatDurationMinutes(item.durationMinutes, nepali)

        val title = if (nepali) "$endTime • सत्र सम्पन्न!" else "$endTime • Session Completed!"
        val body = buildString {
            append(if (nepali) "$activity ($duration) सम्पन्न भयो।" else "$activity ($duration) completed.")
            if (subject.isNotBlank()) {
                append(if (nepali) " विषय: $subject।" else " Subject: $subject.")
            }
            append(if (nepali) " स्याबास! अर्को कार्यको लागि तयार होऊ।" else " Well done! Get ready for the next activity.")
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            2000 + item.id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_COMPLETION)
            .setSmallIcon(R.drawable.ic_study_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(2000 + item.id, notification)
        }
    }

    fun showMissedRemindersSummary(
        context: Context,
        missedItems: List<RoutineItemEntity>,
        settings: AppSettings
    ) {
        if (missedItems.isEmpty() || !hasNotificationPermission(context)) return
        val nepali = settings.language == AppLanguage.NEPALI
        val title = if (nepali) {
            "छुटेका रिमाइन्डर (${TimeUtils.toNepaliDigits(missedItems.size.toString())})"
        } else {
            "Missed reminders (${missedItems.size})"
        }
        val names = missedItems.take(3).joinToString(", ") {
            val t = TimeUtils.formatMinutesTo12Hour(it.startMinutes, nepali)
            val n = if (nepali) it.titleNe else it.titleEn
            "$t $n"
        }
        val extra = if (missedItems.size > 3) " +${missedItems.size - 3} more" else ""
        val body = if (nepali) {
            "$names$extra — आजको तालिका फेरि जाँच गरी निरन्तरता देउ।"
        } else {
            "$names$extra — Open your timetable to get back on track."
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            MISSED_SUMMARY_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_COMPLETION)
            .setSmallIcon(R.drawable.ic_study_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(MISSED_SUMMARY_NOTIFICATION_ID, notification)
        }
    }

    fun buildPlaybackForegroundNotification(
        context: Context,
        title: String,
        subtitle: String,
        routineId: Int
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            context,
            PLAYBACK_NOTIFICATION_ID,
            Intent(context, AlarmAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmReceiver.EXTRA_ROUTINE_ID, routineId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            context,
            PLAYBACK_NOTIFICATION_ID + 1,
            Intent(context, AlarmPlaybackService::class.java).apply {
                action = AlarmPlaybackService.ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            PLAYBACK_NOTIFICATION_ID + 2,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_SNOOZE_ALARM
                putExtra(AlarmReceiver.EXTRA_ROUTINE_ID, routineId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_PLAYBACK)
            .setSmallIcon(R.drawable.ic_study_notification)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, context.getString(R.string.action_snooze), snoozeIntent)
            .addAction(0, context.getString(R.string.action_stop), stopIntent)
            .build()
    }
}
