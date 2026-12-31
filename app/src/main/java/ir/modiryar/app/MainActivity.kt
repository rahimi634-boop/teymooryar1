
package ir.modiryar.app

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.modiryar.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDatabase.get(this)
        setContent { MaterialTheme { Teymooryar(db) } }
    }
}

private enum class Tab(val title: String) {
    STAFF("همکاران"), NOTES("یادداشت‌ها"), REMINDERS("یادآورها"),
    REPORTS("گزارش‌ها"), BIRTHDAYS("تولدها")
}

@Composable
private fun Teymooryar(db: AppDatabase) {
    var tab by remember { mutableStateOf(Tab.STAFF) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("تیموریار") }, actions = {
                    Text(JalaliDates.today(), modifier = Modifier.padding(end = 12.dp))
                })
            },
            bottomBar = {
                NavigationBar {
                    Tab.values().forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = {
                                Icon(when (t) {
                                    Tab.STAFF -> Icons.Default.People
                                    Tab.NOTES -> Icons.Default.EditNote
                                    Tab.REMINDERS -> Icons.Default.Notifications
                                    Tab.REPORTS -> Icons.Default.Assessment
                                    Tab.BIRTHDAYS -> Icons.Default.Cake
                                }, contentDescription = null)
                            },
                            label = { Text(t.title) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.STAFF -> StaffScreen(db)
                    Tab.NOTES -> NotesScreen(db)
                    Tab.REMINDERS -> RemindersScreen(db)
                    Tab.REPORTS -> ReportsScreen(db)
                    Tab.BIRTHDAYS -> BirthdaysScreen(db)
                }
            }
        }
    }
}

