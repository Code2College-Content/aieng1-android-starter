// The course's Gradle commands. Students run them and never edit them.
plugins {
    `kotlin-dsl`
}
repositories {
    mavenCentral()
    gradlePluginPortal()
}
gradlePlugin {
    plugins {
        create("c2cCourse") {
            id = "c2c-course"
            implementationClass = "C2cCoursePlugin"
        }
    }
}
