// settings.gradle.kts (project root)
rootProject.name = "calculator"
include(":app")

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
    plugins {
        // define plugin versions here so module build scripts can just apply the plugins
        id("com.android.application") version  "8.3.0"
        id("org.jetbrains.kotlin.android") version "1.9.21"
    }
}

dependencyResolutionManagement {
    // keep strict mode to avoid module-local repositories accidentally overriding
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
