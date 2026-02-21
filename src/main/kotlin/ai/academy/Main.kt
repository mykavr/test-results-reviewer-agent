package ai.academy

import ai.academy.agent.AgentFactory
import ai.academy.agent.ConversationHistory
import ai.academy.agent.ConversationRole.Companion.ASSISTANT
import ai.academy.agent.ConversationRole.Companion.USER
import ai.academy.config.ConfigLoader
import ai.academy.tools.GitlabTools
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("ai.academy.Main")

fun main() = runBlocking {
    logger.info("Starting Test Results Reviewer Agent")
    println("--- Test Results Reviewer Agent ---")

    val config = ConfigLoader.load()
    val provider = config.agent.provider.ifBlank { "ollama" }
    logger.info("Initializing Agent with provider: {}", provider)
    println("Initializing Agent with provider: $provider)...")

    val conversationHistory = ConversationHistory(config.agent.memory.maxHistoryItems)

    println("Agent ready! Type 'exit' or 'quit' to stop.")
    println("-------------------------------------------")
    while (true) {
        print("\n${USER}: ")
        val input = readlnOrNull()?.trim()

        if (input.isNullOrBlank()) continue
        if (input.lowercase() in setOf("exit", "quit", "bye")) {
            logger.info("User requested exit, shutting down agent")
            println("${ASSISTANT}: Goodbye!")
            break
        }

        try {
            val agent = AgentFactory.createAgent(config, conversationHistory, GitlabTools())
            print("${ASSISTANT}: ")
            val response = agent.run(input)
            println(response)

            conversationHistory.addUserMessage(input)
            conversationHistory.addAssistantMessage(response)
        } catch (e: Exception) {
            logger.error("Error running agent", e)
            println("\nSorry, something went wrong. Please try to repeat your request.")
        }
    }
    logger.info("Test Results Reviewer Agent shutdown complete")
}