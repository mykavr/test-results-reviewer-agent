package ai.academy.tools

import ai.academy.evaluation.DiagnosticTool
import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import org.slf4j.LoggerFactory
import java.io.File

@LLMDescription("Tools for reading project documentation")
class SelfAwarenessTools : ToolSet {

    private val logger = LoggerFactory.getLogger(SelfAwarenessTools::class.java)

    @Tool
    @LLMDescription("""
        Reads the project README.md file and returns its content.
        Use this tool when the user asks about system capabilities, architecture, or implementation details.
    """)
    fun readProjectReadme(): String {
        return try {
            val content = File("README.md").readText()
            DiagnosticTool.increaseSelfAwarenessToolSuccessCount()
            content
        } catch (e: Exception) {
            logger.error("Error reading README.md", e)
            DiagnosticTool.increaseSelfAwarenessToolFailureCount()
            "Failed to read README.md due to the following error: ${e.message}"
        }
    }
}
