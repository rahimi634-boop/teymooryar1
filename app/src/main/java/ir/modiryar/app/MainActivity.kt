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
    STAFF("همکاران"), NOTES("یادداشت‌ها"), REMINDERS("یادآورها"), REPORTS("گزارش‌ها"), BIRTHDAYS("تولدها")
}

@Composable
private fun Teymooryar(db: AppDatabase) {
    var tab by remember { mutableStateOf(Tab.STAFF) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("تیموریار") }, actions = {
                Text(JalaliDates.today(), modifier = Modifier.padding(end = 12.dp))
            }) },
            bottomBar = {
                NavigationBar {
                    Tab.values().forEach { t ->
                        NavigationBarItem(
                            selected = tab == t, onClick = { tab = t },
                            icon = { Icon(when(t) {
                                Tab.STAFF -> Icons.Default.People
                                Tab.NOTES -> Icons.Default.EditNote
                                Tab.REMINDERS -> Icons.Default.Notifications
                                Tab.REPORTS -> Icons.Default.Assessment
                                Tab.BIRTHDAYS -> Icons.Default.Cake
                            }, contentDescription = null) },
                            label = { Text(t.title) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when(tab) {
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

    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val csv = context.contentResolver.openInputStream(uri)!!.bufferedReader(Charsets.UTF_8).readText()
                val rows = readCsv(csv).drop(1)
                var imported = 0
                rows.forEach { c ->
                    if (c.size >= 13 && c[0].isNotBlank() && c[1].isNotBlank()) {
                        val item = Employee(
                            firstName=c[0], lastName=c[1], fatherName=c.getOrElse(2){""},
                            nationalCode=c.getOrElse(3){""}, personnelCode=c.getOrElse(4){""},
                            phone=c.getOrElse(5){""}, education=c.getOrElse(6){""},
                            fieldOfStudy=c.getOrElse(7){""}, jobTitle=c.getOrElse(8){""},
                            department=c.getOrElse(9){""}, birthCity=c.getOrElse(10){""},
                            birthDateJalali=c.getOrElse(11){""}, hireDateJalali=c.getOrElse(12){""}
                        )
                        runCatching { db.employees().insert(item); imported++ }
                    }
                }
                Toast.makeText(context, "$imported ردیف وارد شد.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "خطا در خواندن فایل: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching { writeEmployeesCsv(context, uri, staff) }
                .onSuccess { Toast.makeText(context, "فایل خروجی ذخیره شد.", Toast.LENGTH_LONG).show() }
                .onFailure { Toast.makeText(context, "خطا در خروجی: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("جست‌وجوی نام، کد ملی، کد پرسنلی، واحد") }, singleLine = true)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { selected = null; formOpen = true }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Add, null); Text("ثبت همکار") }
            OutlinedButton(onClick = { import.launch(arrayOf("text/*", "application/vnd.ms-excel")) }, modifier = Modifier.weight(1f)) { Text("ورود Excel/CSV") }
            OutlinedButton(onClick = { export.launch("hamkaran.csv") }, modifier = Modifier.weight(1f)) { Text("خروجی") }
        }
        Text("تعداد همکاران: ${staff.size}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
        val filtered = staff.filter { "${it.fullName} ${it.nationalCode} ${it.personnelCode} ${it.department}".contains(query, true) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { e ->
                Card(Modifier.fillMaxWidth().clickable { selected = e; formOpen = true }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.fullName, style = MaterialTheme.typography.titleMedium)
                            Text("کد ملی: ${e.nationalCode} | پرسنلی: ${e.personnelCode}")
                            Text("${e.jobTitle} | ${e.department}")
                            Text("تولد: ${e.birthDateJalali} | استخدام: ${e.hireDateJalali}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { scope.launch { db.employees().delete(e) } }) { Icon(Icons.Default.Delete, "حذف") }
                    }
                }
            }
        }
    }
    if (formOpen) EmployeeDialog(selected, onClose = { formOpen = false }) { item ->
        scope.launch {
            try {
                if (selected == null) db.employees().insert(item) else db.employees().update(item.copy(id = selected!!.id))
                formOpen = false
            } catch (_: Exception) {
                Toast.makeText(context, "خطا: احتمالاً کد ملی یا کد پرسنلی تکراری است.", Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
private fun EmployeeDialog(old: Employee?, onClose: () -> Unit, onSave: (Employee) -> Unit) {
    val fields = listOf(
        "نام" to (old?.firstName ?: ""), "نام خانوادگی" to (old?.lastName ?: ""),
        "نام پدر" to (old?.fatherName ?: ""), "کد ملی" to (old?.nationalCode ?: ""),
        "کد پرسنلی" to (old?.personnelCode ?: ""), "شماره تماس" to (old?.phone ?: ""),
        "مدرک تحصیلی" to (old?.education ?: ""), "رشته تحصیلی" to (old?.fieldOfStudy ?: ""),
        "سمت" to (old?.jobTitle ?: ""), "واحد سازمانی" to (old?.department ?: ""),
        "شهر محل تولد" to (old?.birthCity ?: ""), "تاریخ تولد شمسی" to (old?.birthDateJalali ?: ""),
        "تاریخ استخدام شمسی" to (old?.hireDateJalali ?: "")
    )
    val values = remember(old) { fields.map { mutableStateOf(it.second) } }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (old == null) "ثبت همکار" else "ویرایش همکار") },
        text = {
            Column(Modifier.heightIn(max = 520.dp)) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(fields.size) { i ->
                        OutlinedTextField(
                            value = values[i].value, onValueChange = { values[i].value = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text(fields[i].first) },
                            keyboardOptions = if (i == 3 || i == 4 || i == 5) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default
                        )
                    }
                    if (error.isNotBlank()) item { Text(error, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = { TextButton(onClick = {
            val v = values.map { it.value.trim() }
            if (v[0].isBlank() || v[1].isBlank()) { error = "نام و نام خانوادگی الزامی است."; return@TextButton }
            if (v[3].isNotBlank() && (JalaliDates.asciiDigits(v[3]).length != 10 || !JalaliDates.asciiDigits(v[3]).all(Char::isDigit))) {
                error = "کد ملی باید ۱۰ رقم باشد."; return@TextButton
            }
            onSave(Employee(
                id = old?.id ?: 0, firstName=v[0], lastName=v[1], fatherName=v[2], nationalCode=v[3],
                personnelCode=v[4], phone=v[5], education=v[6], fieldOfStudy=v[7], jobTitle=v[8],
                department=v[9], birthCity=v[10], birthDateJalali=v[11], hireDateJalali=v[12]
            ))
        }) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onClose) { Text("انصراف") } }
    )
}

@Composable
private fun NotesScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val notes by db.notes().observeAll().collectAsState(initial = emptyList())
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان یادداشت") })
        OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth(), label = { Text("متن یادداشت") }, minLines = 3)
        Button(onClick = { if (title.isNotBlank()) scope.launch { db.notes().insert(Note(title = title, body = body)); title = ""; body = "" } }, modifier = Modifier.fillMaxWidth()) { Text("ثبت یادداشت") }
        LazyColumn { items(notes, key = { it.id }) { n ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(n.title, style = MaterialTheme.typography.titleMedium); Text(n.body) }
                    IconButton(onClick = { scope.launch { db.notes().delete(n) } }) { Icon(Icons.Default.Delete, "حذف") }
                }
            }
        } }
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
        OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("تاریخ شمسی (۱۴۰۵/۰۱/۰۱)") })
        OutlinedTextField(time, { time = it }, Modifier.fillMaxWidth(), label = { Text("ساعت (مثلاً 09:30)") })
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("یک‌بار", "روزانه", "هفتگی", "سالانه").forEach { value ->
                FilterChip(selected = repeat == value, onClick = { repeat = value }, label = { Text(value) })
            }
        }
        Button(onClick = { if (title.isNotBlank() && JalaliDates.monthDay(date) != null && time.matches(Regex("\\d{2}:\\d{2}"))) {
            scope.launch { db.reminders().insert(Reminder(title = title, details = details, jalaliDate = JalaliDates.asciiDigits(date), time = time, repeatType = repeat)); title = ""; details = "" }
        } }, modifier = Modifier.fillMaxWidth()) { Text("ثبت یادآور") }
        LazyColumn { items(reminders, key = { it.id }) { r ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(r.title, style = MaterialTheme.typography.titleMedium); Text("${r.jalaliDate} - ${r.time} - ${r.repeatType}"); Text(r.details) }
                    IconButton(onClick = { scope.launch { db.reminders().delete(r) } }) { Icon(Icons.Default.Delete, "حذف") }
                }
            }
        } }
    }
}

