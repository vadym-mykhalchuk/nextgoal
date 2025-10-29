import java.io.File

val localPropertiesFile = File(rootDir, "local.properties")
if (!localPropertiesFile.exists()) {
    val androidHome = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
    if (androidHome != null) {
        val sdkPath = androidHome.replace("\\", "\\\\")
        localPropertiesFile.writeText("sdk.dir=$sdkPath\n")
        println("Generated local.properties using Android SDK path from environment variable.")
    } else {
        println(
            "WARNING: Android SDK location not configured. " +
                "Set ANDROID_HOME or ANDROID_SDK_ROOT, or create local.properties with sdk.dir manually."
        )
    }
}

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
        mavenCentral()
    }
}

rootProject.name = "appmobile"
include(":app")

