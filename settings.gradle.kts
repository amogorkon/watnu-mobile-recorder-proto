pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

// Enable automatic Java toolchain resolution (will allow Gradle to download a JDK when missing).
// The `foojay` resolver convention plugin configures default toolchain download repositories.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.4.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Watnu Mobile Companion"
include(":app")
