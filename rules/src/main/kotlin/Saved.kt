package rules

// The saved list's rules.
fun savedOnly(items: List<Item>): List<Item> = items.filter { it.saved }

fun savedLine(count: Int, savedList: String): String {
    val words = savedList.replaceFirstChar { it.uppercase() }
    return "$words: $count"
}
