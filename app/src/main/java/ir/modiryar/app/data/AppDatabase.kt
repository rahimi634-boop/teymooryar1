
package ir.modiryar.app.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface EmployeeDao {

    @Query("SELECT * FROM employees ORDER BY lastName, firstName")
    fun observeAll(): Flow<List<Employee>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: Employee)

    @Update
    suspend fun update(item: Employee)

    @Delete
    suspend fun delete(item: Employee)

    @Query("SELECT COUNT(*) FROM employees")
    suspend fun count(): Int
}

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Note>>

    @Insert
    suspend fun insert(item: Note)

    @Update
    suspend fun update(item: Note)

    @Delete
    suspend fun delete(item: Note)
}

@Dao
interface ReminderDao {

    @Query("SELECT * FROM reminders ORDER BY jalaliDate, time")
    fun observeAll(): Flow<List<Reminder>>

    @Insert
    suspend fun insert(item: Reminder)

    @Update
    suspend fun update(item: Reminder)

    @Delete
    suspend fun delete(item: Reminder)
}

@Database(
    entities = [Employee::class, Note::class, Reminder::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun employees(): EmployeeDao
    abstract fun notes(): NoteDao
    abstract fun reminders(): ReminderDao

    companion object {

        private val MIGRATION_1_2 = object : Migration(1, 2) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE employees ADD COLUMN gender TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    "ALTER TABLE employees ADD COLUMN schoolCode TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {

                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "teymooryar.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
