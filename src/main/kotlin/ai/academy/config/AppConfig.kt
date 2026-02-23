package ai.academy.config

import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.module.kotlin.KotlinModule

data class AppConfig(
    val agent: AgentConfig,
    val rag: RagConfig,
    val gitlab: GitLabConfig,
    val evaluation: EvaluationConfig
)

data class AgentConfig(
    val provider: String,
    val gemini: GeminiConfig,
    val ollama: OllamaConfig,
    val memory: MemoryConfig,
    val retry: RetryConfig
)

data class GeminiConfig(val apiKey: String, val model: String)
data class OllamaConfig(val baseUrl: String, val model: String)
data class MemoryConfig(val maxHistoryItems: Int)
data class RetryConfig(val maxRetries: Int, val initialDelayMs: Long)

data class RagConfig(
    val retentionDays: Int,
    val storageFilePath: String,
    val topN: Int,
    val minScore: Double
)

data class GitLabConfig(
    val baseUrl: String,
    val auth: String,
    val functionalTestsProjectId: String,
    val productUnderTestProjectId: String
)

data class EvaluationConfig(val printDiagnostics: Boolean)

object ConfigLoader {
    private lateinit var config: AppConfig

    fun load(): AppConfig {
        if (!::config.isInitialized) {
            val url = Thread.currentThread().contextClassLoader.getResource("application.yml")
                ?: error("application.yaml not found in resources folder")

            val rawYaml = url.readText()

            // Resolve ${VAR} placeholders with environment variables
            val resolvedYaml = rawYaml.replace(Regex("\\$\\{([A-Za-z0-9_]+)}")) { matchResult ->
                val envVarName = matchResult.groupValues[1]
                System.getenv(envVarName) ?: ""
            }

            val mapper = YAMLMapper.builder()
                .addModule(KotlinModule.Builder().build())
                .build()

            config = mapper.readValue(resolvedYaml, AppConfig::class.java)
        }
        return config
    }

    fun get(): AppConfig = config
}
