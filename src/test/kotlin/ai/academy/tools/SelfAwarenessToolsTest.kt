package ai.academy.tools

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.string.shouldContain
import java.io.File

class SelfAwarenessToolsTest : FunSpec({

    test("readProjectReadme should return README content") {
        val tools = SelfAwarenessTools()
        
        val result = tools.readProjectReadme()
        
        val expectedReadme = File("README.md").readText()
        result shouldContain "Test Results Reviewer Agent"
        result shouldContain expectedReadme
    }
})
