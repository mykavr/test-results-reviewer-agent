plugins {
    kotlin("jvm") version "2.1.21"
    application
}

group = "ai.academy"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // Koog Core & Providers
    implementation("ai.koog:koog-agents:0.6.2")

    // LangChain4j for RAG
    implementation("dev.langchain4j:langchain4j:0.35.0")
    implementation("dev.langchain4j:langchain4j-embeddings-all-minilm-l6-v2:0.35.0")

    // Logging
    implementation("ch.qos.logback:logback-classic:1.5.32")

    // Parsing
    implementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.0.4")
    implementation("tools.jackson.module:jackson-module-kotlin:3.0.4")
    implementation("org.jsoup:jsoup:1.22.1")
    implementation("com.google.code.gson:gson:2.13.2")

    // Testing (Kotest & MockK)
    testImplementation("io.kotest:kotest-runner-junit5:6.1.3")
    testImplementation("io.kotest:kotest-assertions-core:6.1.3")
    testImplementation("io.mockk:mockk:1.14.9")
}

application {
    mainClass.set("ai.academy.Main")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(21)
}
