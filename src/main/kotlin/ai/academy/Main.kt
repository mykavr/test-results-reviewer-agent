package ai.academy

import ai.academy.agent.ConversationHistory
import ai.academy.agent.ConversationRole.Companion.ASSISTANT
import ai.academy.agent.ConversationRole.Companion.USER
import ai.academy.agent.TestResultsReviewerAgent
import ai.academy.config.ConfigLoader
import ai.academy.evaluation.DiagnosticTool
import ai.academy.tools.rag.RagHistoricalDataService
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("ai.academy.Main")

fun main() = runBlocking {
    logger.info("Starting Test Results Reviewer Agent")
    println("--- Test Results Reviewer Agent ---")

    val config = ConfigLoader.load()
    val provider = config.agent.provider.ifBlank { "ollama" }
    logger.info("Initializing Agent with provider: {}", provider)
    println("Initializing Agent with provider: $provider...")

    val conversationHistory = ConversationHistory(config.agent.memory.maxHistoryItems)

    val historicalDataService = RagHistoricalDataService()
    historicalDataService.vacuum() // only use recent data

    println("Agent ready! Type 'exit' or 'quit' to stop.")
    println("-------------------------------------------")
    while (true) {
        print("\n${USER}: ")
        val input = readlnOrNull()?.trim()

        if (input.isNullOrBlank()) continue
        if (input.lowercase() in setOf("exit", "quit", "bye")) {
            logger.info("User requested exit, shutting down agent")
            println("${ASSISTANT}: Goodbye!\n")
            break
        }

        try {
            val agent = TestResultsReviewerAgent.create(config, conversationHistory, historicalDataService)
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
    DiagnosticTool.logDiagnosticInfo()
    if (config.evaluation.printDiagnostics) {
        println(DiagnosticTool.getPrintableDiagnosticInfo())
    }
    logger.info("Test Results Reviewer Agent shutdown complete")
}