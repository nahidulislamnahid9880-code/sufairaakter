package com.example.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM_ERROR,
}

@Serializable
enum class StepStatus {
    PENDING,
    AWAITING_CONFIRMATION,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
}

@Serializable
data class AgentStepUi(
    val stepId: String,
    val titleBn: String,
    val toolName: String,
    val arguments: Map<String, JsonElement> = emptyMap(),
    val requiresConfirmation: Boolean = false,
    val confirmationPromptBn: String? = null,
    val status: StepStatus = StepStatus.PENDING,
    val resultMessageBn: String? = null,
)

@Serializable
data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val text: String,
    val timestampMillis: Long,
    val intentSummaryBn: String? = null,
    val providerUsed: String? = null,
    val fallbackTriggered: Boolean = false,
    val needsClarification: Boolean = false,
    val steps: List<AgentStepUi> = emptyList(),
)

@Serializable
data class ProviderStatusDto(
    val provider: String,
    val role: String,
    val configured: Boolean,
    val healthy: Boolean,
    val model: String,
    @SerialName("last_error") val lastError: String? = null,
)

@Serializable
data class StatusResponseDto(
    val status: String,
    val service: String,
    val version: String,
    @SerialName("auth_required") val authRequired: Boolean,
    val providers: List<ProviderStatusDto> = emptyList(),
)

@Serializable
data class ChatHistoryItemDto(
    val role: String,
    val content: String,
)

@Serializable
data class DeviceContextDto(
    @SerialName("current_time_iso") val currentTimeIso: String? = null,
    val timezone: String? = null,
    val locale: String = "bn-BD",
    @SerialName("installed_app_hints") val installedAppHints: List<String> = emptyList(),
)

@Serializable
data class AssistantRequestDto(
    val message: String,
    val history: List<ChatHistoryItemDto> = emptyList(),
    @SerialName("device_context") val deviceContext: DeviceContextDto? = null,
    @SerialName("strict_confirmation") val strictConfirmation: Boolean = true,
)

@Serializable
data class AgentStepDto(
    @SerialName("step_id") val stepId: String,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("tool_name") val toolName: String,
    val arguments: Map<String, JsonElement> = emptyMap(),
    @SerialName("requires_confirmation") val requiresConfirmation: Boolean = false,
    @SerialName("confirmation_prompt_bn") val confirmationPromptBn: String? = null,
)

@Serializable
data class AssistantResponseDto(
    @SerialName("reply_bn") val replyBn: String,
    @SerialName("intent_summary_bn") val intentSummaryBn: String,
    @SerialName("provider_used") val providerUsed: String,
    @SerialName("fallback_triggered") val fallbackTriggered: Boolean,
    @SerialName("needs_clarification") val needsClarification: Boolean = false,
    @SerialName("clarification_question_bn") val clarificationQuestionBn: String? = null,
    val steps: List<AgentStepDto> = emptyList(),
    @SerialName("provider_statuses") val providerStatuses: List<ProviderStatusDto> = emptyList(),
    @SerialName("request_id") val requestId: String,
)

@Serializable
data class ErrorResponseDto(
    @SerialName("error_code") val errorCode: String? = null,
    val detail: String? = null,
    @SerialName("detail_bn") val detailBn: String? = null,
    @SerialName("provider_statuses") val providerStatuses: List<ProviderStatusDto> = emptyList(),
)

enum class VoiceOrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    AWAITING_CONFIRMATION,
}

enum class BackendConnectionState {
    UNCONFIGURED,
    CHECKING,
    OPENAI_ACTIVE,
    GEMINI_FALLBACK,
    DISCONNECTED,
}

data class SufairaSettings(
    val backendUrl: String = "",
    val clientToken: String = "",
    val preferredTtsVoiceName: String = "",
    val ttsSpeechRate: Float = 0.98f,
    val ttsPitch: Float = 1.06f,
    val continuousConversation: Boolean = false,
    val confirmSensitiveActions: Boolean = true,
    val shareHistoryWithAi: Boolean = true,
    val saveHistoryLocally: Boolean = true,
)
