// The course's commands (option, s01 to s16, snap, demo, save, mark, reset, checkpoint) live in buildSrc.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
    id("c2c-course")
}
