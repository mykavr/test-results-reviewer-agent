package ai.academy

import ai.academy.config.AgentFactory
import ai.academy.config.ConfigLoader
import ai.academy.tools.GitlabTools
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory

private const val AGENT = "Agent"
private const val USER = "User"
private val logger = LoggerFactory.getLogger("ai.academy.Main")

fun main() = runBlocking {
    logger.info("Starting Test Results Reviewer Agent")
    println("--- Test Results Reviewer Agent ---")

    val config = ConfigLoader.load()
    val provider = config.agent.provider.ifBlank { "ollama" }
    logger.info("Initializing Agent with provider: {}...", provider)
    println("Initializing Agent with provider: $provider)...")

    val history = mutableListOf<String>()
    val maxHistoryItems = config.agent.memory.maxHistoryItems

    println("Agent ready! Type 'exit' or 'quit' to stop.")
    println("-------------------------------------------")
    while (true) {
        print("\n$USER: ")
        val input = readlnOrNull()?.trim()

        if (input.isNullOrBlank()) continue
        if (input.lowercase() in setOf("exit", "quit", "bye")) {
            logger.info("User requested exit, shutting down agent")
            println("$AGENT: Goodbye!")
            break
        }

        history.add("$USER: $input")

        try {
            val promptWithContext = history.takeLast(maxHistoryItems).joinToString("\n") + "\n$AGENT: "
            print("$AGENT: ")
            val agent = AgentFactory.createAgent(config, GitlabTools())
            val response = agent.run(promptWithContext)

            println(response)
            history.add("$AGENT: $response")
        } catch (e: Exception) {
            logger.error("Error running agent", e)
            println("\nSorry, something went wrong. Please try to repeat your request.")
            // roll back the last message in case of error
            history.removeLastOrNull()
        }
    }
    logger.info("Test Results Reviewer Agent shutdown complete")
}