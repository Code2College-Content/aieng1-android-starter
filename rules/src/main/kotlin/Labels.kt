package rules

// S01: read me before you change me
fun countLabel(count: Int, one: String, many: String): String {
    if (count == 0) {
        return "No $many yet"
    }
    return "$count $many"
}
