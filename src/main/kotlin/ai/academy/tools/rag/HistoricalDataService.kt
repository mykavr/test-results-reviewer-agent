package ai.academy.tools.rag

interface HistoricalDataService {
    /**
     * Retrieves historical data from the vector store based on similarity to the provided test description.
     *
     * @return RelevantHistory containing matching historical entries
     */
    fun retrieveHistoricalData(testDescription: String): RelevantHistory

    /**
     * Stores a new analysis summary in the vector store.
     */
    fun storeAnalysis(summary: String)

    /**
     * Removes vector store entries older than the retention period specified in application.yml
     */
    fun vacuum()
}

data class RelevantHistory(
    val entries: List<String> = emptyList()
)
