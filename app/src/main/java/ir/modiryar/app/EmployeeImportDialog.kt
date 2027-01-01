
package ir.modiryar.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.modiryar.app.data.Employee

private enum class ImportMode {
    ADD,
    REPLACE,
    UPDATE_ALL,
    UPDATE_SELECTED
}

private data class ImportRecord(
    val employee: Employee,
    val valid: Boolean,
    val reason: String = ""
)

private val importFieldNames = listOf(
    "کد پرسنلی",
    "نام",
    "نام خانوادگی",
    "نام پدر",
    "جنسیت",
    "شماره موبایل",
    "مدرک",
    "رشته تحصیلی",
    "سمت",
    "کد مدرسه",
    "شهر محل تولد",
    "تاریخ تولد",
    "تاریخ استخدام",
    "محل کار",
    "نوع تأهل",
    "تعداد فرزند",
    "نوع بیمه",
    "سابقه خدمت",
    "وضعیت ایثارگری",
    "وضعیت جاری",
    "نام واحد سازمانی",
    "شماره حساب",
    "شماره شبا"
)

private fun employeeFromImportRow(c: List<String>): Employee {
    fun value(index: Int): String =
        c.getOrElse(index) { "" }.trim()

    return Employee(
        nationalCode = value(0),
        personnelCode = value(1),
        firstName = value(2),
        lastName = value(3),
        fatherName = value(4),
        gender = value(5),
        phone = value(6),
        education = value(7),
        fieldOfStudy = value(8),
        jobTitle = value(9),
        schoolCode = value(10),
        birthCity = value(11),
        birthDateJalali = value(12),
        hireDateJalali = value(13),
        workplace = value(14),
        maritalStatus = value(15),
        childrenCount = value(16).toIntOrNull() ?: 0,
        insuranceType = value(17),
        serviceRecord = value(18),
        isargariStatus = value(19),
        currentStatus = value(20),
        organizationalUnit = value(21),
        accountNumber = value(22),
        iban = value(23)
    )
}

private fun mergeEmployee(
    old: Employee,
    incoming: Employee,
    selectedFields: Set<Int>,
    updateAll: Boolean
): Employee {
    fun use(index: Int, newValue: String, oldValue: String): String {
        val selected = updateAll || index in selectedFields
        return if (selected && newValue.isNotBlank()) newValue else oldValue
    }

    val children = if (
        (updateAll || 15 in selectedFields) &&
        incoming.childrenCount >= 0
    ) {
        incoming.childrenCount
    } else {
        old.childrenCount
    }

    return old.copy(
        personnelCode = use(0, incoming.personnelCode, old.personnelCode),
        firstName = use(1, incoming.firstName, old.firstName),
        lastName = use(2, incoming.lastName, old.lastName),
        fatherName = use(3, incoming.fatherName, old.fatherName),
        gender = use(4, incoming.gender, old.gender),
        phone = use(5, incoming.phone, old.phone),
        education = use(6, incoming.education, old.education),
        fieldOfStudy = use(7, incoming.fieldOfStudy, old.fieldOfStudy),
        jobTitle = use(8, incoming.jobTitle, old.jobTitle),
        schoolCode = use(9, incoming.schoolCode, old.schoolCode),
        birthCity = use(10, incoming.birthCity, old.birthCity),
        birthDateJalali = use(11, incoming.birthDateJalali, old.birthDateJalali),
        hireDateJalali = use(12, incoming.hireDateJalali, old.hireDateJalali),
        workplace = use(13, incoming.workplace, old.workplace),
        maritalStatus = use(14, incoming.maritalStatus, old.maritalStatus),
        childrenCount = children,
        insuranceType = use(16, incoming.insuranceType, old.insuranceType),
        serviceRecord = use(17, incoming.serviceRecord, old.serviceRecord),
        isargariStatus = use(18, incoming.isargariStatus, old.isargariStatus),
        currentStatus = use(19, incoming.currentStatus, old.currentStatus),
        organizationalUnit = use(20, incoming.organizationalUnit, old.organizationalUnit),
        accountNumber = use(21, incoming.accountNumber, old.accountNumber),
        iban = use(22, incoming.iban, old.iban)
    )
}

