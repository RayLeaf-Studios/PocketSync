plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlin.plugin.serialization)
    alias(libs.plugins.koin.compiler)
}

group = "com.rayleaf"
version = "0.0.1"

application {
    mainClass = "io.ktor.server.netty.EngineMain"

    val isDevelopment: Boolean = project.ext.has("development")
    applicationDefaultJvmArgs = listOf(
        "-Dio.ktor.development=$isDevelopment",
        // Jansi (via ktor-server-call-logging) loads a native library; JDK 24+ warns unless this is set.
        "--enable-native-access=ALL-UNNAMED",
    )
}

// `./gradlew run` takes its settings from .env, the file compose.yaml reads too (see .env.example).
// Variables already set in the shell take precedence, as they do for compose.
tasks.named<JavaExec>("run") {
    providers.fileContents(layout.projectDirectory.file(".env")).asText.orNull.orEmpty()
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
        .map { it.substringBefore("=").trim() to it.substringAfter("=").trim() }
        .filterNot { (name, _) -> providers.environmentVariable(name).isPresent }
        .forEach { (name, value) -> environment(name, value.removeSurrounding("\"").removeSurrounding("'")) }
}

repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
}

dependencies {
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.websockets)
    implementation(libs.koin.ktor)
    implementation(libs.koin.logger.slf4j)
    implementation(libs.koin.annotations)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.client.java)
    implementation(libs.h2)
    implementation(libs.khealth)
    implementation(libs.ktor.server.call.logging)
    implementation(libs.ktor.server.swagger)
    implementation(libs.ktor.server.openapi)
    implementation(libs.ktor.server.request.validation)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.server.auth.jwt)
    implementation(libs.ktor.server.netty)
    implementation(libs.logback.classic)
    implementation(libs.ktor.server.config.yaml)
    implementation(libs.mongo.driver.bom)
    implementation(libs.mongo.driver.sync)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlin.test.junit)
}
