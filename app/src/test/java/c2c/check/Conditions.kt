package c2c.check

import android.app.Activity
import android.content.DialogInterface
import android.view.View
import android.widget.Spinner
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.room.withTransaction
import c2c.app.App
import c2c.app.DevSwitches
import c2c.app.RoomStore
import c2c.app.Words
import c2c.app.data.AppDatabase
import c2c.app.data.ItemDao
import c2c.app.data.ItemRow
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import rules.Accepted
import rules.Item
import rules.Refused
import rules.buildProduct
import rules.checkEntry
import rules.countLabel
import rules.savedLine
import java.io.File
import kotlin.coroutines.intrinsics.suspendCoroutineUninterceptedOrReturn

/** Every condition of every session. Each one passes, or throws a Miss with one plain sentence. */
class Conditions(val h: Harness, val f: Files, val tags: Set<String>) {
    private val app: App get() = h.app
    private val many get() = Words.many
    /** "1 row" or "28 rows": the check never prints "1 rows". */
    private fun rows(n: Int): String = if (n == 1) "1 row" else "$n rows"
    /** A screen or a row that crashed: what happened, which step to look at, then where in the student's own files. */
    private fun died(who: String, e: Throwable, look: String): Nothing =
        miss("$who: ${what(e)}.${if (look.isEmpty()) "" else " $look"}${where(e)}")

    // ---- session 1 ----

    fun name() {
        val mine = c2c.app.ThemeLoader.mine(app)
        if (mine.productName.isBlank() || mine.productName.trim() == "My App") {
            miss("Your app's name in theme/mine.json is still empty. Look at session 1, step 1.")
        }
    }

    fun change() {
        val one = countLabel(1, "item", "items")
        val zero = countLabel(0, "item", "items")
        val two = countLabel(2, "item", "items")
        if (one != "1 item") miss("countLabel gives \"$one\" for 1. It should give \"1 item\". Look at session 1, step 3.")
        if (zero != "No items yet") miss("countLabel gives \"$zero\" for 0. It gave \"No items yet\" before. Look at session 1, step 3.")
        if (two != "2 items") miss("countLabel gives \"$two\" for 2. It gave \"2 items\" before. Look at session 1, step 3.")
    }

    // ---- session 2 ----

    fun ac1() {
        h.fresh()
        startHome()
        h.closeAll()
    }

    fun option() {
        val letter = Words.theme.letter
        if (letter !in listOf("a", "b", "c")) miss("No option is picked yet. Run ./gradlew option -Ppick=a with a, b or c. Look at session 2, step 1.")
    }

    fun mine3() {
        val mine = c2c.app.ThemeLoader.mine(app)
        val named = mine.records.count { it.name.isNotBlank() }
        if (named < 3) miss("theme/mine.json has $named records with a name. It needs 3. Look at session 2, step 2.")
        for ((i, record) in mine.records.withIndex()) {
            if (record.name.isBlank() || record.category in Words.categories) continue
            val now = if (record.category.isBlank()) "Record ${i + 1} has no category." else "Record ${i + 1}'s category is ${record.category}."
            miss("$now Use one of ${Words.categories.joinToString(", ")}. Look at session 2, step 2.")
        }
        val product = buildProduct(Words.theme, mine)
        val want = Words.theme.items.size + named
        if (product.items.size != want) miss("Home's data holds ${product.items.size} $many. It should hold $want. Look at session 2, step 2.")
    }

    // ---- session 3 ----

    private fun boundRow(item: Item): View {
        val inflater = android.view.LayoutInflater.from(app)
        val binding = c2c.app.databinding.RowItemBinding.inflate(inflater)
        c2c.app.bindRow(binding, item)
        return binding.root
    }

    private fun twoRecords(): List<Item> {
        val items = buildProduct(Words.theme, c2c.app.ThemeLoader.mine(app)).items
        return listOf(items.first(), items.last())
    }

