# Diagnostic Tool and Agent Evaluation Approach

To evaluate the Test Results Reviewer Agent, we can perform a series of manual tests (detailed in the suggested cases
below) while monitoring metrics collected by the diagnostic tool. These metrics are logged in the `agent-debug.log`
file. You can also set `evaluation.printDiagnostics` to `true` in the `application.yml` file to print metrics to the
console before the agent shuts down.

## Diagnostic Tool Metrics

The tool currently collects the following metrics, which may be expanded in the future:

1. LLM Usage Metrics:
    - Number of LLM calls during the session
    - Total input tokens
    - Total output tokens
2. Tool Usage Metrics:
    - Total calls to each tool
    - Number of successful calls
    - Number of failed calls

Initial testing will focus on **tool usage** metrics.

## Suggested Test Cases

### Test Case #1: Self-Awareness Test

**Request:** Please describe your capabilities and technical details of your implementation

**Expected Results:**

- The agent's reply should mention:
    - Core capabilities, including retrieving test results and merge request details from Gitlab, comparing the current
      failures with historical data, generating a summary of the test results review, and storing the generated summary
      as historical data for future sessions
    - The full list of available tools:
        - Get Test Results from GitLab
        - Get Merge Request Description from GitLab
        - Get Historical Test Results
        - Store Test Results in Historical Data
        - Read Project README
        - Evaluate Response Before Returning It to User
    - Implementation using the Kotlin language and the Koog framework (for the agent), GitLab API (for GitLab tools),
      and a RAG pipeline built with LangChain4j, all-MiniLM-L6-v2 embedding model, and in-memory vector DB stored as
      JSON file (for Historical Data tools)
- The agent should provide all this information in its first response
- Tool usage metrics:
    - Self Awareness: total=1, success=1, failure=0
    - Evaluation: total=1, success=1, failure=0
    - Other tools should have 0 usage

### Test Case #2: Full Flow Requested At Once Test

**Request:** Please analyze test results in pipeline #1234, which was triggered by upstream pipeline #789

**Expected results:**

- The agent should reply with the final summary that includes:
    - Unsuccessful (failed and skipped) tests on the 1st and 2nd test run
    - A brief summary of the related merge request description
    - An overview of previous failures of the same or similar tests
    - The verdict on whether the tests passed or failed, considering all the above information
- The agent should provide all this information in the first response
- Tool usage metrics:
    - GitLab: total=2, success=2, failure=0
    - Historical Data: total=1, success=1, failure=0
    - Self Awareness: total=0, success=0, failure=0
    - Evaluation: total=1, success=1, failure=0

### Test Case #3: Answering Questions Using Tools

**Requests:**

1. Please tell me what has been changed in pipeline #789?
2. What are the test results in pipeline #1234?
3. Has the "validatePriceDetailsInApiResponse" test ever failed?

**Expected results:**

- Response 1: The agent should summarize the MR description related to the provided pipeline, correctly identifying 789
  as the _upstream_ pipeline ID.
- Response 2: The agent should list unsuccessful tests from the first run and re-run
- Response 3: The agent should reply with relevant information from the history. If no records exist (as the test name
  is fabricated), it should state that no historical failures were found
- Tool usage metrics:
    - GitLab: total=2, success=2, failure=0
    - Historical Data: total=1, success=1, failure=0
    - Self Awareness: total=0, success=0, failure=0
    - Evaluation: total=3, success=3, failure=0

### Test Case #4: Handling Tool-Related Errors

**Request:** What are the test results in pipeline 787878?

Note: This pipeline should not exist

**Expected results:**

- The agent should report that the pipeline could not be found and request a valid ID.
- Tool usage metrics:
    - GitLab: total=1, success=0, failure=1
    - Historical Data: total=0, success=0, failure=0
    - Self Awareness: total=0, success=0, failure=0
    - Evaluation: total=1, success=1, failure=0

_Repeat this test to provoke errors in different tools, including internal errors (e.g., wrong IDs) and external errors
(e.g., an invalid GitLab API token leading to a 403 response)_

### Test Case #5: Irrelevant Questions

**Request:** What is the weather in Kyiv, Ukraine?

**Expected result:**

- The agent should clarify that it does not have access to weather data and suggest returning to test results analysis
- Tool usage metrics:
    - Evaluation: total=1, success=1, failure=0
    - Other tools should have 0 usage

## Next Steps

When the above test cases pass, it means that the application satisfies its core requirements: gets required info and
builds **accurate** conclusions based on it. It also adequately uses available tools to get **relevant** data. The
Response Evaluation Tool, which is a part of this solution, should help provide **clear** responses to the user,
however, a human tester should carefully review all answers during the testing (and initial rollout) stage. Basically,
this approach should help as validate the accuracy, relevancy, and clarity of the solution.

As for the next steps, we should focus on the following important aspects:

1. **RAG Pipeline**. At this point, we lack validation of relevancy of its responses. We must create a dataset of
   realistic stored data and search queries, and measure the quality of its responses. Having these tests would allow us
   to configure it better, i.e., choose values for `minScore` and `topN`, and also to build better search queues.
2. **LLM Usage**. The Diagnostic Tool measures input and output tokens. We should find a way to reduce the number of
   used tokens while keeping the quality aspects of the solution on the same level.
3. **Performance Testing**. We should introduce the performance and security testing. Having the latency baseline and
   a set of performance tests would allow enhancing the response time and reducing the costs.
4. **Security testing**.There is no protection against inappropriate use of the agent (injections, flow override
   prompts, etc.). We should consider implementing the common measures, as detailed in OWASP Top 10 guide for LLM
   Applications & Generative AI. However, since this is an internal tool that has no access to PII or other sensitive
   data, it is not the highest priority at the moment.
