package ai.academy.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet

@LLMDescription("Tools for getting test results and MR (merge request) information from GitLab")
class GitlabTools : ToolSet {

    @Tool
    @LLMDescription("Get test results from GitLab. The response will include results of the first (initial) and second (re-run) test runs")
    fun getTestResults(
        @LLMDescription("Gitlab pipeline ID in the project with functional tests")
        pipelineId: String
    ): String {
        //todo: implementation here
        return "All tests passed in pipeline $pipelineId on the 1st attempt. No re-run was required."
    }

    @Tool
    @LLMDescription("Get MR (merge request) information from GitLab. Returns the description of a given MR")
    fun getMrInfo(
        @LLMDescription("Gitlab project name - must be engines-apps or engines-lambdas")
        projectName: String,

        @LLMDescription("MR (merge request) ID")
        mrId: String
    ): String {
        //todo: implementation here
        return "MR Description: Changes are related to the pricing logic."
    }
}
