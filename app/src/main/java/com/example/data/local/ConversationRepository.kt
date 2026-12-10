package com.example.data.local

import com.example.data.model.AgentStepUi
import com.example.data.model.ChatMessage
import com.example.data.model.MessageRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ConversationRepository(
    private val dao: ConversationDao,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    val messagesFlow: Flow<List<ChatMessage>> = dao.observeMessages().map { entities ->
        entities.map { entity ->
            val parsedSteps = runCatching {
                json.decodeFromString<List<AgentStepUi>>(entity.stepsJson)
            }.getOrDefault(emptyList())
            val parsedRole = runCatching { MessageRole.valueOf(entity.role) }.getOrDefault(MessageRole.ASSISTANT)
            ChatMessage(
                id = entity.id,
                role = parsedRole,
                text = entity.text,
                timestampMillis = entity.timestampMillis,
                intentSummaryBn = entity.intentSummaryBn,
                providerUsed = entity.providerUsed,
                fallbackTriggered = entity.fallbackTriggered,
                needsClarification = entity.needsClarification,
                steps = parsedSteps,
            )
        }
    }

    suspend fun saveMessage(message: ChatMessage) {
        val entity = ChatMessageEntity(
            id = message.id,
            role = message.role.name,
            text = message.text,
            timestampMillis = message.timestampMillis,
            intentSummaryBn = message.intentSummaryBn,
            providerUsed = message.providerUsed,
            fallbackTriggered = message.fallbackTriggered,
            needsClarification = message.needsClarification,
            stepsJson = json.encodeToString(message.steps),
        )
        dao.upsertMessage(entity)
    }

    suspend fun deleteMessage(id: String) {
        dao.deleteMessageById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
