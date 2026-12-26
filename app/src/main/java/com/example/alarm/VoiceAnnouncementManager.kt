package com.example.alarm

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.example.data.local.AppSettings
import com.example.data.model.AppLanguage
import com.example.data.model.VoiceGender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TtsStatus(
    val isReady: Boolean = false,
    val nepaliAvailable: Boolean = false,
    val usingHindiFallback: Boolean = false,
    val englishAvailable: Boolean = false,
    val availableVoices: List<VoiceOption> = emptyList(),
    val statusMessage: String = "Initializing voice engine..."
)

data class VoiceOption(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val genderHint: String
)

class VoiceAnnouncementManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var pendingSpeech: Pair<String, AppSettings>? = null

    private val _status = MutableStateFlow(TtsStatus())
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    init {
        initEngine()
    }

    private fun initEngine() {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            _status.value = TtsStatus(
                isReady = false,
                statusMessage = "TTS engine unavailable on this device."
            )
        }
    }

    override fun onInit(statusCode: Int) {
        if (statusCode != TextToSpeech.SUCCESS) {
            _status.value = TtsStatus(
                isReady = false,
                statusMessage = "Voice engine failed to initialize. Install Google Speech Services."
            )
            return
        }
        val engine = tts ?: return
        val neResult = engine.isLanguageAvailable(Locale.forLanguageTag("ne-NP"))
        val hiResult = engine.isLanguageAvailable(Locale.forLanguageTag("hi-IN"))
        val enResult = engine.isLanguageAvailable(Locale.US)

        val neOk = neResult >= TextToSpeech.LANG_AVAILABLE
        val hiOk = hiResult >= TextToSpeech.LANG_AVAILABLE
        val enOk = enResult >= TextToSpeech.LANG_AVAILABLE

        val voices = runCatching {
            engine.voices
                ?.filter { v ->
                    val lang = v.locale.language.lowercase(Locale.US)
                    lang == "ne" || lang == "hi" || lang == "en"
                }
                ?.sortedBy { v ->
                    when (v.locale.language.lowercase(Locale.US)) {
                        "ne" -> 0
                        "hi" -> 1
                        else -> 2
                    }
                }
                ?.take(30)
                ?.map { v ->
                    VoiceOption(
                        name = v.name,
                        displayName = "${v.locale.displayLanguage} (${v.locale.country}) • ${v.name.substringAfterLast('-')}",
                        localeTag = v.locale.toLanguageTag(),
                        genderHint = inferGenderHint(v)
                    )
                }
                ?: emptyList()
        }.getOrDefault(emptyList())

        val msg = when {
            neOk -> "Nepali & English voices ready."
            hiOk -> "Nepali pack not installed; Devanagari fallback uses Hindi voice. You can install Nepali TTS in device settings."
            enOk -> "English voice ready. Install Nepali voice pack in device TTS settings for Nepali announcements."
            else -> "No supported voice pack installed."
        }

        _status.value = TtsStatus(
            isReady = true,
            nepaliAvailable = neOk,
            usingHindiFallback = !neOk && hiOk,
            englishAvailable = enOk,
            availableVoices = voices,
            statusMessage = msg
        )

        pendingSpeech?.let { (text, settings) ->
            pendingSpeech = null
            speak(text, settings)
        }
    }

    fun speak(text: String, settings: AppSettings, queueFlush: Boolean = true) {
        val engine = tts
        if (engine == null || !_status.value.isReady) {
            pendingSpeech = text to settings
            return
        }
        val targetLocale = when (settings.voiceLanguage) {
            AppLanguage.NEPALI -> when {
                _status.value.nepaliAvailable -> Locale.forLanguageTag("ne-NP")
                _status.value.usingHindiFallback -> Locale.forLanguageTag("hi-IN")
                else -> Locale.US
            }
            AppLanguage.ENGLISH -> Locale.US
        }
        runCatching {
            engine.language = targetLocale
            engine.setSpeechRate(settings.voiceSpeed.coerceIn(0.6f, 1.5f))
            engine.setPitch(
                when (settings.voiceGender) {
                    VoiceGender.FEMALE -> 1.08f
                    VoiceGender.MALE -> 0.92f
                    VoiceGender.DEFAULT -> 1.0f
                }
            )
            applyPreferredVoice(engine, settings, targetLocale)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.voiceVolume.coerceIn(0f, 1f))
            }
            val mode = if (queueFlush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(text, mode, params, "study_alarm_${System.currentTimeMillis()}")
        }
    }

    private fun applyPreferredVoice(engine: TextToSpeech, settings: AppSettings, targetLocale: Locale) {
        val voices = engine.voices ?: return
        if (settings.selectedVoiceName.isNotBlank()) {
            voices.firstOrNull { it.name == settings.selectedVoiceName }?.let {
                engine.voice = it
                return
            }
        }
        val matchingLocale = voices.filter {
            it.locale.language.equals(targetLocale.language, ignoreCase = true)
        }
        val preferred = when (settings.voiceGender) {
            VoiceGender.FEMALE -> matchingLocale.firstOrNull { inferGenderHint(it) == "female" }
            VoiceGender.MALE -> matchingLocale.firstOrNull { inferGenderHint(it) == "male" }
            VoiceGender.DEFAULT -> matchingLocale.firstOrNull()
        }
        (preferred ?: matchingLocale.firstOrNull())?.let { engine.voice = it }
    }

    private fun inferGenderHint(voice: Voice): String {
        val lower = voice.name.lowercase(Locale.US)
        val features = voice.features?.joinToString(" ")?.lowercase(Locale.US).orEmpty()
        return when {
            lower.contains("female") || lower.contains("woman") || features.contains("female") -> "female"
            lower.contains("male") || lower.contains("man") || features.contains("male") -> "male"
            else -> "neutral"
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    fun openInstallTtsDataSettings(context: Context) {
        val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallbackIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(installIntent) }
            .onFailure { runCatching { context.startActivity(fallbackIntent) } }
    }
}
