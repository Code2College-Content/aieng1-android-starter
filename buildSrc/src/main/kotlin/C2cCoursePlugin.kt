import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import java.io.File

/**
 * The course's commands, all typed in Android Studio's Terminal tab:
 *   ./gradlew option -Ppick=a        pick an option (a, b or c); keeps theme/mine.json
 *   ./gradlew s04                    the session check for session 4 (any of s01 to s16)
 *   ./gradlew snap                   draw Home from your own app and data into snapshots/
 *   ./gradlew demo                   draw the demo strip into snapshots/demo/
 *   ./gradlew save -Pmsg="..."       stage, commit and push
 *   ./gradlew save s04 -Pmsg="..."   the same, then the check. Its pictures are saved too
 *   ./gradlew mark -Pv=1             tag v1 (or v2) and push the tag, if the app builds
 *   ./gradlew reset                  clear the app's stored data on a connected device
 *   ./gradlew checkpoint -Ps=05      open the session 5 checkpoint in place
 *   ./gradlew tryout                 run Tryout.kt
 * Students run these and never edit this file.
 */
class C2cCoursePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val root = project.rootDir
        // Several commands in one line run in this order: save, then mark, then the check.
        project.subprojects { tasks.configureEach { mustRunAfter(":option", ":checkpoint", ":save") } }
        project.gradle.buildFinished { if (failure != null) try { Course.whyItStopped(project) } catch (_: Exception) { } }

        project.tasks.register("option") {
            group = "c2c"
            description = "Copies a theme pack into theme/. Use -Ppick=a, b or c."
            doLast { Course.option(root, project.findProperty("pick")?.toString()) }
        }

        for (n in 1..16) {
            if (n == 9) continue
            val id = "s%02d".format(n)
            project.tasks.register(id) {
                group = "c2c"
                description = "The session $n check. Prints one line that starts with C2C_CHECK."
                dependsOn(":app:testDebugUnitTest")
                doLast {
                    Course.printResult(root)
                    Pictures.block(root)
                    if (project.gradle.taskGraph.hasTask(":save")) Course.savePictures(root, n)
                }
            }
        }

        project.tasks.register("snap") {
            group = "c2c"
            description = "Draws Home from your own app and data into snapshots/home.png."
            dependsOn(":app:testDebugUnitTest")
            doLast { Course.printResult(root) }
        }

        project.tasks.register("demo") {
            group = "c2c"
            description = "Draws the pictures of the demo path into snapshots/demo/."
            dependsOn(":app:testDebugUnitTest")
            doLast {
                Course.printResult(root)
                Pictures.block(root)
            }
        }

        project.tasks.register("save") {
            group = "c2c"
            description = "Saves your work: stages, commits and pushes. Use -Pmsg=\"what I did\"."
            doLast { Course.save(root, project.findProperty("msg")?.toString()) }
        }

        project.tasks.register("mark") {
            group = "c2c"
            description = "Marks a version with a tag, if the app builds: -Pv=1 or -Pv=2."
            mustRunAfter("save")
            dependsOn(":app:compileDebugKotlin")
            doLast { Course.mark(root, project.findProperty("v")?.toString()) }
        }

        project.tasks.register("reset") {
            group = "c2c"
            description = "Clears the app's stored data on a connected phone or emulator."
            doLast { Course.reset(root) }
        }

        project.tasks.register("checkpoint") {
            group = "c2c"
            description = "Opens a session checkpoint in place: -Ps=05. Your work is kept on a side branch."
            doLast { Checkpoint.open(root, project.findProperty("s")?.toString()) }
        }
    }
}

