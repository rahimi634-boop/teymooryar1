
package ir.modiryar.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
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
    val reason: String = "",
    val childrenCountProvided: Boolean = false
)

private val importHeaders = listOf(
    "کد ملی",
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

private fun normalizeImportHeader(value: String): String {
    return java.text.Normalizer.normalize(
        value,
        java.text.Normalizer.Form.NFKC
    )
        .replace("\uFEFF", "")
        .replace('ي', 'ی')
        .replace('ى', 'ی')
        .replace('ك', 'ک')
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ۀ', 'ه')
        .replace('ة', 'ه')
        .replace(
            Regex("[\\u064B-\\u065F\\u0670]"),
            ""
        )
        .replace(
            Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069]"),
            ""
        )
        .replace(
            Regex("[\\s_\\-ـ()\\[\\]{}:؛;,.،/\\\\]+"),
            ""
        )
        .lowercase()
        .let { normalized ->
            when (normalized) {
                "مدرکتحصیلی" -> "مدرک"
                "نوعتاهل" -> "نوعتاهل"
                else -> normalized
            }
        }
}

/*
 * خروجی این تابع برای هر فیلد مقصد، شماره ستون متناظر
 * در فایل ورودی را نگه می‌دارد.
 *
 * مقدار -1 یعنی این ستون در فایل وجود ندارد و باید خالی باشد.
 */
private fun buildImportColumnMap(
    header: List<String>
): List<Int>? {
    val normalizedHeader = header.map {
        normalizeImportHeader(it)
    }

    val normalizedExpected = importHeaders.map {
        normalizeImportHeader(it)
    }

    val knownHeaders = normalizedExpected.toSet()

    val duplicateKnownHeaders = normalizedHeader
        .filter { it in knownHeaders }
        .groupingBy { it }
        .eachCount()
        .filterValues { it > 1 }

    if (duplicateKnownHeaders.isNotEmpty()) {
        return null
    }

    val nationalCodeIndex = normalizedHeader.indexOf(
        normalizeImportHeader("کد ملی")
    )

    if (nationalCodeIndex < 0) {
        return null
    }

    return normalizedExpected.map { expected ->
        normalizedHeader.indexOf(expected)
    }
}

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
    updateAll: Boolean,
    childrenCountProvided: Boolean
): Employee {
    fun use(
        index: Int,
        newValue: String,
        oldValue: String
    ): String {
        val selected = updateAll || index in selectedFields

        return if (selected && newValue.isNotBlank()) {
            newValue
        } else {
            oldValue
        }
    }

    val children = if (
        (updateAll || 15 in selectedFields) &&
        childrenCountProvided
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

    val selectedFields = remember {
        mutableStateListOf<Int>().apply {
            addAll(importFieldNames.indices)
        }
    }

    val columnMap = remember(rows) {
        buildImportColumnMap(
            rows.firstOrNull() ?: emptyList()
        )
    }

    val headerValid = columnMap != null

    val missingHeaders = remember(columnMap) {
        if (columnMap == null) {
            emptyList()
        } else {
            importHeaders.indices
                .filter { columnMap[it] < 0 }
                .map { importHeaders[it] }
        }
    }

    val records = remember(rows, columnMap) {
        val dataRows = rows.drop(1).filter { row ->
            row.any { it.isNotBlank() }
        }

        val seen = mutableSetOf<String>()

        dataRows.map { originalRow ->
            val mappedRow = if (columnMap != null) {
                importHeaders.indices.map { targetIndex ->
                    val sourceIndex = columnMap[targetIndex]

                    if (sourceIndex >= 0) {
                        originalRow.getOrElse(sourceIndex) { "" }.trim()
                    } else {
                        ""
                    }
                }
            } else {
                List(24) { "" }
            }

            val employee = employeeFromImportRow(mappedRow)
            val code = employee.nationalCode.trim()

            val childrenText = mappedRow[16].trim()
            val childrenProvided = childrenText.isNotEmpty()

            val reason = when {
                !headerValid ->
                    "سرستون کد ملی پیدا نشد یا سرستون تکراری وجود دارد"

                code.isBlank() ->
                    "کد ملی خالی است"

                childrenProvided &&
                    childrenText.toIntOrNull() == null ->
                    "تعداد فرزند باید عدد صحیح باشد"

                !seen.add(code) ->
                    "کد ملی در فایل تکراری است"

                else -> ""
            }

            ImportRecord(
                employee = employee,
                valid = reason.isEmpty(),
                reason = reason,
                childrenCountProvided = childrenProvided
            )
        }
    }

    val existingByCode = remember(existingEmployees) {
        existingEmployees
            .filter { it.nationalCode.isNotBlank() }
            .associateBy { it.nationalCode.trim() }
    }

    val validRecords = records.filter { it.valid }

    val newCount = validRecords.count {
        it.employee.nationalCode !in existingByCode
    }

    val existingCount = validRecords.count {
        it.employee.nationalCode in existingByCode
    }

    val duplicateInFileCount = records.count {
        it.reason == "کد ملی در فایل تکراری است"
    }

    val invalidCount = records.count { !it.valid }

    val preparedEmployees = remember(
        records,
        existingByCode,
        mode,
        selectedFields.toList()
    ) {
        val selected = selectedFields.toSet()

        when (mode) {
            ImportMode.ADD -> {
                validRecords
                    .filter {
                        it.employee.nationalCode !in existingByCode
                    }
                    .map { it.employee }
            }

            ImportMode.REPLACE -> {
                validRecords.map { it.employee }
            }

            ImportMode.UPDATE_ALL,
            ImportMode.UPDATE_SELECTED -> {
                val updateAll = mode == ImportMode.UPDATE_ALL

                if (!updateAll && selected.isEmpty()) {
                    emptyList()
                } else {
                    validRecords.mapNotNull { record ->
                        val incoming = record.employee
                        val old = existingByCode[incoming.nationalCode]
                            ?: return@mapNotNull null

                        mergeEmployee(
                            old = old,
                            incoming = incoming,
                            selectedFields = selected,
                            updateAll = updateAll,
                            childrenCountProvided =
                                record.childrenCountProvided
                        )
                    }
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
                Text("کارکنان موجود برای به‌روزرسانی: $existingCount")
                Text("کد ملی تکراری در فایل: $duplicateInFileCount")
                Text("رکوردهای نامعتبر: $invalidCount")

                if (!headerValid) {
                    Text(
                        "سرستون کد ملی پیدا نشد یا سرستون تکراری وجود دارد. لطفاً ردیف اول فایل را بررسی کن.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (missingHeaders.isNotEmpty()) {
                    Text(
                        "این ستون‌ها در فایل وجود ندارند و خالی در نظر گرفته می‌شوند: " +
                            missingHeaders.joinToString("، "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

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
                        verticalAlignment = Alignment.CenterVertically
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
                                verticalAlignment = Alignment.CenterVertically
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

                Text(
                    "در حالت به‌روزرسانی، سلول‌های خالی اطلاعات قبلی را حفظ می‌کنند. در حالت افزودن، فیلدهای متنی خالی باقی می‌مانند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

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
                                    record.employee.nationalCode.ifBlank {
                                        "رکورد بدون نام و کد ملی"
                                    }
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
                enabled = headerValid && preparedEmployees.isNotEmpty()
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
