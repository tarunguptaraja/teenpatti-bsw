plugins {
    id("org.jetbrains.kotlin.multiplatform") version "2.0.21"
    id("com.android.kotlin.multiplatform.library") version "9.0.0"
}

kotlin {
    androidLibrary {
        namespace = "com.apnagames.teenpatti.shared"
        compileSdk = 36
        minSdk = 24
    }
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        val commonMain by getting
        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}