@Composable
fun EmployeeImportDialog(
    rows: List<List<String>>,
    existingEmployees: List<Employee>,
    onDismiss: () -> Unit,
    onImport: (employees: List<Employee>, replaceAll: Boolean) -> Unit
) {
    var mode by remember {
        mutableStateOf(ImportMode.ADD)
    }

    var clearEmpty by remember {
        mutableStateOf(false)
    }

    val selectedFields = remember {
        mutableStateListOf<Int>().apply {
            addAll(importFieldNames.indices)
        }
    }

    val records = remember(rows) {
        val dataRows = rows.drop(1)
        val seen = mutableSetOf<String>()

        dataRows.map { row ->
            val employee = employeeFromImportRow(row)
            val code = employee.nationalCode

            val reason = when {
                row.size < 14 -> "تعداد ستون‌ها کمتر از حد لازم است"
                code.isBlank() -> "کد ملی خالی است"
                !seen.add(code) -> "کد ملی در فایل تکراری است"
                else -> ""
            }

            ImportRecord(
                employee = employee,
                valid = reason.isEmpty(),
                reason = reason
            )
        }
    }

    val existingByCode = remember(existingEmployees) {
        existingEmployees
            .filter { it.nationalCode.isNotBlank() }
            .associateBy { it.nationalCode }
    }

    val validRecords = records.filter { it.valid }

    val newCount = validRecords.count {
        it.employee.nationalCode !in existingByCode
    }

    val duplicateCount = validRecords.count {
        it.employee.nationalCode in existingByCode
    }

    val invalidCount = records.count { !it.valid }

    val preparedEmployees = remember(
        records,
        existingEmployees,
        mode,
        selectedFields.toList(),
        clearEmpty
    ) {
        val valid = validRecords.map { it.employee }
        val selected = selectedFields.toSet()

        when (mode) {
            ImportMode.ADD -> {
                valid.filter {
                    it.nationalCode !in existingByCode
                }
            }

            ImportMode.REPLACE -> {
                valid
            }

            ImportMode.UPDATE_ALL,
            ImportMode.UPDATE_SELECTED -> {
                val updateAll = mode == ImportMode.UPDATE_ALL

                valid.mapNotNull { incoming ->
                    val old = existingByCode[incoming.nationalCode]
                        ?: return@mapNotNull null

                    mergeEmployee(
                        old = old,
                        incoming = incoming,
                        selectedFields = selected,
                        updateAll = updateAll
                    )
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("پیش‌نمایش ورود اطلاعات")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
            ) {
                Text("تعداد ردیف‌های فایل: ${records.size}")
                Text("رکوردهای جدید: $newCount")
                Text("کدهای موجود در سامانه: $duplicateCount")
                Text("رکوردهای نامعتبر: $invalidCount")

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Text(
                    "روش ورود اطلاعات",
                    style = MaterialTheme.typography.titleMedium
                )

                listOf(
                    ImportMode.ADD to "فقط افزودن همکاران جدید",
                    ImportMode.REPLACE to "جایگزینی کامل فهرست همکاران",
                    ImportMode.UPDATE_ALL to "به‌روزرسانی همه فیلدهای غیرخالی",
                    ImportMode.UPDATE_SELECTED to "به‌روزرسانی فیلدهای انتخاب‌شده"
                ).forEach { (value, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == value,
                            onClick = { mode = value }
                        )
                        Text(
                            label,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (mode == ImportMode.UPDATE_SELECTED) {
                    Text(
                        "فیلدهای موردنظر را انتخاب کن:",
                        style = MaterialTheme.typography.titleSmall
                    )

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 170.dp)
                    ) {
                        items(importFieldNames.indices.toList()) { index ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = index in selectedFields,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            if (index !in selectedFields) {
                                                selectedFields.add(index)
                                            }
                                        } else {
                                            selectedFields.remove(index)
                                        }
                                    }
                                )
                                Text(importFieldNames[index])
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = clearEmpty,
                        onCheckedChange = { clearEmpty = it },
                        enabled = false
                    )
                    Text(
                        "سلول‌های خالی اطلاعات قبلی را پاک نکنند",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Text(
                    "نمونه رکوردهای فایل",
                    style = MaterialTheme.typography.titleSmall
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(records.take(30)) { record ->
                        Column(
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text(
                                record.employee.fullName.ifBlank {
                                    record.employee.nationalCode
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Text(
                                if (record.valid) {
                                    "کد ملی: ${record.employee.nationalCode}"
                                } else {
                                    record.reason
                                },
                                color = if (record.valid) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                if (records.size > 30) {
                    Text(
                        "۳۰ ردیف اول نمایش داده شده‌اند.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text(
                    "تعداد قابل اعمال در این روش: ${preparedEmployees.size}",
                    style = MaterialTheme.typography.titleSmall
                )

                if (mode == ImportMode.REPLACE) {
                    Text(
                        "توجه: با تأیید، فهرست فعلی همکاران جایگزین می‌شود.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onImport(
                        preparedEmployees,
                        mode == ImportMode.REPLACE
                    )
                },
                enabled = preparedEmployees.isNotEmpty()
            ) {
                Text("تأیید و ادامه")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

