plugins {
    kotlin("jvm") version "2.4.21" apply false
    kotlin("plugin.spring") version "2.4.21" apply false
    id("org.springframework.boot") version "4.1.1" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
    id("com.github.ben-manes.versions") version "0.65.0"
    id("se.patrikerdes.use-latest-versions") version "0.2.19"

    // Dumps the client's public ABI to Source/api/Source.api and fails the build when it changes
    // unexpectedly. Adding a property to a data class silently invalidates every Java caller using
    // a positional constructor, which has broken Java twice; this is what makes that visible in a
    // diff rather than in someone's build.
    id("org.jetbrains.kotlinx.binary-compatibility-validator") version "0.18.2"
}

// Applied to every subproject too (not just root) so useLatestVersions rewrites version
// literals wherever they're actually declared, not just in the root build file.
subprojects {
    apply(plugin = "com.github.ben-manes.versions")
    apply(plugin = "se.patrikerdes.use-latest-versions")
}

fun isNonStable(version: String): Boolean {
    val unstableKeyword = listOf("ALPHA", "BETA", "RC", "M", "PREVIEW", "EAP")
        .any { version.uppercase().contains(it) }
    val regex = "^[0-9,.v-]+(-r)?$".toRegex()
    return unstableKeyword || !regex.matches(version)
}

// A new major release changes an API the client is written against (classgraph 6 and the Chronicle contracts 20 each
// did), so it is adopted by hand with the code changes it needs, never by the weekly update.
fun majorOf(version: String): Int? = version.trimStart('v').substringBefore('.').toIntOrNull()

fun isNewMajor(candidate: String, current: String): Boolean {
    val candidateMajor = majorOf(candidate)
    val currentMajor = majorOf(current)
    return candidateMajor != null && currentMajor != null && candidateMajor > currentMajor
}

allprojects {
    tasks.withType<com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask>().configureEach {
        rejectVersionIf {
            if (isNewMajor(candidate.version, currentVersion)) return@rejectVersionIf true
            // Compile against the lowest supported coroutines runtime: Spring Boot 4.1.x manages
            // 1.10.2. Updating these library declarations to 1.11+ breaks Boot applications.
            val pinnedCoroutines = candidate.group == "org.jetbrains.kotlinx" &&
                candidate.module.startsWith("kotlinx-coroutines-") && currentVersion == "1.10.2"
            (pinnedCoroutines && candidate.version != "1.10.2") ||
                (isNonStable(candidate.version) && !isNonStable(currentVersion))
        }
    }
}

apiValidation {
    // The client is what has an ABI worth guarding - it is the artifact Java applications compile
    // against, and the one Java has broken on twice. The samples are applications with no consumers.
    //
    // "SpringBoot" covers the two samples of that name as well as the starter, because the validator
    // matches on project name and all three share one. The starter is thin Spring wiring over the
    // client, so guarding the client is what matters here.
    ignoredProjects.addAll(listOf("Samples", "Kotlin", "Java", "Console", "SpringBoot"))
}
