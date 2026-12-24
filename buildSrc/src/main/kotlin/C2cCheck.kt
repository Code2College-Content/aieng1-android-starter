import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import java.io.File

/** Wires the session check, snap and demo into the app's laptop tests. Students never edit this file. */
@Suppress("ClassName")
object c2cCheck {
    val passThrough = listOf("fail", "empty", "showcase", "rebuild", "edges", "finish", "pick")

    /** The course command this Gradle run was started for: s01 to s16, snap, demo, or null. */
    fun requested(p: Project): Pair<String, Int>? {
        for (name in p.gradle.startParameter.taskNames) {
            val n = name.substringAfterLast(':')
            val m = Regex("^s(\\d\\d)$").find(n)
            if (m != null) return "check" to m.groupValues[1].toInt()
            if (n == "snap") return "snap" to 0
            if (n == "demo") return "demo" to 0
        }
        return null
    }

    fun configure(p: Project) {
        val req = requested(p) ?: return
        p.tasks.withType(Test::class.java).configureEach {
            if (!name.contains("Debug")) return@configureEach
            ignoreFailures = true
            outputs.upToDateWhen { false }
            filter.includeTestsMatching("c2c.check.CourseCheck")
            maxHeapSize = "1536m"
            val root = p.rootDir
            systemProperty("c2c.root", root.absolutePath)
            systemProperty("c2c.mode", req.first)
            systemProperty("c2c.session", req.second.toString())
            for (k in passThrough) {
                val v = p.findProperty(k)
                if (v != null) systemProperty("c2c.arg.$k", v.toString())
            }
            doFirst {
                systemProperty("c2c.git.tags", Git.lines(root, "tag", "--list").joinToString(","))
                systemProperty("c2c.git.saves", Git.count(root).toString())
                systemProperty("c2c.git.merges", Git.lines(root, "log", "--merges", "--oneline").size.toString())
                File(root, "app/build/c2c").mkdirs()
                File(root, "app/build/c2c/out.txt").delete()
            }
        }
    }
}
