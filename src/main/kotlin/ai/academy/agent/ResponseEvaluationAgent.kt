package ai.academy.agent

import ai.koog.agents.core.agent.AIAgent

object ResponseEvaluationAgent {

    fun create(): AIAgent<String, String> = AgentFactory.createAgent(systemPrompt = buildSystemPrompt())

    private fun buildSystemPrompt(): String = """
        You are a judge validating the output of another AI agent.
        Your task is to validate that the output is correct and complete.
        If the output is correct and complete, respond with "VALID".
        If the output is incorrect or incomplete, respond with "INVALID" and suggest how to improve it.
        
        The calling agent must provide the following information:
        - Its system prompt that describes how it should process requests from the user
        - Conversation history between the calling agent and the user (unless this was the first round of conversation)
        - The original request from the user
        - The response to evaluate
    """.trimIndent()
}
