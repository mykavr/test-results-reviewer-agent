package ai.academy.agent

@JvmInline
value class ConversationRole(private val value: String) {
    companion object {
        val USER = ConversationRole("User")
        val ASSISTANT = ConversationRole("Assistant")
    }
    
    override fun toString() = value
}
