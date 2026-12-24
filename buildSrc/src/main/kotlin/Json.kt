/** A small JSON reader and writer for the theme files, so the build needs no JSON library. A broken file is refused. */
object Json {
    fun parseObject(text: String): Map<String, Any?> {
        val r = Reader(text)
        @Suppress("UNCHECKED_CAST")
        val v = r.value() as? Map<String, Any?> ?: throw IllegalArgumentException("not an object")
        r.ws()
        require(r.i >= text.length) { "text after the end" }
        return v
    }

    /** The same shape the theme files have: two spaces a level. */
    fun write(v: Any?, pad: String = ""): String = when (v) {
        is Map<*, *> -> if (v.isEmpty()) "{}" else v.entries.joinToString(",\n", "{\n", "\n$pad}") { (k, x) -> "$pad  ${quote(k.toString())}: ${write(x, "$pad  ")}" }
        is List<*> -> if (v.isEmpty()) "[]" else v.joinToString(",\n", "[\n", "\n$pad]") { "$pad  ${write(it, "$pad  ")}" }
        is String -> quote(v)
        else -> v.toString()
    }

    private fun quote(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\t", "\\t") + "\""

    private class Reader(val s: String) {
        var i = 0
        fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun next(): Char { ws(); require(i < s.length) { "the file ends too soon" }; return s[i] }
        fun take(c: Char) { require(next() == c) { "expected $c" }; i++ }
        fun word(w: String, v: Any?): Any? { require(s.startsWith(w, i)) { "text needs quotes" }; i += w.length; return v }
        fun value(): Any? = when (next()) {
            '{' -> obj()
            '[' -> arr()
            '"' -> str()
            't' -> word("true", true)
            'f' -> word("false", false)
            'n' -> word("null", null)
            else -> num()
        }
        fun obj(): Map<String, Any?> {
            val m = LinkedHashMap<String, Any?>()
            take('{')
            if (next() == '}') { i++; return m }
            while (true) {
                require(next() == '"') { "a name needs quotes" }
                val k = str(); take(':')
                m[k] = value()
                if (next() == ',') { i++; continue }
                take('}'); return m
            }
        }
        fun arr(): List<Any?> {
            val l = ArrayList<Any?>()
            take('[')
            if (next() == ']') { i++; return l }
            while (true) {
                l.add(value())
                if (next() == ',') { i++; continue }
                take(']'); return l
            }
        }
        fun str(): String {
            val b = StringBuilder(); i++
            while (true) {
                require(i < s.length && s[i] != '\n') { "a quote is missing" }
                if (s[i] == '"') break
                if (s[i] == '\\') {
                    i++
                    when (s[i]) {
                        'n' -> b.append('\n'); 't' -> b.append('\t')
                        'u' -> { b.append(s.substring(i + 1, i + 5).toInt(16).toChar()); i += 4 }
                        else -> b.append(s[i])
                    }
                } else b.append(s[i])
                i++
            }
            i++
            return b.toString()
        }
        fun num(): Any {
            val st = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            val t = s.substring(st, i)
            return t.toIntOrNull() ?: t.toDouble()
        }
    }
}
