package c2c.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/** The questions the app may ask the visits table. Used by extension C. */
@Dao
interface VisitDao {
    @Insert
    suspend fun insert(row: VisitRow)

    // S13 step 4, extension C: this gives 0 every time. Write one that counts the rows with this itemId.
    @Query("SELECT 0 * :itemId")
    suspend fun countVisits(itemId: Int): Int
}
