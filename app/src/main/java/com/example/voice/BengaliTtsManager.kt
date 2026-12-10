package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class BengaliVoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val isLikelyFemale: Boolean,
    val requiresNetwork: Boolean,
)

data class TtsUiState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val bengaliSupported: Boolean = false,
    val availableVoices: List<BengaliVoiceOption> = emptyList(),
    val activeVoiceName: String = "",
    val statusMessageBn: String = "ভয়েস ইঞ্জিন প্রস্তুত হচ্ছে…",
)

class BengaliTtsManager(private val context: Context) {

    private val _state = MutableStateFlow(TtsUiState())
    val state: StateFlow<TtsUiState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var currentOnDone: (() -> Unit)? = null
    private var initialized = false

    init {
        initializeEngine()
    }

    private fun initializeEngine() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                initialized = true
                configureBengaliLocaleAndVoices()
            } else {
                initialized = false
                _state.value = _state.value.copy(
                    isReady = false,
                    bengaliSupported = false,
                    statusMessageBn = "ডিভাইসে Text-to-Speech ইঞ্জিন চালু করা যায়নি।",
                )
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _state.value = _state.value.copy(isSpeaking = true)
            }

            override fun onDone(utteranceId: String?) {
                _state.value = _state.value.copy(isSpeaking = false)
                val callback = currentOnDone
                currentOnDone = null
                callback?.invoke()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _state.value = _state.value.copy(isSpeaking = false)
                currentOnDone = null
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _state.value = _state.value.copy(isSpeaking = false)
                currentOnDone = null
            }
        })
    }

    fun refreshVoices() {
        if (initialized) {
            configureBengaliLocaleAndVoices()
        }
    }

    private fun configureBengaliLocaleAndVoices() {
        val engine = tts ?: return
        val bdLocale = Locale.Builder().setLanguage("bn").setRegion("BD").build()
        val inLocale = Locale.Builder().setLanguage("bn").setRegion("IN").build()

        val bdSupport = engine.isLanguageAvailable(bdLocale)
        val inSupport = engine.isLanguageAvailable(inLocale)
        val hasBengali = bdSupport >= TextToSpeech.LANG_AVAILABLE || inSupport >= TextToSpeech.LANG_AVAILABLE

        if (bdSupport >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = bdLocale
        } else if (inSupport >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = inLocale
        }

        val allVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val bengaliVoices = allVoices
            .filter { it.locale.language.equals("bn", ignoreCase = true) }
            .sortedWith(
                compareByDescending<Voice> { it.locale.country.equals("BD", ignoreCase = true) }
                    .thenByDescending { isLikelyFemaleVoice(it) }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.name },
            )

        val options = bengaliVoices.mapIndexed { idx, voice ->
            val likelyFemale = isLikelyFemaleVoice(voice)
            val regionLabel = if (voice.locale.country.equals("BD", ignoreCase = true)) "বাংলাদেশ" else "বাংলা"
            val genderLabel = if (likelyFemale) "নারী কণ্ঠ" else "কণ্ঠ ${idx + 1}"
            val offlineLabel = if (voice.isNetworkConnectionRequired) "অনলাইন" else "অফলাইন"
            BengaliVoiceOption(
                name = voice.name,
                displayLabel = "$regionLabel • $genderLabel ($offlineLabel)",
                localeTag = voice.locale.toLanguageTag(),
                isLikelyFemale = likelyFemale,
                requiresNetwork = voice.isNetworkConnectionRequired,
            )
        }

        val chosen = bengaliVoices.firstOrNull()
        if (chosen != null) {
            runCatching { engine.voice = chosen }
        }

        val statusBn = when {
            options.isNotEmpty() -> "বাংলা কণ্ঠ প্রস্তুত (${options.first().displayLabel})"
            hasBengali -> "বাংলা কণ্ঠ সক্রিয় আছে"
            else -> "এই ফোনে বাংলা ভয়েস ডেটা ইনস্টল করা নেই। সিস্টেম TTS সেটিংস থেকে বাংলা কণ্ঠ ডাউনলোড করুন।"
        }

        _state.value = _state.value.copy(
            isReady = true,
            bengaliSupported = hasBengali || options.isNotEmpty(),
            availableVoices = options,
            activeVoiceName = chosen?.name ?: "",
            statusMessageBn = statusBn,
        )
    }

    private fun isLikelyFemaleVoice(voice: Voice): Boolean {
        val lower = voice.name.lowercase()
        val features = voice.features?.joinToString(" ")?.lowercase().orEmpty()
        return lower.contains("female") ||
            lower.contains("sfb") ||
            lower.contains("x-sfb") ||
            lower.contains("x-sfg") ||
            lower.contains("bn-bd-x-ban") ||
            features.contains("female")
    }

    fun speak(
        text: String,
        preferredVoiceName: String,
        speechRate: Float,
        pitch: Float,
        onComplete: (() -> Unit)? = null,
    ) {
        val engine = tts
        if (engine == null || !initialized || text.isBlank()) {
            onComplete?.invoke()
            return
        }

        currentOnDone = onComplete

        if (preferredVoiceName.isNotBlank()) {
            val matched = runCatching {
                engine.voices?.firstOrNull { it.name == preferredVoiceName }
            }.getOrNull()
            if (matched != null) {
                runCatching { engine.voice = matched }
                _state.value = _state.value.copy(activeVoiceName = matched.name)
            }
        }

        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.5f))
        engine.setPitch(pitch.coerceIn(0.7f, 1.4f))

        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.ERROR) {
            _state.value = _state.value.copy(isSpeaking = false)
            currentOnDone = null
            onComplete?.invoke()
        }
    }

    fun stop() {
        currentOnDone = null
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(isSpeaking = false)
    }

    fun openSystemTtsSettings() {
        runCatching {
            val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun shutdown() {
        currentOnDone = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
