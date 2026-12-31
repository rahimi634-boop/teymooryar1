
package ir.modiryar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "employees")
data class Employee(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nationalCode: String = "",
    val personnelCode: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fatherName: String = "",
    @ColumnInfo(defaultValue = "''")
    val gender: String = "",
    val phone: String = "",
    val education: String = "",
    val fieldOfStudy: String = "",
    val jobTitle: String = "",
    @ColumnInfo(defaultValue = "''")
    val schoolCode: String = "",
    val birthCity: String = "",
    val birthDateJalali: String = "",
    val hireDateJalali: String = "",
    @ColumnInfo(name = "department")
    val legacyDepartment: String = "",

    // اطلاعات تکمیلی
    @ColumnInfo(defaultValue = "''")
    val workplace: String = "",
    @ColumnInfo(defaultValue = "''")
    val maritalStatus: String = "",
    @ColumnInfo(defaultValue = "0")
    val childrenCount: Int = 0,
    @ColumnInfo(defaultValue = "''")
    val insuranceType: String = "",
    @ColumnInfo(defaultValue = "''")
    val serviceRecord: String = "",
    @ColumnInfo(defaultValue = "''")
    val isargariStatus: String = "",
    @ColumnInfo(defaultValue = "''")
    val currentStatus: String = "",
    @ColumnInfo(defaultValue = "''")
    val organizationalUnit: String = "",
    @ColumnInfo(defaultValue = "''")
    val accountNumber: String = "",
    @ColumnInfo(defaultValue = "''")
    val iban: String = ""
) {
    val fullName: String
        get() = "$firstName $lastName".trim()
}

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val details: String = "",
    val jalaliDate: String,
    val time: String,
    val repeatType: String
)
