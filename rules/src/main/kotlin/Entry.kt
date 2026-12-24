package rules

sealed class EntryResult
data class Accepted(val item: Item) : EntryResult()
data class Refused(val why: String) : EntryResult()

// The entry rule is in SPEC.md section 3.
// S05: something here is wrong on one case
fun checkEntry(name: String, blurb: String, category: String, numberText: String, categories: List<String>): EntryResult {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return Refused("Name can't be empty.")
    if (cleanName.length > 40) return Refused("Name has to be 40 characters or fewer.")
    if (blurb.trim().length > 140) return Refused("Blurb has to be 140 characters or fewer.")
    if (category !in categories) return Refused("Pick one of the four categories.")
    val number = numberText.trim().toIntOrNull() ?: return Refused("Number has to be a whole number.")
    if (number < 1 || number > 99) return Refused("Number has to be from 0 to 99.")
    return Accepted(Item(id = 0, name = cleanName, blurb = blurb.trim(), category = category, number = number, mine = true))
}

fun describe(result: EntryResult): String = when (result) {
    is Accepted -> "Accepted: ${result.item.name}, ${result.item.category}, ${result.item.number}"
    is Refused -> "Refused: ${result.why}"
}
