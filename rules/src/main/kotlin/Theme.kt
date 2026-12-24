package rules

// Your option's words and data, read from the files in theme/. Starter plumbing: you read it, you don't change it.

data class Theme(
    val letter: String,
    val name: String,
    val tagline: String,
    val one: String,
    val many: String,
    val savedList: String,
    val numberLabel: String,
    val categories: List<String>,
    val accent: String,
    val surface: String,
    val items: List<Item>,
    val mySavedList: String = "my $savedList",
    val yourSavedList: String = "your $savedList",
    val numberLabelOne: String = numberLabel,
)

data class Mine(
    val productName: String,
    val tagline: String,
    val records: List<Item>,
)

fun parseTheme(themeJson: String, itemsJson: String): Theme {
    val t = JsonText.parseObject(themeJson)
    val list = JsonText.parseObject(itemsJson)["items"] as List<*>
    return Theme(
        letter = t["letter"] as String,
        name = t["name"] as String,
        tagline = t["tagline"] as String,
        one = t["one"] as String,
        many = t["many"] as String,
        savedList = t["saved_list"] as String,
        numberLabel = t["number_label"] as String,
        categories = (t["categories"] as List<*>).map { it as String },
        accent = t["accent"] as String,
        surface = t["surface"] as String,
        items = list.map { recordFrom(it as Map<*, *>) },
        mySavedList = (t["my_saved_list"] as? String) ?: "my ${t["saved_list"]}",
        yourSavedList = (t["your_saved_list"] as? String) ?: "your ${t["saved_list"]}",
        numberLabelOne = (t["number_label_one"] as? String) ?: (t["number_label"] as String),
    )
}

fun parseMine(mineJson: String): Mine {
    val m = JsonText.parseObject(mineJson)
    val records = (m["records"] as? List<*>).orEmpty().map { recordFrom(it as Map<*, *>) }
    return Mine(
        productName = (m["product_name"] as? String).orEmpty(),
        tagline = (m["tagline"] as? String).orEmpty(),
        records = records,
    )
}

private fun recordFrom(r: Map<*, *>): Item = Item(
    id = (r["id"] as? Number)?.toInt() ?: 0,
    name = (r["name"] as? String).orEmpty(),
    blurb = (r["blurb"] as? String).orEmpty(),
    category = (r["category"] as? String).orEmpty(),
    number = (r["number"] as? Number)?.toInt() ?: 0,
)

/** A small JSON reader, so the rules need no JSON library and run with no Android. */
object JsonText {
    fun parseObject(text: String): Map<String, Any?> {
        val r = Reader(text)
        @Suppress("UNCHECKED_CAST")
        val v = r.value() as? Map<String, Any?> ?: throw IllegalArgumentException("The file has to start with {")
        return v
    }

    class Problem(message: String) : IllegalArgumentException(message)

    private class Reader(val s: String) {
        var i = 0
        fun line(): Int = s.substring(0, minOf(i, s.length)).count { it == '\n' } + 1
        fun fail(what: String): Nothing = throw Problem("JSON problem on line ${line()}: $what")
        fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun peek(): Char { ws(); if (i >= s.length) fail("the file ends too soon"); return s[i] }
        fun value(): Any? = when (peek()) {
            '{' -> obj()
            '[' -> arr()
            '"' -> str()
            't' -> word("true", true)
            'f' -> word("false", false)
            'n' -> word("null", null)
            else -> num()
        }
        fun word(w: String, v: Any?): Any? {
            if (!s.startsWith(w, i)) fail("text needs quotes around it")
            i += w.length
            return v
        }
        fun obj(): Map<String, Any?> {
            val m = LinkedHashMap<String, Any?>()
            i++
            if (peek() == '}') { i++; return m }
            while (true) {
                if (peek() != '"') fail("a name needs quotes around it")
                val k = str()
                if (peek() != ':') fail("a colon is missing after \"$k\"")
                i++
                m[k] = value()
                when (peek()) {
                    ',' -> i++
                    '}' -> { i++; return m }
                    else -> fail("a comma is missing")
                }
            }
        }
        fun arr(): List<Any?> {
            val l = ArrayList<Any?>()
            i++
            if (peek() == ']') { i++; return l }
            while (true) {
                l.add(value())
                when (peek()) {
                    ',' -> i++
                    ']' -> { i++; return l }
                    else -> fail("a comma is missing between records")
                }
            }
        }
        fun str(): String {
            val b = StringBuilder()
            i++
            while (true) {
                if (i >= s.length) fail("a quote is missing")
                val c = s[i]
                if (c == '"') break
                if (c == '\n') fail("a quote is missing")
                if (c == '\\') {
                    i++
                    when (s[i]) {
                        'n' -> b.append('\n')
                        't' -> b.append('\t')
                        'u' -> { b.append(s.substring(i + 1, i + 5).toInt(16).toChar()); i += 4 }
                        else -> b.append(s[i])
                    }
                } else {
                    b.append(c)
                }
                i++
            }
            i++
            return b.toString()
        }
        fun num(): Any {
            val st = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            val t = s.substring(st, i)
            return t.toIntOrNull() ?: t.toDoubleOrNull() ?: fail("text needs quotes around it")
        }
    }
}
