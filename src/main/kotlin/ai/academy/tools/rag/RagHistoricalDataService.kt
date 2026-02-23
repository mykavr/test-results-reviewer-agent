package ai.academy.tools.rag

import ai.academy.config.ConfigLoader
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import dev.langchain4j.data.document.Metadata
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel
import dev.langchain4j.store.embedding.EmbeddingSearchRequest
import dev.langchain4j.store.embedding.EmbeddingStore
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore
import org.slf4j.LoggerFactory
import java.io.File
import java.util.concurrent.locks.ReentrantReadWriteLock

/**
 * Implementation of HistoricalDataService using local RAG pipeline.
 *
 * This service uses:
 * - AllMiniLmL6V2EmbeddingModel for local text embeddings (384 dimensions)
 * - InMemoryEmbeddingStore with JSON file persistence
 * - ReentrantReadWriteLock for thread-safe operations
 *
 * @property config RAG configuration loaded from application.yml
 */
class RagHistoricalDataService : HistoricalDataService {

    private val logger = LoggerFactory.getLogger(RagHistoricalDataService::class.java)
    private val config = ConfigLoader.get().rag
    private val embeddingModel: EmbeddingModel
    private var embeddingStore: EmbeddingStore<TextSegment>
    private val gson = Gson()
    private val lock = ReentrantReadWriteLock()

    init {
        try {
            logger.info("Loading AllMiniLmL6V2 embedding model...")
            embeddingModel = AllMiniLmL6V2EmbeddingModel()
            logger.info("Successfully loaded AllMiniLmL6V2 embedding model (384 dimensions)")
        } catch (e: Exception) {
            logger.error("Failed to load embedding model", e)
            throw ModelLoadException("Failed to load AllMiniLmL6V2 embedding model", e)
        }

        embeddingStore = loadStoreFromFile()
    }

    /**
     * Loads the vector store from the configured JSON file.
     * Creates an empty store if the file doesn't exist.
     * Throws an exception if the file exists but is corrupted to prevent data loss.
     *
     * @return EmbeddingStore loaded from file or new empty store
     * @throws StorageException if the file exists but cannot be loaded (corrupted/invalid)
     */
    private fun loadStoreFromFile(): EmbeddingStore<TextSegment> {
        val file = File(config.storageFilePath)

        return if (file.exists()) {
            try {
                logger.info("Loading vector store from ${config.storageFilePath}...")
                val json = file.readText()
                val store = InMemoryEmbeddingStore.fromJson(json)
                logger.info("Successfully loaded vector store from ${config.storageFilePath}")
                store
            } catch (e: Exception) {
                logger.error("Failed to load vector store from ${config.storageFilePath}. File may be corrupted.", e)
                throw StorageException(
                    "Failed to load vector store from ${config.storageFilePath}. " +
                            "The file exists but appears to be corrupted or invalid. " +
                            "Please repair or delete the file manually to proceed. " +
                            "Deleting the file will result in loss of historical data.",
                    e
                )
            }
        } else {
            logger.info("Vector store file ${config.storageFilePath} does not exist, creating new empty store")
            InMemoryEmbeddingStore()
        }
    }

    override fun retrieveHistoricalData(testDescription: String): RelevantHistory {
        lock.readLock().lock()
        try {
            logger.debug("Retrieving historical data similar to:\n$testDescription}")

            // Embed query and search vector store
            val queryEmbedding = embeddingModel.embed(testDescription).content()
            logger.debug("Query embedding generated with ${queryEmbedding.dimension()} dimensions")

            val searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(config.topN)
                .minScore(config.minScore)
                .build()
            val searchResult = embeddingStore.search(searchRequest)
            val matches = searchResult.matches()

            // Map results to text entries
            val allEntries = matches.map { match ->
                logger.debug("Match found with similarity score: ${match.score()}")
                match.embedded().text()
            }

            if (allEntries.isEmpty()) {
                logger.warn("No relevant historical entries found")
            } else {
                logger.info("Found ${allEntries.size} relevant historical entries")
            }

            return RelevantHistory(entries = allEntries)
        } finally {
            lock.readLock().unlock()
        }
    }

