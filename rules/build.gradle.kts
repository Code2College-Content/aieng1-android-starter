// The rules module: plain Kotlin, no Android. Tryout runs it on your laptop in seconds.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}
tasks.register<JavaExec>("tryout") {
    group = "c2c"
    description = "Runs Tryout.kt and prints what your rules give."
    mainClass.set("rules.TryoutKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootDir
}
