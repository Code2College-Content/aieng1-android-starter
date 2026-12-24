package c2c.check

import android.app.Activity
import android.widget.CompoundButton
import c2c.app.DevSwitches
import c2c.app.Words
import kotlinx.coroutines.runBlocking
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** Pictures of your own app with your own data, drawn on your laptop with no device. */
class Snaps(val h: Harness, val root: File) {
    private fun arg(k: String): String? = System.getProperty("c2c.arg.$k")
    private val shots = File(root, "snapshots")
    private val strip = File(shots, "demo")

    // ---- ./gradlew snap ----

    fun snap(): String {
        val wrote = mutableListOf<String>()
        val said = mutableListOf<String>()
        h.fresh()
        when {
            arg("empty") == "saved" -> {
                val home = h.home()
                (h.view(home, "saved_switch") as CompoundButton).isChecked = true
                h.settle(600)
                pic(home, "home_empty_saved.png", wrote)
            }
            arg("fail") == "read" -> {
                File(shots, "home_failed_read.png").delete()
                DevSwitches.breakNextRead = true
                // The read throws inside launch, so its crash goes past a try around h.home(). crashIn catches it.
                var home: Activity? = null
                val crash = try { h.crashIn { home = h.home() } } catch (e: Throwable) { e }
                if (crash != null) {
                    return "${what(crash)}${where(crash)}\nHome closed when the read failed, so there's no picture. Session 15, step 2 fixes that."
                }
                pic(home!!, "home_failed_read.png", wrote)
            }
            arg("rebuild") == "home" -> {
                val c = h.homeController()
                (h.view(c.get(), "saved_switch") as CompoundButton).isChecked = true
                h.settle(600)
                c.recreate()
                h.settle(600)
                pic(c.get(), "home_rebuilt.png", wrote)
            }
            arg("edges") == "on" -> {
                for (id in Files(root).edgeIds()) {
                    pic(h.detail(id), "edges/detail_$id.png", wrote)
                    h.closeAll()
                }
                pic(h.home(), "edges/home.png", wrote)
            }
            arg("finish") == "on" -> {
                val first = h.all().first()
                runBlocking { h.app.store.setSaved(first.id, true) }
                val home = h.home()
                val shot = File(root, "theme/shots/finish.png")
                h.picture(home, shot)
                val letter = Words.theme.letter
                if (letter in listOf("a", "b", "c")) shot.copyTo(File(root, "themes/$letter/shots/finish.png"), overwrite = true)
                wrote.add("theme/shots/finish.png")
            }
            else -> {
                pic(h.home(), "home.png", wrote)
                if (arg("showcase") == "home") {
                    File(shots, "home.png").copyTo(File(root, "showcase/screenshot.png"), overwrite = true)
                    wrote.add("showcase/screenshot.png")
                }
                h.closeAll()
                said.add(detail(wrote))
                h.closeAll()
                pic(h.add().get(), "add.png", wrote)
            }
        }
        h.closeAll()
        return (listOf("Wrote " + wrote.joinToString(", ") + ".") + said).joinToString("\n")
    }

    /** Taps the first row on Home and draws what opens. Says what Detail got. */
    private fun detail(wrote: MutableList<String>): String {
        File(shots, "detail.png").delete()
        val home = h.home()
        if (h.rowCount(home) < 1) return "Home has no rows, so there was nothing to tap."
        val sent = h.tapRow(home, 0) ?: return "A tap on Home's first row opens nothing yet. That's session 6, step 1."
        if (sent.component?.className != "c2c.app.DetailActivity") {
            return "A tap on Home's first row opens ${sent.component?.shortClassName?.trimStart('.')}, not DetailActivity. Look at session 6, step 1."
        }
        h.closeAll()
        val d = try { h.detail(sent) } catch (e: Throwable) {
            return "A tap on Home's first row opened Detail, and it closed. ${what(e)}${where(e)}"
        }
        if (d.isFinishing) return "A tap on Home's first row opened Detail. Detail got no id and closed. Look at session 6, step 1."
        val name = h.text(d, "detail_name")
        pic(d, "detail.png", wrote)
        return "A tap on Home's first row opened Detail with $name."
    }

    private fun pic(a: Activity, name: String, wrote: MutableList<String>) {
        h.picture(a, File(shots, name))
        wrote.add("snapshots/$name")
    }

    // ---- the session check ----

