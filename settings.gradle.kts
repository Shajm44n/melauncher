pluginManagement {
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2") // Google mirror of Maven Central: avoids per-IP 429s on Robolectric jars
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2") // Google mirror of Maven Central: avoids per-IP 429s on Robolectric jars
        mavenCentral()
    }
}
rootProject.name = "spaces"
include(":app", ":core:model", ":engine:switching")