    /** The row at the width it has on Home. A view that has text and no width is there, and nobody can see it. */
    private fun hasRoom(row: View, id: String, called: String, step: Int) {
        val wide = android.view.View.MeasureSpec.makeMeasureSpec(656, android.view.View.MeasureSpec.EXACTLY)
        row.measure(wide, android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED))
        row.layout(0, 0, row.measuredWidth, row.measuredHeight)
        val v = h.view(row, id) as? TextView ?: return
        if (v.text.isBlank() || v.width > 0) return
        // The one that takes the whole row is the one to change.
        val greedy = listOf("item_number", "item_category").firstOrNull { name ->
            val x = h.view(row, name)
            x != null && x !== v && x.parent === row && x.layoutParams.width == android.view.ViewGroup.LayoutParams.MATCH_PARENT
        } ?: id
        miss("The $called is in the row but has no room to show. Look at $greedy's layout_width. Look at session 3, step $step.")
    }

    fun rowName() {
        for (item in twoRecords()) {
            val row = boundRow(item)
            val got = h.text(row, "item_name")
            if (got != item.name) miss("The row shows \"$got\" as the name of ${item.name}. Look at session 3, step 2.")
            hasRoom(row, "item_name", "name", if (h.view(row, "item_number") == null) 2 else 3)
        }
    }

    fun rowCategory() {
        for (item in twoRecords()) {
            val row = boundRow(item)
            val v = h.view(row, "item_category") ?: miss("The row has no view with the id item_category yet. Look at session 3, step 2.")
            val got = (v as? TextView)?.text?.toString() ?: ""
            if (!got.contains(item.category)) miss("The row's category shows \"$got\". For ${item.name} it should show ${item.category}. Look at session 3, step 2.")
            hasRoom(row, "item_category", "category", if (h.view(row, "item_number") == null) 2 else 3)
        }
    }

    fun rowNumber() {
        for (item in twoRecords()) {
            val row = boundRow(item)
            val v = h.view(row, "item_number") ?: miss("The row has no view with the id item_number yet. Look at session 3, step 3.")
            val got = (v as? TextView)?.text?.toString() ?: ""
            val want = "${item.number} ${Words.numberLabel(item.number)}"
            if (!got.contains(want)) miss("The row's number shows \"$got\". For ${item.name} it should show \"$want\". Look at session 3, step 3.")
            hasRoom(row, "item_number", "number", 3)
        }
    }

    // ---- session 4 ----

    fun ac2() {
        h.fresh()
        val data = h.all()
        val home = startHome()
        val list = h.list(home) ?: miss("Home has no list. activity_home.xml needs the view with the id list.")
        val n = list.adapter?.itemCount ?: 0
        if (n != data.size) miss("Home shows ${rows(n)}. Your data has ${data.size} $many. Look at session 4, step 2.")
        for (p in listOf(0, n - 1)) {
            val row = try { h.row(list, p) } catch (e: Miss) { throw e } catch (e: Throwable) {
                died("Row ${p + 1} closed the app", e, "Look at session 4, step 3.")
            }
            val item = data[p]
            if (h.text(row, "item_name") != item.name) miss("Row ${p + 1} shows ${h.text(row, "item_name")}. It should show ${item.name}. Look at session 4, step 3.")
            if (!(h.text(row, "item_category") ?: "").contains(item.category)) miss("Row ${p + 1} doesn't show its category. Look at session 3, step 2.")
            if (!(h.text(row, "item_number") ?: "").contains("${item.number}")) miss("Row ${p + 1} doesn't show its number. Look at session 3, step 3.")
        }
    }

    private fun startHome(): Activity = try {
        h.home()
    } catch (e: Miss) {
        throw e
    } catch (e: Throwable) {
        died("Home didn't start", e, "")
    }

    private fun startDetail(id: Int): Activity = try {
        h.detail(id)
    } catch (e: Miss) {
        throw e
    } catch (e: Throwable) {
        died("Detail didn't start", e, "")
    }

    fun ac3() {
        h.fresh()
        val home = startHome()
        checkCountLine(home)
        runBlocking { app.store.add(Item(0, "Check record", "", Words.categories[0], 5, mine = true)) }
        h.closeAll()
        val again = startHome()
        val n = h.rowCount(again)
        val want = h.all().size
        if (n != want) miss("After one more record Home shows ${rows(n)}. It should show $want. Look at session 4, step 2.")
        checkCountLine(again)
    }

    private fun checkCountLine(home: Activity) {
        val line = h.text(home, "count_line") ?: ""
        val rows = h.rowCount(home)
        val n = if (line.startsWith("No ")) 0 else h.number(line)
        if (n != rows) miss("The count line reads \"$line\" and Home shows ${this.rows(rows)}. Look at session 4, step 2.")
    }

    // ---- session 5 ----

    fun fault() {
        val cats = Words.categories
        fun res(num: String) = checkEntry("Open gym", "", cats[0], num, cats)
        for (ok in listOf("0", "99")) if (res(ok) !is Accepted) miss("checkEntry refuses a number of $ok. The entry rule says 0 to 99 is fine. Look at session 5, step 2.")
        for (bad in listOf("-1", "100", "abc")) if (res(bad) !is Refused) miss("checkEntry accepts a number of $bad. The entry rule refuses it. Look at session 5, step 2.")
    }

    fun ac4() {
        h.fresh()
        val before = h.all().size
        val good = h.add()
        val a = good.get()
        fill(a, "Check entry", "", 0, "5")
        h.click(a, "save_button")
        val after = h.all()
        if (after.size != before + 1 || after.none { it.name == "Check entry" }) {
            val msg = h.text(a, "message") ?: ""
            miss("A good entry wasn't stored. Add says \"$msg\". Look at session 5, step 4.")
        }
        if (!a.isFinishing) miss("Add stored the entry but didn't close. Look at session 5, step 4.")
        val bad = h.add().get()
        fill(bad, "", "kept text", 0, "5")
        h.click(bad, "save_button")
        val msg = h.text(bad, "message") ?: ""
        if (msg.isBlank() || msg.contains("session 5")) miss("A blank name shows \"$msg\" on Add. It should say what to fix. Look at session 5, step 4.")
        if (h.all().size != before + 1) miss("A blank name was stored. Nothing should be added. Look at session 5, step 4.")
        if (h.text(bad, "blurb_box") != "kept text") miss("What was typed on Add was cleared after a refusal. It should stay. Look at session 5, step 4.")
        h.closeAll()
    }

    fun fill(a: Activity, name: String, blurb: String, category: Int, number: String) {
        h.type(a, "name_box", name)
        h.type(a, "blurb_box", blurb)
        (h.view(a, "category_box") as? Spinner)?.setSelection(category)
        h.type(a, "number_box", number)
    }

    // ---- session 6 ----

    fun extra() {
        h.fresh()
        val data = h.all()
        // A real tap on Home first, so an empty openDetail can't pass.
        val home = startHome()
        val tapped = if (h.rowCount(home) == data.size) 1 else 0
        val want = if (h.rowCount(home) == data.size) data[1] else data.last()
        val sent = h.tapRow(home, tapped)
        if (sent == null || !sent.hasExtra("item_id")) {
            val other = sent?.extras?.keySet()?.firstOrNull()
            miss("Tapping a row on Home sends no item_id${if (other != null) ". It sends $other" else ""}. Look at session 6, step 1.")
        }
        if (sent.component?.className != "c2c.app.DetailActivity") {
            miss("Tapping a row on Home opens ${sent.component?.shortClassName?.trimStart('.')}. It should open DetailActivity. Look at session 6, step 1.")
        }
        val got = sent.getIntExtra("item_id", -1)
        if (got == -1) miss("Tapping a row on Home sends item_id, but it isn't a number. Send id with no quotes around it. Look at session 6, step 1.")
        if (got != want.id) miss("Tapping ${want.name} on Home sends the id $got. It should send ${want.id}. Look at session 6, step 1.")
        h.closeAll()
        val first = data[1]
        val second = data[data.size - 2]
        val names = listOf(first, second).map { item ->
            val d = startDetail(item.id)
            if (d.isFinishing) miss("Home sends item_id ${item.id}, but Detail got no id and closed. Look at session 6, step 1.")
            h.text(d, "detail_name") ?: ""
        }
        if (names[0] != first.name || names[1] != second.name) {
            miss("Detail started with two different ids shows \"${names[0]}\" and \"${names[1]}\". Look at session 6, step 1.")
        }
        h.closeAll()
    }

    fun ac5() {
        h.fresh()
        val item = h.all()[2]
        val d = startDetail(item.id)
        h.click(d, "save_button")
        h.settle(600) { runBlocking { app.store.get(item.id)?.saved == true } }
        if (runBlocking { app.store.get(item.id)?.saved } != true) miss("Save on Detail didn't mark ${item.name} as saved in the store. Look at session 6, step 4.")
        if (h.text(d, "save_button") != "Saved") miss("After Save the button reads \"${h.text(d, "save_button")}\". It should read Saved. Look at session 6, step 4.")
        h.closeAll()
        val home = startHome()
        val want = savedLine(1, Words.savedList)
        if (h.text(home, "saved_line") != want) miss("Home's saved count reads \"${h.text(home, "saved_line")}\". It should read \"$want\". Look at session 6, step 4.")
        val list = h.list(home) ?: miss("Home has no list. activity_home.xml needs the view with the id list.")
        val names = h.rowNames(home)
        val p = names.indexOf(item.name)
        if (p < 0) miss("${item.name} isn't on Home after a save. Look at session 6, step 4.")
        val star = h.view(h.row(list, p), "item_saved")
        if (star == null || !star.isVisible) miss("${item.name}'s row on Home doesn't show the saved mark. Look at session 6, step 4.")
        h.closeAll()
    }

    // ---- session 7 ----

    private fun sectionSixIsEmpty(): Boolean {
        val s6 = f.specSection(6)
        return f.field(s6, "In one sentence").isBlank() && listOf("SF1", "SF2", "SF3").all { f.row(s6, it).getOrNull(1).isNullOrBlank() }
    }

    private val emptySix = "Section 6 of SPEC.md is still empty. Your spec gets there when you paste it. Look at session 7, step 4."

    fun specSentence() {
        if (sectionSixIsEmpty()) miss(emptySix)
        val s6 = f.specSection(6)
        if (f.field(s6, "Frame").isBlank() && f.field(s6, "Kind").isBlank()) miss("Section 6 of SPEC.md doesn't say which kind of feature it is, a rule or a status. Look at session 7, step 1.")
        val sentence = f.field(s6, "In one sentence")
        if (sentence.length < 40) miss("Section 6 of SPEC.md has no sentence of 40 characters or more yet. Look at session 7, step 1.")
    }

    fun specCriteria() {
        if (sectionSixIsEmpty()) miss(emptySix)
        val s6 = f.specSection(6)
        for (id in listOf("SF1", "SF2", "SF3")) {
            val cells = f.row(s6, id)
            if (cells.size < 3 || cells[1].length < 10 || cells[2].length < 5) miss("$id in SPEC.md section 6 needs a criterion and a check. Look at session 7, step 2.")
        }
    }

    fun specFlag(): String {
        val s6 = f.specSection(6)
        if (f.row(s6, "SF1").getOrNull(1).isNullOrBlank()) return "none"
        val sample = f.read("hints/sample-spec.md")
        return if (sample.isNotBlank() && criteria(s6) == criteria(sample)) "sample" else "own"
    }

    /** What makes a spec the sample: its three criteria. Its plan and its statuses don't count. */
    private fun criteria(section: String): List<String> =
        listOf("SF1", "SF2", "SF3").map { f.norm(f.row(section, it).getOrNull(1) ?: "").trimEnd('.') }

    // ---- session 8 ----

    private fun dao() = AppDatabase.get(app).items()

    /**
     * The ids a DAO question returns while the database hands back rows nobody sorted in reverse (SQLite's own
     * switch for finding a query that leans on an order it never asked for). A query that ends with ORDER BY
     * comes back the same as always. Null when the switch didn't take, so the caller judges the plain order.
     */
    private fun idsWhenUnsortedRowsFlip(ask: suspend (ItemDao) -> List<ItemRow>): List<Int>? = try {
        val db = AppDatabase.get(app)
        runBlocking {
            db.withTransaction {
                val sql = db.openHelper.writableDatabase
                sql.execSQL("PRAGMA reverse_unordered_selects = ON")
                try {
                    val plain = mutableListOf<Int>()
                    sql.query("SELECT id FROM items").use { c -> while (c.moveToNext()) plain.add(c.getInt(0)) }
                    val flipped = plain.size > 1 && plain == plain.sortedDescending()
                    if (flipped) ask(db.items()).map { it.id } else null
                } finally {
                    sql.execSQL("PRAGMA reverse_unordered_selects = OFF")
                }
            }
        }
    } catch (e: Throwable) {
        null
    }

    fun ac6() {
        h.fresh()
        if (!h.usesDatabase()) miss("Home doesn't read the database yet. App.kt still makes a MemoryStore. Look at session 8, step 1.")
        val seeded = h.all()
        val count = runBlocking { dao().count() }
        if (seeded.isEmpty() && count > 0) miss("getAll gives 0 rows and the database has $count. getAll has no query yet. Look at session 8, step 2.")
        val order = idsWhenUnsortedRowsFlip { it.getAll() } ?: seeded.map { it.id }
        if (order != order.sorted()) miss("getAll doesn't return its rows in id order. End its query with ORDER BY id. Look at session 8, step 2.")
        runBlocking { dao().insert(ItemRow(0, "Straight from the database", "", Words.categories[0], 3, false, "", false)) }
        val home = startHome()
        val names = h.rowNames(home)
        if (!names.contains("Straight from the database")) miss("A row added straight to the database isn't on Home. Home shows ${rows(names.size)}. Look at session 8, step 2.")
        h.closeAll()
    }

    fun ac7() {
        h.fresh()
        if (!h.usesDatabase()) miss("Your data doesn't live in the database yet, so it's gone after a restart. Look at session 8, step 1.")
        val item = h.all()[1]
        val d = h.detail(item.id)
        h.click(d, "save_button")
        h.closeAll()
        val a = h.add().get()
        fill(a, "Still here after a restart", "", 0, "7")
        h.click(a, "save_button")
        h.settle(600)
        h.restart()
        val after = h.all()
        if (after.none { it.name == "Still here after a restart" }) miss("A record added on Add is gone after the app closes and opens. Look at session 8, step 2.")
        if (after.firstOrNull { it.id == item.id }?.saved != true) miss("A save is gone after the app closes and opens. Look at session 8, step 2.")
    }

    fun ac8() {
        h.fresh()
        if (!h.usesDatabase()) miss("The saved list isn't picked by the database yet. Look at session 8, step 1.")
        runBlocking { app.store.savedCount() }
        val data = runBlocking { (1..4).mapNotNull { dao().get(it) } }.map { it.toItem() }
        // Session 13's extension sorts the saved list by name, so the two rows saved here are a pair that id order
        // and name order put the same way round. Then only a query with no ORDER BY, or another order, is refused.
        val pairs = listOf(0 to 3, 0 to 1, 0 to 2, 1 to 2, 1 to 3, 2 to 3).filter { it.second < data.size }
        val (one, two) = (pairs.firstOrNull { data[it.first].name < data[it.second].name } ?: (0 to 3))
            .let { data[it.first] to data[it.second] }
        runBlocking { dao().setSaved(one.id, true); dao().setSaved(two.id, true) }
        val picked = runBlocking { dao().getSaved() }.map { it.id }
        if (picked.isEmpty()) miss("getSaved gives 0 rows and two are saved. getSaved has no query yet. Look at session 8, step 2.")
        if (picked.sorted() != listOf(one.id, two.id)) miss("getSaved gives ${rows(picked.size)}. Two are saved. Look at session 8, step 2.")
        val order = idsWhenUnsortedRowsFlip { it.getSaved() } ?: picked
        if (order != listOf(one.id, two.id)) miss("getSaved doesn't return its rows in id order. End its query with ORDER BY id. Look at session 8, step 2.")
        val home = startHome()
        val sw = h.view(home, "saved_switch") ?: miss("Home has no Saved switch.")
        (sw as android.widget.CompoundButton).isChecked = true
        h.settle(800)
        val n = h.rowCount(home)
        if (n != 2) miss("With the Saved switch on Home shows ${rows(n)}. Two are saved. Look at session 8, step 2.")
        h.closeAll()
    }

    fun v1() { if ("v1" !in tags) miss("There's no v1 tag yet. Run ./gradlew mark -Pv=1. Look at session 8, step 4.") }

    // ---- sessions 10 and 11 ----

    fun plan() {
        val s6 = f.specSection(6)
        val start = Regex("(?m)^\\W*Plan\\b").find(s6)?.range?.first ?: miss("Section 6 of SPEC.md has no Plan yet. Look at session 10, step 1.")
        // One step is its numbered line and any lines that run on under it.
        val steps = mutableListOf<String>()
        var open = false
        for (line in s6.substring(start).lines().map { it.trim() }) {
            if (Regex("^\\d+[.)]").containsMatchIn(line)) { steps.add(line); open = true }
            else if (line.isEmpty() || line.startsWith("Out of scope")) open = false
            else if (open) steps[steps.size - 1] = steps.last() + " " + line
        }
        for (id in listOf("SF1", "SF2", "SF3")) {
            val mine = steps.filter { it.contains(id) }
            if (mine.isEmpty()) miss("The plan in section 6 has no step for $id. Look at session 10, step 1.")
            if (mine.none { Regex("(?i)\\w\\.(kt|xml)\\b|no new code").containsMatchIn(it) }) {
                miss("The plan's line for $id names no file yet. Look at session 10, step 1.")
            }
        }
    }

    class Own(val name: String, val isRule: Boolean)

    /** The functions in Mine.kt that aren't the two solved examples. */
    fun ownFunctions(): List<Own> {
        val file = File(f.root, "rules/src/main/kotlin/Mine.kt")
        if (!file.exists()) return emptyList()
        return Regex("\\bfun\\s+(?:[\\w.]+\\.)?(\\w+)\\s*\\([^)]*\\)\\s*(?::\\s*(\\w+))?").findAll(f.code(file))
            .map { m -> Own(m.groupValues[1], m.groupValues[2] == "RuleResult") }
            .filter { it.name !in listOf("checkLoan", "waterLabel") }.toList()
    }

    fun sf1() {
        val own = ownFunctions()
        if (own.isEmpty()) miss("Mine.kt has no function of your own yet. Look at session 10, step 3.")
        val app = f.sources("app/src/main", ".kt").joinToString("\n") { f.code(it) }
        if (own.none { Regex("\\b${it.name}\\s*\\(").containsMatchIn(app) }) {
            miss("Nothing in your app calls ${own.last().name} yet. Look at session 10, step 4.")
        }
        sf("SF1", 10, 4)
    }

    fun sf(id: String, session: Int, step: Int) {
        val cells = f.row(f.specSection(6), id)
        val status = cells.getOrNull(3) ?: ""
        if (!status.startsWith("Met", ignoreCase = true) || status.length < 12) miss("$id's status in SPEC.md doesn't say Met with what you saw yet. Look at session $session, step $step.")
    }

    fun rebuild() {
        h.fresh()
        val c = h.add()
        fill(c.get(), "", "", 0, "5")
        h.click(c.get(), "save_button")
        val before = h.text(c.get(), "message") ?: ""
        if (before.isBlank()) miss("Add shows no sentence for a blank name. Look at session 5, step 4.")
        c.recreate()
        h.settle(400)
        val after = h.text(c.get(), "message") ?: ""
        if (after != before) miss("After Add is rebuilt its sentence reads \"$after\". It read \"$before\". Look at session 11, step 1.")
        h.closeAll()
    }

    // ---- session 12 ----

    fun edges() {
        h.fresh()
        val ids = f.edgeIds()
        if (ids.size < 5) miss("theme/EDGES.md lists ${ids.size} edge records. Run ./gradlew option again for your option.")
        val data = h.all()
        val home = startHome()
        val names = h.rowNames(home)
        for (id in ids) {
            val item = data.firstOrNull { it.id == id } ?: miss("Edge record $id isn't in your data.")
            if (item.name !in names) miss("Home doesn't show the edge record ${item.name} whole. Look at session 12, step 2.")
            val d = try { h.detail(id) } catch (e: Miss) { throw e } catch (e: Throwable) {
                died("Detail crashed on the edge record ${item.name}", e, "Look at session 12, step 2.")
            }
            if (h.text(d, "detail_name") != item.name || h.text(d, "detail_blurb") != item.blurb) {
                miss("Detail doesn't show the edge record ${item.name} whole. Look at session 12, step 2.")
            }
            val result = checkEntry(item.name, item.blurb, item.category, item.number.toString(), Words.categories)
            if (result !is Accepted) miss("Add refuses the edge record ${item.name}, which the entry rule allows. Look at session 12, step 2.")
        }
        h.closeAll()
    }

    fun extLetter(): String {
        val name = f.field(f.specSection(7), "Name").lowercase()
        return when {
            name.contains("edit") || name.contains("delete") -> "a"
            name.contains("search") -> "b"
            name.contains("open count") || name.contains("opened") -> "c"
            else -> "none"
        }
    }

    fun extSpec() {
        val s7 = f.specSection(7)
        if (extLetter() == "none") miss("Section 7 of SPEC.md doesn't name one of the three extensions yet. Look at session 12, step 1.")
        if (f.field(s7, "Why this one").length < 10) miss("Section 7 of SPEC.md doesn't say why you picked it. Look at session 12, step 1.")
    }

    /** Session 12 only: a finding, what was tried and what was seen. */
    fun finding() {
        val s8 = f.specSection(8)
        val labels = listOf("The place I trust least", "Finding", "I tried", "I saw")
        if (labels.drop(1).any { f.longField(s8, it, labels).length < 12 }) {
            miss("Section 8 has no finding you tried yet. It needs a few words after Finding, I tried and I saw. Look at session 12, step 3.")
        }
    }

    // ---- session 13 ----

    fun glued() {
        val glue = Regex("(rawQuery\\s*\\()|(SimpleSQLiteQuery\\s*\\([^)]*(\\+|\\$))|(@Query\\s*\\(\\s*\"[^\"]*\\$)")
        for (file in f.sources("app/src/main", ".kt")) {
            val text = file.readText()
            if (glue.containsMatchIn(text) || (text.contains("LIKE '%\" +"))) {
                miss("${file.name} still builds a query by joining text. Look at session 13, step 3.")
            }
        }
        h.fresh()
        val target = h.all().firstOrNull { it.name.contains("'") } ?: miss("Your data has no record with an apostrophe. Run ./gradlew option again for your option.")
        val part = target.name.substring(0, target.name.indexOf("'") + 2)
        val found = callSuspend(dao(), "search", part) as? List<*>
            ?: miss("ItemDao has no search function yet. Look at session 13, step 3.")
        val names = found.map { (it as ItemRow).name }
        if (target.name !in names) miss("search(\"$part\") doesn't find ${target.name}. Look at session 13, step 3.")
    }

    fun counts() {
        h.fresh()
        val data = h.all()
        val fromDao = runBlocking { dao().countByCategory() }.associate { it.category to it.n }
        val want = data.groupBy { it.category }.mapValues { it.value.size }
        if (fromDao.isEmpty()) miss("countByCategory gives nothing yet. Look at session 13, step 1.")
        if (fromDao != want) miss("countByCategory gives other numbers than your data has. It gives $fromDao. Your data has $want. Look at session 13, step 1.")
        val home = startHome()
        val line = h.text(home, "category_line") ?: ""
        if (!h.shown(home, "category_line")) miss("Home's category line isn't showing. Look at session 13, step 1.")
        for ((cat, n) in want) if (!line.contains("$cat $n")) miss("Home's category line reads \"$line\". It should include $cat $n. Look at session 13, step 1.")
        h.closeAll()
    }

    // ---- session 14: the three extensions ----

    fun e1(letter: String) = when (letter) {
        "a" -> extADelete()
        "b" -> extBSearch()
        "c" -> extCVisits()
        else -> miss("Section 7 of SPEC.md doesn't name your extension. Look at session 12, step 1.")
    }

    fun e2(letter: String) = when (letter) {
        "a" -> extAEdit()
        "b" -> extBTogether()
        "c" -> extCMostOpened()
        else -> miss("No extension is named in SPEC.md section 7.")
    }

    /** A note on E1: at least 40 characters that say what's missing. */
    fun e1Note(): Boolean = f.field(f.specSection(7), "E1 status").let { it.length >= 40 && !it.startsWith("Met", ignoreCase = true) }

    /** True when Detail's menu has the item and it isn't hidden. */
    fun menuShows(a: Activity, idName: String): Boolean {
        val id = h.idOf(idName)
        val menu = androidx.appcompat.widget.PopupMenu(a, a.window.decorView).menu
        a.onCreateOptionsMenu(menu)
        return id != 0 && menu.findItem(id)?.isVisible == true
    }

    fun menuClick(a: Activity, idName: String) {
        val id = h.idOf(idName)
        if (id == 0) miss("Detail's menu has no item with the id $idName yet.")
        shadowOf(a).clickMenuItem(id)
        h.settle(600)
    }

    private fun gone(id: Int): Boolean = runBlocking { app.store.get(id) } == null

    private fun extADelete() {
        h.fresh()
        val data = h.all()
        val item = data[4]
        val d = startDetail(item.id)
        if (!menuShows(d, "action_delete")) miss("Detail's menu doesn't show Delete yet. Take the // off the two lines marked A in DetailActivity.kt. Look at session 14, step 2.")
        ShadowDialog.reset()
        menuClick(d, "action_delete")
        val dialog = ShadowDialog.getLatestDialog() ?: miss("Delete didn't ask \"Delete this ${Words.one}?\" first. Take the // off the line marked A, 2 of 2. Look at session 14, step 2.")
        val yes = when (dialog) {
            is androidx.appcompat.app.AlertDialog -> dialog.getButton(DialogInterface.BUTTON_POSITIVE)
            is android.app.AlertDialog -> dialog.getButton(DialogInterface.BUTTON_POSITIVE)
            else -> null
        } ?: miss("Delete's question has no Yes button.")
        yes.performClick()
        h.settle(800) { gone(item.id) }
        if (!gone(item.id)) {
            // Is it the query, or does nobody ask it?
            runBlocking { app.store.delete(item.id) }
            if (!gone(item.id)) miss("The delete query in ItemDao.kt doesn't remove the row yet. Look at session 13, step 4.")
            miss("Yes didn't remove ${item.name} from the database. Nothing in deleteThis asks the store to. Look at session 14, step 3.")
        }
        h.settle(300) { d.isFinishing }
        if (!d.isFinishing) miss("Yes removed ${item.name}, but Detail stayed open. Look at session 14, step 3.")
        h.closeAll()
        val home = startHome()
        val left = h.rowCount(home)
        if (left != data.size - 1) miss("After one delete Home shows ${rows(left)}. It should show ${data.size - 1}. Does your query say which row? Look at session 13, step 4.")
        h.closeAll()
    }

    private fun extAEdit() {
        h.fresh()
        val data = h.all()
        val item = data[5]
        val d = h.detail(item.id)
        menuClick(d, "action_edit")
        val next = shadowOf(d).nextStartedActivity ?: miss("Edit didn't open the Add form.")
        val a = h.add(next).get()
        if (h.text(a, "name_box") != item.name) miss("The Add form doesn't open filled with ${item.name}'s values.")
        h.type(a, "name_box", item.name.take(30) + " edited")
        h.click(a, "save_button")
        h.settle(600)
        val after = h.all()
        if (after.size != data.size) miss("Saving an edit added a second ${Words.one}. It should change the one you opened.")
        if (after.firstOrNull { it.id == item.id }?.name != item.name.take(30) + " edited") miss("Saving an edit didn't change ${item.name}.")
        h.closeAll()
    }

    private fun typeSearch(home: Activity, text: String) {
        val box = h.view(home, "search_box") as? TextView ?: miss("Home has no search box with the id search_box.")
        box.text = text
        h.settle(800)
    }

    private fun extBSearch() {
        h.fresh()
        val data = h.all()
        val part = data[2].name.take(4).lowercase()
        val want = data.count { it.name.lowercase().contains(part) }
        val home = startHome()
        if (!h.shown(home, "search_box")) miss("Home's search box isn't showing yet. Take the // off the two lines marked B in HomeActivity.kt. Look at session 14, step 2.")
        typeSearch(home, part.uppercase())
        val n = h.rowCount(home)
        if (n != want) miss("Searching for \"${part.uppercase()}\" shows ${rows(n)}. ${if (want == 1) "1 name contains" else "$want names contain"} it. Look at session 14, step 3.")
        val line = h.text(home, "count_line") ?: ""
        if (!line.contains("$want of ${data.size}")) miss("While searching the count line reads \"$line\". It should read \"$want of ${data.size}\". Look at session 14, step 3.")
        h.closeAll()
    }

    private fun extBTogether() {
        h.fresh()
        val data = h.all()
        runBlocking { app.store.setSaved(data[0].id, true) }
        val home = startHome()
        (h.view(home, "saved_switch") as android.widget.CompoundButton).isChecked = true
        h.settle(600)
        typeSearch(home, data[0].name.take(4))
        if (h.rowCount(home) != 1) miss("Search with the Saved switch on shows ${rows(h.rowCount(home))}. It should show 1.")
        typeSearch(home, "zzqq")
        val words = (home.window.decorView.let { collectText(it) })
        if (words.none { it.contains("No matches") }) miss("When nothing matches Home doesn't say No matches.")
        h.click(home, "clear_search")
        h.settle(600)
        if (h.rowCount(home) != 1) miss("Clear didn't bring the rows back.")
        h.closeAll()
    }

    private fun collectText(v: View): List<String> {
        val out = mutableListOf<String>()
        if (v is TextView && v.isShown) out.add(v.text.toString())
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) out.addAll(collectText(v.getChildAt(i)))
        return out
    }

    private fun extCVisits() {
        h.fresh()
        val item = h.all()[6]
        repeat(2) { startDetail(item.id); h.closeAll() }
        h.restart()
        val d = startDetail(item.id)
        if (!h.shown(d, "visits_line")) miss("Detail's Opened line isn't showing yet. Take the // off the two lines marked C in DetailActivity.kt. Look at session 14, step 2.")
        val line = h.text(d, "visits_line") ?: ""
        if (h.number(line) != 3) {
            val kept = AppDatabase.get(app).openHelper.writableDatabase.query("SELECT COUNT(*) FROM visits WHERE itemId = ${item.id}")
                .use { c -> c.moveToFirst(); c.getInt(0) }
            val counted = runBlocking { app.store.countVisits(item.id) }
            if (kept > 0 && counted != kept) miss("countVisits gives $counted and the visits table has $kept for this ${Words.one}. Look at session 13, step 4.")
            miss("After three opens Detail reads \"$line\". It should say Opened 3 times. Look at session 14, step 3.")
        }
        h.closeAll()
    }

    private fun extCMostOpened() {
        h.fresh()
        val data = h.all()
        repeat(3) { h.detail(data[8].id); h.closeAll() }
        h.detail(data[9].id); h.closeAll()
        val home = startHome()
        val line = h.text(home, "most_opened") ?: miss("Home has no view with the id most_opened yet.")
        if (!line.contains(data[8].name)) miss("Home's Most opened line reads \"$line\". It should name ${data[8].name} first.")
        h.closeAll()
    }

    // ---- session 15: the unhappy paths ----

    fun empty() {
        h.fresh()
        val home = startHome()
        (h.view(home, "saved_switch") as android.widget.CompoundButton).isChecked = true
        h.settle(600)
        val msg = h.text(home, "empty_message") ?: ""
        if (!h.shown(home, "empty_message")) miss("With Saved on and nothing saved Home shows no sentence. Look at session 15, step 1.")
        if (msg.startsWith("S15")) miss("Home still shows the starter's words for an empty saved list. Write yours in empty_saved in strings.xml. Look at session 15, step 1.")
        h.closeAll()
        val full = startHome()
        if (h.shown(full, "empty_message")) miss("The sentence for an empty list shows over a full one. It should show only when items is empty. Look at session 15, step 1.")
        h.closeAll()
        if (h.usesDatabase()) {
            val db = AppDatabase.get(app)
            Thread { db.clearAllTables() }.apply { start(); join() }
            val bare = startHome()
            if (!h.shown(bare, "empty_message")) miss("With no ${Words.many} at all Home shows no sentence. Look at session 15, step 1.")
            if (h.text(bare, "empty_message") == msg) miss("With no ${Words.many} at all Home shows your sentence for an empty saved list. The lines above S15 step 1 pick the right one. Look at session 15, step 1.")
            h.closeAll()
        }
    }

    fun wrong() {
        val cats = Words.categories
        val cases = listOf("" to "5", "x".repeat(41) to "5", "Fine name" to "ten", "Fine name" to "-1", "Fine name" to "100")
        for ((name, num) in cases) {
            if (checkEntry(name, "", cats[0], num, cats) !is Refused) miss("checkEntry accepts the name \"${name.take(12)}\" with the number \"$num\". It should refuse it. Look at session 5, step 2.")
        }
        h.fresh()
        val before = h.all().size
        val a = h.add().get()
        fill(a, "", "", 0, "5")
        h.click(a, "save_button")
        if (h.all().size != before) miss("A blank name on Add was stored. Look at session 5, step 4.")
        h.closeAll()
    }

    fun failed() {
        h.fresh()
        DevSwitches.breakNextRead = true
        val home = try { h.home() } catch (e: Miss) { throw e } catch (e: Throwable) {
            died("Home closes when a read fails", e, "Look at session 15, step 2.")
        }
        val msg = h.text(home, "load_error") ?: ""
        if (!h.shown(home, "load_error")) miss("When a read fails Home shows no couldn't load sentence. Look at session 15, step 2.")
        if (msg.startsWith("S15")) miss("Home still shows the starter's words for a failed read. Write yours in load_error in strings.xml. Look at session 15, step 2.")
        if (!h.shown(home, "try_again")) miss("When a read fails Home shows no Try again button. Look at session 15, step 2.")
        h.click(home, "try_again")
        if (h.rowCount(home) <= 0) miss("Try again didn't bring the rows back. Look at session 15, step 2.")
        if (h.shown(home, "load_error")) miss("After Try again the couldn't load sentence is still showing. Look at session 15, step 2.")
        h.closeAll()
    }

    fun v2() { if ("v2" !in tags) miss("There's no v2 tag yet. Run ./gradlew mark -Pv=2. Look at session 15, step 3.") }

    // ---- session 16 ----

    fun showcaseBlock() {
        val readme = f.read("README.md")
        val start = readme.indexOf("## Showcase")
        if (start < 0) miss("README.md has no Showcase block. Look at session 16, step 3.")
        val block = readme.substring(start).lines().drop(1).takeWhile { !it.startsWith("## ") }.joinToString("\n")
        if (!Regex("\\*\\*[^*<]{3,}\\*\\*").containsMatchIn(block) || block.contains("<title>")) {
            miss("README.md's Showcase block is still empty. Press Copy for README and paste the block. Look at session 16, step 3.")
        }
        if (!Regex("Ship List: \\d of 8").containsMatchIn(block)) {
            miss("README.md's Showcase block has no Ship List count yet. Pick the Ship List lines you met on your card, press Copy for README and paste the block again. Look at session 16, step 3.")
        }
        if (Regex("<[a-zA-Z0-9 ]+>").containsMatchIn(block)) {
            miss("README.md's Showcase block still has a blank in angle brackets. Fill in every field on your card, press Copy for README and paste the block again. Look at session 16, step 3.")
        }
    }

    fun screenshot() {
        val shot = File(f.root, "showcase/screenshot.png")
        if (!shot.exists() || shot.length() < 1000) miss("showcase/screenshot.png isn't there yet. Run the same command again, or ./gradlew snap -Pshowcase=home. Look at session 16, step 3.")
    }

    fun strip() {
        val dir = File(f.root, "snapshots/demo")
        val n = (1..8).count { File(dir, "%02d.png".format(it)).exists() }
        if (n < 8) miss("snapshots/demo holds $n of the 8 demo pictures. Run ./gradlew demo. Look at session 16, step 3.")
    }

    // ---- helpers ----

    fun callSuspend(target: Any, name: String, vararg args: Any?): Any? {
        val m = target.javaClass.methods.firstOrNull { it.name == name && it.parameterTypes.size == args.size + 1 } ?: return null
        return runBlocking {
            suspendCoroutineUninterceptedOrReturn<Any?> { cont -> m.invoke(target, *args, cont) }
        }
    }
}
