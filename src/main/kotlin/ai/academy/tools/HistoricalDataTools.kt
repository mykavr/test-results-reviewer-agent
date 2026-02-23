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

    @Tool
    @LLMDescription(
        """
        Store the analysis summary of test results for future reference. This tool stores the analysis summary of test
        results in the historical database. The summary should contain the key findings, root causes, and recommendations
        for the test results. It will be used to provide context for future test executions and to identify patterns
        in test failures. Use this tool when you have analyzed the test results and want to store the findings for
        future reference.
        Important: Only call this tool when you have shown the generated summary to the user and they explicitly 
        approved storing it in the historical database.
        """
    )
    fun storeAnalysisSummaryForFutureReference(
        @LLMDescription(
            """
            The summary of the analysis of test results that should be stored for future reference. This summary should
            have the following structure:
            - Headline, for example: Smoke tests passed/failed in pipeline #123 on 2026-02-03
            - List of test case IDs and their names that failed on the 1st run or a statement that all tests passed
            - List of test case IDs and their names that failed on the re-run or a statement that all tests passed
            - Brief explanation of the changes in the MR (merge request) that triggered the test execution
            - Brief mention of previous failures of the same tests from historical data (only relevant)
            - Verdict: whether the test failures are caused by a regression defect (if failed tests are related to
            changes in the MR), flakiness (if tests failed only on the 1st run but passed on the re-run, or the same
            test failed in different runs without any code changes), or environment issues (if many tests were skipped).
            This is a required parameter! The summary should be based on the analysis of the test results.
            """
        )
        summary: String
    ): String {
        try {
            require(summary.isNotBlank())
            historicalDataService.storeAnalysis(summary)
            DiagnosticTool.increaseHistoricalDataToolSuccessCount()
            return "The analysis summary has been successfully stored in the historical database for future reference."
        } catch (e: Exception) {
            logger.error("Failed to store historical test result", e)
            DiagnosticTool.increaseHistoricalDataToolFailureCount()
            return "Failed to store the test results analysis due to the following error: ${e.message}"
        }
    }
}