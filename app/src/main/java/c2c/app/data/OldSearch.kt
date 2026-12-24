package c2c.app.data

import androidx.sqlite.db.SimpleSQLiteQuery

// S13 step 3: the function in this file uses an unsafe pattern.
// An old way to find records by part of their name. Nothing calls it yet.
object OldSearch {
    fun query(text: String): SimpleSQLiteQuery =
        SimpleSQLiteQuery("SELECT * FROM items WHERE name LIKE '%" + text + "%' ORDER BY id")
}
