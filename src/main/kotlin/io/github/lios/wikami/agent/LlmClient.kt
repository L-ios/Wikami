package io.github.lios.wikami.agent

import com.fasterxml.jackson.databind.JsonNode

/**
 * Port abstraction over the LLM provider. Production adapter wraps Spring AI's
 * Anthropic ChatModel; tests use a scripted fake. Pure data in/out, no Spring types.
 */
interface LlmClient {

    /**
     * Send a conversation turn and return the model's response, which may
     * contain assistant text and/or requests to call tools.
     */
    fun chat(request: ChatRequest): ChatResponse
}

data class ChatMessage(
    val role: Role,
    val content: String,
    /** Tool calls requested by the assistant, if any. */
    val toolCalls: List<ToolCall> = emptyList(),
    /** Tool call id this result answers, when role == TOOL. */
    val toolCallId: String? = null,
) {
    enum class Role { SYSTEM, USER, ASSISTANT, TOOL }

    companion object {
        fun system(text: String) = ChatMessage(Role.SYSTEM, text)
        fun user(text: String) = ChatMessage(Role.USER, text)
        fun assistant(text: String, toolCalls: List<ToolCall> = emptyList()) = ChatMessage(Role.ASSISTANT, text, toolCalls)
        fun tool(callId: String, result: String) = ChatMessage(Role.TOOL, result, toolCallId = callId)
    }
}

data class ToolCall(
    val id: String,
    val name: String,
    val arguments: JsonNode,
)

data class ChatRequest(
    val messages: List<ChatMessage>,
    val tools: List<ToolSpec>,
)

data class ToolSpec(
    val name: String,
    val description: String,
    val inputSchema: JsonNode,
)

data class ChatResponse(
    val message: ChatMessage,
    /** Provider-reported token usage, if available. */
    val usageIn: Long? = null,
    val usageOut: Long? = null,
)
