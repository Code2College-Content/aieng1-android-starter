package c2c.check

import java.io.File

/** Reads the project's files for the conditions that live in files. */
class Files(val root: File) {
    fun read(path: String): String = File(root, path).let { if (it.exists()) it.readText() else "" }

    /** The text of SPEC.md section n, from its heading to the next "## " heading. */
    fun specSection(n: Int): String {
        val spec = read("SPEC.md")
        val start = Regex("(?m)^## $n\\.").find(spec)?.range?.first ?: return ""
        val next = Regex("(?m)^## \\d+\\.").findAll(spec).map { it.range.first }.firstOrNull { it > start } ?: spec.length
        return spec.substring(start, next)
    }

    /** The value after "Label:" on its own line in a section. */
    fun field(section: String, label: String): String {
        val line = section.lines().firstOrNull { it.trim().startsWith("$label:") } ?: return ""
        return line.substringAfter("$label:").trim()
    }

    /** Like field, but the value may run on over the lines under its label, up to the next label or blank line. */
    fun longField(section: String, label: String, labels: List<String>): String {
        val lines = section.lines().map { it.trim() }
        val at = lines.indexOfFirst { it.startsWith("$label:") }
        if (at < 0) return ""
        val more = lines.drop(at + 1).takeWhile { line -> line.isNotEmpty() && labels.none { line.startsWith("$it:") } }
        return (listOf(lines[at].substringAfter("$label:").trim()) + more).joinToString(" ").trim()
    }

    /** A Kotlin file's text with its comments taken out. */
    fun code(file: File): String = file.readText().replace(Regex("(?s)/\\*.*?\\*/"), " ").replace(Regex("//[^\n]*"), "")

    /** The cells of a table row that starts with | id |. */
    fun row(section: String, id: String): List<String> {
        val line = section.lines().firstOrNull { it.trim().startsWith("| $id |") } ?: return emptyList()
        return line.trim().trim('|').split("|").map { it.trim() }
    }

    fun norm(s: String): String = s.replace(Regex("\\s+"), " ").trim()

    /** Edge record ids from theme/EDGES.md, in order. */
    fun edgeIds(): List<Int> = Regex("(?m)^- id (\\d+):").findAll(read("theme/EDGES.md")).map { it.groupValues[1].toInt() }.toList()

    fun tracked(): List<String> {
        return try {
            val p = ProcessBuilder("git", "ls-files").directory(root).redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            if (p.waitFor() == 0) out.lines().filter { it.isNotBlank() } else walk()
        } catch (e: Exception) {
            walk()
        }
    }

    private fun walk(): List<String> = root.walkTopDown()
        .onEnter { it.name !in setOf(".git", "build", ".gradle", ".idea") }
        .filter { it.isFile }.map { it.relativeTo(root).path }.toList()

    fun sources(dir: String, ext: String): List<File> =
        File(root, dir).walkTopDown().filter { it.isFile && it.name.endsWith(ext) }.toList()
}
