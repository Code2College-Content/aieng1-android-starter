package c2c.check

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import c2c.app.AddActivity
import c2c.app.App
import c2c.app.DetailActivity
import c2c.app.DevSwitches
import c2c.app.HomeActivity
import c2c.app.RoomStore
import c2c.app.data.AppDatabase
import kotlinx.coroutines.runBlocking
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import rules.Item
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicReference

/** A condition that didn't pass. The message is the one plain sentence the check prints. */
class Miss(message: String) : Exception(message)

fun miss(text: String): Nothing = throw Miss(text)

/** The error at the bottom of a crash: the last Caused by, or the error itself. */
fun cause(e: Throwable): Throwable {
    var t = e
    while (t.cause != null && t.cause !== t) t = t.cause!!
    return t
}

/** What happened, as line one of a crash says it: IOException: the message. */
fun what(e: Throwable): String = cause(e).let { t ->
    val m = t.message?.lines()?.first()?.trim()?.trimEnd('.') ?: ""
    if (m.isEmpty()) t.javaClass.simpleName else "${t.javaClass.simpleName}: $m"
}

/** Where it happened: up to three lines of the crash that name a file of the student's, with line numbers. */
fun where(e: Throwable): String = cause(e).stackTrace
    .filter { (it.className.startsWith("c2c.app.") || it.className.startsWith("rules.")) && it.lineNumber > 0 }
    .filter { !it.className.contains("_Impl") && !it.className.contains(".databinding.") }
    .take(3).joinToString("") { "\n    at ${it.className}.${it.methodName}(${it.fileName}:${it.lineNumber})" }

/** Drives the student's real screens on the laptop. The check uses it. Students never edit it. */
class Harness(val root: File) {
    val app: App get() = ApplicationProvider.getApplicationContext()
    private val controllers = mutableListOf<ActivityController<out Activity>>()

    /** A fresh start: no stored data, the theme read again, the store chosen by App.kt. */
    fun fresh() {
        closeAll()
        DevSwitches.breakNextRead = false
        AppDatabase.close()
        app.deleteDatabase("c2c.db")
        app.onCreate()
    }

    /** Closes the app's database and makes its store again, as closing and opening the app does. */
    fun restart() {
        closeAll()
        AppDatabase.close()
        app.onCreate()
    }

    fun closeAll() {
        for (c in controllers.reversed()) {
            try { c.pause().stop().destroy() } catch (_: Throwable) { }
        }
        controllers.clear()
        settle(50)
    }

    fun usesDatabase(): Boolean = app.store is RoomStore

    fun all(): List<Item> {
        val items = runBlocking { app.store.all() }
        if (items.isEmpty() && usesDatabase()) {
            val n = runBlocking { AppDatabase.get(app).items().count() }
            if (n > 0) miss("getAll gives 0 rows and the database has $n. getAll has no query yet. Look at session 8, step 2.")
        }
        return items
    }

