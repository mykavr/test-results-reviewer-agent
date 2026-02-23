package ai.academy.tools.rag

/**
 * Base sealed class for all RAG pipeline exceptions.
 *
 * This hierarchy provides type-safe exception handling for different
 * failure scenarios in the RAG pipeline operations.
 *
 * @param message The error message describing what went wrong
 * @param cause The underlying cause of the exception, if any
 */
sealed class RagException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Exception thrown when the embedding model fails to load.
 *
 * This typically occurs during initialization when the ONNX model
 * cannot be loaded from the JAR file or is corrupted.
 *
 * @param message Description of the model loading failure
 * @param cause The underlying exception that caused the failure
 */
class ModelLoadException(message: String, cause: Throwable? = null) : RagException(message, cause)

/**
 * Exception thrown when vector store operations fail.
 *
 * This includes failures during:
 * - Reading from vector_store.json
 * - Writing to vector_store.json
 * - Serialization/deserialization of store data
 * - File I/O errors
 *
 * @param message Description of the storage operation failure
 * @param cause The underlying exception that caused the failure
 */
class StorageException(message: String, cause: Throwable? = null) : RagException(message, cause)
