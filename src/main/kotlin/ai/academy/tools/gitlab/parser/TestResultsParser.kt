package ai.academy.tools.gitlab.parser

import ai.academy.tools.gitlab.model.TestResults
import ai.academy.tools.gitlab.model.UnsuccessfulTest
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

class TestResultsParser {
    fun parseTestNgXml(xmlContent: String): TestResults {
        val doc = Jsoup.parse(xmlContent, "", Parser.xmlParser())
        val unsuccessfulTests = doc.select("test-method[status=FAIL], test-method[status=SKIP]")
            .filterNot { it.attr("is-config") == "true" }
            .map { method ->
                UnsuccessfulTest(
                    classPath = method.parent()?.attr("name"),
                    testName = method.attr("name"),
                    description = method.attr("description").takeIf { it.isNotBlank() },
                    testCaseId = method.select("attribute[name=test]").text().trim().takeIf { it.isNotBlank() },
                    status = method.attr("status"),
                    exceptionMessage = method.select("exception > message").text().trim().takeIf { it.isNotBlank() }
                )
            }

        return TestResults(unsuccessfulTests)
    }
}
