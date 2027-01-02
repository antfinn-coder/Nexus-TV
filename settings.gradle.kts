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
    ":shared:networking",
    ":mobile-remote:app",
    ":mobile-remote:discovery",
    ":mobile-remote:installer",
    ":mobile-remote:transfer",
    ":tv-launcher:dashboard",
    ":mobile-remote:remote",
    ":tv-launcher:app",
    ":tv-launcher:apps",
    ":tv-launcher:ui",
    ":tv-launcher:settings",
    ":tv-launcher:launcher",
)
