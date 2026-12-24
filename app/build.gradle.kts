// The app module: the three screens and the database. Don't change a version or add a library (STACK.md).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "c2c.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "c2c.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures {
        viewBinding = true
    }
    sourceSets {
        // Your theme folder goes inside the app as it is, with no copying.
        getByName("main").assets.srcDirs("../theme")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        // The starter ships names you use later. Without this, every build would list them as warnings.
        suppressWarnings.set(true)
    }
}

ksp {
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(project(":rules"))
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.recyclerview)
    implementation(libs.lifecycle.runtime)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Used by the session check only. The check uses these. You don't.
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
}

// The session check (./gradlew s01 to s16), snap and demo run the check's tests on your laptop.
c2cCheck.configure(project)
