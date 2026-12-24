package c2c.check

import java.io.File

/** The secret scan and the stack check. They print file names only, never what they found. */
class Scans(val f: Files) {

    fun safe(): List<String> {
        val out = mutableListOf<String>()
        val badNames = Regex("(^|/)(google-services\\.json|local\\.properties|\\.env)$|\\.(jks|keystore)$")
        val keyLike = Regex("(?i)(api[_-]?key|token|secret|password)\\s*[:=]\\s*[\"']?[A-Za-z0-9_\\-]{16,}")
        val privateKey = Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----")
        val google = Regex("AIza[0-9A-Za-z_\\-]{30,}")
        val email = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        val phone = Regex("\\(?\\b\\d{3}\\)?[ .-]?\\d{3}[ .-]\\d{4}\\b")
        val web = Regex("https?://")
        for (path in f.tracked()) {
            if (badNames.containsMatchIn(path)) { out.add("$path should never be in the product. Remove it and add it to .gitignore."); continue }
            val file = File(f.root, path)
            if (!file.isFile || file.length() > 2_000_000 || path.endsWith(".png") || path.endsWith(".jar") || path.endsWith(".zip")) continue
            val text = try { file.readText() } catch (e: Exception) { continue }
            if (keyLike.containsMatchIn(text) || privateKey.containsMatchIn(text) || google.containsMatchIn(text)) {
                out.add("$path holds something that looks like a key or a password. Take it out.")
            }
            if ((path.startsWith("theme/") || path.startsWith("themes/")) && (email.containsMatchIn(text) || phone.containsMatchIn(text))) {
                out.add("$path holds something shaped like an email address or a phone number. Every record is made up.")
            }
            if ((path.startsWith("app/src/main/") || path.startsWith("rules/src/main/")) && path.endsWith(".kt") && web.containsMatchIn(text)) {
                out.add("$path has a web address in its code. Nothing in the app talks to the internet.")
            }
        }
        return out
    }

    private val allowedLibraries = setOf(
        "androidx.appcompat:appcompat", "com.google.android.material:material", "androidx.recyclerview:recyclerview",
        "androidx.lifecycle:lifecycle-runtime-ktx", "androidx.room:room-runtime", "androidx.room:room-ktx",
        "androidx.room:room-compiler", "junit:junit", "org.robolectric:robolectric", "androidx.test:core-ktx",
        "androidx.test.ext:junit-ktx",
    )
    private val allowedPlugins = setOf("com.android.application", "org.jetbrains.kotlin.android", "org.jetbrains.kotlin.jvm", "com.google.devtools.ksp")
    private val pinned = mapOf("agp" to "8.5.2", "kotlin" to "1.9.24", "ksp" to "1.9.24-1.0.20", "room" to "2.6.1",
        "appcompat" to "1.7.0", "material" to "1.12.0", "recyclerview" to "1.3.2", "lifecycle" to "2.8.4")

    fun stack(): List<String> {
        val out = mutableListOf<String>()
        val toml = f.read("gradle/libs.versions.toml")
        for (m in Regex("module\\s*=\\s*\"([^\"]+)\"").findAll(toml)) {
            if (m.groupValues[1] !in allowedLibraries) out.add("gradle/libs.versions.toml adds ${m.groupValues[1]}, which isn't in STACK.md. Take it out.")
        }
        for (m in Regex("id\\s*=\\s*\"([^\"]+)\"").findAll(toml)) {
            if (m.groupValues[1] !in allowedPlugins) out.add("gradle/libs.versions.toml adds the plugin ${m.groupValues[1]}, which isn't in STACK.md.")
        }
        for ((k, v) in pinned) {
            val got = Regex("(?m)^$k\\s*=\\s*\"([^\"]+)\"").find(toml)?.groupValues?.get(1)
            if (got != null && got != v) out.add("gradle/libs.versions.toml changes the $k version to $got. STACK.md pins $v.")
        }
        for (build in listOf("app/build.gradle.kts", "rules/build.gradle.kts", "build.gradle.kts")) {
            val text = f.read(build)
            if (Regex("(implementation|api|ksp|kapt)\\s*\\(\\s*\"").containsMatchIn(text)) out.add("$build adds a library by name. Libraries come only from STACK.md.")
            if (Regex("(?m)^\\s*id\\s*\\(\\s*\"(?!c2c-course)").containsMatchIn(text)) out.add("$build adds a plugin. Plugins come only from STACK.md.")
            if (text.contains("compose")) out.add("$build switches on Compose. This app uses XML layouts.")
        }
        val mains = listOf("app/src/main", "rules/src/main")
        for (dir in mains) {
            if (f.sources(dir, ".java").isNotEmpty()) out.add("There's a .java file in $dir. This course writes Kotlin only.")
            for (file in f.sources(dir, ".kt")) {
                val t = file.readText()
                val name = file.relativeTo(f.root).path
                if (t.contains("androidx.compose") || t.contains("@Composable")) out.add("$name uses Compose. This app uses XML layouts.")
                if (t.contains("findViewById")) out.add("$name uses findViewById. Use view binding instead.")
                if (t.contains("kotlinx.android.synthetic")) out.add("$name uses Kotlin synthetics. Use view binding instead.")
                if (t.contains("allowMainThreadQueries")) out.add("$name runs database work on the screen's thread. Keep it inside lifecycleScope.launch.")
                if (t.contains("SharedPreferences")) out.add("$name keeps data in SharedPreferences. The database is the app's store.")
            }
        }
        if (f.read("app/src/main/AndroidManifest.xml").contains("uses-permission")) out.add("The manifest asks for a permission. This app asks the phone for nothing.")
        for (file in f.sources("app/src/main/res/layout", ".xml")) {
            if (file.readText().contains("ConstraintLayout")) out.add("${file.name} uses ConstraintLayout, which isn't in STACK.md. Use LinearLayout or FrameLayout.")
        }
        return out
    }
}