    /** Every session check redraws your pictures, so one run gives the line and the pictures. Gives back what to say. */
    fun forCheck(c: Conditions, session: Int): List<String> {
        val said = mutableListOf<String>()
        quiet { redraw("home.png") { h.home() } }
        if (session >= 5) quiet { redraw("add_refused.png") { h.add().get().also { a -> c.fill(a, "", "", 0, "5"); h.click(a, "save_button") } } }
        if (session >= 6) {
            quiet { h.fresh(); detail(mutableListOf()) }
            quiet { eight(c) }
        }
        if (session >= 10) quiet { edge(c)?.let { said.add(it) } }
        if (session >= 14) quiet { extension(c) }
        if (session == 16) quiet {
            val shot = File(root, "showcase/screenshot.png")
            val home = File(shots, "home.png")
            if (!shot.exists() && home.exists()) home.copyTo(shot)
        }
        return said
    }

    private fun redraw(name: String, screen: () -> Activity) {
        File(shots, name).delete()
        h.fresh()
        h.picture(screen(), File(shots, name))
    }

    private fun quiet(draw: () -> Unit) {
        try { draw() } catch (_: Throwable) { }
        try { h.closeAll() } catch (_: Throwable) { }
    }

    // ---- ./gradlew demo ----

    fun demo(): String {
        val c = Conditions(h, Files(root), emptySet())
        eight(c)
        val said = mutableListOf("Wrote the demo strip: snapshots/demo/01.png to 08.png.")
        if (extension(c)) said.add("Wrote snapshots/demo/11.png: your extension.")
        // Last, because it's the line sessions 10 and 11 ask you to read.
        edge(c)?.let { said.add(it) }
        return said.joinToString("\n")
    }

    /** The demo strip: the eight steps of the version 1 demo path, as numbered pictures. */
    private fun eight(c: Conditions) {
        for (n in 1..8) File(strip, "%02d.png".format(n)).delete()
        h.fresh()
        fun shot(n: Int, a: Activity) = h.picture(a, File(strip, "%02d.png".format(n)))
        shot(1, h.home()); h.closeAll()
        val add = h.add().get()
        c.fill(add, "", "", 0, "5"); h.click(add, "save_button"); shot(2, add)
        c.fill(add, "Demo record", "Added during the demo.", 0, "5"); shot(3, add)
        h.click(add, "save_button"); h.closeAll()
        shot(4, h.home()); h.closeAll()
        val added = h.all().last()
        val d = h.detail(added.id); shot(5, d)
        h.click(d, "save_button"); shot(6, d); h.closeAll()
        shot(7, h.home())
        h.restart()
        shot(8, h.home())
        h.closeAll()
    }

    /**
     * Pictures 09 and 10, only for a rule of your own: Save on one record after another until one isn't marked (09),
     * then the same record and the same tap after a restart (10). Null when Mine.kt has no rule of yours.
     */
    private fun edge(c: Conditions): String? {
        val nine = File(strip, "09.png")
        val ten = File(strip, "10.png")
        nine.delete(); ten.delete()
        if (c.ownFunctions().none { it.isRule }) return null
        h.fresh()
        fun marked(id: Int) = runBlocking { h.app.store.get(id)?.saved == true }
        var went = 0
        for (item in h.all().take(8)) {
            val d = h.detail(item.id)
            h.click(d, "save_button")
            if (!marked(item.id)) {
                h.picture(d, nine)
                h.restart()
                val count = runBlocking { h.app.store.savedCount() }
                val again = h.detail(item.id)
                h.click(again, "save_button")
                h.picture(again, ten)
                h.closeAll()
                val first = when (went) {
                    0 -> "No save went in. The first one was refused."
                    1 -> "1 save went in. The next was refused, and the count stayed at $count."
                    else -> "$went saves went in. The next was refused, and the count stayed at $count."
                }
                return "$first " + if (marked(item.id)) "After a restart the same save went in." else "It's still refused after a restart."
            }
            went++
            h.closeAll()
        }
        return "No save was refused in $went tries, so there's no 09.png. Look at session 10, step 4."
    }

    /** Picture 11: your extension in use. False when it isn't on the screen yet. */
    private fun extension(c: Conditions): Boolean {
        val eleven = File(strip, "11.png")
        eleven.delete()
        h.fresh()
        val data = h.all()
        when (c.extLetter()) {
            "a" -> {
                val d = h.detail(data[0].id)
                if (!c.menuShows(d, "action_delete")) return false
                ShadowDialog.reset()
                c.menuClick(d, "action_delete")
                h.picture(d, eleven, ShadowDialog.getLatestDialog() ?: return false)
            }
            "b" -> {
                val home = h.home()
                if (!h.shown(home, "search_box")) return false
                h.type(home, "search_box", data[2].name.take(3))
                h.settle(600)
                h.picture(home, eleven)
            }
            "c" -> {
                repeat(2) { h.detail(data[0].id); h.closeAll() }
                val d = h.detail(data[0].id)
                if (!h.shown(d, "visits_line")) return false
                h.picture(d, eleven)
            }
            else -> return false
        }
        h.closeAll()
        return true
    }
}
