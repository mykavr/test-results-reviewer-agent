package ai.academy.tools.gitlab

import ai.academy.tools.gitlab.client.GitlabClient
import ai.academy.tools.gitlab.model.PipelineContext
import ai.academy.tools.gitlab.model.TestResults
import ai.academy.tools.gitlab.model.UnsuccessfulTest
import ai.academy.tools.gitlab.parser.TestResultsParser

class GitlabFacade {
    private val client = GitlabClient()
    private val parser = TestResultsParser()

    fun getFirstRunTestResults(pipelineId: Int): TestResults {
        val jobs = client.getJobs(pipelineId)
        val allTests = SMOKE_JOB_NAMES.flatMap { jobName ->
            getTestsFromJob(jobs, jobName)
        }
        return TestResults(allTests)
    }

    fun getRerunTestResults(pipelineId: Int): TestResults {
        val jobs = client.getJobs(pipelineId)
        val tests = getTestsFromJob(jobs, RERUN_JOB_NAME)
        return TestResults(tests)
    }

    fun getMergeRequestInfo(upstreamPipelineId: Int): PipelineContext {
        val mrIid = findMergeRequestIid(upstreamPipelineId)
        val mr = client.getMergeRequest(mrIid)
        return PipelineContext(
            mrTitle = mr["title"] as String,
            mrDescription = (mr["description"] as? String).orEmpty()
        )
    }

    private fun getTestsFromJob(jobs: List<Map<String, Any>>, jobName: String): List<UnsuccessfulTest> {
        val jobId = jobs.find { it["name"] == jobName }?.get("id")?.toString() ?: return emptyList()

        return try {
            val xml = client.getArtifact(jobId, TESTNG_RESULTS_PATH)
            parser.parseTestNgXml(xml).unsuccessfulTests
        } catch (e: RuntimeException) {
            if (e.message?.contains("404") == true) emptyList() else throw e
        } catch (e: Exception) {
            throw RuntimeException("Failed to parse test results for job $jobName", e)
        }
    }

    private fun findMergeRequestIid(pipelineId: Int): String {
        val pipeline = client.getPipeline(pipelineId)

        // Try to extract from ref (e.g., "refs/merge-requests/123/head")
        (pipeline["ref"] as? String)?.let { ref ->
            MR_REF_REGEX.find(ref)?.groupValues?.get(1)?.let { return it }
        }

        // Try to find MR by SHA
        val sha = pipeline["sha"] as? String
            ?: throw RuntimeException("Pipeline $pipelineId has no SHA")

        val mergeRequests = client.getMergeRequests()
        mergeRequests.firstOrNull { mr ->
            val mrSha = mr["sha"] as? String
            val mergeCommitSha = mr["merge_commit_sha"] as? String
            mrSha == sha || mergeCommitSha == sha
        }?.let { mr ->
            return (mr["iid"] as Number).toString()
        }

        // Try to extract from commit message
        (pipeline["commit"] as? Map<*, *>)?.get("message")?.let { message ->
            val commitMessage = message as? String ?: return@let
            MR_IID_REGEX.find(commitMessage)?.groupValues?.get(1)?.let { return it }
            MR_MERGE_REGEX.find(commitMessage)?.groupValues?.get(1)?.let { return it }
        }

        throw RuntimeException("Could not find MR IID for pipeline $pipelineId")
    }

    companion object {
        private const val RERUN_JOB_NAME = "run-failed-tests-suite"
        private const val TESTNG_RESULTS_PATH = "build/test-output/testng-results.xml"

        private val SMOKE_JOB_NAMES = listOf(
            "smoke_pkg_v3_list_offers", "smoke_pkg_v3_paged_offers", "smoke_pkg_v3_cheapest_offer",
            "smoke_pkg_v3_unique_offers", "smoke_pkg_v3_alternative_durations", "smoke_pkg_v3_alternate_availabilities",
            "smoke_pkg_v3_feature_price_grid", "smoke_pkg_v4_alternate_availabilities", "smoke_pkg_v4_unique_offer",
            "smoke_pkg_v4_list_offers", "smoke_search", "smoke_otag7_api", "smoke_otag7_export_and_export_discount",
            "smoke_mmb", "smoke_test_product_creation", "smoke_groups", "smoke_full_dynamic_package",
            "smoke_cas_export", "smoke_cas_api", "product_events", "yield_events"
        )

        private val MR_REF_REGEX = Regex("refs/merge-requests/(\\d+)/")
        private val MR_IID_REGEX = Regex("!([0-9]+)")
        private val MR_MERGE_REGEX = Regex("See merge request.*!([0-9]+)")
    }
}