@Composable
private fun StaffScreen(db: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val staff by db.employees().observeAll().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Employee?>(null) }
    var formOpen by remember { mutableStateOf(false) }

    val import = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                }
                val rows = if (
                    bytes.size >= 2 &&
                    bytes[0] == 'P'.code.toByte() &&
                    bytes[1] == 'K'.code.toByte()
                ) {
                    ExcelXlsxReader.read(bytes)
                } else {
                    readCsv(bytes.toString(Charsets.UTF_8))
                }

                val dataRows = rows.drop(1)
                var imported = 0
                dataRows.forEach { c ->
                    if (c.size >= 14 && c[0].isNotBlank()) {
                        val item = Employee(
                            nationalCode = c.getOrElse(0) { "" }.trim(),
                            personnelCode = c.getOrElse(1) { "" }.trim(),
                            firstName = c.getOrElse(2) { "" }.trim(),
                            lastName = c.getOrElse(3) { "" }.trim(),
                            fatherName = c.getOrElse(4) { "" }.trim(),
                            gender = c.getOrElse(5) { "" }.trim(),
                            phone = c.getOrElse(6) { "" }.trim(),
                            education = c.getOrElse(7) { "" }.trim(),
                            fieldOfStudy = c.getOrElse(8) { "" }.trim(),
                            jobTitle = c.getOrElse(9) { "" }.trim(),
                            schoolCode = c.getOrElse(10) { "" }.trim(),
                            birthCity = c.getOrElse(11) { "" }.trim(),
                            birthDateJalali = c.getOrElse(12) { "" }.trim(),
                            hireDateJalali = c.getOrElse(13) { "" }.trim()
                        )
                        runCatching {
                            db.employees().insert(item)
                            imported++
                        }
                    }
                }
                Toast.makeText(
                    context, "$imported ردیف وارد شد.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context, "خطا در خواندن فایل: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val export = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) scope.launch {
            runCatching { writeEmployeesCsv(context, uri, staff) }
                .onSuccess {
                    Toast.makeText(context, "فایل خروجی ذخیره شد.", Toast.LENGTH_LONG).show()
                }
                .onFailure {
                    Toast.makeText(context, "خطا در خروجی: ${it.message}", Toast.LENGTH_LONG).show()
                }
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth(),
            label = { Text("جست‌وجوی نام، کد ملی، کد پرسنلی یا کد مدرسه") },
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = { selected = null; formOpen = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, null)
                Text("ثبت همکار")
            }
            OutlinedButton(
                onClick = {
                    import.launch(
                        arrayOf(
                            "text/*",
                            "text/csv",
                            "application/vnd.ms-excel",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "*/*"
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) { Text("ورود Excel/CSV") }
            OutlinedButton(
                onClick = { export.launch("hamkaran.csv") },
                modifier = Modifier.weight(1f)
            ) { Text("خروجی CSV") }
        }

        Text(
            "تعداد همکاران: ${staff.size}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        val filtered = staff.filter {
            "${it.fullName} ${it.nationalCode} ${it.personnelCode} ${it.schoolCode}"
                .contains(query, true)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { e ->
                Card(
                    Modifier.fillMaxWidth().clickable {
                        selected = e
                        formOpen = true
                    }
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(e.fullName, style = MaterialTheme.typography.titleMedium)
                            Text("کد ملی: ${e.nationalCode} | پرسنلی: ${e.personnelCode}")
                            Text("جنسیت: ${e.gender} | موبایل: ${e.phone}")
                            Text("مدرک: ${e.education} | رشته: ${e.fieldOfStudy}")
                            Text("سمت: ${e.jobTitle} | کد مدرسه: ${e.schoolCode}")
                            Text(
                                "تولد: ${e.birthDateJalali} | استخدام: ${e.hireDateJalali}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = {
                            scope.launch { db.employees().delete(e) }
                        }) {
                            Icon(Icons.Default.Delete, "حذف")
                        }
                    }
                }
            }
        }
    }

    if (formOpen) {
        EmployeeDialog(selected, onClose = { formOpen = false }) { item ->
            scope.launch {
                try {
                    if (selected == null) {
                        db.employees().insert(item)
                    } else {
                        db.employees().update(item.copy(id = selected!!.id))
                    }
                    formOpen = false
                } catch (_: Exception) {
                    Toast.makeText(
                        context, "خطا در ذخیره اطلاعات.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}

@Composable
private fun EmployeeDialog(
    old: Employee?,
    onClose: () -> Unit,
    onSave: (Employee) -> Unit
) {
    val labels = listOf(
        "کد ملی" to (old?.nationalCode ?: ""),
        "کد پرسنلی" to (old?.personnelCode ?: ""),
        "نام" to (old?.firstName ?: ""),
        "نام خانوادگی" to (old?.lastName ?: ""),
        "نام پدر" to (old?.fatherName ?: ""),
        "جنسیت" to (old?.gender ?: ""),
        "شماره موبایل" to (old?.phone ?: ""),
        "مدرک" to (old?.education ?: ""),
        "رشته تحصیلی" to (old?.fieldOfStudy ?: ""),
        "سمت" to (old?.jobTitle ?: ""),
        "کد مدرسه" to (old?.schoolCode ?: ""),
        "شهر محل تولد" to (old?.birthCity ?: ""),
        "تاریخ تولد" to (old?.birthDateJalali ?: ""),
        "تاریخ استخدام" to (old?.hireDateJalali ?: "")
    )

    val values = remember(old) { labels.map { mutableStateOf(it.second) } }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (old == null) "ثبت همکار" else "ویرایش همکار") },
        text = {
            Column(Modifier.heightIn(max = 520.dp)) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(labels.size) { i ->
                        if (i == 5) {
                            var expanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = expanded,
                                onExpandedChange = { expanded = !expanded }
                            ) {
                                OutlinedTextField(
                                    value = values[i].value,
                                    onValueChange = { values[i].value = it },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                                    readOnly = true,
                                    label = { Text(labels[i].first) },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded)
                                    }
                                )
                                ExposedDropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false }
                                ) {
                                    listOf("مرد", "زن").forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                values[i].value = option
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = values[i].value,
                                onValueChange = { values[i].value = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(labels[i].first) },
                                keyboardOptions = if (i in listOf(0, 1, 6, 10)) {
                                    KeyboardOptions(keyboardType = KeyboardType.Number)
                                } else {
                                    KeyboardOptions.Default
                                }
                            )
                        }
                    }
                    if (error.isNotBlank()) {
                        item { Text(error, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val v = values.map { it.value.trim() }
                if (v[0].isBlank() || v[1].isBlank()) {
                    error = "کد ملی و کد پرسنلی را وارد کن."
                    return@TextButton
                }
                if (v[2].isBlank() || v[3].isBlank()) {
                    error = "نام و نام خانوادگی الزامی است."
                    return@TextButton
                }
                val national = JalaliDates.asciiDigits(v[0])
                if (national.length != 10 || !national.all(Char::isDigit)) {
                    error = "کد ملی باید ۱۰ رقم باشد."
                    return@TextButton
                }

                onSave(
                    Employee(
                        id = old?.id ?: 0,
                        nationalCode = v[0],
                        personnelCode = v[1],
                        firstName = v[2],
                        lastName = v[3],
                        fatherName = v[4],
                        gender = v[5],
                        phone = v[6],
                        education = v[7],
                        fieldOfStudy = v[8],
                        jobTitle = v[9],
                        schoolCode = v[10],
                        birthCity = v[11],
                        birthDateJalali = v[12],
                        hireDateJalali = v[13],
                        legacyDepartment = old?.legacyDepartment ?: ""
                    )
                )
            }) { Text("ذخیره") }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("انصراف") }
        }
    )
}

