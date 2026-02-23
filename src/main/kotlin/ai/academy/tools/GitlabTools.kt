package ai.academy.tools

import ai.academy.evaluation.DiagnosticTool
import ai.academy.tools.gitlab.GitlabFacade
import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import org.slf4j.LoggerFactory

@LLMDescription("""
    Tools for getting test results and MR (merge request) information from GitLab.
    The tools require specific IDs to fetch the data. The user should be asked to provide these IDs if they are missing.
    Implementation details: These tools will use the Gitlab API to fetch data from GitLab projects.
""")
class GitlabTools: ToolSet {

    private val logger = LoggerFactory.getLogger(GitlabTools::class.java)
    private val gitLabFacade = GitlabFacade()

    @Tool
    @LLMDescription("""
        Get test results from GitLab.
        The response will include unsuccessful test cases from the first (initial) and second (re-run) test runs.
        The re-run happens automatically after the initial test run fails. Its goal is to filter out sporadic failures.
        For example, if a certain test fails in the initial run, but passes in the re-run, it is likely an intermittent
        failure. However, the tool will return the unsuccessful tests from both runs for two purposes. First, it is a
        way to detect unstable (flaky) tests. Second, changes in the product may introduce flakiness of related tests,
        so if the tests that failed in the first run are related to the changes in the related merge request, it may
        still indicate a regression.
        Note that the response does not list all the tests, only failed and skipped ones. This tool doesn't allow to see
        the total number of tests executed, nor get the list of passed tests.
    """)
    fun getTestResults(
        @LLMDescription("""
            Gitlab pipeline ID in the project with functional tests.
            This is a required parameter! Ask the user to provide the pipeline ID if it's missing.
    """)
        pipelineId: String
    ): String {
        try {
            val pipelineIdInt = getIdAsInt(pipelineId)
            val firstRunTestResults = gitLabFacade.getFirstRunTestResults(pipelineIdInt).getUnsuccessfulTestsSummary()
            val rerunTestResults = gitLabFacade.getRerunTestResults(pipelineIdInt).getUnsuccessfulTestsSummary()
            val summary = """
FIRST RUN TEST RESULTS IN PIPELINE #$pipelineId:
$firstRunTestResults

RE-RUN TEST RESULTS IN PIPELINE #$pipelineId:
$rerunTestResults
""".trimIndent()
            DiagnosticTool.increaseGitlabToolSuccessCount()
            return summary
        } catch (e: Exception) {
            logger.error("Error while getting test results for pipeline $pipelineId", e)
            DiagnosticTool.increaseGitlabToolFailureCount()
            return "Failed to get test results because of the following error: ${e.message}"
        }
    }

    @Tool
    @LLMDescription("""
        Get an MR (merge request) description from GitLab. This description summarizes changes in the product that 
        triggered the test execution. This information, combined with the test results, allows to say whether the 
        unsuccessful (failed or skipped) tests are related to the product changes or not. However, the user might simply
        want to know what has changed in the MR, which is also a valid use case for this tool.
    """)
    fun getMergeRequestDescription(
        @LLMDescription("""
            The ID of the upstream pipeline in the developers' project (repository). This pipeline deploys changes in 
            the product to the test environment. One of the steps of this pipeline is running functional tests in a
            separate project (repository) with functional tests, which is why it is called "upstream".
        """)
        upstreamPipelineId: String
    ): String {
        try {
            val upstreamPipelineIdInt = getIdAsInt(upstreamPipelineId)
            val mrInfo = gitLabFacade.getMergeRequestInfo(upstreamPipelineIdInt)
            DiagnosticTool.increaseGitlabToolSuccessCount()
            return """
Changes in the upstream pipeline #$upstreamPipelineIdInt:

${mrInfo.mrTitle}

Description:
${mrInfo.mrDescription}
""".trimIndent()
        } catch (e: Exception) {
            logger.error("Error while getting MR description for upstream pipeline $upstreamPipelineId", e)
            DiagnosticTool.increaseGitlabToolFailureCount()
            return "Failed to get MR description because of the following error: ${e.message}"
        }
    }

    private fun getIdAsInt(pipelineId: String): Int {
        require(pipelineId.isNotBlank())
        require(pipelineId.matches(Regex("[0-9]+")))
        return pipelineId.toInt()
    }
}
