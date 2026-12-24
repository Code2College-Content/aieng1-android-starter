package rules

// One record. Every option uses the same fields; only the words and the values change.
data class Item(
    val id: Int,
    val name: String,
    val blurb: String,
    val category: String,
    val number: Int,
    val saved: Boolean = false,
    val note: String = "",
    val mine: Boolean = false,
)
