package ai.academy.config

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.reflect.ToolSet
import ai.koog.agents.core.tools.reflect.asTools
import ai.koog.agents.features.eventHandler.feature.handleEvents
import ai.koog.prompt.executor.clients.google.GoogleModels
import ai.koog.prompt.executor.llms.SingleLLMPromptExecutor
import ai.koog.prompt.executor.llms.all.simpleGoogleAIExecutor
import ai.koog.prompt.executor.llms.all.simpleOllamaAIExecutor
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.llm.OllamaModels
import org.slf4j.LoggerFactory

object AgentFactory {

    private const val SYSTEM_PROMPT = """
        You are Test Results Reviewer Agent, a helpful AI assistant. You have access to tools.
        Your task is to analyze test results and provide insights.
        Read the provided conversation history to understand the context of the user's latest request.
    """

    private val logger = LoggerFactory.getLogger(AgentFactory::class.java)

    fun createAgent(config: AppConfig, vararg toolSets: ToolSet): AIAgent<String, String> {
        val allTools = toolSets.flatMap { it.asTools() }
        val toolRegistry = ToolRegistry {
            tools(allTools)
        }

        return when (val provider = config.agent.provider.lowercase()) {
            "gemini" -> {
                val apiKey = config.agent.gemini.apiKey
                if (apiKey.isBlank()) error("Gemini API key is missing from config/environment!")
                createAgent(
                    simpleGoogleAIExecutor(apiKey),
                    getModel(config.agent.gemini.model),
                    toolRegistry
                )
            }

            "ollama", "local" -> {
                createAgent(
                    simpleOllamaAIExecutor(config.agent.ollama.baseUrl),
                    getModel(config.agent.ollama.model),
                    toolRegistry
                )
            }

            else -> {
                error("Unknown agent provider '$provider'")
            }
        }
    }

    private fun createAgent(promptExecutor: SingleLLMPromptExecutor, model: LLModel, toolRegistry: ToolRegistry) =
        AIAgent(
            promptExecutor = promptExecutor,
            llmModel = model,
            systemPrompt = SYSTEM_PROMPT,
            toolRegistry = toolRegistry
        ) {
            handleEvents {
                onLLMCallStarting {
                    logger.info("Calling LLM with prompt:\n$it")
                }
                onLLMCallCompleted {
                    logger.info("LLM responded with:\n$it")
                }
            }
        }

    private fun getModel(model: String) =
        when (model) {
            "gemini-2.5-flash" -> GoogleModels.Gemini2_5Flash
            "llama-3.2-3b" -> OllamaModels.Meta.LLAMA_3_2_3B
            else -> error("Unsupported model: '$model'")
        }
}
