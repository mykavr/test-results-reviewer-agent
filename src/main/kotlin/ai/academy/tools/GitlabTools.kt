package ai.academy.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet

@LLMDescription("""
    Tools for getting test results and MR (merge request) information from GitLab.
    The tools require specific IDs to fetch the data. The user should be asked to provide these IDs if they are missing.
    Implementation details: These tools will use the Gitlab API to fetch data from GitLab projects.
""")
class GitlabTools: ToolSet {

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
        //todo: implementation here
        return "All tests passed in pipeline $pipelineId on the 1st attempt. No re-run was required."
    }

    @Tool
    @LLMDescription("""
        Get an MR (merge request) description from GitLab. This description summarizes changes in the product that 
        triggered the test execution. This information, combined with the test results, allows to say whether the 
        unsuccessful (failed or skipped) tests are related to the product changes or not. However, the user might simply
        want to know what has changed in the MR, which is also a valid use case for this tool.
    """)
    fun getMrInfo(
        @LLMDescription("""
            The ID of the upstream pipeline in the developers' project (repository). This pipeline deploys changes in 
            the product to the test environment. One of the steps of this pipeline is running functional tests in a
            separate project (repository) with functional tests, which is why it is called "upstream".
        """)
        upstreamPipelineId: String
    ): String {
        //todo: implementation here
        return "MR Description: Changes are related to the pricing logic."
    }
}
