pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "nexus-tv"

include(
    ":shared:models",
    ":tv-launcher:app",
    ":tv-launcher:apps",
    ":tv-launcher:ui",
    ":tv-launcher:settings",
    ":tv-launcher:launcher",
)
