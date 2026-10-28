package io.github.lios.wikami.agent

import com.fasterxml.jackson.databind.JsonNode

/**
 * A tool the agent may call during its reasoning loop.
 * Implementations register as Spring beans and are discovered automatically.
 */
interface AgentTool {
    /** Stable identifier used by the LLM to reference this tool. */
    val name: String

    /** Short description shown to the LLM. */
    val description: String

    /** JSON Schema (draft 2020-12 subset) describing the input object. */
    val inputSchema: JsonNode

    /** Execute the tool; return a JSON-serializable result. */
    fun execute(args: JsonNode): JsonNode
}
