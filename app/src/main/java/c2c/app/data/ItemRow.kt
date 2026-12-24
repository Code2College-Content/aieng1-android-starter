package c2c.app.data

import rules.*
import androidx.room.Entity
import androidx.room.PrimaryKey

/** The items table. One row is one record. */
@Entity(tableName = "items")
data class ItemRow(
    @PrimaryKey(autoGenerate = true) val id: Int,
    val name: String,
    val blurb: String,
    val category: String,
    val number: Int,
    val saved: Boolean,
    val note: String,
    val mine: Boolean,
) {
    fun toItem() = Item(id, name, blurb, category, number, saved, note, mine)

    companion object {
        fun from(i: Item) = ItemRow(i.id, i.name, i.blurb, i.category, i.number, i.saved, i.note, i.mine)
    }
}

/** One answer to "how many in each category". */
data class CategoryCount(val category: String, val n: Int)
