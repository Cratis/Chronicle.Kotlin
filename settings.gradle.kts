pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        // Opt in with -PuseMavenLocal=true to resolve unreleased Chronicle contracts built locally.
        if (providers.gradleProperty("useMavenLocal").orNull == "true") {
            mavenLocal { content { includeGroup("io.cratis") } }
        }
        mavenCentral()
    }
}

rootProject.name = "chronicle-kotlin-workspace"

include("Source")
include("Testing")
include("Integrations:SpringBoot")
include("Samples:Kotlin:Console")
include("Samples:Kotlin:SpringBoot")
include("Samples:Java:Console")
include("Samples:Java:SpringBoot")
