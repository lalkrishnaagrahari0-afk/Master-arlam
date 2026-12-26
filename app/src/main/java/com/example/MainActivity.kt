package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppLanguage
import com.example.data.model.SoundPreset
import com.example.data.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.components.ActivePlaybackBanner
import com.example.ui.screens.AlarmStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SleepScreen
import com.example.ui.screens.StudyTimerScreen
import com.example.ui.theme.SmartStudyTheme

private data class NavDestination(
    val route: String,
    val labelEn: String,
    val labelNe: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private const val ROUTE_TODAY = "today"
private const val ROUTE_TIMERS = "timers"
private const val ROUTE_ALARMS = "alarms"
private const val ROUTE_SLEEP = "sleep"
private const val ROUTE_SETTINGS = "settings"

private val DESTINATIONS = listOf(
    NavDestination(ROUTE_TODAY, "Today", "आज", Icons.Rounded.Today, Icons.Outlined.Today),
    NavDestination(ROUTE_TIMERS, "Timers", "टाइमर", Icons.Rounded.Timer, Icons.Outlined.Timer),
    NavDestination(ROUTE_ALARMS, "Alarms", "अलार्म", Icons.Rounded.MusicNote, Icons.Outlined.MusicNote),
    NavDestination(ROUTE_SLEEP, "Sleep", "निद्रा", Icons.Rounded.Bedtime, Icons.Outlined.Bedtime),
    NavDestination(ROUTE_SETTINGS, "Settings", "सेटिङ", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {

    private var mainViewModel: MainViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: MainViewModel = viewModel()
            mainViewModel = vm
            val settings by vm.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val notificationPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                vm.refreshPermissions()
                vm.rescheduleAndRefreshHealth()
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            SmartStudyTheme(darkTheme = darkTheme) {
                SmartStudyAppRoot(
                    viewModel = vm,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mainViewModel?.refreshPermissions()
    }
}

@Composable
private fun SmartStudyAppRoot(
    viewModel: MainViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: ROUTE_TODAY

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val routineItems by viewModel.routineItems.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val todayStudySeconds by viewModel.todayStudySeconds.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val recentSessions by viewModel.recentStudySessions.collectAsStateWithLifecycle()
    val recentSleepLogs by viewModel.recentSleepLogs.collectAsStateWithLifecycle()
    val activeSleep by viewModel.activeSleep.collectAsStateWithLifecycle()
    val notificationLogs by viewModel.notificationLogs.collectAsStateWithLifecycle()
    val alarmHealth by viewModel.alarmHealth.collectAsStateWithLifecycle()
    val ttsStatus by viewModel.ttsStatus.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val nepali = settings.language == AppLanguage.NEPALI

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(ROUTE_TODAY) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelEn
                                    )
                                },
                                label = { Text(if (nepali) dest.labelNe else dest.labelEn, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelEn
                                    )
                                },
                                label = { Text(if (nepali) dest.labelNe else dest.labelEn) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    ActivePlaybackBanner(
                        state = playbackState,
                        onStop = viewModel::stopAudio
                    )

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TODAY,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    ) {
                        composable(ROUTE_TODAY) {
                            DashboardScreen(
                                nowMillis = nowMillis,
                                items = routineItems,
                                settings = settings,
                                todayStudySeconds = todayStudySeconds,
                                alarmHealth = alarmHealth,
                                verifyPin = viewModel::verifyAdminPin,
                                onToggleLock = viewModel::setTimetableLocked,
                                onToggleItemEnabled = viewModel::toggleRoutineEnabled,
                                onSaveItem = viewModel::saveRoutineItem,
                                onDeleteItem = viewModel::deleteRoutineItem,
                                onSpeakItem = viewModel::speakCurrentItem,
                                onTestNotification = viewModel::sendTestNotification,
                                onOpenExactAlarmSettings = viewModel::openExactAlarmSettings,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onNavigateToSleep = { navigateTo(ROUTE_SLEEP) }
                            )
                        }

                        composable(ROUTE_TIMERS) {
                            StudyTimerScreen(
                                timerState = timerState,
                                settings = settings,
                                todayStudySeconds = todayStudySeconds,
                                recentSessions = recentSessions,
                                onSelectSubject = viewModel::selectTimerSubject,
                                onSelectDuration = viewModel::setTimerDurationMinutes,
                                onStartOrResume = viewModel::startOrResumeTimer,
                                onPause = viewModel::pauseTimer,
                                onComplete = { viewModel.completeTimer(false) },
                                onReset = viewModel::resetTimer
                            )
                        }

                        composable(ROUTE_ALARMS) {
                            AlarmStudioScreen(
                                settings = settings,
                                ttsStatus = ttsStatus,
                                playbackState = playbackState,
                                onSelectWakeSound = viewModel::setWakeUpSound,
                                onSelectStudySound = viewModel::setStudySound,
                                onCustomAudioPicked = viewModel::handleCustomAudioSelected,
                                onPlayPreview = { preset, title -> viewModel.playSoundPreview(preset, title, loop = true) },
                                onStopAudio = viewModel::stopAudio,
                                onAlarmVolumeChange = viewModel::setAlarmVolume,
                                onAlarmRepeatChange = viewModel::setAlarmRepeat,
                                onSingingAlarmToggle = viewModel::setSingingAlarmEnabled,
                                onVoiceEnabledToggle = viewModel::setVoiceEnabled,
                                onVoiceLanguageChange = viewModel::setVoiceLanguage,
                                onVoiceGenderChange = viewModel::setVoiceGender,
                                onSelectVoiceName = viewModel::setSelectedVoiceName,
                                onVoiceSpeedChange = viewModel::setVoiceSpeed,
                                onVoiceVolumeChange = viewModel::setVoiceVolume,
                                onSpeakPhrase = viewModel::speakPhrase,
                                onOpenTtsInstall = viewModel::openTtsInstallSettings
                            )
                        }

                        composable(ROUTE_SLEEP) {
                            SleepScreen(
                                settings = settings,
                                activeSleep = activeSleep,
                                recentLogs = recentSleepLogs,
                                playbackState = playbackState,
                                verifyPin = viewModel::verifyAdminPin,
                                onUpdateSleepSchedule = viewModel::updateSleepSchedule,
                                onToggleBedtimeMusic = viewModel::setBedtimeMusicEnabled,
                                onToggleMorningAlarm = viewModel::setMorningSingingAlarmEnabled,
                                onPlayBedtimeMusic = {
                                    viewModel.playSoundPreview(
                                        SoundPreset.RELAXING_BEDTIME,
                                        "Relaxing Bedtime Music",
                                        loop = true
                                    )
                                },
                                onStopAudio = viewModel::stopAudio,
                                onStartSleep = viewModel::startSleepSession,
                                onFinishSleep = viewModel::endSleepSession
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                alarmHealth = alarmHealth,
                                notificationLogs = notificationLogs,
                                verifyPin = viewModel::verifyAdminPin,
                                onLanguageChange = viewModel::setLanguage,
                                onThemeModeChange = viewModel::setThemeMode,
                                onNotificationsToggle = viewModel::setNotificationsEnabled,
                                onVoiceToggle = viewModel::setVoiceEnabled,
                                onSingingToggle = viewModel::setSingingAlarmEnabled,
                                onCompletionToggle = viewModel::setCompletionReminderEnabled,
                                onMissedToggle = viewModel::setMissedReminderEnabled,
                                onAlarmVolumeChange = viewModel::setAlarmVolume,
                                onToggleLock = viewModel::setTimetableLocked,
                                onChangePin = viewModel::updateAdminPin,
                                onRestoreDefaults = viewModel::restoreDefaultTimetable,
                                onRescheduleNow = { viewModel.rescheduleAndRefreshHealth(showToastMessage = true) },
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onOpenExactAlarmSettings = viewModel::openExactAlarmSettings,
                                onOpenBatterySettings = viewModel::openBatterySettings,
                                onOpenTtsInstallSettings = viewModel::openTtsInstallSettings,
                                onClearLogs = viewModel::clearNotificationLogs
                            )
                        }
                    }
                }
            }
        }
    }
}
