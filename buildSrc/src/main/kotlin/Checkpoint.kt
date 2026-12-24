import org.gradle.api.GradleException
import java.io.File
import java.util.zip.ZipFile

/**
 * Opens a session's checkpoint in place, from checkpoints/ in this project, so it needs no internet.
 * It replaces app/src/main, rules/src/main and the hints. Your theme, README, showcase and snapshots stay.
 */
object Checkpoint {
    fun open(root: File, s: String?) {
        val n = s?.trim()?.removePrefix("s")?.toIntOrNull()
        if (n == null || n !in 1..16 || n == 9) {
            throw GradleException("Name a session from 1 to 16, like this: ./gradlew checkpoint -Ps=05. Session 9 has none. Use 08.")
        }
        val nn = "%02d".format(n)
        val zip = File(root, "checkpoints/cp-s$nn.zip")
        if (!zip.exists()) throw GradleException("checkpoints/cp-s$nn.zip isn't in this project, so nothing was changed. Press I'm stuck.")

        // 1. Your work first. If it can't be saved, no file changes.
        Git.commit(root, "Work before checkpoint $nn", "The checkpoint isn't open and no file was changed, because your work couldn't be saved first.")
        val branches = Git.lines(root, "for-each-ref", "--format=%(refname:short)", "refs/heads")
        val side = generateSequence(1) { it + 1 }.map { if (it == 1) "before-cp$nn" else "before-cp$nn-$it" }.first { it !in branches }
        val (code, text) = Git.run(root, "branch", side)
        if (code != 0) throw GradleException("The checkpoint isn't open and no file was changed. Git said:\n${Git.reason(text)}")

        // 2. The code and the hints.
        val letter = letter(root)
        File(root, "app/src/main").deleteRecursively()
        File(root, "rules/src/main").deleteRecursively()
        File(root, "hints").listFiles()?.filter { it.isFile && !it.name.startsWith("my-") && it.name != ".gitkeep" }?.forEach { it.delete() }
        ZipFile(zip).use { z ->
            for (entry in z.entries()) {
                val name = entry.name
                val target = when {
                    entry.isDirectory -> null
                    name.startsWith("app/src/main/") || name.startsWith("rules/src/main/") -> File(root, name)
                    name.startsWith("hints/$letter/") -> File(root, "hints/" + name.substringAfterLast('/'))
                    else -> null
                } ?: continue
                target.parentFile.mkdirs()
                z.getInputStream(entry).use { from -> target.outputStream().use { from.copyTo(it) } }
            }
        }
        // Old compiled code can't follow you into the checkpoint: the app is built fresh next time.
        File(root, "app/build").deleteRecursively()

        // 3. SPEC.md has to describe the code you now have.
        val said = mutableListOf<String>()
        Spec(root).run {
            val sample = File(root, "hints/sample-spec.md").readText()
            if (n >= 7 && (n >= 10 || emptyFeature())) {
                if (!emptyFeature() && !isSample(sample)) {
                    said.add("Your own spec is in ${keep("hints/my-spec.md", section(6))}. SPEC.md now describes the sample feature, because that's the code you have.")
                } else said.add("Section 6 of SPEC.md holds the sample feature, because that's the code you have.")
                replace(6, sample)
            }
            val ext = File(root, "hints/ext-a-spec.md").readText()
            if (n >= 12 && emptyExtension()) {
                replace(7, ext)
                said.add("Section 7 of SPEC.md holds extension A, the one the checkpoints carry.")
            } else if (n >= 14 && !isExtensionA()) {
                said.add("Your own extension is in ${keep("hints/my-extension.md", section(7))}. SPEC.md now describes extension A, because that's the code you have.")
                replace(7, ext)
            }
            save()
        }

        // 4. The marker: later check lines say start=cpNN.
        File(root, ".c2c").mkdirs()
        File(root, ".c2c/checkpoint").writeText("cp$nn\n")
        Git.commit(root, "Opened the session $nn checkpoint", "The checkpoint is open, but it couldn't be saved.")
        // 5. Version marks the later checks read.
        val tags = Git.lines(root, "tag", "--list")
        if (n >= 8 && "v1" !in tags) Git.run(root, "tag", "v1")
        if (n >= 15 && "v2" !in tags) Git.run(root, "tag", "v2")

        println("The session $nn checkpoint is open. Your theme, README, showcase and snapshots stayed as they were.")
        said.forEach { println(it) }
        println("Now run today's check.")
        println("Your own code is on the branch $side. To get it back:")
        println("git checkout $side -- app/src/main rules/src/main SPEC.md")
    }

    /** The option the words come from. */
    private fun letter(root: File): String = try {
        (Json.parseObject(File(root, "theme/theme.json").readText())["letter"] as? String)?.takeIf { it in listOf("a", "b", "c") } ?: "sample"
    } catch (e: Exception) {
        "sample"
    }

    /** SPEC.md, one section at a time. */
    private class Spec(val root: File) {
        private val file = File(root, "SPEC.md")
        private var text = (if (file.exists()) file.readText() else "").replace("\r\n", "\n")
        private val before = text

        private fun range(n: Int): IntRange? {
            val heads = Regex("(?m)^## (\\d+)\\.").findAll(text).toList()
            val i = heads.indexOfFirst { it.groupValues[1].toInt() == n }
            if (i < 0) return null
            return heads[i].range.first until (heads.getOrNull(i + 1)?.range?.first ?: text.length)
        }

        fun section(n: Int): String = range(n)?.let { text.substring(it) } ?: ""

        fun replace(n: Int, with: String) {
            val body = with.trimEnd() + "\n"
            val r = range(n)
            text = if (r != null) {
                val rest = text.substring(r.last + 1)
                text.substring(0, r.first) + body + (if (rest.isEmpty()) "" else "\n") + rest
            } else {
                // The heading is gone: put the section back where it belongs.
                val next = (n + 1..8).firstNotNullOfOrNull { range(it) }
                if (next == null) text.trimEnd() + "\n\n" + body
                else text.substring(0, next.first) + body + "\n" + text.substring(next.first)
            }
        }

        private fun field(section: String, label: String): String =
            section.lines().firstOrNull { it.trim().startsWith("$label:") }?.substringAfter("$label:")?.trim() ?: ""

        /** What the feature is: its sentence and its three criteria. Plan and Status don't count. */
        private fun feature(section: String): List<String> = listOf(field(section, "In one sentence")) + listOf("SF1", "SF2", "SF3").map { id ->
            section.lines().firstOrNull { it.trim().startsWith("| $id |") }?.trim()?.trim('|')?.split("|")?.getOrNull(1)?.trim() ?: ""
        }.map { it.replace(Regex("\\s+"), " ").trimEnd('.') }

        fun emptyFeature(): Boolean = feature(section(6)).all { it.isBlank() }
        fun isSample(sample: String): Boolean = feature(section(6)).drop(1) == feature(sample).drop(1)
        fun emptyExtension(): Boolean = field(section(7), "Name").isBlank()
        fun isExtensionA(): Boolean = field(section(7), "Name").lowercase().let { it.contains("edit") || it.contains("delete") }

        /** Keeps a copy under hints/, never over an older one, and gives back its name. */
        fun keep(path: String, body: String): String {
            val free = generateSequence(1) { it + 1 }.map { if (it == 1) path else path.replace(".md", "-$it.md") }
                .first { !File(root, it).exists() || File(root, it).readText().trim() == body.trim() }
            File(root, free).writeText(body.trimEnd() + "\n")
            return free
        }

        fun save() { if (text != before) file.writeText(text) }
    }
}
