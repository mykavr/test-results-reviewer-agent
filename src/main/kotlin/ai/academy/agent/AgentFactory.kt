package ai.academy.agent

import ai.academy.config.AppConfig
import ai.academy.config.ConfigLoader
import ai.academy.evaluation.DiagnosticTool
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

internal object AgentFactory {

    private val logger = LoggerFactory.getLogger(AgentFactory::class.java)

    fun createAgent(
        config: AppConfig = ConfigLoader.get(),
        systemPrompt: String,
        vararg toolSets: ToolSet
    ): AIAgent<String, String> {

        val allTools = toolSets.flatMap { it.asTools() }
        val toolRegistry = ToolRegistry {
            tools(allTools)
        }

        return when (val provider = config.agent.provider.lowercase()) {
            "gemini" -> {
                val apiKey = config.agent.gemini.apiKey
                if (apiKey.isBlank()) error("Gemini API key is missing from config/environment!")
                createAgent(
                    promptExecutor = simpleGoogleAIExecutor(apiKey),
                    llmModel = getModel(config.agent.gemini.model),
                    systemPrompt = systemPrompt,
                    toolRegistry = toolRegistry
                )
            }

            "ollama", "local" -> {
                createAgent(
                    promptExecutor = simpleOllamaAIExecutor(config.agent.ollama.baseUrl),
                    llmModel = getModel(config.agent.ollama.model),
                    systemPrompt = systemPrompt,
                    toolRegistry = toolRegistry
                )
            }

            else -> {
                error("Unknown agent provider '$provider'")
            }
        }
    }

    private fun createAgent(
        promptExecutor: SingleLLMPromptExecutor,
        llmModel: LLModel,
        systemPrompt: String,
        toolRegistry: ToolRegistry
    ) =
        AIAgent(
            promptExecutor = promptExecutor,
            llmModel = llmModel,
            systemPrompt = systemPrompt,
            toolRegistry = toolRegistry
        ) {
            handleEvents {
                onLLMCallStarting {
                    logger.debug("Calling LLM with prompt:\n{}", it)
                    DiagnosticTool.increaseLlmCallCount()
                }
                onLLMCallCompleted { result ->
                    logger.debug("LLM responded with:\n{}", result)
                    result.responses.forEach {
                        DiagnosticTool.increaseInputTokensCount(it.metaInfo.inputTokensCount ?: 0)
                        DiagnosticTool.increaseOutputTokensCount(it.metaInfo.outputTokensCount ?: 0)
                    }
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
