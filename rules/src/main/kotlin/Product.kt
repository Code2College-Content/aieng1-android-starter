package rules

data class Product(val name: String, val tagline: String, val items: List<Item>)

// S02: read me, then prove in Tryout what I give for one input
fun buildProduct(theme: Theme, mine: Mine): Product {
    val name = if (mine.productName.isBlank()) theme.name else mine.productName
    val tagline = if (mine.tagline.isBlank()) theme.tagline else mine.tagline
    var nextId = (theme.items.maxOfOrNull { it.id } ?: 0) + 1
    val yours = mutableListOf<Item>()
    for (record in mine.records) {
        if (record.name.isBlank()) continue
        yours.add(record.copy(id = nextId, mine = true))
        nextId += 1
    }
    return Product(name, tagline, theme.items + yours)
}
