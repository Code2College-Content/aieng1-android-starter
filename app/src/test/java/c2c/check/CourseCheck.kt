package c2c.check

import android.os.Looper
import android.widget.CompoundButton
import androidx.test.ext.junit.runners.AndroidJUnit4
import c2c.app.App
import c2c.app.DevSwitches
import c2c.app.ThemeLoader
import c2c.app.Words
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.io.File
import java.util.zip.CRC32

/**
 * The session check, snap and demo. Run by ./gradlew s01 to s16, ./gradlew snap and ./gradlew demo.
 * It starts your real screens on your laptop, with no phone and no emulator. Students never edit it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class CourseCheck {
    private val courseId = "aieng1_android"

    @Test
    fun run() {
        val mode = System.getProperty("c2c.mode") ?: return
        val root = File(System.getProperty("c2c.root") ?: return)
        val out = File(root, "app/build/c2c/out.txt")
        out.parentFile.mkdirs()
        val text = try {
            when (mode) {
                "check" -> check(root, System.getProperty("c2c.session")!!.toInt())
                "snap" -> Snaps(Harness(root), root).snap()
                "demo" -> Snaps(Harness(root), root).demo()
                else -> "Unknown command."
            }
        } catch (e: Throwable) {
            "The $mode stopped: ${what(e)}${where(e)}"
        }
        out.writeText(text + "\n")
    }

    private val milestone = mapOf(1 to 1, 2 to 1, 3 to 2, 4 to 2, 5 to 3, 6 to 3, 7 to 4, 8 to 4, 10 to 5, 11 to 5,
        12 to 6, 13 to 6, 14 to 6, 15 to 7, 16 to 8)

    /** Today's own conditions. A finding is asked for in session 12 only, so nobody has to make one up later. */
    private fun today(c: Conditions, s: Int): List<Pair<String, () -> Unit>> =
        conditions(c, s) + if (s == 12) listOf("finding" to c::finding) else emptyList()

    private fun conditions(c: Conditions, s: Int): List<Pair<String, () -> Unit>> = when (s) {
        1 -> listOf("builds" to {}, "name" to c::name, "change" to c::change)
        2 -> listOf("ac1" to c::ac1, "option" to c::option, "mine3" to c::mine3)
        3 -> listOf("row_name" to c::rowName, "row_category" to c::rowCategory, "row_number" to c::rowNumber)
        4 -> listOf("ac2" to c::ac2, "ac3" to c::ac3)
        5 -> listOf("fault" to c::fault, "ac4" to c::ac4)
        6 -> listOf("extra" to c::extra, "ac5" to c::ac5)
        7 -> listOf("spec_sentence" to c::specSentence, "spec_criteria" to c::specCriteria)
        8 -> listOf("ac6" to c::ac6, "ac7" to c::ac7, "ac8" to c::ac8, "v1" to c::v1)
        10 -> listOf("plan" to c::plan, "sf1" to c::sf1)
        11 -> listOf("sf2" to { c.sf("SF2", 11, 3) }, "sf3" to { c.sf("SF3", 11, 3) }, "rebuild" to c::rebuild)
        12 -> listOf("edges" to c::edges, "ext_spec" to c::extSpec)
        13 -> listOf("glued" to c::glued, "counts" to c::counts)
        14 -> listOf("e1" to { c.e1(c.extLetter()) })
        15 -> listOf("empty" to c::empty, "wrong" to c::wrong, "failed" to c::failed, "v2" to c::v2)
        16 -> listOf("showcase_block" to c::showcaseBlock, "screenshot" to c::screenshot, "strip" to c::strip)
        else -> emptyList()
    }

    private fun attempt(block: () -> Unit): String? = try {
        block()
        null
    } catch (m: Miss) {
        m.message
    } catch (e: Throwable) {
        "Something crashed. ${what(e)}${where(e)}"
    }

    private fun check(root: File, session: Int): String {
        val h = Harness(root)
        val f = Files(root)
        val tags = (System.getProperty("c2c.git.tags") ?: "").split(",").filter { it.isNotBlank() }.toSet()
        val c = Conditions(h, f, tags)
        val sentences = mutableListOf<String>()

        // Your pictures first. A picture that can't be drawn never changes the line.
        val drawn = Snaps(h, root).forCheck(c, session)

        // Today's conditions.
        val today = today(c, session)
        var passed = 0
        for ((id, block) in today) {
            val miss = attempt(block)
            if (miss == null) passed++ else sentences.add("%-8s %s".format(id, miss))
        }
        // earlier: every condition from the sessions before today still passes.
        var earlierOk = true
        for (s in 1 until session) {
            for ((id, block) in conditions(c, s)) {
                val miss = attempt(block)
                // In 15 and 16 an extension that isn't finished counts when its E1 status says what's missing.
                if (miss != null && !(id == "e1" && c.e1Note())) {
                    earlierOk = false
                    sentences.add("%-8s (earlier, $id) %s".format("earlier", miss))
                }
            }
        }
        if (session > 1) { if (earlierOk) passed++ } else passed++ // session 1 has nothing earlier
        val total = today.size + 1

        // Flags, in the kit's order.
        val flags = mutableListOf<String>()
        if (session in 1..2) flags.add("setup=" + setup(c))
        val safe = Scans(f).safe()
        val stack = Scans(f).stack()
        flags.add("safe=" + if (safe.isEmpty()) "ok" else "no")
        flags.add("stack=" + if (stack.isEmpty()) "ok" else "no")
        sentences.addAll(safe.map { "%-8s %s".format("safe", it) })
        sentences.addAll(stack.map { "%-8s %s".format("stack", it) })
        val letter = c.extLetter()
        if (session == 8 || session == 15) flags.add("depth=" + if (depth(c)) "ok" else "no")
        if (session in 7..16) flags.add("spec=" + c.specFlag())
        if (session in 12..16) flags.add("ext=$letter")
        if (session in 14..16 && attempt { c.e1(letter) } != null && c.e1Note()) flags.add("e1=note")
        if (session in 14..16) flags.add("e2=" + if (attempt { c.e2(letter) } == null) "ok" else "no")
        if (session == 15) {
            val runs = (1..2).count { freezeRun(c, letter) }
            flags.add("clean=$runs/2")
            val trouble = listOf(c::empty, c::wrong, c::failed).count { attempt(it) == null }
            flags.add("trouble=$trouble/3")
        }
        if (session == 16) flags.add("card=" + if (attempt(c::screenshot) == null && attempt(c::showcaseBlock) == null) "ok" else "no")
        if (session in 14..16) flags.add("ahead=" + ahead(c, f, letter))
        flags.add("saves=" + (System.getProperty("c2c.git.saves") ?: "na").ifBlank { "na" })
        val marker = File(root, ".c2c/checkpoint")
        flags.add("start=" + if (marker.exists()) marker.readText().trim() else "own")

        val verdict = if (passed == total) "PASS" else "PART"
        val body = "C2C_CHECK $courseId S%02d M${milestone[session]} $verdict $passed/$total ".format(session) + flags.joinToString(" ")
        val product = try { ThemeLoader.mine(h.app).productName } catch (e: Throwable) { "" }
        val line = "$body ${code(body, product)}"
        // One sentence per problem: the same sentence from several conditions prints once, with every id.
        val merged = LinkedHashMap<String, MutableList<String>>()
        for (it in sentences) merged.getOrPut(key(it)) { mutableListOf() }.add(idOf(it))
        val unique = merged.map { (msg, ids) -> "%-8s %s".format(ids.distinct().joinToString(","), msg) }
        return (unique + drawn + line).joinToString("\n")
    }

    /** Your app has a name, the change for 1 is in and Home starts. */
    private fun setup(c: Conditions): String =
        if (listOf(c::name, c::change, c::ac1).all { attempt(it) == null }) "ok" else "no"

    /** The four depth conditions: three screens start, Detail follows the id, data lasts a restart, Home reads the database. */
    private fun depth(c: Conditions): Boolean =
        listOf(c::ac1, c::extra, c::ac7, c::ac6).all { attempt(it) == null } && attempt {
            c.h.fresh(); c.h.add(); c.h.closeAll()
        } == null

    /** One clean run: clear everything, then every provided condition, the extension's and the three unhappy paths. */
    private fun freezeRun(c: Conditions, letter: String): Boolean {
        val all = listOf(c::ac1, c::ac2, c::ac3, c::ac4, c::ac5, c::ac6, c::ac7, c::ac8, c::empty, c::wrong, c::failed)
        val ok = all.all { attempt(it) == null } && (attempt { c.e1(letter) } == null || c.e1Note())
        c.h.fresh()
        return ok
    }

    private fun ahead(c: Conditions, f: Files, letter: String): Int {
        var n = 0
        if (listOf("a", "b", "c").filter { it != letter }.any { attempt { c.e1(it) } == null }) n++
        if ((System.getProperty("c2c.git.merges") ?: "0").toIntOrNull() ?: 0 > 0) n++
        val readme = f.read("README.md")
        val at = readme.indexOf("## Screen map")
        if (at >= 0) {
            val lines = readme.substring(at).lines().drop(1).takeWhile { !it.startsWith("## ") }.filter { it.isNotBlank() }
            if (lines.size >= 6) n++
        }
        return n
    }

    // The id is the first word: row_category and five more are longer than the 8 places they're padded to.
    private fun idOf(sentence: String): String =
        if (sentence.startsWith("earlier")) "earlier" else sentence.substringBefore(' ')

    /** The sentence without its condition id, so the same problem prints once. */
    private fun key(sentence: String): String =
        if (sentence.startsWith("earlier")) sentence.substringAfter(") ").trim() else sentence.substringAfter(' ').trim()

    private fun code(body: String, product: String): String {
        val crc = CRC32()
        crc.update((body + "|" + product).toByteArray())
        return java.lang.Long.toString(crc.value, 36).padStart(4, '0').takeLast(4)
    }
}
