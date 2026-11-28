package com.yesmin.ai.core.ai

enum class Role { USER, ASSISTANT }

data class ChatMessage(
    val role: Role,
    val text: String
)

interface AiProvider {
    val name: String

    suspend fun testConnection(): Result<Unit>

    suspend fun generateReply(
        messages: List<ChatMessage>,
        systemPrompt: String
    ): Result<String>
}
