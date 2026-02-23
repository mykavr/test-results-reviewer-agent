package ai.academy.tools.rag

import ai.academy.config.AppConfig
import ai.academy.config.ConfigLoader
import ai.academy.config.RagConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import java.io.File

class RagHistoricalDataServiceTest : FunSpec({

    lateinit var mockConfig: AppConfig
    lateinit var ragConfig: RagConfig
    lateinit var tempFile: File

    beforeTest {
        ragConfig = RagConfig(
            retentionDays = 30,
            storageFilePath = "test_vector_store.json",
            topN = 5,
            minScore = 0.7
        )
        mockConfig = mockk {
            every { rag } returns ragConfig
        }
        mockkObject(ConfigLoader)
        every { ConfigLoader.get() } returns mockConfig
        
        tempFile = File(ragConfig.storageFilePath)
        tempFile.delete()
    }

    afterTest {
        unmockkObject(ConfigLoader)
        tempFile.delete()
    }

    context("Initialization") {
        test("should create empty store when file doesn't exist") {
            tempFile.delete()
            val service = RagHistoricalDataService()
            
            val result = service.retrieveHistoricalData("test query")
            result.entries.shouldBeEmpty()
        }

        test("should throw StorageException when existing file is corrupted") {
            tempFile.writeText("invalid json content {{{")

            shouldThrow<StorageException> {
                RagHistoricalDataService()
            }
        }

        test("should load existing valid store from file") {
            val validJson = """{"entries":[]}"""
            tempFile.writeText(validJson)

            val service = RagHistoricalDataService()
            val result = service.retrieveHistoricalData("test")
            
            result.entries.shouldBeEmpty()
        }
    }

    context("retrieveHistoricalData") {
        test("should return empty list when no matches found") {
            tempFile.delete()
            val service = RagHistoricalDataService()

            val result = service.retrieveHistoricalData("test query")

            result.entries.shouldBeEmpty()
        }

        test("should handle concurrent reads without blocking") {
            tempFile.delete()
            val service = RagHistoricalDataService()
            service.storeAnalysis("Test data")

            runBlocking {
                val jobs = (1..10).map {
                    async {
                        service.retrieveHistoricalData("test")
                    }
                }
                val results = jobs.awaitAll()
                results shouldHaveSize 10
            }
        }
    }

    context("storeAnalysis") {
        test("should store analysis and persist to file") {
            tempFile.delete()
            val service = RagHistoricalDataService()

            service.storeAnalysis("Test summary")

            tempFile.exists() shouldBe true
            val content = tempFile.readText()
            content shouldContain "Test summary"
        }

        test("should store multiple analyses") {
            tempFile.delete()
            val service = RagHistoricalDataService()

            service.storeAnalysis("Analysis 1")
            service.storeAnalysis("Analysis 2")

            val result = service.retrieveHistoricalData("Analysis")
            result.entries shouldHaveSize 2
        }

        test("should handle concurrent writes safely") {
            tempFile.delete()
            val service = RagHistoricalDataService()

            runBlocking {
                val jobs = (1..5).map { i ->
                    async {
                        service.storeAnalysis("Analysis $i")
                    }
                }
                jobs.awaitAll()
            }

            val result = service.retrieveHistoricalData("Analysis")
            result.entries shouldHaveSize 5
        }
    }

    context("vacuum") {
        test("should remove entries older than retention period") {
            tempFile.delete()
            val service = RagHistoricalDataService()
            
            val oldTimestamp = System.currentTimeMillis() - (31L * 24 * 60 * 60 * 1000)
            val recentTimestamp = System.currentTimeMillis()
            
            val serviceClass = service::class.java
            val method = serviceClass.getDeclaredMethod("storeAnalysisWithTimestamp", String::class.java, Long::class.java)
            method.isAccessible = true
            
            method.invoke(service, "Old analysis", oldTimestamp)
            method.invoke(service, "Recent analysis", recentTimestamp)

            service.vacuum()

            val result = service.retrieveHistoricalData("analysis")
            result.entries shouldHaveSize 1
            result.entries.first() shouldContain "Recent"
        }

        test("should handle non-existent file gracefully") {
            tempFile.delete()
            val service = RagHistoricalDataService()

            service.vacuum()

            tempFile.exists() shouldBe false
        }

        test("should handle empty store gracefully") {
            tempFile.writeText("""{"entries":[]}""")
            val service = RagHistoricalDataService()

            service.vacuum()

            val content = tempFile.readText()
            content shouldContain "entries"
        }

        test("should not remove entries when all are recent") {
            tempFile.delete()
            val service = RagHistoricalDataService()
            
            service.storeAnalysis("Recent 1")
            service.storeAnalysis("Recent 2")

            service.vacuum()

            val result = service.retrieveHistoricalData("Recent")
            result.entries shouldHaveSize 2
        }

        test("should treat entries without timestamp as old") {
            tempFile.delete()
            val service = RagHistoricalDataService()
            
            val serviceClass = service::class.java
            val method = serviceClass.getDeclaredMethod("storeAnalysisWithTimestamp", String::class.java, Long::class.java)
            method.isAccessible = true
            
            method.invoke(service, "Entry without explicit timestamp", 0L)

            service.vacuum()

            val result = service.retrieveHistoricalData("entry")
            result.entries.shouldBeEmpty()
        }
    }
})
