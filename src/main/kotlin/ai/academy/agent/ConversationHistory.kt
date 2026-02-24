package ai.academy.agent

import org.slf4j.LoggerFactory

class ConversationHistory(private val maxHistoryItems: Int) {
    init {
        require(maxHistoryItems > 0) {
            "maxHistoryItems must be positive"
        }
    }

    private val logger = LoggerFactory.getLogger(ConversationHistory::class.java)

    private val history = ArrayDeque<ConversationMessage>()

    fun addUserMessage(message: String) = 
        addMessage(ConversationMessage(ConversationRole.USER, message))

    fun addAssistantMessage(message: String) = 
        addMessage(ConversationMessage(ConversationRole.ASSISTANT, message))

    private fun addMessage(message: ConversationMessage) {
        if (history.size >= maxHistoryItems) {
            logger.warn("Removing oldest message to maintain history size limit")
            history.removeFirst()
        }
        history.add(message)
    }

    fun getHistory(): String {
        return if (history.isNotEmpty()) {
            history.joinToString("\n")
        } else {
            "No conversation history so far. This is the first message of this conversation."
        }
    }

    fun isEmpty() = history.isEmpty()
}

internal data class ConversationMessage(val role: ConversationRole, val content: String) {
    override fun toString() = "$role: $content"
}
