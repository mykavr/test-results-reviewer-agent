# Test Results Reviewer Agent

An AI-powered assistant that analyzes test results from GitLab pipelines, retrieves merge request details, compares
current failures with historical data, generates comprehensive test results summaries, and stores analysis for future
reference.

This is Mykhailo Avramenko's capstone project in the AI Academy, a training program in Ciklum.

## How to Run the Agent

### Prerequisites

1. **Configure `application.yml`**: Set up your LLM provider configuration in `src/main/resources/application.yml`

2. **Choose your LLM provider**:
    - **Local (Ollama)**: Install [Ollama](https://ollama.ai/) and pull the required model:
      ```bash
      ollama pull llama-3.2-3b
      ```
    - **Cloud (Gemini)**: Set the `GEMINI_API_KEY` environment variable with your API key

3. **Configure GitLab access**: Set the following environment variables:
    - `GITLAB_URL` - Your GitLab instance URL
    - `GITLAB_TOKEN` - Your GitLab API token
    - `GITLAB_TEST_PROJECT_ID` - Project ID for functional tests
    - `GITLAB_PRODUCT_PROJECT_ID` - Project ID for the product under test

### Running

Execute the main method in `ai.academy.Main`. The agent will start and be ready for interaction via console.

### Example Requests

- Please analyze test results in pipeline #1234, which was triggered by upstream pipeline #789
- What are the test results in pipeline #1234?
- Describe your capabilities and the technical details of your implementation

## Architecture

See the [architecture diagram](architecture.mmd) for system component overview.

## Tech Stack

### Core Agent

- **Language**: Kotlin 2.1.21
- **Framework**: [Koog](https://docs.koog.ai/) 0.6.2
- **LLM Providers**: Google Gemini or Ollama
- **Build Tool**: Gradle with Kotlin DSL
- **JVM**: Java 21

### Available Tools

#### 1. GitLab Tools

Retrieve test results and merge request information from GitLab.

**Tech Stack**: GitLab REST API, Jsoup for HTML parsing

#### 2. Historical Data Tools

Store and retrieve historical test execution data using RAG (Retrieval-Augmented Generation).

**Tech Stack**:

- **RAG Library**: LangChain4j 0.35.0
- **Embedding**: Local embedding with `all-MiniLM-L6-v2` model (384 dimensions)
- **Chunking**: Not needed: the agent only stores short summaries, and the whole text is needed for effective analysis
- **Vector DB**: In-memory vector store. Persisted in a locally stored JSON file.

#### 3. Response Evaluation Tool

Internal quality control mechanism to validate agent responses before presenting them to users.

- **Tech**: Koog framework (same as the core agent) with LLM-based evaluation

#### 4. Self Awareness Tools

Provide the agent with access to project documentation for answering questions about capabilities and implementation.

- **Tech**: File system access to read README.md

### Additional Libraries

- **Logging**: Logback 1.5.32
- **Configuration**: Jackson YAML/Kotlin modules
- **Testing**: Kotest 6.1.3, MockK 1.14.9

## Evaluation

For details on the testing approach and collected metrics, see
the [Evaluation README](src/main/kotlin/ai/academy/evaluation/README.md).
