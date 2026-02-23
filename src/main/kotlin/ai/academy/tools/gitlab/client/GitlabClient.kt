package ai.academy.tools.gitlab.client

import ai.academy.config.ConfigLoader
import org.slf4j.LoggerFactory
import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class GitlabClient {
    private val logger = LoggerFactory.getLogger(GitlabClient::class.java)
    private val config = ConfigLoader.get()
    private val baseUrl = config.gitlab.baseUrl
    private val functionalTestsProjectId = config.gitlab.functionalTestsProjectId
    private val productUnderTestProjectId = config.gitlab.productUnderTestProjectId

    private val client = HttpClient.newHttpClient()
    private val mapper = jacksonObjectMapper()

    private val authHeaderName: String
    private val authHeaderValue: String

    init {
        val auth = config.gitlab.auth
        val parts = auth.split(":", limit = 2)
        check(parts.size == 2) { "GITLAB_AUTH must be in format 'header-name:header-value'" }
        authHeaderName = parts[0]
        authHeaderValue = parts[1]
    }

    // Methods for getting test results

    fun getJobs(pipelineId: Int): List<Map<String, Any>> {
        val json = getRaw(functionalTestsProjectId, "pipelines/$pipelineId/jobs?per_page=100")
        return mapper.readValue(json)
    }

    fun getArtifact(jobId: String, artifactPath: String): String {
        return getRaw(functionalTestsProjectId, "jobs/$jobId/artifacts/$artifactPath")
    }

    // Methods for getting Merge Request data from upstream pipeline

    fun getPipeline(pipelineId: Int): Map<String, Any> {
        val json = getRaw(productUnderTestProjectId, "pipelines/$pipelineId")
        return mapper.readValue(json)
    }

    fun getMergeRequest(mrIid: String): Map<String, Any> {
        val json = getRaw(productUnderTestProjectId, "merge_requests/$mrIid")
        return mapper.readValue(json)
    }

    fun getMergeRequests(): List<Map<String, Any>> {
        val json = getRaw(productUnderTestProjectId, "merge_requests?state=all&per_page=100")
        return mapper.readValue(json)
    }

    private fun getRaw(projectId: String, path: String): String {
        val url = "$baseUrl/projects/$projectId/$path"
        val request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header(authHeaderName, authHeaderValue)
            .GET()
            .build()

        logger.debug("GitLab API Request: GET {}", url)
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        logResponse(response)

        if (response.statusCode() != 200) {
            throw RuntimeException("GitLab API request failed: ${response.statusCode()} for $path")
        }

        return response.body()
    }

    private fun logResponse(response: HttpResponse<String>) {
        if (logger.isDebugEnabled) {
            val prettyJson = try {
                val parsed = mapper.readValue<Any>(response.body())
                mapper.writerWithDefaultPrettyPrinter().writeValueAsString(parsed)
            } catch (e: Exception) {
                response.body()
            }
            logger.debug("GitLab API Response: {}\n{}", response.statusCode(), prettyJson)
        }
    }
}
