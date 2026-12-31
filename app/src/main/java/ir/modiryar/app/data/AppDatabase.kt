
package ir.modiryar.app.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface EmployeeDao {

    @Query("SELECT * FROM employees ORDER BY lastName, firstName")
    fun observeAll(): Flow<List<Employee>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: Employee)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<Employee>)

    @Update
    suspend fun update(item: Employee)

    @Delete
    suspend fun delete(item: Employee)

    @Query("SELECT COUNT(*) FROM employees")
    suspend fun count(): Int

    @Query("SELECT * FROM employees WHERE nationalCode = :code LIMIT 1")
    suspend fun findByNationalCode(code: String): Employee?

    @Query("DELETE FROM employees")
    suspend fun deleteAll()

    @Query("DELETE FROM employees WHERE schoolCode = :code")
    suspend fun deleteBySchoolCode(code: String)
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
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun employees(): EmployeeDao
    abstract fun notes(): NoteDao
    abstract fun reminders(): ReminderDao

    // حذف و درج اطلاعات همکاران در یک تراکنش امن
    suspend fun replaceAllEmployees(items: List<Employee>) {
        withTransaction {
            employees().deleteAll()

            if (items.isNotEmpty()) {
                employees().insertAll(items)
            }
        }
    }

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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE employees ADD COLUMN workplace TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE employees ADD COLUMN maritalStatus TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE employees ADD COLUMN childrenCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE employees ADD COLUMN insuranceType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE employees ADD COLUMN serviceRecord TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE employees ADD COLUMN isargariStatus TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE employees ADD COLUMN currentStatus TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE employees ADD COLUMN organizationalUnit TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE employees ADD COLUMN accountNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE employees ADD COLUMN iban TEXT NOT NULL DEFAULT ''")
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
