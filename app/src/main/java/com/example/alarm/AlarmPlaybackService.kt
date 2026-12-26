package com.example.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.IBinder
import com.example.SmartStudyApp
import com.example.data.model.SoundPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlaybackState(
    val isPlaying: Boolean = false,
    val title: String = "",
    val activePreset: SoundPreset? = null,
    val activeRoutineId: Int = -1
)

class AlarmPlaybackService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var autoStopJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlayback()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PLAY_ALARM -> {
                val routineId = intent.getIntExtra(EXTRA_ROUTINE_ID, -1)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Smart Study Alarm"
                val voiceText = intent.getStringExtra(EXTRA_VOICE_TEXT).orEmpty()
                val presetKey = intent.getStringExtra(EXTRA_PRESET_KEY) ?: SoundPreset.SOFT_MORNING.key
                val playMusic = intent.getBooleanExtra(EXTRA_PLAY_MUSIC, true)
                val playVoice = intent.getBooleanExtra(EXTRA_PLAY_VOICE, false)
                val loopAudio = intent.getBooleanExtra(EXTRA_LOOP, true)
                val autoStopSeconds = intent.getIntExtra(EXTRA_AUTO_STOP_SECONDS, 60)

                val foregroundNotification = NotificationHelper.buildPlaybackForegroundNotification(
                    context = this,
                    title = title,
                    subtitle = if (playVoice) "Playing alarm & voice reminder" else "Playing alarm audio",
                    routineId = routineId
                )
                startForeground(NotificationHelper.PLAYBACK_NOTIFICATION_ID, foregroundNotification)

                scope.launch {
                    val app = application as SmartStudyApp
                    val settings = app.container.repository.settings.current()
                    val preset = SoundPreset.fromKey(presetKey)

                    _playbackState.value = PlaybackState(
                        isPlaying = true,
                        title = title,
                        activePreset = if (playMusic) preset else null,
                        activeRoutineId = routineId
                    )

                    if (playMusic) {
                        startAudio(
                            preset = preset,
                            customUriStr = settings.customAudioUri,
                            volume = settings.alarmVolume,
                            loop = loopAudio
                        )
                    }

                    if (playVoice && voiceText.isNotBlank()) {
                        // Brief delay so chime introduces the announcement cleanly
                        if (playMusic) delay(1_200L)
                        app.container.voiceManager.speak(voiceText, settings)
                    }

                    autoStopJob?.cancel()
                    autoStopJob = scope.launch {
                        delay(autoStopSeconds * 1_000L)
                        stopPlayback()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun startAudio(
        preset: SoundPreset,
        customUriStr: String,
        volume: Float,
        loop: Boolean
    ) {
        releasePlayer()
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            val dataSet = if (preset == SoundPreset.CUSTOM && customUriStr.isNotBlank()) {
                runCatching {
                    player.setDataSource(this, Uri.parse(customUriStr))
                    true
                }.getOrDefault(false)
            } else {
                val file = MusicSynthesizer.getOrCreateAudioFile(this, preset)
                if (file != null && file.exists()) {
                    player.setDataSource(file.absolutePath)
                    true
                } else false
            }

            if (!dataSet) {
                val fallback = MusicSynthesizer.getOrCreateAudioFile(this, SoundPreset.SOFT_MORNING)
                if (fallback != null && fallback.exists()) {
                    player.setDataSource(fallback.absolutePath)
                } else {
                    player.release()
                    return
                }
            }

            val v = volume.coerceIn(0f, 1f)
            player.setVolume(v, v)
            player.isLooping = loop
            player.setOnCompletionListener {
                if (!loop) {
                    _playbackState.value = PlaybackState()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            player.prepare()
            player.start()
            mediaPlayer = player
        } catch (_: Exception) {
            player.release()
        }
    }

    private fun stopPlayback() {
        autoStopJob?.cancel()
        releasePlayer()
        runCatching { (application as SmartStudyApp).container.voiceManager.stop() }
        _playbackState.value = PlaybackState()
    }

    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    override fun onDestroy() {
        stopPlayback()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_ALARM = "com.example.smartstudy.SERVICE_PLAY_ALARM"
        const val ACTION_STOP = "com.example.smartstudy.SERVICE_STOP"

        const val EXTRA_ROUTINE_ID = "routine_id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_VOICE_TEXT = "voice_text"
        const val EXTRA_PRESET_KEY = "preset_key"
        const val EXTRA_PLAY_MUSIC = "play_music"
        const val EXTRA_PLAY_VOICE = "play_voice"
        const val EXTRA_LOOP = "loop"
        const val EXTRA_AUTO_STOP_SECONDS = "auto_stop_seconds"

        private val _playbackState = MutableStateFlow(PlaybackState())
        val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

        fun startPlayback(
            context: Context,
            routineId: Int,
            title: String,
            voiceText: String,
            preset: SoundPreset,
            playMusic: Boolean,
            playVoice: Boolean,
            loop: Boolean,
            autoStopSeconds: Int
        ) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = ACTION_PLAY_ALARM
                putExtra(EXTRA_ROUTINE_ID, routineId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_VOICE_TEXT, voiceText)
                putExtra(EXTRA_PRESET_KEY, preset.key)
                putExtra(EXTRA_PLAY_MUSIC, playMusic)
                putExtra(EXTRA_PLAY_VOICE, playVoice)
                putExtra(EXTRA_LOOP, loop)
                putExtra(EXTRA_AUTO_STOP_SECONDS, autoStopSeconds)
            }
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stopPlayback(context: Context) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