object Course {
    fun option(root: File, pick: String?) {
        val letter = pick?.trim()?.lowercase()
        if (letter == null || letter !in listOf("a", "b", "c")) {
            throw GradleException("Pick a, b or c, like this: ./gradlew option -Ppick=a")
        }
        val pack = File(root, "themes/$letter")
        val theme = File(root, "theme")
        theme.mkdirs()
        for (name in listOf("theme.json", "items.json", "EDGES.md")) {
            File(pack, name).copyTo(File(theme, name), overwrite = true)
        }
        File(theme, "shots").mkdirs()
        val shot = File(pack, "shots/finish.png")
        if (shot.exists()) shot.copyTo(File(theme, "shots/finish.png"), overwrite = true)
        val hints = File(root, "hints")
        hints.mkdirs()
        File(pack, "hints").listFiles()?.forEach { it.copyTo(File(hints, it.name), overwrite = true) }
        writeSpec(root, pack)
        val mine = File(theme, "mine.json")
        if (mine.exists()) {
            println("Option $letter is in theme/. Your theme/mine.json was kept.")
        } else {
            File(root, "themes/mine_blank.json").copyTo(mine)
            println("Option $letter is in theme/. theme/mine.json wasn't there, so a blank one is in its place.")
        }
        fillRecords(root, pack)
        println("SPEC.md sections 1 to 5 now use this option's words. Sections 6 to 8 were kept.")
    }

    /** A record with no name yet gets one of this option's categories and a number, so only the words are left to write. */
    private fun fillRecords(root: File, pack: File) {
        val file = File(root, "theme/mine.json")
        val categories = Json.parseObject(File(pack, "theme.json").readText())["categories"] as List<*>
        try {
            val mine = LinkedHashMap(Json.parseObject(file.readText()))
            val records = mine["records"] as? List<*> ?: return
            var filled = 0
            mine["records"] = records.mapIndexed { i, r ->
                if (r !is Map<*, *> || (r["name"] as? String).orEmpty().isNotBlank()) return@mapIndexed r
                filled++
                LinkedHashMap(r).apply { put("category", categories[i % categories.size]); put("number", 3) }
            }
            if (filled == 0) return
            file.writeText(Json.write(mine) + "\n")
            println("A category and the number 3 are filled in for each record that has no name yet.")
        } catch (e: Exception) {
            println("theme/mine.json has a mistake in it, so its records weren't filled in. Run ./gradlew tryout to see which line.")
        }
    }

    /** Rewrites SPEC.md above section 6 from the template with the pack's words. Sections 6 to 8 stay. */
    private fun writeSpec(root: File, pack: File) {
        val words = Json.parseObject(File(pack, "theme.json").readText())
        var top = File(root, "themes/SPEC_TEMPLATE.md").readText()
        for ((k, v) in words) if (v is String) top = top.replace("{$k}", v)
        val spec = File(root, "SPEC.md")
        val old = if (spec.exists()) spec.readText() else ""
        val cut = old.indexOf("\n## 6.")
        val rest = if (cut >= 0) old.substring(cut + 1) else File(root, "themes/SPEC_REST.md").readText()
        spec.writeText(top.trimEnd() + "\n\n" + rest)
    }

    fun printResult(root: File) {
        val out = File(root, "app/build/c2c/out.txt")
        if (!out.exists()) {
            println("The check didn't finish. Read the first red line above that names a file of yours.")
            return
        }
        println(out.readText().trimEnd())
    }

    /** Gradle's own words say a task failed. These say what that means for you. Printed last. */
    fun whyItStopped(project: Project) {
        val ran = project.gradle.taskGraph.allTasks
        // Only when your app's code, layouts or strings didn't build. Everything else prints its own words.
        if (ran.none { it.project != project && it.state.failure != null }) return
        val saved = if (ran.any { it.path == ":save" && it.state.executed && it.state.failure == null }) " Your work is saved." else ""
        val v = project.findProperty("v")
        if (ran.any { it.path == ":mark" && !it.state.executed }) {
            println("Version $v isn't marked, because the app doesn't build. Fix the red line and run the same command again.$saved")
        } else if (ran.any { Regex(":s\\d\\d").matches(it.path) }) {
            println("There's no C2C_CHECK line, because the app doesn't build. Fix the red line and run the same command again.$saved")
        }
    }

    private fun show(args: Array<String>) = println("git " + args.joinToString(" ") { if (it.contains(" ")) "\"$it\"" else it })

    private fun push(root: File, args: Array<String>): Boolean {
        show(args)
        val (code, text) = Git.run(root, *args)
        if (code != 0) println("GitHub didn't get it. Git said:\n${Git.reason(text)}")
        return code == 0
    }

