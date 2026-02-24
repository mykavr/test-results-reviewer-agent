package ai.academy.tools

import ai.academy.agent.ResponseEvaluationAgent
import ai.academy.evaluation.DiagnosticTool
import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import org.slf4j.LoggerFactory

@LLMDescription("Tools for evaluating the agent response")
class ResponseEvaluationTools : ToolSet {

    private val logger = LoggerFactory.getLogger(ResponseEvaluationTools::class.java)

    @Tool
    @LLMDescription(
        """
        Evaluates the response before returning it to the user.
        It takes the system prompt with conversation history, user prompt and agent response as input.
        It returns the evaluation of the response. When it says "VALID" that means the response is good,
        if it says "INVALID" that means the response is bad and should be corrected. Normally, it should
        also suggest how to improve the response.
        
        Implementation Details: This tool uses a separate, dedicated AI agent, implemented similarly to the Test Results
        Reviewer Agent, but with a different system prompt.
    """
    )
    suspend fun evaluateResponseBeforeReturningItToUser(
        @LLMDescription(
            """
            The system prompt combined with conversation history. It contains all the context the agent has.
            If the conversation history is empty, just provide the system prompt.
            It is a required parameter!
        """
        )
        systemPromptWithConversationHistory: String,
        @LLMDescription("Original request from the user. It is a required parameter!")
        userPrompt: String,
        @LLMDescription("Response from the agent that needs to be evaluated. It is a required parameter!")
        agentResponse: String
    ): String {
        try {
            logger.debug("Evaluating response: $agentResponse")
            val evaluationAgent = ResponseEvaluationAgent.create()
            val prompt = """
System prompt with conversation history:
$systemPromptWithConversationHistory

User prompt:
$userPrompt

Agent response to evaluate:
$agentResponse
""".trimIndent()
            val evaluationResult = evaluationAgent.run(prompt)
            logger.debug("Evaluation result: $evaluationResult")
            DiagnosticTool.increaseEvaluationToolSuccessCount()
            return evaluationResult
        } catch (e: Exception) {
            logger.error("Error evaluating response: ${e.message}", e)
            DiagnosticTool.increaseEvaluationToolFailureCount()
            return """
                Cannot evaluate the response due to an error. Please try again (not more than 3 times).
                Error message: ${e.message}
            """.trimIndent()
        }
    }
}