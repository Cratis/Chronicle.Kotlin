plugins {
    kotlin("jvm")
    `java-library`
    id("com.vanniktech.maven.publish")
}

group = "io.cratis"
version = providers.gradleProperty("version").getOrElse("0.0.0-SNAPSHOT")

val coroutinesVersion = "1.10.2"
val fundamentalsVersion = "0.8.0"
val jacksonVersion = "3.2.4" // Comparison-only test dependencies for #154.
// Overridable with -PchronicleContractsVersion=... to prove unreleased kernel contracts published to mavenLocal
// (see -PuseMavenLocal=true in settings.gradle.kts). The pin stays the released version.
val chronicleContractsVersion = providers.gradleProperty("chronicleContractsVersion").getOrElse("19.283.0")
val dnsJavaVersion = "3.6.5"
val classGraphVersion = "4.8.198"
val openTelemetryVersion = "1.67.0"

dependencies {
    api("io.cratis:chronicle-contracts:$chronicleContractsVersion")
    api("io.grpc:grpc-netty-shaded:1.84.2")
    api("com.google.code.gson:gson:2.14.0")
    api("io.cratis:fundamentals:$fundamentalsVersion")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:$coroutinesVersion")
    api("dnsjava:dnsjava:$dnsJavaVersion")
    api(kotlin("reflect"))

    // The OpenTelemetry API only. It no-ops until an application registers an SDK, so instrumenting
    // stays the application's choice - one that does not is unaffected beyond a small jar.
    api("io.opentelemetry:opentelemetry-api:$openTelemetryVersion")

    // Bridges Kotlin Flow to Java's demand-aware JDK Flow.Publisher.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-jdk9:$coroutinesVersion")

    // Classpath scanning behind automatic artifact discovery.
    implementation("io.github.classgraph:classgraph:$classGraphVersion")

    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testImplementation("io.cratis:fundamentals-jackson:0.5.0")
    testImplementation("tools.jackson.module:jackson-module-kotlin:$jacksonVersion")
    // The OpenTelemetry SDK is a test-only dependency: the client ships the API alone so that
    // instrumenting stays the application's choice. The in-memory exporter is what lets a spec
    // assert on the spans the client actually produced.
    testImplementation("io.opentelemetry:opentelemetry-sdk:$openTelemetryVersion")
    testImplementation("io.opentelemetry:opentelemetry-sdk-testing:$openTelemetryVersion")
    testImplementation("io.mockk:mockk:1.14.11")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:$coroutinesVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(17)
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    // The kernel comparison (#154) runs only in CI, so its observations must reach the CI log.
    onOutput(KotlinClosure2<TestDescriptor, TestOutputEvent, Unit>({ descriptor, event ->
        if (descriptor.className?.endsWith("JsonEngineKernelComparisonTests") == true) logger.lifecycle(event.message.trimEnd())
    }))
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates("io.cratis", "chronicle", version.toString())

    pom {
        name.set("Cratis Chronicle Kotlin Client")
        description.set("Idiomatic event sourcing client for Kotlin and Java (JVM) for Cratis Chronicle")
        url.set("https://www.cratis.io/chronicle/clients/kotlin/")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("cratis")
                name.set("Cratis")
                email.set("post@cratis.io")
            }
        }
        scm {
            url.set("https://github.com/Cratis/Chronicle.Kotlin")
            connection.set("scm:git:git://github.com/Cratis/Chronicle.Kotlin.git")
            developerConnection.set("scm:git:ssh://git@github.com/Cratis/Chronicle.Kotlin.git")
        }
    }
}

// The client's own version is what the telemetry scope reports. It is a processed resource rather than a
// manifest entry because CompatibilityPreflight reads the manifest and must see no change.
tasks.processResources {
    inputs.property("version", project.version.toString())
    filesMatching("io/cratis/chronicle/diagnostics/client.properties") {
        expand("version" to project.version.toString())
    }
}
