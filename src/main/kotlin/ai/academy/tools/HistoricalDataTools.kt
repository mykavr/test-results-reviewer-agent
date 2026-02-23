package ai.academy.tools

import ai.academy.evaluation.DiagnosticTool
import ai.academy.tools.rag.HistoricalDataService
import ai.academy.tools.rag.RagHistoricalDataService
import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import org.slf4j.LoggerFactory

@LLMDescription(
    """
    Tools for getting and storing historical data about test execution and analysis of test results.
    Implementation Details: These tools use the RAG pipeline implemented with LangChain4j, local offline embeddings
    with all-MiniLM-L6-v2 ONNX model (384 dimensions), and in-memory vector DB that writes data to a JSON file for
    persistence between sessions.
"""
)
class HistoricalDataTools(
    private val historicalDataService: HistoricalDataService = RagHistoricalDataService()
) : ToolSet {

    private val logger = LoggerFactory.getLogger(HistoricalDataTools::class.java)

    @Tool
    @LLMDescription(
        """
        Get historical data about previous test executions or failures. Accepts information about a test, for example,
        the name of the test, its ID, the failure message, etc. Returns summaries of previously analyzed test executions
        with similar tests/failures. This historical information should help to find explanations why the tests failed
        now or detect flaky tests that fail now and then without an obvious reason.
        Use this tool when you need to analyze test results or the user asks if a certain failure had occurred before.
        """
    )
    fun getHistoricalTestResults(
        @LLMDescription(
            """
            The details of the test that failed or that we want to get historical data about. For example, the name of
            the test, its ID, the failure message, the stack trace, etc.
            This is a required parameter! Use other tools to retrieve test results before using this tool.
            """
        )
        testDetails: String
    ): String {
        try {
            require(testDetails.isNotBlank())
            val relevantHistory = historicalDataService.retrieveHistoricalData(testDetails)
            DiagnosticTool.increaseHistoricalDataToolSuccessCount()
            return if (relevantHistory.entries.isNotEmpty()) {
                """
Found the following historical data for the provided test details:

${relevantHistory.entries.joinToString("\n\n")}
""".trimIndent()
            } else {
                "No historical data found for the provided test details. Looks like this failure has not occurred recently."
            }
        } catch (e: Exception) {
            logger.error("Failed to get historical test results", e)
            DiagnosticTool.increaseHistoricalDataToolFailureCount()
            return "Failed to get historical test results due to the following error: ${e.message}"
        }
    }
}