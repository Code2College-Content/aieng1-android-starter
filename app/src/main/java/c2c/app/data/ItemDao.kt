package c2c.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/** The questions the app may ask the items table, written in SQL. */
@Dao
interface ItemDao {
    // S08 step 2: change the words inside the quotes, so this gives every row, in id order.
    @Query("SELECT * FROM items WHERE 0")
    suspend fun getAll(): List<ItemRow>

    // S08 step 2: change the words inside the quotes, so this gives only the rows where saved is 1, in id order.
    @Query("SELECT * FROM items WHERE 0")
    suspend fun getSaved(): List<ItemRow>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun get(id: Int): ItemRow?

    @Insert
    suspend fun insert(row: ItemRow): Long

    @Insert
    suspend fun insertAll(rows: List<ItemRow>)

    @Query("UPDATE items SET saved = :saved WHERE id = :id")
    suspend fun setSaved(id: Int, saved: Boolean)

    @Query("SELECT COUNT(*) FROM items")
    suspend fun count(): Int

    // Changes one record's four fields. Used by extension A's Edit.
    @Query("UPDATE items SET name = :name, blurb = :blurb, category = :category, number = :number WHERE id = :id")
    suspend fun update(id: Int, name: String, blurb: String, category: String, number: Int)

    // S13 step 4, extension A: this query changes nothing yet. Write one that removes the row with this id.
    @Query("UPDATE items SET id = id WHERE :id < 0")
    suspend fun delete(id: Int)

    // Finds records by part of their name. LIKE finds part of a word, % means any letters, the two bars join text
    // inside the database, and :text is what was typed.
    @Query("SELECT * FROM items WHERE name LIKE '%' || :text || '%' ORDER BY id")
    suspend fun search(text: String): List<ItemRow>

    // S13 step 1: change the words inside the quotes, so this counts the rows in each category. Keep the name n.
    @Query("SELECT category, 0 AS n FROM items WHERE 0")
    suspend fun countByCategory(): List<CategoryCount>
}
