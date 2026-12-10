package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.SufairaApplication
import com.example.agent.AndroidActionExecutor
import com.example.agent.PermissionSnapshot
import com.example.data.local.ConversationRepository
import com.example.data.local.SettingsRepository
import com.example.data.model.AgentStepUi
import com.example.data.model.AssistantRequestDto
import com.example.data.model.BackendConnectionState
import com.example.data.model.ChatHistoryItemDto
import com.example.data.model.ChatMessage
import com.example.data.model.DeviceContextDto
import com.example.data.model.MessageRole
import com.example.data.model.ProviderStatusDto
import com.example.data.model.StepStatus
import com.example.data.model.SufairaSettings
import com.example.data.model.VoiceOrbState
import com.example.data.remote.ApiResult
import com.example.data.remote.AssistantApiClient
import com.example.ui.screens.AssistantScreenUiState
import com.example.voice.BengaliSpeechManager
import com.example.voice.BengaliTtsManager
import com.example.voice.TtsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private data class PendingStepContext(
    val messageId: String,
    val stepIndex: Int,
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val appContainer = (application as SufairaApplication).container
    private val conversationRepository: ConversationRepository = appContainer.conversationRepository
    private val settingsRepository: SettingsRepository = appContainer.settingsRepository
    private val apiClient: AssistantApiClient = appContainer.assistantApiClient

    val speechManager = BengaliSpeechManager(application)
    val ttsManager = BengaliTtsManager(application)
    private val actionExecutor = AndroidActionExecutor(application)

    private val _ephemeralMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _inputText = MutableStateFlow("")
    private val _isThinking = MutableStateFlow(false)
    private val _backendState = MutableStateFlow(BackendConnectionState.UNCONFIGURED)
    private val _providerStatuses = MutableStateFlow<List<ProviderStatusDto>>(emptyList())
    private val _connectionCheckMessage = MutableStateFlow<String?>(null)
    private val _isCheckingConnection = MutableStateFlow(false)
    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _pendingConfirmation = MutableStateFlow<PendingStepContext?>(null)
    private val _permissionSnapshot = MutableStateFlow(actionExecutor.getPermissionSnapshot())

    val settingsState: StateFlow<SufairaSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SufairaSettings())

    val ttsState: StateFlow<TtsUiState> = ttsManager.state
    val permissionSnapshot: StateFlow<PermissionSnapshot> = _permissionSnapshot.asStateFlow()
    val providerStatuses: StateFlow<List<ProviderStatusDto>> = _providerStatuses.asStateFlow()
    val connectionCheckMessage: StateFlow<String?> = _connectionCheckMessage.asStateFlow()
    val isCheckingConnection: StateFlow<Boolean> = _isCheckingConnection.asStateFlow()

    private val persistedMessages: StateFlow<List<ChatMessage>> = conversationRepository.messagesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val activeMessages: StateFlow<List<ChatMessage>> = combine(
        persistedMessages,
        _ephemeralMessages,
        settingsState,
    ) { saved, ephemeral, settings ->
        if (settings.saveHistoryLocally) saved else ephemeral
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val assistantUiState: StateFlow<AssistantScreenUiState> = combine(
        activeMessages,
        speechManager.state,
        ttsManager.state,
        _inputText,
        _isThinking,
        _backendState,
        settingsState,
        _pendingConfirmation,
        _bannerMessage,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val messages = values[0] as List<ChatMessage>
        val speech = values[1] as com.example.voice.SpeechRecognitionUiState
        val tts = values[2] as TtsUiState
        val input = values[3] as String
        val thinking = values[4] as Boolean
        val backend = values[5] as BackendConnectionState
        val settings = values[6] as SufairaSettings
        val pendingCtx = values[7] as PendingStepContext?
        val banner = values[8] as String?

        val pendingStep = pendingCtx?.let { ctx ->
            messages.firstOrNull { it.id == ctx.messageId }?.steps?.getOrNull(ctx.stepIndex)
        }

        val orbState = when {
            pendingStep != null -> VoiceOrbState.AWAITING_CONFIRMATION
            speech.isListening -> VoiceOrbState.LISTENING
            thinking -> VoiceOrbState.THINKING
            tts.isSpeaking -> VoiceOrbState.SPEAKING
            else -> VoiceOrbState.IDLE
        }

        AssistantScreenUiState(
            messages = messages,
            orbState = orbState,
            rmsNormalized = speech.rmsNormalized,
            partialTranscript = speech.partialTranscript,
            inputText = input,
            backendState = backend,
            isContinuousMode = settings.continuousConversation,
            isTtsSpeaking = tts.isSpeaking,
            pendingConfirmationStep = pendingStep,
            bannerMessageBn = banner,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AssistantScreenUiState())

    init {
        viewModelScope.launch {
            settingsState.collect { settings ->
                if (settings.backendUrl.isBlank() || settings.clientToken.isBlank()) {
                    _backendState.value = BackendConnectionState.UNCONFIGURED
                } else if (_backendState.value == BackendConnectionState.UNCONFIGURED) {
                    refreshBackendStatus(settings.backendUrl, settings.clientToken)
                }
            }
        }
    }

    fun refreshPermissionsAndVoices() {
        _permissionSnapshot.value = actionExecutor.getPermissionSnapshot()
        speechManager.refreshAvailability()
        ttsManager.refreshVoices()
    }

    fun onInputTextChanged(text: String) {
        _inputText.value = text
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun startVoiceListening() {
        ttsManager.stop()
        _bannerMessage.value = null
        speechManager.startListening(
            onFinalTranscript = { transcript ->
                submitUserMessage(transcript, fromVoice = true)
            },
            onError = { errBn ->
                _bannerMessage.value = errBn
            },
        )
    }

    fun cancelListening() {
        speechManager.cancelListening()
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun speakText(text: String, triggerContinuousAfter: Boolean = false) {
        val settings = settingsState.value
        ttsManager.speak(
            text = text,
            preferredVoiceName = settings.preferredTtsVoiceName,
            speechRate = settings.ttsSpeechRate,
            pitch = settings.ttsPitch,
            onComplete = {
                if (triggerContinuousAfter && settingsState.value.continuousConversation && _pendingConfirmation.value == null) {
                    viewModelScope.launch(Dispatchers.Main) {
                        if (actionExecutor.getPermissionSnapshot().microphoneGranted) {
                            startVoiceListening()
                        }
                    }
                }
            },
        )
    }

    fun submitUserMessage(rawText: String, fromVoice: Boolean = false) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return

        _inputText.value = ""
        _bannerMessage.value = null
        ttsManager.stop()

        val settings = settingsState.value
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = MessageRole.USER,
            text = cleaned,
            timestampMillis = System.currentTimeMillis(),
        )

        viewModelScope.launch {
            persistOrAppendMessage(userMsg, settings.saveHistoryLocally)

            if (settings.backendUrl.isBlank() || settings.clientToken.isBlank()) {
                val setupErr = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = MessageRole.SYSTEM_ERROR,
                    text = "অনুগ্রহ করে আগে সেটিংস থেকে আপনার ব্যাকএন্ড সার্ভার URL ও অ্যাক্সেস টোকেন যোগ করুন।",
                    timestampMillis = System.currentTimeMillis(),
                )
                persistOrAppendMessage(setupErr, settings.saveHistoryLocally)
                _backendState.value = BackendConnectionState.UNCONFIGURED
                return@launch
            }

            _isThinking.value = true
            val historyPayload = if (settings.shareHistoryWithAi) {
                activeMessages.value
                    .filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
                    .takeLast(10)
                    .map {
                        ChatHistoryItemDto(
                            role = if (it.role == MessageRole.USER) "user" else "assistant",
                            content = it.text.take(1500),
                        )
                    }
            } else {
                emptyList()
            }

            val deviceCtx = DeviceContextDto(
                currentTimeIso = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                timezone = ZoneId.systemDefault().id,
                locale = "bn-BD",
                installedAppHints = actionExecutor.getInstalledAppHints(),
            )

            val result = apiClient.sendChat(
                baseUrl = settings.backendUrl,
                clientToken = settings.clientToken,
                payload = AssistantRequestDto(
                    message = cleaned,
                    history = historyPayload,
                    deviceContext = deviceCtx,
                    strictConfirmation = settings.confirmSensitiveActions,
                ),
            )
            _isThinking.value = false

            when (result) {
                is ApiResult.Success -> {
                    val data = result.data
                    _providerStatuses.value = data.providerStatuses
                    _backendState.value = if (data.providerUsed == "openai") {
                        BackendConnectionState.OPENAI_ACTIVE
                    } else {
                        BackendConnectionState.GEMINI_FALLBACK
                    }

                    val initialSteps = data.steps.map { dto ->
                        AgentStepUi(
                            stepId = dto.stepId,
                            titleBn = dto.titleBn,
                            toolName = dto.toolName,
                            arguments = dto.arguments,
                            requiresConfirmation = dto.requiresConfirmation,
                            confirmationPromptBn = dto.confirmationPromptBn,
                            status = StepStatus.PENDING,
                        )
                    }

                    val aiMessage = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = MessageRole.ASSISTANT,
                        text = data.replyBn,
                        timestampMillis = System.currentTimeMillis(),
                        intentSummaryBn = data.intentSummaryBn,
                        providerUsed = data.providerUsed,
                        fallbackTriggered = data.fallbackTriggered,
                        needsClarification = data.needsClarification,
                        steps = initialSteps,
                    )
                    persistOrAppendMessage(aiMessage, settings.saveHistoryLocally)

                    if (initialSteps.isEmpty()) {
                        speakText(data.replyBn, triggerContinuousAfter = fromVoice || settings.continuousConversation)
                    } else {
                        executeStepsFrom(aiMessage.id, startIndex = 0, initialReplyToSpeak = data.replyBn, autoContinueVoice = fromVoice || settings.continuousConversation)
                    }
                }

                is ApiResult.Error -> {
                    if (result.providerStatuses.isNotEmpty()) {
                        _providerStatuses.value = result.providerStatuses
                    }
                    _backendState.value = BackendConnectionState.DISCONNECTED
                    val errMsg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = MessageRole.SYSTEM_ERROR,
                        text = result.messageBn,
                        timestampMillis = System.currentTimeMillis(),
                    )
                    persistOrAppendMessage(errMsg, settings.saveHistoryLocally)
                    speakText(result.messageBn, triggerContinuousAfter = false)
                }
            }
        }
    }

    private suspend fun executeStepsFrom(
        messageId: String,
        startIndex: Int,
        initialReplyToSpeak: String?,
        autoContinueVoice: Boolean,
    ) {
        val settings = settingsState.value
        val msg = activeMessages.value.firstOrNull { it.id == messageId } ?: return
        val mutableSteps = msg.steps.toMutableList()
        val spokenUpdates = mutableListOf<String>()
        if (!initialReplyToSpeak.isNullOrBlank()) {
            spokenUpdates.add(initialReplyToSpeak)
        }

        for (index in startIndex until mutableSteps.size) {
            val step = mutableSteps[index]
            val needsUserConfirmation = step.requiresConfirmation ||
                (settings.confirmSensitiveActions && step.toolName in setOf("dial_number", "prepare_sms", "adjust_device_setting"))

            if (needsUserConfirmation && step.status == StepStatus.PENDING) {
                mutableSteps[index] = step.copy(status = StepStatus.AWAITING_CONFIRMATION)
                updateMessageSteps(msg, mutableSteps, settings.saveHistoryLocally)
                _pendingConfirmation.value = PendingStepContext(messageId, index)
                val prompt = step.confirmationPromptBn ?: "এই কাজটি করার জন্য আপনার অনুমতি প্রয়োজন।"
                speakText(prompt, triggerContinuousAfter = false)
                return
            }

            mutableSteps[index] = step.copy(status = StepStatus.RUNNING)
            updateMessageSteps(msg, mutableSteps, settings.saveHistoryLocally)

            val executionResult = actionExecutor.executeStep(step)
            mutableSteps[index] = step.copy(
                status = if (executionResult.success) StepStatus.SUCCEEDED else StepStatus.FAILED,
                resultMessageBn = executionResult.messageBn,
            )
            updateMessageSteps(msg, mutableSteps, settings.saveHistoryLocally)
            spokenUpdates.add(executionResult.messageBn)
        }

        _pendingConfirmation.value = null
        val combinedSpeech = spokenUpdates.distinct().joinToString(" ")
        if (combinedSpeech.isNotBlank()) {
            speakText(combinedSpeech, triggerContinuousAfter = autoContinueVoice)
        }
    }

    fun confirmPendingStep() {
        val ctx = _pendingConfirmation.value ?: return
        viewModelScope.launch {
            val settings = settingsState.value
            val msg = activeMessages.value.firstOrNull { it.id == ctx.messageId } ?: return@launch
            val mutableSteps = msg.steps.toMutableList()
            val step = mutableSteps.getOrNull(ctx.stepIndex) ?: return@launch

            mutableSteps[ctx.stepIndex] = step.copy(status = StepStatus.RUNNING)
            updateMessageSteps(msg, mutableSteps, settings.saveHistoryLocally)

            val executionResult = actionExecutor.executeStep(step)
            mutableSteps[ctx.stepIndex] = step.copy(
                status = if (executionResult.success) StepStatus.SUCCEEDED else StepStatus.FAILED,
                resultMessageBn = executionResult.messageBn,
            )
            updateMessageSteps(msg, mutableSteps, settings.saveHistoryLocally)
            _pendingConfirmation.value = null

            if (ctx.stepIndex + 1 < mutableSteps.size) {
                executeStepsFrom(
                    messageId = ctx.messageId,
                    startIndex = ctx.stepIndex + 1,
                    initialReplyToSpeak = executionResult.messageBn,
                    autoContinueVoice = settings.continuousConversation,
                )
            } else {
                speakText(executionResult.messageBn, triggerContinuousAfter = settings.continuousConversation)
            }
        }
    }

    fun cancelPendingStep() {
        val ctx = _pendingConfirmation.value ?: return
        viewModelScope.launch {
            val settings = settingsState.value
            val msg = activeMessages.value.firstOrNull { it.id == ctx.messageId } ?: return@launch
            val mutableSteps = msg.steps.toMutableList()
            val step = mutableSteps.getOrNull(ctx.stepIndex) ?: return@launch

            mutableSteps[ctx.stepIndex] = step.copy(
                status = StepStatus.CANCELLED,
                resultMessageBn = "ব্যবহারকারীর অনুরোধে কাজটি বাতিল করা হয়েছে।",
            )
            for (i in (ctx.stepIndex + 1) until mutableSteps.size) {
                mutableSteps[i] = mutableSteps[i].copy(status = StepStatus.CANCELLED)
            }
            updateMessageSteps(msg, mutableSteps, settings.saveHistoryLocally)
            _pendingConfirmation.value = null
            speakText("ঠিক আছে, কাজটি বাতিল করা হয়েছে।", triggerContinuousAfter = false)
        }
    }

    fun saveBackendConfig(url: String, token: String) {
        viewModelScope.launch {
            settingsRepository.updateBackendConfig(url, token)
            refreshBackendStatus(url, token)
        }
    }

    fun refreshBackendStatus(url: String, token: String) {
        viewModelScope.launch {
            if (url.isBlank() || token.isBlank()) {
                _backendState.value = BackendConnectionState.UNCONFIGURED
                return@launch
            }
            _isCheckingConnection.value = true
            _backendState.value = BackendConnectionState.CHECKING
            when (val res = apiClient.fetchStatus(url, token)) {
                is ApiResult.Success -> {
                    val providers = res.data.providers
                    _providerStatuses.value = providers
                    val openaiHealthy = providers.firstOrNull { it.provider == "openai" }?.healthy == true
                    val geminiHealthy = providers.firstOrNull { it.provider == "gemini" }?.healthy == true
                    _backendState.value = when {
                        openaiHealthy -> BackendConnectionState.OPENAI_ACTIVE
                        geminiHealthy -> BackendConnectionState.GEMINI_FALLBACK
                        else -> BackendConnectionState.DISCONNECTED
                    }
                    _connectionCheckMessage.value = when {
                        openaiHealthy -> "সংযোগ সফল: OpenAI প্রাইমারি সক্রিয় আছে।"
                        geminiHealthy -> "সংযোগ সফল: OpenAI অনুপলব্ধ, Gemini ফলব্যাক প্রস্তুত।"
                        else -> "সার্ভারে সংযোগ হয়েছে, তবে OpenAI বা Gemini API কী কনফিগার করা নেই।"
                    }
                }

                is ApiResult.Error -> {
                    _backendState.value = BackendConnectionState.DISCONNECTED
                    _connectionCheckMessage.value = res.messageBn
                }
            }
            _isCheckingConnection.value = false
        }
    }

    fun updateVoiceSettings(voiceName: String, rate: Float, pitch: Float) {
        viewModelScope.launch {
            settingsRepository.updateVoiceSettings(voiceName, rate, pitch)
        }
    }

    fun testVoice() {
        speakText("আমি সুফাইরা আক্তার। বলুন, আপনাকে কীভাবে সাহায্য করতে পারি?", triggerContinuousAfter = false)
    }

    fun openSystemTtsSettings() {
        ttsManager.openSystemTtsSettings()
    }

    fun toggleContinuousMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateContinuousConversation(enabled)
        }
    }

    fun updatePrivacySettings(confirmSensitive: Boolean, shareHistory: Boolean, saveLocally: Boolean) {
        viewModelScope.launch {
            settingsRepository.updatePrivacySettings(confirmSensitive, shareHistory, saveLocally)
        }
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${getApplication<Application>().packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    fun deleteMessage(id: String) {
        viewModelScope.launch {
            conversationRepository.deleteMessage(id)
            _ephemeralMessages.value = _ephemeralMessages.value.filterNot { it.id == id }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            conversationRepository.clearAll()
            _ephemeralMessages.value = emptyList()
            _pendingConfirmation.value = null
        }
    }

    private suspend fun persistOrAppendMessage(message: ChatMessage, saveLocally: Boolean) {
        if (saveLocally) {
            conversationRepository.saveMessage(message)
        } else {
            _ephemeralMessages.value = _ephemeralMessages.value + message
        }
    }

    private suspend fun updateMessageSteps(
        original: ChatMessage,
        steps: List<AgentStepUi>,
        saveLocally: Boolean,
    ) {
        val updated = original.copy(steps = steps)
        if (saveLocally) {
            conversationRepository.saveMessage(updated)
        } else {
            _ephemeralMessages.value = _ephemeralMessages.value.map {
                if (it.id == original.id) updated else it
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        ttsManager.shutdown()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return AssistantViewModel(application) as T
        }
    }
}
