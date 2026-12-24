package c2c.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The visits table: one row each time a record's Detail screen opens. Used by extension C. */
@Entity(tableName = "visits")
data class VisitRow(
    @PrimaryKey(autoGenerate = true) val id: Int,
    val itemId: Int,
    val time: Long,
)