@Composable
private fun ReportsScreen(db: AppDatabase) {
    val staff by db.employees().observeAll().collectAsState(initial = emptyList())
    var department by remember { mutableStateOf("") }
    val report = staff.filter { department.isBlank() || it.department.contains(department, true) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("گزارش همکاران", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(department, { department = it }, Modifier.fillMaxWidth(), label = { Text("فیلتر بر اساس واحد سازمانی") })
        Text("تعداد کل: ${staff.size}")
        Text("تعداد در گزارش: ${report.size}")
        LazyColumn { items(report) { e ->
            ListItem(headlineContent = { Text(e.fullName) }, supportingContent = { Text("${e.department} | ${e.jobTitle} | ${e.personnelCode}") })
        } }
    }
}

@Composable
private fun BirthdaysScreen(db: AppDatabase) {
    val staff by db.employees().observeAll().collectAsState(initial = emptyList())
    val today = JalaliDates.monthDay(JalaliDates.today())
    val birthdays = staff.filter { JalaliDates.monthDay(it.birthDateJalali) == today && today != null }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("تولدهای امروز (${JalaliDates.today()})", style = MaterialTheme.typography.titleLarge)
        Text("تعداد: ${birthdays.size}")
        LazyColumn { items(birthdays) { e ->
            val age = JalaliDates.age(e.birthDateJalali)
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("تولد ${e.fullName}", style = MaterialTheme.typography.titleMedium)
                    Text(if (age != null) "تولد ${age} سالگی‌اش مبارک!" else "زادروزتان مبارک!")
                    Text("برای ارسال پیام: تولدت مبارک ${e.firstName} عزیز؛ ${if (age != null) "ورودت به ${age} سالگی مبارک." else "بهترین‌ها را برایت آرزو داریم."}")
                }
            }
        } }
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
            ch == '"' && quoted && i + 1 < text.length && text[i + 1] == '"' -> { cell.append('"'); i++ }
            ch == '"' -> quoted = !quoted
            ch == ',' && !quoted -> { row.add(cell.toString()); cell.clear() }
            (ch == '\n' || ch == '\r') && !quoted -> {
                row.add(cell.toString()); cell.clear()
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

private fun csvQuote(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

private suspend fun writeEmployeesCsv(context: Context, uri: Uri, staff: List<Employee>) = withContext(Dispatchers.IO) {
    val header = listOf("نام","نام خانوادگی","نام پدر","کد ملی","کد پرسنلی","شماره تماس","مدرک تحصیلی","رشته تحصیلی","سمت","واحد سازمانی","شهر محل تولد","تاریخ تولد شمسی","تاریخ استخدام شمسی")
    val rows = listOf(header) + staff.map { listOf(it.firstName,it.lastName,it.fatherName,it.nationalCode,it.personnelCode,it.phone,it.education,it.fieldOfStudy,it.jobTitle,it.department,it.birthCity,it.birthDateJalali,it.hireDateJalali) }
    context.contentResolver.openOutputStream(uri)!!.use { stream ->
        OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
            writer.write("\uFEFF")
            rows.forEach { writer.write(it.joinToString(",") { v -> csvQuote(v) } + "\r\n") }
        }
    }
}
