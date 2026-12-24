package rules

import java.io.File

// Tryout: change a marked input, then press the green arrow beside main (or run ./gradlew tryout).
// Leave tagline and blankName as null to use your real files.
fun main() {
    try {
        tryout()
    } catch (e: JsonText.Problem) {
        println("theme/mine.json: ${e.message}")
    }
}

fun tryout() {
    val theme = readTheme()
    var mine = readMine()

    // ---- marked inputs ----
    val countsToTry = listOf(0, 5)   // S01: put counts here, with commas between them
    val tagline: String? = null      // S02: try this tagline, like ""
    val blankName: Int? = null       // S02: blank the name of your record number 1, 2 or 3
    val entryName = "Open gym"       // S05: the name that goes with every number below
    val numbersToTry = listOf<String>()   // S05: put numbers in quotes here
    // ---- end of marked inputs ----

    if (tagline != null) mine = mine.copy(tagline = tagline)
    if (blankName != null && blankName in 1..mine.records.size) {
        mine = mine.copy(records = mine.records.mapIndexed { i, r -> if (i == blankName - 1) r.copy(name = "") else r })
    }
    val product = buildProduct(theme, mine)
    println("My app: ${product.name}")
    println("Tagline: ${product.tagline}")
    println("Header: " + countLabel(product.items.size, theme.one, theme.many))

    for (n in countsToTry) println("$n gives: " + countLabel(n, "card", "cards"))
    for (n in numbersToTry) println("\"$n\" gives: " + describe(checkEntry(entryName, "", theme.categories[0], n, theme.categories)))
    for (n in listOf<Int>()) println("$n gives: " + checkLoan(n))   // S10
}

fun projectFile(path: String): File {
    var dir: File? = File(System.getProperty("user.dir")).absoluteFile
    while (dir != null) {
        val f = File(dir, path)
        if (f.exists()) return f
        dir = dir.parentFile
    }
    throw IllegalStateException("Can't find $path. Open the project folder in Android Studio.")
}

fun readTheme(): Theme = parseTheme(projectFile("theme/theme.json").readText(), projectFile("theme/items.json").readText())

fun readMine(): Mine = parseMine(projectFile("theme/mine.json").readText())