    /** Lets the main thread and the database finish what they started. */
    fun settle(ms: Long = 400, done: () -> Boolean = { false }) {
        val end = System.currentTimeMillis() + ms
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            if (done()) return
            if (System.currentTimeMillis() > end) return
            Thread.sleep(15)
        }
    }

    private fun <T : Activity> started(c: ActivityController<T>): T {
        controllers.add(c)
        c.setup()
        settle(600)
        return c.get()
    }

    fun home(): HomeActivity = started(Robolectric.buildActivity(HomeActivity::class.java))

    /**
     * Runs block and gives back the first crash inside launch while it ran, or null. Such a crash never reaches a try
     * around the screen: on a phone it closes the app, here it goes to the thread's last handler, so it's caught there.
     */
    fun crashIn(block: () -> Unit): Throwable? {
        val crash = AtomicReference<Throwable?>(null)
        val catcher = Thread.UncaughtExceptionHandler { _, e -> crash.compareAndSet(null, e) }
        val thread = Thread.currentThread()
        val own = thread.uncaughtExceptionHandler.takeIf { it !== thread.threadGroup }
        val all = Thread.getDefaultUncaughtExceptionHandler()
        thread.uncaughtExceptionHandler = catcher
        Thread.setDefaultUncaughtExceptionHandler(catcher)
        try {
            block()
        } finally {
            thread.uncaughtExceptionHandler = own
            Thread.setDefaultUncaughtExceptionHandler(all)
        }
        return crash.get()
    }

    fun homeController(): ActivityController<HomeActivity> {
        val c = Robolectric.buildActivity(HomeActivity::class.java)
        started(c)
        return c
    }

    fun detail(id: Int): DetailActivity {
        return detail(Intent(app, DetailActivity::class.java).putExtra("item_id", id))
    }

    fun detail(intent: Intent): DetailActivity = started(Robolectric.buildActivity(DetailActivity::class.java, intent))

    /** Taps a row on Home. Gives back what Home asked Android to open, or null when it opened nothing. */
    fun tapRow(home: Activity, position: Int): Intent? {
        val list = list(home) ?: miss("Home has no list. activity_home.xml needs the view with the id list.")
        while (shadowOf(home).nextStartedActivity != null) { /* forget older ones */ }
        row(list, position).performClick()
        settle(100)
        return shadowOf(home).nextStartedActivity
    }

    fun detailController(id: Int): ActivityController<DetailActivity> {
        val intent = Intent(app, DetailActivity::class.java).putExtra("item_id", id)
        val c = Robolectric.buildActivity(DetailActivity::class.java, intent)
        started(c)
        return c
    }

    fun add(intent: Intent? = null): ActivityController<AddActivity> {
        val c = if (intent == null) Robolectric.buildActivity(AddActivity::class.java)
        else Robolectric.buildActivity(AddActivity::class.java, intent)
        started(c)
        return c
    }

    // ---- views by their id names, so the check builds before a student adds a view ----

    fun idOf(name: String): Int = app.resources.getIdentifier(name, "id", app.packageName)

    fun view(root: View, name: String): View? {
        val id = idOf(name)
        return if (id == 0) null else root.findViewById(id)
    }

    fun view(a: Activity, name: String): View? = view(a.window.decorView, name)

    fun text(a: Activity, name: String): String? = (view(a, name) as? TextView)?.text?.toString()

    fun text(v: View, name: String): String? = (view(v, name) as? TextView)?.text?.toString()

    fun shown(a: Activity, name: String): Boolean = view(a, name)?.let { it.isShown } ?: false

    fun click(a: Activity, name: String) {
        val v = view(a, name) ?: miss("The view $name isn't on ${a.javaClass.simpleName}.")
        v.performClick()
        settle(600)
    }

    fun type(a: Activity, name: String, value: String) {
        val v = view(a, name) as? TextView ?: miss("The box $name isn't on ${a.javaClass.simpleName}.")
        v.text = value
    }

    /** Home's list. */
    fun list(home: Activity): RecyclerView? = view(home, "list") as? RecyclerView

    /** Builds row n of a list the way the screen does, and gives back its view. */
    fun row(list: RecyclerView, position: Int): View {
        val adapter = list.adapter ?: miss("Home's list has no adapter yet.")
        val holder = adapter.createViewHolder(list, adapter.getItemViewType(position))
        @Suppress("UNCHECKED_CAST")
        (adapter as RecyclerView.Adapter<RecyclerView.ViewHolder>).bindViewHolder(holder, position)
        return holder.itemView
    }

    fun rowCount(home: Activity): Int = list(home)?.adapter?.itemCount ?: -1

    /** Every row's name, in order. */
    fun rowNames(home: Activity): List<String> {
        val l = list(home) ?: return emptyList()
        val n = l.adapter?.itemCount ?: 0
        return (0 until n).map { text(row(l, it), "item_name") ?: "" }
    }

    fun number(text: String?): Int? = text?.let { Regex("-?\\d+").find(it)?.value?.toIntOrNull() }

    // ---- pictures ----

    fun picture(a: Activity, file: File, over: Dialog? = null) {
        settle(100)
        val v = a.window.decorView
        val w = if (v.width > 0) v.width else 720
        val h = if (v.height > 0) v.height else 1280
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        v.draw(canvas)
        val box = over?.window?.decorView
        if (box != null) {
            // A question box floats over the screen, so it's drawn after it, in the middle.
            canvas.drawColor(Color.argb(140, 0, 0, 0))
            box.measure(View.MeasureSpec.makeMeasureSpec(w * 9 / 10, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST))
            box.layout(0, 0, box.measuredWidth, box.measuredHeight)
            canvas.translate((w - box.width) / 2f, (h - box.height) / 2f)
            box.draw(canvas)
        }
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
