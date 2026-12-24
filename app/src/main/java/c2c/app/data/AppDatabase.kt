package c2c.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ItemRow::class, VisitRow::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun items(): ItemDao
    abstract fun visits(): VisitDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "c2c.db")
                .build().also { instance = it }
        }

        /** Closes the database, as the app closing does. The next get() opens it again. */
        fun close() = synchronized(this) {
            instance?.close()
            instance = null
        }
    }
}
