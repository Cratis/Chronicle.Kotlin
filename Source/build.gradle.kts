plugins {
    kotlin("jvm")
    `java-library`
    id("com.vanniktech.maven.publish")
}

group = "io.cratis"
version = providers.gradleProperty("version").getOrElse("0.0.0-SNAPSHOT")

val coroutinesVersion = "1.11.0"
val fundamentalsVersion = "0.9.0"
val jacksonVersion = "3.3.1" // Comparison-only test dependencies for #154.
val chronicleContractsVersion = "19.261.2"
val dnsJavaVersion = "3.7.1"
val classGraphVersion = "4.8.201"
val openTelemetryVersion = "1.69.1"

dependencies {
    api("io.cratis:chronicle-contracts:$chronicleContractsVersion")
    api("io.grpc:grpc-netty-shaded:1.86.0")
    api("com.google.code.gson:gson:2.15.0")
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
    testImplementation("io.cratis:fundamentals-jackson:0.9.0")
    testImplementation("tools.jackson.module:jackson-module-kotlin:$jacksonVersion")
    // The OpenTelemetry SDK is a test-only dependency: the client ships the API alone so that
    // instrumenting stays the application's choice. The in-memory exporter is what lets a spec
    // assert on the spans the client actually produced.
    testImplementation("io.opentelemetry:opentelemetry-sdk:$openTelemetryVersion")
    testImplementation("io.opentelemetry:opentelemetry-sdk-testing:$openTelemetryVersion")
    testImplementation("io.mockk:mockk:1.14.13")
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
