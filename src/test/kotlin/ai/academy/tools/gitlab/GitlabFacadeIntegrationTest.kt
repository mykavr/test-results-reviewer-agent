package ai.academy.tools.gitlab

import ai.academy.config.ConfigLoader
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldNotBe

class GitlabFacadeIntegrationTest : FunSpec({

    beforeSpec {
        ConfigLoader.load()
    }

    val facade by lazy { GitlabFacade() }

    test("getFirstRunTestResults should return data from GitLab API") {
        val result = facade.getFirstRunTestResults(10759013)

        result shouldNotBe null
        result.unsuccessfulTests.shouldNotBeEmpty()
        result.unsuccessfulTests.forEach { test ->
            test.classPath shouldNotBe null
            test.testName shouldNotBe ""
            test.description shouldNotBe null
            test.testCaseId shouldNotBe null
            test.status shouldNotBe ""
            test.exceptionMessage shouldNotBe null
        }
    }

    test("getRerunTestResults should return data from GitLab API") {
        val result = facade.getRerunTestResults(10759013)

        result shouldNotBe null
        result.unsuccessfulTests.shouldNotBeEmpty()
        result.unsuccessfulTests.forEach { test ->
            test.classPath shouldNotBe null
            test.testName shouldNotBe ""
            test.description shouldNotBe null
            test.testCaseId shouldNotBe null
            test.status shouldNotBe ""
            test.exceptionMessage shouldNotBe null
        }
    }

    test("getMergeRequestInfo should return data from GitLab API") {
        val result = facade.getMergeRequestInfo(10758525)

        result shouldNotBe null
        result.mrTitle shouldNotBe ""
        result.mrDescription shouldNotBe ""
    }
})