@Composable
private fun NotesScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val notes by db.notes().observeAll().collectAsState(initial = emptyList())
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        OutlinedTextField(
            title, { title = it }, Modifier.fillMaxWidth(),
            label = { Text("عنوان یادداشت") }
        )
        OutlinedTextField(
            body, { body = it }, Modifier.fillMaxWidth(),
            label = { Text("متن یادداشت") }, minLines = 3
        )
        Button(
            onClick = {
                if (title.isNotBlank()) scope.launch {
                    db.notes().insert(Note(title = title, body = body))
                    title = ""
                    body = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("ثبت یادداشت") }

        LazyColumn {
            items(notes, key = { it.id }) { n ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleMedium)
                            Text(n.body)
                        }
                        IconButton(onClick = {
                            scope.launch { db.notes().delete(n) }
                        }) { Icon(Icons.Default.Delete, "حذف") }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemindersScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val reminders by db.reminders().observeAll().collectAsState(initial = emptyList())
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(JalaliDates.today()) }
    var time by remember { mutableStateOf("09:00") }
    var repeat by remember { mutableStateOf("یک‌بار") }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان یادآور") })
        OutlinedTextField(details, { details = it }, Modifier.fillMaxWidth(), label = { Text("توضیحات") })
        OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("تاریخ شمسی") })
        OutlinedTextField(time, { time = it }, Modifier.fillMaxWidth(), label = { Text("ساعت (مثلاً 09:30)") })

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("یک‌بار", "روزانه", "هفتگی", "سالانه").forEach { value ->
                FilterChip(
                    selected = repeat == value,
                    onClick = { repeat = value },
                    label = { Text(value) }
                )
            }
        }

        Button(
            onClick = {
                if (
                    title.isNotBlank() &&
                    JalaliDates.monthDay(date) != null &&
                    time.matches(Regex("\\d{2}:\\d{2}"))
                ) {
                    scope.launch {
                        db.reminders().insert(
                            Reminder(
                                title = title,
                                details = details,
                                jalaliDate = JalaliDates.asciiDigits(date),
                                time = time,
                                repeatType = repeat
                            )
                        )
                        title = ""
                        details = ""
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("ثبت یادآور") }

        LazyColumn {
            items(reminders, key = { it.id }) { r ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.titleMedium)
                            Text("${r.jalaliDate} - ${r.time} - ${r.repeatType}")
                            Text(r.details)
                        }
                        IconButton(onClick = {
                            scope.launch { db.reminders().delete(r) }
                        }) { Icon(Icons.Default.Delete, "حذف") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsScreen(db: AppDatabase) {
    val staff by db.employees().observeAll().collectAsState(initial = emptyList())
    var schoolCode by remember { mutableStateOf("") }
    val report = staff.filter {
        schoolCode.isBlank() || it.schoolCode.contains(schoolCode, true)
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("گزارش همکاران", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            schoolCode, { schoolCode = it },
            Modifier.fillMaxWidth(),
            label = { Text("فیلتر بر اساس کد مدرسه") }
        )
        Text("تعداد کل: ${staff.size}")
        Text("تعداد در گزارش: ${report.size}")
        LazyColumn {
            items(report) { e ->
                ListItem(
                    headlineContent = { Text(e.fullName) },
                    supportingContent = {
                        Text("${e.schoolCode} | ${e.jobTitle} | ${e.personnelCode}")
                    }
                )
            }
        }
    }
}

@Composable
private fun BirthdaysScreen(db: AppDatabase) {
    val staff by db.employees().observeAll().collectAsState(initial = emptyList())
    val today = JalaliDates.monthDay(JalaliDates.today())
    val birthdays = staff.filter {
        JalaliDates.monthDay(it.birthDateJalali) == today && today != null
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text(
            "تولدهای امروز (${JalaliDates.today()})",
            style = MaterialTheme.typography.titleLarge
        )
        Text("تعداد: ${birthdays.size}")
        LazyColumn {
            items(birthdays) { e ->
                val age = JalaliDates.age(e.birthDateJalali)
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("تولد ${e.fullName}", style = MaterialTheme.typography.titleMedium)
                        Text(if (age != null) "تولد ${age} سالگی‌اش مبارک!" else "زادروزتان مبارک!")
                        Text(
                            "برای ارسال پیام: تولدت مبارک ${e.firstName} عزیز؛ " +
                                if (age != null) "ورودت به ${age} سالگی مبارک."
                                else "بهترین‌ها را برایت آرزو داریم."
                        )
                    }
                }
            }
        }
    }
}

private fun readCsv(text: String): List<List<String>> {
    val result = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val cell = StringBuilder()
    var quoted = false
    var i = 0

    while (i < text.length) {
        val ch = text[i]
        when {
            ch == '"' && quoted && i + 1 < text.length && text[i + 1] == '"' -> {
                cell.append('"')
                i++
            }
            ch == '"' -> quoted = !quoted
            ch == ',' && !quoted -> {
                row.add(cell.toString())
                cell.clear()
            }
            (ch == '\n' || ch == '\r') && !quoted -> {
                row.add(cell.toString())
                cell.clear()
                if (row.any { it.isNotEmpty() }) result.add(row)
                row = mutableListOf()
                if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
            }
            else -> cell.append(ch)
        }
        i++
    }

    row.add(cell.toString())
    if (row.any { it.isNotEmpty() }) result.add(row)
    return result
}

private fun csvQuote(value: String): String =
    "\"" + value.replace("\"", "\"\"") + "\""

private suspend fun writeEmployeesCsv(
    context: Context,
    uri: Uri,
    staff: List<Employee>
) = withContext(Dispatchers.IO) {
    val header = listOf(
        "کد ملی", "کد پرسنلی", "نام", "نام خانوادگی", "نام پدر",
        "جنسیت", "شماره موبایل", "مدرک", "رشته تحصیلی", "سمت",
        "کد مدرسه", "شهر محل تولد", "تاریخ تولد", "تاریخ استخدام"
    )

    val rows = listOf(header) + staff.map {
        listOf(
            it.nationalCode, it.personnelCode, it.firstName, it.lastName,
            it.fatherName, it.gender, it.phone, it.education,
            it.fieldOfStudy, it.jobTitle, it.schoolCode, it.birthCity,
            it.birthDateJalali, it.hireDateJalali
        )
    }

    context.contentResolver.openOutputStream(uri)!!.use { stream ->
        OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
            writer.write("\uFEFF")
            rows.forEach {
                writer.write(it.joinToString(",") { value -> csvQuote(value) } + "\r\n")
            }
        }
    }
}
