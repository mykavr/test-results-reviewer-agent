package ai.academy.tools.rag

import ai.academy.config.AppConfig
import ai.academy.config.ConfigLoader
import ai.academy.config.RagConfig
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import java.io.File
import java.nio.file.Files

class RagHistoricalDataServiceIntegrationTest : FunSpec({

    lateinit var tempDir: File
    lateinit var tempFile: File
    lateinit var mockConfig: AppConfig
    lateinit var ragConfig: RagConfig

    beforeTest {
        tempDir = Files.createTempDirectory("rag_test").toFile()
        tempFile = File(tempDir, "vector_store.json")
        
        ragConfig = RagConfig(
            retentionDays = 30,
            storageFilePath = tempFile.absolutePath,
            topN = 3,
            minScore = 0.5
        )
        mockConfig = mockk {
            every { rag } returns ragConfig
        }
        mockkObject(ConfigLoader)
        every { ConfigLoader.get() } returns mockConfig
    }

    afterTest {
        unmockkObject(ConfigLoader)
        tempFile.delete()
        tempDir.deleteRecursively()
    }

    context("End-to-End Flow") {
        test("should store and retrieve similar content") {
            val service = RagHistoricalDataService()

            service.storeAnalysis("The login test failed due to authentication timeout")
            service.storeAnalysis("Database connection test passed successfully")

            val result = service.retrieveHistoricalData("login authentication issue")

            result.entries.shouldNotBeEmpty()
            result.entries.first() shouldContain "login"
        }

        test("should respect topN configuration") {
            val service = RagHistoricalDataService()

            service.storeAnalysis("Test case 1 failed")
            service.storeAnalysis("Test case 2 failed")
            service.storeAnalysis("Test case 3 failed")
            service.storeAnalysis("Test case 4 failed")
            service.storeAnalysis("Test case 5 failed")

            val result = service.retrieveHistoricalData("test case failed")

            result.entries.size shouldBe 3
        }

        test("should filter by minScore threshold") {
            val service = RagHistoricalDataService()

            service.storeAnalysis("Zebra elephant giraffe lion tiger")

            val result = service.retrieveHistoricalData("quantum physics nuclear fusion")

            result.entries.shouldBeEmpty()
        }
    }

    context("Persistence") {
        test("should persist data across service restarts") {
            var service = RagHistoricalDataService()
            service.storeAnalysis("Persistent test data")

            service = RagHistoricalDataService()
            val result = service.retrieveHistoricalData("persistent")

            result.entries.shouldNotBeEmpty()
            result.entries.first() shouldContain "Persistent"
        }

        test("should maintain valid JSON format") {
            val service = RagHistoricalDataService()
            service.storeAnalysis("Test data")

            tempFile.exists() shouldBe true
            val json = tempFile.readText()
            json shouldContain "entries"
            json shouldContain "Test data"
        }

        test("should reload store after vacuum") {
            val service = RagHistoricalDataService()
            
            service.storeAnalysis("Recent data")
            val oldTimestamp = System.currentTimeMillis() - (31L * 24 * 60 * 60 * 1000)
            
            val serviceClass = service::class.java
            val method = serviceClass.getDeclaredMethod("storeAnalysisWithTimestamp", String::class.java, Long::class.java)
            method.isAccessible = true
            method.invoke(service, "Old data", oldTimestamp)

            service.vacuum()

            val result = service.retrieveHistoricalData("data")
            result.entries shouldHaveSize 1
            result.entries.first() shouldContain "Recent"
        }
    }

    context("Vacuum Operations") {
        test("should remove only old entries") {
            val service = RagHistoricalDataService()
            
            val serviceClass = service::class.java
            val method = serviceClass.getDeclaredMethod("storeAnalysisWithTimestamp", String::class.java, Long::class.java)
            method.isAccessible = true
            
            val veryOld = System.currentTimeMillis() - (60L * 24 * 60 * 60 * 1000)
            val old = System.currentTimeMillis() - (31L * 24 * 60 * 60 * 1000)
            val recent = System.currentTimeMillis() - (10L * 24 * 60 * 60 * 1000)
            val veryRecent = System.currentTimeMillis()
            
            method.invoke(service, "Very old entry", veryOld)
            method.invoke(service, "Old entry", old)
            method.invoke(service, "Recent entry", recent)
            method.invoke(service, "Very recent entry", veryRecent)

            service.vacuum()

            val result = service.retrieveHistoricalData("entry")
            result.entries shouldHaveSize 2
        }

        test("should handle vacuum on empty store") {
            val service = RagHistoricalDataService()

            service.vacuum()

            val result = service.retrieveHistoricalData("anything")
            result.entries.shouldBeEmpty()
        }
    }

    context("Similarity Search") {
        test("should find semantically similar content") {
            val service = RagHistoricalDataService()

            service.storeAnalysis("The authentication service is not responding")
            service.storeAnalysis("Payment processing completed successfully")

            val result = service.retrieveHistoricalData("login service timeout")

            result.entries.shouldNotBeEmpty()
        }

        test("should handle special characters in content") {
            val service = RagHistoricalDataService()

            service.storeAnalysis("Error: NullPointerException at line 42 in UserService.java")

            val result = service.retrieveHistoricalData("NullPointerException UserService")

            result.entries.shouldNotBeEmpty()
            result.entries.first() shouldContain "NullPointerException"
        }
    }

    context("Real Embedding Model") {
        test("should generate embeddings with correct model") {
            val service = RagHistoricalDataService()
            
            service.storeAnalysis("Test embedding dimensions")

            tempFile.exists() shouldBe true
            val json = tempFile.readText()
            json shouldContain "embedding"
        }

        test("should produce consistent embeddings for same text") {
            val service1 = RagHistoricalDataService()
            val service2 = RagHistoricalDataService()

            service1.storeAnalysis("Consistent text")
            val result1 = service1.retrieveHistoricalData("Consistent text")

            service2.storeAnalysis("Consistent text")
            val result2 = service2.retrieveHistoricalData("Consistent text")

            result1.entries.size shouldBe result2.entries.size
        }
    }
})