    override fun storeAnalysis(summary: String) = storeAnalysisWithTimestamp(summary)

    private fun storeAnalysisWithTimestamp(summary: String, timestamp: Long = System.currentTimeMillis()) {
        lock.writeLock().lock()
        try {
            logger.debug("Storing analysis with timestamp $timestamp")
            logger.debug("Summary text length: ${summary.length} characters")

            val metadata = Metadata()
            metadata.put("timestamp", timestamp)
            logger.debug("Metadata created with timestamp: $timestamp")

            val textSegment = TextSegment.from(summary, metadata)
            val embedding = embeddingModel.embed(textSegment).content()
            logger.debug("Embedding generated with ${embedding.dimension()} dimensions")

            embeddingStore.add(embedding, textSegment)
            saveStoreToFile()

            logger.info("Successfully stored analysis (timestamp: $timestamp)")
        } finally {
            lock.writeLock().unlock()
        }
    }

    /**
     * Saves the current vector store to the configured JSON file.
     *
     * @throws StorageException if file I/O fails
     */
    private fun saveStoreToFile() {
        try {
            val json = (embeddingStore as InMemoryEmbeddingStore<TextSegment>).serializeToJson()
            val file = File(config.storageFilePath)
            file.writeText(json)
            logger.debug("Persisted vector store to ${config.storageFilePath}")
        } catch (e: Exception) {
            logger.error("Failed to save vector store to ${config.storageFilePath}", e)
            throw StorageException("Failed to save vector store to ${config.storageFilePath}", e)
        }
    }

    override fun vacuum() {
        lock.writeLock().lock()
        try {
            val retentionDays = config.retentionDays

            // Calculate cutoff timestamp
            val retentionMillis = retentionDays.toLong() * 24 * 60 * 60 * 1000
            val cutoffTimestamp = System.currentTimeMillis() - retentionMillis

            logger.info("Starting vacuum operation with retention period of $retentionDays days (cutoff: $cutoffTimestamp)")

            // Read and parse vector store JSON
            val file = File(config.storageFilePath)
            if (!file.exists()) {
                logger.info("Vector store file does not exist, nothing to vacuum")
                return
            }

            val jsonText = file.readText()
            val jsonObject = gson.fromJson(jsonText, JsonObject::class.java)
            val entriesArray = jsonObject.getAsJsonArray("entries")

            if (entriesArray == null || entriesArray.size() == 0) {
                logger.info("Vector store is empty, nothing to vacuum")
                return
            }

            // Filter entries by timestamp
            val filteredEntries = JsonArray()
            var removedCount = 0

            logger.debug("Processing ${entriesArray.size()} entries for vacuum")

            for (i in 0 until entriesArray.size()) {
                val entry = entriesArray[i].asJsonObject
                val textSegment = entry.getAsJsonObject("embedded")
                val metadata = textSegment?.getAsJsonObject("metadata")?.getAsJsonObject("metadata")

                // Extract timestamp from metadata, treat missing as 0
                val timestamp = if (metadata != null && metadata.has("timestamp")) {
                    metadata["timestamp"].asLong
                } else {
                    logger.warn("Entry $i missing timestamp metadata, treating as old")
                    0L
                }

                // Keep entries with timestamp >= cutoff
                if (timestamp >= cutoffTimestamp) {
                    filteredEntries.add(entry)
                    logger.debug("Entry $i kept (timestamp: $timestamp)")
                } else {
                    removedCount++
                    logger.debug("Entry $i removed (timestamp: $timestamp, older than cutoff: $cutoffTimestamp)")
                }
            }

            if (removedCount == 0) {
                logger.info("No stale entries found, vacuum complete")
                return
            }

            // Write filtered entries back to JSON file
            val filteredJsonObject = JsonObject()
            filteredJsonObject.add("entries", filteredEntries)
            val filteredJson = gson.toJson(filteredJsonObject)
            file.writeText(filteredJson)

            // Reload embeddingStore from cleaned file
            embeddingStore = InMemoryEmbeddingStore.fromJson(filteredJson)

            logger.info("Vacuum operation complete: removed $removedCount entries, ${filteredEntries.size()} entries remain")
        } finally {
            lock.writeLock().unlock()
        }
    }
}
