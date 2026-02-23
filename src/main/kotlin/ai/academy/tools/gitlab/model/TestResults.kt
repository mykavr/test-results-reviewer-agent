package ai.academy.tools.gitlab.model

data class TestResults(
    val unsuccessfulTests: List<UnsuccessfulTest>
) {

    fun getUnsuccessfulTestsSummary(): String =
        if (unsuccessfulTests.isNotEmpty()) {
            """
Unsuccessful tests (${unsuccessfulTests.size} total):
***
${unsuccessfulTests.joinToString("\n***\n")}
""".trimIndent()
        } else {
            "ALL TESTS PASSED: No unsuccessful tests found"
        }
}

data class UnsuccessfulTest(
    val classPath: String? = null,
    val testName: String,
    val description: String? = null,
    val testCaseId: String? = null,
    val status: String,
    val exceptionMessage: String? = null
) {
    override fun toString(): String = """
$testCaseId has status '$status'
Full test name: $classPath.$testName
Exception message: $exceptionMessage
""".trimIndent()
}
