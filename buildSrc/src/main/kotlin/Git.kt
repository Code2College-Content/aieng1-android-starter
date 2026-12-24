import org.gradle.api.GradleException
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

/** Runs Git. It never waits for someone to type a password: a push that needs one fails and says so. */
object Git {
    fun run(dir: File, vararg args: String): Pair<Int, String> {
        return try {
            val builder = ProcessBuilder(listOf("git") + args).directory(dir).redirectErrorStream(true)
            builder.environment()["GIT_TERMINAL_PROMPT"] = "0"
            builder.environment().putIfAbsent("GIT_SSH_COMMAND", "ssh -o BatchMode=yes")
            val proc = builder.start()
            proc.outputStream.close()
            val text = proc.inputStream.bufferedReader().readText()
            proc.waitFor() to text.trim()
        } catch (e: Exception) {
            -1 to "Git didn't run: ${e.message}"
        }
    }

    fun lines(dir: File, vararg args: String): List<String> {
        val (code, text) = run(dir, *args)
        if (code != 0 || text.isBlank()) return emptyList()
        return text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun count(dir: File): Int {
        val (code, text) = run(dir, "rev-list", "--count", "HEAD")
        return if (code == 0) text.toIntOrNull() ?: 0 else 0
    }

    /** Git's own words, short, with no login in them. */
    fun reason(text: String): String {
        val clean = text.replace(Regex("://[^/@\\s]+@"), "://").lines().map { it.trim() }.filter { it.isNotEmpty() }
        val told = clean.filter { Regex("^(fatal|error|remote|!)").containsMatchIn(it) }
        return (told.ifEmpty { clean }).take(6).joinToString("\n") { "  $it" }.ifEmpty { "  (Git gave no reason)" }
    }

    /** Commits everything (or only the paths named). False means there was nothing to commit. Any other trouble stops the command. */
    fun commit(root: File, message: String, trouble: String, vararg paths: String): Boolean {
        val (addCode, addText) = if (paths.isEmpty()) run(root, "add", "-A") else run(root, "add", "-A", "--", *paths)
        if (addCode != 0) throw GradleException("$trouble Git said:\n${reason(addText)}")
        if (run(root, "diff", "--cached", "--quiet").first == 0) return false
        Identity.set(root)
        val (code, text) = run(root, "commit", "--no-gpg-sign", "-q", "-m", message)
        if (code != 0) throw GradleException("$trouble Git said:\n${reason(text)}")
        return true
    }

    private fun versions(root: File): List<String> = lines(root, "tag", "--list", "v1", "v2")

    /** What push sends: the branch you're on, and your version marks. */
    fun pushArgs(root: File): Array<String> =
        (listOf("push", "origin", "HEAD") + versions(root).map { "+refs/tags/$it" }).toTypedArray()
}

/**
 * Who a save belongs to. It's your GitHub username and GitHub's private address for you, so your real name and email
 * never reach a public page. Both are read from this project's own GitHub address. Nobody types them.
 */
object Identity {
    private val owner = Regex("github\\.com[:/]+([A-Za-z0-9-]+)/")

    fun set(root: File) {
        val user = owner.find(Git.run(root, "remote", "get-url", "origin").second)?.groupValues?.get(1)
        if (user == null) {
            // Not from GitHub. Git still refuses a commit with no name on it.
            if (Git.run(root, "config", "user.email").second.isBlank()) write(root, "student", "student@example.invalid")
            return
        }
        val now = Git.run(root, "config", "--local", "user.email").second
        if (Regex("(?i)\\d+\\+${Regex.escape(user)}@users\\.noreply\\.github\\.com").matches(now)) return
        val id = accountId(user)
        // No internet? The short form will do for now. The next save tries again.
        write(root, user, if (id == null) "$user@users.noreply.github.com" else "$id+$user@users.noreply.github.com")
    }

    private fun write(root: File, name: String, email: String) {
        Git.run(root, "config", "--local", "user.name", name)
        Git.run(root, "config", "--local", "user.email", email)
    }

    /** The account's number, which GitHub gives to anyone who asks. Null when there's no answer. */
    private fun accountId(user: String): String? = try {
        val c = URI("https://api.github.com/users/$user").toURL().openConnection() as HttpURLConnection
        c.connectTimeout = 4000
        c.readTimeout = 4000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        val text = c.inputStream.bufferedReader().use { it.readText() }
        Regex("\"id\"\\s*:\\s*(\\d+)").find(text)?.groupValues?.get(1)
    } catch (e: Exception) {
        null
    }
}
