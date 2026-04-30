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
    resolutionStrategy {
        eachPlugin {
            // Pin versions for Google/Firebase plugins that the app module applies without
            // a version number. These must match the versions declared in android/build.gradle.kts.
            when (requested.id.id) {
                "com.google.gms.google-services"      -> useVersion("4.4.4")
                "com.google.firebase.crashlytics"     -> useVersion("3.0.6")
                "com.google.firebase.firebase-perf"   -> useVersion("2.0.2")
            }
        }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("android/gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "teenpatti"

include(":app")
project(":app").projectDir = file("android/app")
include(":shared")
project(":shared").projectDir = file("shared")
