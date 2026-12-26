package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.SoundPreset
import com.example.data.model.ThemeMode
import com.example.data.model.VoiceGender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_study_settings")

data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val singingAlarmEnabled: Boolean = true,
    val voiceLanguage: AppLanguage = AppLanguage.NEPALI,
    val voiceGender: VoiceGender = VoiceGender.DEFAULT,
    val selectedVoiceName: String = "",
    val voiceSpeed: Float = 0.95f,
    val voiceVolume: Float = 0.9f,
    val alarmVolume: Float = 0.85f,
    val alarmRepeat: Boolean = true,
    val wakeUpSound: SoundPreset = SoundPreset.SOFT_MORNING,
    val studySound: SoundPreset = SoundPreset.MOTIVATIONAL,
    val bedtimeSound: SoundPreset = SoundPreset.RELAXING_BEDTIME,
    val customAudioUri: String = "",
    val customAudioName: String = "",
    val isTimetableLocked: Boolean = true,
    val pinHash: String = "",
    val pinSalt: String = "",
    val bedtimeMinutes: Int = 21 * 60 + 30, // 09:30 PM
    val wakeUpMinutes: Int = 5 * 60 + 30,   // 05:30 AM
    val sleepPrepOffsetMinutes: Int = 15,
    val bedtimeMusicEnabled: Boolean = true,
    val morningSingingAlarmEnabled: Boolean = true,
    val missedReminderEnabled: Boolean = true,
    val completionReminderEnabled: Boolean = true,
    val hasSeededDatabase: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val SINGING_ALARM_ENABLED = booleanPreferencesKey("singing_alarm_enabled")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val ALARM_VOLUME = floatPreferencesKey("alarm_volume")
        val ALARM_REPEAT = booleanPreferencesKey("alarm_repeat")
        val WAKE_UP_SOUND = stringPreferencesKey("wake_up_sound")
        val STUDY_SOUND = stringPreferencesKey("study_sound")
        val BEDTIME_SOUND = stringPreferencesKey("bedtime_sound")
        val CUSTOM_AUDIO_URI = stringPreferencesKey("custom_audio_uri")
        val CUSTOM_AUDIO_NAME = stringPreferencesKey("custom_audio_name")
        val TIMETABLE_LOCKED = booleanPreferencesKey("timetable_locked")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BEDTIME_MINUTES = intPreferencesKey("bedtime_minutes")
        val WAKE_UP_MINUTES = intPreferencesKey("wake_up_minutes")
        val SLEEP_PREP_OFFSET = intPreferencesKey("sleep_prep_offset")
        val BEDTIME_MUSIC_ENABLED = booleanPreferencesKey("bedtime_music_enabled")
        val MORNING_SINGING_ALARM_ENABLED = booleanPreferencesKey("morning_singing_alarm_enabled")
        val MISSED_REMINDER_ENABLED = booleanPreferencesKey("missed_reminder_enabled")
        val COMPLETION_REMINDER_ENABLED = booleanPreferencesKey("completion_reminder_enabled")
        val HAS_SEEDED_DB = booleanPreferencesKey("has_seeded_db")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.key),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
            singingAlarmEnabled = prefs[Keys.SINGING_ALARM_ENABLED] ?: true,
            voiceLanguage = AppLanguage.fromCode(prefs[Keys.VOICE_LANGUAGE] ?: AppLanguage.NEPALI.code),
            voiceGender = VoiceGender.fromKey(prefs[Keys.VOICE_GENDER] ?: VoiceGender.DEFAULT.key),
            selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME] ?: "",
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 0.95f,
            voiceVolume = prefs[Keys.VOICE_VOLUME] ?: 0.9f,
            alarmVolume = prefs[Keys.ALARM_VOLUME] ?: 0.85f,
            alarmRepeat = prefs[Keys.ALARM_REPEAT] ?: true,
            wakeUpSound = SoundPreset.fromKey(prefs[Keys.WAKE_UP_SOUND] ?: SoundPreset.SOFT_MORNING.key),
            studySound = SoundPreset.fromKey(prefs[Keys.STUDY_SOUND] ?: SoundPreset.MOTIVATIONAL.key),
            bedtimeSound = SoundPreset.fromKey(prefs[Keys.BEDTIME_SOUND] ?: SoundPreset.RELAXING_BEDTIME.key),
            customAudioUri = prefs[Keys.CUSTOM_AUDIO_URI] ?: "",
            customAudioName = prefs[Keys.CUSTOM_AUDIO_NAME] ?: "",
            isTimetableLocked = prefs[Keys.TIMETABLE_LOCKED] ?: true,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            bedtimeMinutes = prefs[Keys.BEDTIME_MINUTES] ?: (21 * 60 + 30),
            wakeUpMinutes = prefs[Keys.WAKE_UP_MINUTES] ?: (5 * 60 + 30),
            sleepPrepOffsetMinutes = prefs[Keys.SLEEP_PREP_OFFSET] ?: 15,
            bedtimeMusicEnabled = prefs[Keys.BEDTIME_MUSIC_ENABLED] ?: true,
            morningSingingAlarmEnabled = prefs[Keys.MORNING_SINGING_ALARM_ENABLED] ?: true,
            missedReminderEnabled = prefs[Keys.MISSED_REMINDER_ENABLED] ?: true,
            completionReminderEnabled = prefs[Keys.COMPLETION_REMINDER_ENABLED] ?: true,
            hasSeededDatabase = prefs[Keys.HAS_SEEDED_DB] ?: false
        )
    }

    suspend fun current(): AppSettings = settingsFlow.first()

    suspend fun ensureDefaultPinInitialized() {
        val prefs = context.dataStore.data.first()
        if ((prefs[Keys.PIN_HASH] ?: "").isEmpty()) {
            setPin(DEFAULT_ADMIN_PIN)
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setVoiceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_ENABLED] = enabled }
    }

    suspend fun setSingingAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SINGING_ALARM_ENABLED] = enabled }
    }

    suspend fun setVoiceLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.VOICE_LANGUAGE] = language.code }
    }

    suspend fun setVoiceGender(gender: VoiceGender) {
        context.dataStore.edit { it[Keys.VOICE_GENDER] = gender.key }
    }

    suspend fun setSelectedVoiceName(name: String) {
        context.dataStore.edit { it[Keys.SELECTED_VOICE_NAME] = name }
    }

    suspend fun setVoiceSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setVoiceVolume(volume: Float) {
        context.dataStore.edit { it[Keys.VOICE_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setAlarmVolume(volume: Float) {
        context.dataStore.edit { it[Keys.ALARM_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setAlarmRepeat(repeat: Boolean) {
        context.dataStore.edit { it[Keys.ALARM_REPEAT] = repeat }
    }

    suspend fun setWakeUpSound(preset: SoundPreset) {
        context.dataStore.edit { it[Keys.WAKE_UP_SOUND] = preset.key }
    }

    suspend fun setStudySound(preset: SoundPreset) {
        context.dataStore.edit { it[Keys.STUDY_SOUND] = preset.key }
    }

    suspend fun setBedtimeSound(preset: SoundPreset) {
        context.dataStore.edit { it[Keys.BEDTIME_SOUND] = preset.key }
    }

    suspend fun setCustomAudio(uri: String, displayName: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_AUDIO_URI] = uri
            it[Keys.CUSTOM_AUDIO_NAME] = displayName
        }
    }

    suspend fun setTimetableLocked(locked: Boolean) {
        context.dataStore.edit { it[Keys.TIMETABLE_LOCKED] = locked }
    }

    suspend fun setPin(rawPin: String) {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = android.util.Base64.encodeToString(saltBytes, android.util.Base64.NO_WRAP)
        val hash = hashPin(rawPin, salt)
        context.dataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun verifyPin(rawPin: String): Boolean {
        val current = current()
        if (current.pinHash.isEmpty() || current.pinSalt.isEmpty()) {
            return rawPin == DEFAULT_ADMIN_PIN
        }
        return hashPin(rawPin, current.pinSalt) == current.pinHash
    }

    suspend fun setSleepSchedule(bedtimeMinutes: Int, wakeUpMinutes: Int) {
        context.dataStore.edit {
            it[Keys.BEDTIME_MINUTES] = ((bedtimeMinutes % 1440) + 1440) % 1440
            it[Keys.WAKE_UP_MINUTES] = ((wakeUpMinutes % 1440) + 1440) % 1440
        }
    }

    suspend fun setBedtimeMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BEDTIME_MUSIC_ENABLED] = enabled }
    }

    suspend fun setMorningSingingAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MORNING_SINGING_ALARM_ENABLED] = enabled }
    }

    suspend fun setCompletionReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPLETION_REMINDER_ENABLED] = enabled }
    }

    suspend fun setMissedReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MISSED_REMINDER_ENABLED] = enabled }
    }

    suspend fun markDatabaseSeeded() {
        context.dataStore.edit { it[Keys.HAS_SEEDED_DB] = true }
    }

    companion object {
        const val DEFAULT_ADMIN_PIN = "1234"

        fun hashPin(pin: String, salt: String): String {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
