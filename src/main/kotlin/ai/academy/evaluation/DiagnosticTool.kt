package ai.academy.evaluation

import org.slf4j.LoggerFactory
import java.util.concurrent.atomic.AtomicInteger

object DiagnosticTool {
    private val logger = LoggerFactory.getLogger(DiagnosticTool::class.java)

    private val callsToLlmCount = AtomicInteger(0)
    private val inputTokensCountOverall = AtomicInteger(0)
    private val outputTokensCountOverall = AtomicInteger(0)
    private val gitlabToolSuccessCount = AtomicInteger(0)
    private val gitlabToolFailedCount = AtomicInteger(0)
    private val historyToolSuccessCount = AtomicInteger(0)
    private val historyToolFailedCount = AtomicInteger(0)
    private val evalToolSuccessCount = AtomicInteger(0)
    private val evalToolFailedCount = AtomicInteger(0)
    private val awareToolSuccessCount = AtomicInteger(0)
    private val awareToolFailedCount = AtomicInteger(0)

    fun increaseLlmCallCount() {
        callsToLlmCount.incrementAndGet()
    }

    fun increaseInputTokensCount(count: Int) {
        inputTokensCountOverall.addAndGet(count)
    }

    fun increaseOutputTokensCount(count: Int) {
        outputTokensCountOverall.addAndGet(count)
    }

    fun increaseGitlabToolSuccessCount() {
        gitlabToolSuccessCount.incrementAndGet()
    }

    fun increaseGitlabToolFailureCount() {
        gitlabToolFailedCount.incrementAndGet()
    }

    fun increaseHistoricalDataToolSuccessCount() {
        historyToolSuccessCount.incrementAndGet()
    }

    fun increaseHistoricalDataToolFailureCount() {
        historyToolFailedCount.incrementAndGet()
    }

    fun increaseEvaluationToolSuccessCount() {
        evalToolSuccessCount.incrementAndGet()
    }

    fun increaseEvaluationToolFailureCount() {
        evalToolFailedCount.incrementAndGet()
    }

    fun increaseSelfAwarenessToolSuccessCount() {
        awareToolSuccessCount.incrementAndGet()
    }

    fun increaseSelfAwarenessToolFailureCount() {
        awareToolFailedCount.incrementAndGet()
    }

    fun logDiagnosticInfo() {
        logger.info(
            """
            Diagnostic Info:
            |LLM Usage:
            |  Calls: ${callsToLlmCount}
            |  Input Tokens (overall): ${inputTokensCountOverall}
            |  Output Tokens (overall): ${outputTokensCountOverall}
            |
            |Tool Usage:
            |  Gitlab: ${gitlabToolSuccessCount.get() + gitlabToolFailedCount.get()} (${gitlabToolSuccessCount} success, ${gitlabToolFailedCount} failed)
            |  Historical Data: ${historyToolSuccessCount.get() + historyToolFailedCount.get()} (${historyToolSuccessCount} success, ${historyToolFailedCount} failed)
            |  Evaluation: ${evalToolSuccessCount.get() + evalToolFailedCount.get()} (${evalToolSuccessCount} success, ${evalToolFailedCount} failed)
            |  Self Awareness: ${awareToolSuccessCount.get() + awareToolFailedCount.get()} (${awareToolSuccessCount} success, ${awareToolFailedCount} failed)
        """.trimIndent()
        )
    }

    fun getPrintableDiagnosticInfo(): String {
        val gitlabTotal = gitlabToolSuccessCount.get() + gitlabToolFailedCount.get()
        val historyTotal = historyToolSuccessCount.get() + historyToolFailedCount.get()
        val evalTotal = evalToolSuccessCount.get() + evalToolFailedCount.get()
        val selfAwarenessTotal = awareToolSuccessCount.get() + awareToolFailedCount.get()

        return """
    |=== Diagnostic Info ===
    |
    |LLM Usage:
    |┌─────────────────────────┬─────────┐
    |│ Metric                  │ Count   │
    |├─────────────────────────┼─────────┤
    |│ Calls                   │ ${pad(callsToLlmCount)} │
    |│ Input Tokens (overall)  │ ${pad(inputTokensCountOverall)} │
    |│ Output Tokens (overall) │ ${pad(outputTokensCountOverall)} │
    |└─────────────────────────┴─────────┘
    |
    |Tool Usage:
    |┌─────────────────────────┬─────────┬─────────┬─────────┐
    |│ Tool                    │ Total   │ Success │ Failure │
    |├─────────────────────────┼─────────┼─────────┼─────────┤
    |│ Gitlab                  │ ${pad(gitlabTotal)} │ ${pad(gitlabToolSuccessCount)} │ ${pad(gitlabToolFailedCount)} │
    |│ Historical Data         │ ${pad(historyTotal)} │ ${pad(historyToolSuccessCount)} │ ${pad(historyToolFailedCount)} │
    |│ Evaluation              │ ${pad(evalTotal)} │ ${pad(evalToolSuccessCount)} │ ${pad(evalToolFailedCount)} │
    |│ Self Awareness          │ ${pad(selfAwarenessTotal)} │ ${pad(awareToolSuccessCount)} │ ${pad(awareToolFailedCount)} │
    |└─────────────────────────┴─────────┴─────────┴─────────┘
    |========================
""".trimMargin()
    }

    private fun pad(value: Int) = value.toString().padStart(7)

    private fun pad(value: AtomicInteger) = pad(value.get())
}