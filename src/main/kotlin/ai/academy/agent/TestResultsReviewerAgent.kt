package ai.academy.agent

import ai.academy.config.AppConfig
import ai.academy.tools.GitlabTools
import ai.academy.tools.HistoricalDataTools
import ai.academy.tools.rag.HistoricalDataService
import ai.koog.agents.core.agent.AIAgent

object TestResultsReviewerAgent {
    
    fun create(
        config: AppConfig,
        conversationHistory: ConversationHistory,
        historicalDataService: HistoricalDataService
    ): AIAgent<String, String> =
        AgentFactory.createAgent(
            config,
            buildSystemPrompt(conversationHistory),
            GitlabTools(), HistoricalDataTools(historicalDataService)
        )
    
    private fun buildSystemPrompt(conversationHistory: ConversationHistory): String = """
You are Test Results Reviewer Agent, a helpful AI assistant. You have access to tools.
Your task is to analyze test results and provide insights.
Read the provided conversation history to understand the context of the user's latest request.

Conversation History:

${conversationHistory.getHistory()}
"""
}
