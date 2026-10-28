package io.github.lios.wikami.agent

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service

/** One step of the agent loop, for tracing and UI rendering. */
data class AgentStep(
    val index: Int,
    val assistantText: String?,
    val toolCalls: List<ExecutedToolCall>,
)

data class ExecutedToolCall(
    val id: String,
    val name: String,
    val arguments: String,
    val result: String,
    val error: Boolean = false,
)

data class AgentResult(
    val finalText: String,
    val steps: List<AgentStep>,
    val iterations: Int,
)

class AgentLoopException(message: String) : RuntimeException(message)

/**
 * The core harness: runs the LLM/tool loop until the model produces a final
 * answer without tool calls, or the iteration budget is exhausted.
 */
@Service
class AgentLoop(
    private val llm: LlmClient,
    private val tools: List<AgentTool>,
    private val mapper: ObjectMapper,
) {
    companion object {
        const val DEFAULT_MAX_ITERATIONS = 8
    }

    private val toolByName: Map<String, AgentTool> = tools.associateBy { it.name }

    fun run(
        userMessage: String,
        history: List<ChatMessage> = emptyList(),
        maxIterations: Int = DEFAULT_MAX_ITERATIONS,
    ): AgentResult {
        require(maxIterations > 0) { "maxIterations must be positive" }
        val conversation = history.toMutableList()
        conversation += ChatMessage.user(userMessage)

        val specs = tools.map { ToolSpec(it.name, it.description, it.inputSchema) }
        val steps = mutableListOf<AgentStep>()

        repeat(maxIterations) { i ->
            val response = llm.chat(ChatRequest(conversation.toList(), specs))
            val msg = response.message
            conversation += msg

            if (msg.toolCalls.isEmpty()) {
                return AgentResult(msg.content, steps, i + 1)
            }

            val executed = msg.toolCalls.map { call -> execute(call) }
            steps += AgentStep(i, msg.content.ifBlank { null }, executed)
            conversation += executed.map { ChatMessage.tool(it.id, it.result) }
        }
        throw AgentLoopException("exceeded max iterations ($maxIterations) without a final answer")
    }

    private fun execute(call: ToolCall): ExecutedToolCall {
        val argsJson = call.arguments.toString()
        val tool = toolByName[call.name]
            ?: return ExecutedToolCall(call.id, call.name, argsJson, "unknown tool: ${call.name}", error = true)
        return try {
            val result = tool.execute(call.arguments)
            ExecutedToolCall(call.id, call.name, argsJson, mapper.writeValueAsString(result))
        } catch (e: Exception) {
            ExecutedToolCall(call.id, call.name, argsJson, "error: ${e.message}", error = true)
        }
    }
}
