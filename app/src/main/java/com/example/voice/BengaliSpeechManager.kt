package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechRecognitionUiState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val rmsNormalized: Float = 0f,
    val lastErrorBn: String? = null,
)

class BengaliSpeechManager(private val context: Context) {

    private val _state = MutableStateFlow(
        SpeechRecognitionUiState(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(context),
        ),
    )
    val state: StateFlow<SpeechRecognitionUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onFailureCallback: ((String) -> Unit)? = null

    fun refreshAvailability() {
        _state.value = _state.value.copy(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(context),
        )
    }

    fun startListening(
        onFinalTranscript: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            val msg = "এই ডিভাইসে ভয়েস রিকগনিশন সেবা পাওয়া যায়নি। অনুগ্রহ করে টাইপ করে কথা বলুন।"
            _state.value = _state.value.copy(isAvailable = false, isListening = false, lastErrorBn = msg)
            onError(msg)
            return
        }

        onFinalResultCallback = onFinalTranscript
        onFailureCallback = onError

        runCatching {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(createListener())
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            _state.value = _state.value.copy(
                isAvailable = true,
                isListening = true,
                partialTranscript = "",
                rmsNormalized = 0.1f,
                lastErrorBn = null,
            )
            speechRecognizer?.startListening(intent)
        }.onFailure { err ->
            val msg = "মাইক্রোফোন চালু করা যায়নি: ${err.localizedMessage ?: "অজানা ত্রুটি"}"
            _state.value = _state.value.copy(isListening = false, rmsNormalized = 0f, lastErrorBn = msg)
            onError(msg)
        }
    }

    fun cancelListening() {
        runCatching { speechRecognizer?.cancel() }
        _state.value = _state.value.copy(
            isListening = false,
            partialTranscript = "",
            rmsNormalized = 0f,
        )
    }

    fun destroy() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(isListening = true, lastErrorBn = null)
        }

        override fun onBeginningOfSpeech() {
            _state.value = _state.value.copy(isListening = true)
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.value = _state.value.copy(rmsNormalized = normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.value = _state.value.copy(rmsNormalized = 0.05f)
        }

        override fun onError(error: Int) {
            val messageBn = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "অডিও রেকর্ডিংয়ে সমস্যা হয়েছে।"
                SpeechRecognizer.ERROR_CLIENT -> "ভয়েস রিকগনিশন বাতিল করা হয়েছে।"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "মাইক্রোফোন ব্যবহারের অনুমতি প্রয়োজন।"
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "স্পিচ রিকগনিশনের জন্য ইন্টারনেট সংযোগ প্রয়োজন।"
                SpeechRecognizer.ERROR_NO_MATCH -> "আপনার কথা স্পষ্ট বোঝা যায়নি, অনুগ্রহ করে আবার বলুন।"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "স্পিচ সার্ভিস ব্যস্ত আছে, একটু পরে চেষ্টা করুন।"
                SpeechRecognizer.ERROR_SERVER -> "স্পিচ সার্ভারের সাথে সংযোগে সমস্যা হয়েছে।"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কোনো কথা শোনা যায়নি। আবার চেষ্টা করুন।"
                else -> "ভয়েস বুঝতে সমস্যা হয়েছে (কোড $error)।"
            }
            _state.value = _state.value.copy(
                isListening = false,
                rmsNormalized = 0f,
                lastErrorBn = messageBn,
            )
            onFailureCallback?.invoke(messageBn)
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val best = matches.firstOrNull()?.trim().orEmpty()
            _state.value = _state.value.copy(
                isListening = false,
                partialTranscript = "",
                rmsNormalized = 0f,
                lastErrorBn = null,
            )
            if (best.isNotEmpty()) {
                onFinalResultCallback?.invoke(best)
            } else {
                val msg = "আপনার কথা স্পষ্ট বোঝা যায়নি, অনুগ্রহ করে আবার বলুন।"
                _state.value = _state.value.copy(lastErrorBn = msg)
                onFailureCallback?.invoke(msg)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val partial = matches.firstOrNull()?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                _state.value = _state.value.copy(partialTranscript = partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
