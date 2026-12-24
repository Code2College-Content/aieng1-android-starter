package c2c.app

import rules.*
import android.content.Context

/** Reads your theme folder, which is inside the app as its assets. Starter plumbing. */
object ThemeLoader {
    private fun read(context: Context, name: String): String =
        context.assets.open(name).bufferedReader().use { it.readText() }

    fun theme(context: Context): Theme = parseTheme(read(context, "theme.json"), read(context, "items.json"))

    fun mine(context: Context): Mine = parseMine(read(context, "mine.json"))
}

/** Your option's words, like "card" and "review pile", for any screen that needs them. */
object Words {
    lateinit var theme: Theme
    val one: String get() = theme.one
    val many: String get() = theme.many
    val savedList: String get() = theme.savedList
    val numberLabel: String get() = theme.numberLabel
    /** The label after a number: "time missed" after 1, "times missed" after any other number. */
    fun numberLabel(n: Int): String = if (n == 1) theme.numberLabelOne else theme.numberLabel
    val categories: List<String> get() = theme.categories
}
