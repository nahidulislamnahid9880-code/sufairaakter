package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SufairaSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.net.URI

private val Context.sufairaDataStore: DataStore<Preferences> by preferencesDataStore(name = "sufaira_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val CLIENT_TOKEN = stringPreferencesKey("client_token")
        val PREFERRED_VOICE = stringPreferencesKey("preferred_tts_voice")
        val SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val PITCH = floatPreferencesKey("tts_pitch")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
        val CONFIRM_SENSITIVE_ACTIONS = booleanPreferencesKey("confirm_sensitive_actions")
        val SHARE_HISTORY_WITH_AI = booleanPreferencesKey("share_history_with_ai")
        val SAVE_HISTORY_LOCALLY = booleanPreferencesKey("save_history_locally")
    }

    val settingsFlow: Flow<SufairaSettings> = context.sufairaDataStore.data.map { prefs ->
        SufairaSettings(
            backendUrl = prefs[Keys.BACKEND_URL] ?: "",
            clientToken = prefs[Keys.CLIENT_TOKEN] ?: "",
            preferredTtsVoiceName = prefs[Keys.PREFERRED_VOICE] ?: "",
            ttsSpeechRate = prefs[Keys.SPEECH_RATE] ?: 0.98f,
            ttsPitch = prefs[Keys.PITCH] ?: 1.06f,
            continuousConversation = prefs[Keys.CONTINUOUS_CONVERSATION] ?: false,
            confirmSensitiveActions = prefs[Keys.CONFIRM_SENSITIVE_ACTIONS] ?: true,
            shareHistoryWithAi = prefs[Keys.SHARE_HISTORY_WITH_AI] ?: true,
            saveHistoryLocally = prefs[Keys.SAVE_HISTORY_LOCALLY] ?: true,
        )
    }

    suspend fun updateBackendConfig(url: String, token: String) {
        context.sufairaDataStore.edit { prefs ->
            prefs[Keys.BACKEND_URL] = url.trim().trimEnd('/')
            prefs[Keys.CLIENT_TOKEN] = token.trim()
        }
    }

    suspend fun updateVoiceSettings(voiceName: String, speechRate: Float, pitch: Float) {
        context.sufairaDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_VOICE] = voiceName
            prefs[Keys.SPEECH_RATE] = speechRate.coerceIn(0.6f, 1.5f)
            prefs[Keys.PITCH] = pitch.coerceIn(0.7f, 1.4f)
        }
    }

    suspend fun updateContinuousConversation(enabled: Boolean) {
        context.sufairaDataStore.edit { it[Keys.CONTINUOUS_CONVERSATION] = enabled }
    }

    suspend fun updatePrivacySettings(
        confirmSensitive: Boolean,
        shareHistory: Boolean,
        saveLocally: Boolean,
    ) {
        context.sufairaDataStore.edit { prefs ->
            prefs[Keys.CONFIRM_SENSITIVE_ACTIONS] = confirmSensitive
            prefs[Keys.SHARE_HISTORY_WITH_AI] = shareHistory
            prefs[Keys.SAVE_HISTORY_LOCALLY] = saveLocally
        }
    }

    companion object {
        fun validateBackendUrl(rawUrl: String): UrlValidationResult {
            val trimmed = rawUrl.trim().trimEnd('/')
            if (trimmed.isEmpty()) {
                return UrlValidationResult(false, "ব্যাকএন্ড URL খালি রাখা যাবে না।")
            }
            val uri = runCatching { URI(trimmed) }.getOrNull()
                ?: return UrlValidationResult(false, "সঠিক URL ফরম্যাট দিন (যেমন https://api.example.com)।")
            val scheme = uri.scheme?.lowercase() ?: ""
            val host = uri.host?.lowercase() ?: ""
            if (host.isBlank()) {
                return UrlValidationResult(false, "URL-এ একটি বৈধ হোস্টনেম থাকতে হবে।")
            }
            val isLocalDevHost = host == "10.0.2.2" || host == "localhost" || host == "127.0.0.1"
            return when {
                scheme == "https" -> UrlValidationResult(true, null)
                scheme == "http" && isLocalDevHost -> UrlValidationResult(true, null)
                scheme == "http" -> UrlValidationResult(
                    false,
                    "নিরাপত্তার জন্য রিমোট সার্ভারে অবশ্যই HTTPS (https://) ব্যবহার করতে হবে।",
                )
                else -> UrlValidationResult(false, "শুধুমাত্র https:// প্রোটোকল অনুমোদিত।")
            }
        }
    }
}

data class UrlValidationResult(
    val isValid: Boolean,
    val errorBn: String? = null,
)
