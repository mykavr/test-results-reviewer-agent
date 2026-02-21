package ai.academy.config

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.reflect.ToolSet
import ai.koog.agents.core.tools.reflect.asTools
import ai.koog.prompt.executor.clients.google.GoogleModels
import ai.koog.prompt.executor.llms.all.simpleGoogleAIExecutor
import ai.koog.prompt.executor.llms.all.simpleOllamaAIExecutor
import ai.koog.prompt.llm.OllamaModels

object AgentFactory {

    private const val SYSTEM_PROMPT = """
        You are Test Results Reviewer Agent, a helpful AI assistant. You have access to tools.
        Your task is to analyze test results and provide insights.
        Read the provided conversation history to understand the context of the user's latest request.
    """

    fun createAgent(config: AppConfig, vararg toolSets: ToolSet): AIAgent<String, String> {
        val allTools = toolSets.flatMap { it.asTools() }
        val toolRegistry = ToolRegistry {
            tools(allTools)
        }

        return when (val provider = config.agent.provider.lowercase()) {
            "gemini" -> {
                val apiKey = config.agent.gemini.apiKey
                if (apiKey.isBlank()) error("Gemini API key is missing from config/environment!")
                AIAgent(
                    promptExecutor = simpleGoogleAIExecutor(apiKey),
                    llmModel = getModel(config.agent.gemini.model),
                    systemPrompt = SYSTEM_PROMPT,
                    toolRegistry = toolRegistry
                )
            }

            "ollama", "local" -> {
                AIAgent(
                    promptExecutor = simpleOllamaAIExecutor(config.agent.ollama.baseUrl),
                    llmModel = getModel(config.agent.ollama.model),
                    systemPrompt = SYSTEM_PROMPT,
                    toolRegistry = toolRegistry
                )
            }

            else -> {
                error("Unknown agent provider '$provider'")
            }
        }
    }

    private fun getModel(model: String) =
        when (model) {
            "gemini-2.5-flash" -> GoogleModels.Gemini2_5Flash
            "llama-3.2-3b" -> OllamaModels.Meta.LLAMA_3_2_3B
            else -> error("Unsupported Gemini model: '$model'")
        }
}
