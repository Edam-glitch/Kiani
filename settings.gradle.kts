pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    if (System.getenv("KIANI_RETRY_ROBOLECTRIC") == "true") {
      maven("https://maven-central.storage-download.googleapis.com/maven2/") {
        content { includeModule("org.robolectric", "nativeruntime-dist-compat") }
      }
    }
    mavenCentral()
  }
}

rootProject.name = "Kiani"

include(":app")
