package com.example

import android.app.Application
import com.example.alarm.AlarmScheduler
import com.example.alarm.NotificationHelper
import com.example.alarm.VoiceAnnouncementManager
import com.example.data.SmartStudyRepository
import com.example.data.local.SettingsRepository
import com.example.data.local.SmartStudyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
    val database: SmartStudyDatabase = SmartStudyDatabase.getInstance(app)
    val settingsRepository: SettingsRepository = SettingsRepository(app)
    val repository: SmartStudyRepository = SmartStudyRepository(
        routineDao = database.routineDao(),
        studySessionDao = database.studySessionDao(),
        sleepLogDao = database.sleepLogDao(),
        notificationLogDao = database.notificationLogDao(),
        settings = settingsRepository
    )
    val alarmScheduler: AlarmScheduler = AlarmScheduler(app)
    val voiceManager: VoiceAnnouncementManager = VoiceAnnouncementManager(app)
}

class SmartStudyApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureSeeded()
            val items = container.repository.getAllRoutineItems()
            val settings = container.repository.settings.current()
            container.alarmScheduler.rescheduleAll(items, settings)
        }
    }
}