    fun save(root: File, msg: String?) {
        val message = if (msg.isNullOrBlank()) "save" else msg
        println("git add -A")
        println("git commit -m \"$message\"")
        if (!Git.commit(root, message, "Your work isn't saved.")) println("Nothing changed since your last save.")
        if (push(root, Git.pushArgs(root))) println("Saved and on GitHub.")
        else println("Saved on your laptop, not on GitHub yet. In the menu choose Git, Push.")
    }

    /** The check just drew new pictures. Without this second small save they would never reach GitHub. */
    fun savePictures(root: File, n: Int) {
        val paths = listOf("snapshots", "showcase", "README.md").filter { File(root, it).exists() }.toTypedArray()
        try {
            if (!Git.commit(root, "Pictures from the session $n check", "The new pictures aren't saved.", *paths)) return
        } catch (e: GradleException) {
            println(e.message)
            return
        }
        val (code, _) = Git.run(root, *Git.pushArgs(root))
        println(if (code == 0) "Your new pictures are saved and on GitHub too." else "Your new pictures are saved on your laptop, not on GitHub yet.")
    }

    fun mark(root: File, v: String?) {
        if (v != "1" && v != "2") throw GradleException("Mark version 1 or 2, like this: ./gradlew mark -Pv=1")
        show(arrayOf("tag", "-f", "v$v"))
        val (code, text) = Git.run(root, "tag", "-f", "--no-sign", "v$v")
        if (code != 0) throw GradleException("Version $v isn't marked. Git said:\n${Git.reason(text)}")
        if (push(root, arrayOf("push", "origin", "+refs/tags/v$v"))) println("Version $v is marked and on GitHub.")
        else println("Version $v is marked on your laptop, not on GitHub yet. Your next save sends it.")
    }

    fun reset(root: File) {
        val sdk = System.getenv("ANDROID_HOME") ?: localSdk(root)
        val adb = if (sdk != null) File(sdk, "platform-tools/adb") else null
        if (adb == null || !(adb.exists() || File(adb.path + ".exe").exists())) {
            println("No phone or emulator tools found. With no device there's nothing to clear: the check starts from clean data every time.")
            return
        }
        val proc = ProcessBuilder(adb.path, "shell", "pm", "clear", "c2c.app").redirectErrorStream(true).start()
        val text = proc.inputStream.bufferedReader().readText().trim()
        proc.waitFor()
        println(if (text.contains("Success")) "The app's stored data is cleared. Press Run to start it fresh." else "No device answered: $text")
    }

    private fun localSdk(root: File): String? {
        val f = File(root, "local.properties")
        if (!f.exists()) return null
        return f.readLines().firstOrNull { it.startsWith("sdk.dir=") }?.substringAfter("=")?.replace("\\:", ":")?.replace("\\\\", "\\")
    }
}

/** The Pictures block in README.md. It shows only the pictures that exist, and leaves the rest of the file alone. */
object Pictures {
    private const val START = "<!-- pictures: the check fills this in -->"
    private const val END = "<!-- end of pictures -->"
    private val names = listOf("01" to "Home", "02" to "Add says what to fix", "03" to "A new record", "04" to "It's on Home",
        "05" to "Detail", "06" to "Saved", "07" to "Home counts it", "08" to "After a restart",
        "09" to "My rule says no", "10" to "Still no after a restart", "11" to "My extension")

    fun block(root: File) {
        val readme = File(root, "README.md")
        if (!readme.exists()) return
        val text = readme.readText()
        val a = text.indexOf(START)
        val b = text.indexOf(END)
        if (a < 0 || b < a) return
        val home = if (File(root, "snapshots/home.png").exists()) "![Home](snapshots/home.png)\n\n" else ""
        val strip = names.filter { File(root, "snapshots/demo/${it.first}.png").exists() }
            .joinToString(" ") { (n, what) -> "![$what](snapshots/demo/$n.png)" }
        val body = (home + strip).trim().ifEmpty { "None yet." }
        val next = text.substring(0, a) + START + "\n" + body + "\n" + text.substring(b)
        if (next.replace("\r\n", "\n") != text.replace("\r\n", "\n")) readme.writeText(next)
    }
}
