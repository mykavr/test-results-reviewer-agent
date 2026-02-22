package ai.academy.tools

import ai.academy.evaluation.DiagnosticTool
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

    @Tool
    @LLMDescription("""
        Get test results from GitLab.
        The response will include results of the first (initial) and second (re-run) test runs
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
            //todo: implementation here
            DiagnosticTool.increaseGitlabToolSuccessCount()
            return "All tests passed in pipeline $pipelineIdInt on the 1st attempt. No re-run was required."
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
            //todo: implementation here
            DiagnosticTool.increaseGitlabToolSuccessCount()
            return "MR Description: Changes in $upstreamPipelineIdInt are related to the pricing logic."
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
