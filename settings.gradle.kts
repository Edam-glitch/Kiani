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

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "Kiani"

include(":app")

// Opt-in until the native module passes Android CI and device validation.
if (providers.gradleProperty("kianiLocalAi").orNull == "true") {
  check(file("kiani-local-ai/build.gradle.kts").isFile) { "Import the verified Kiani Local AI V4 archive before enabling kianiLocalAi." }
  include(":kiani-local-ai")
}
