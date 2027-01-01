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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
        setContent {
            MaterialTheme {
                Teymooryar(db)
            }
        }
    }
}

private enum class Tab(val title: String) {
    STAFF("همکاران"),
    NOTES("یادداشت‌ها"),
    REMINDERS("یادآورها"),
    REPORTS("گزارش‌ها"),
    BIRTHDAYS("تولدها"),
    CALENDAR("تقویم")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Teymooryar(db: AppDatabase) {
    var tab by remember { mutableStateOf(Tab.STAFF) }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("تیموریار") },
                    actions = {
                        Text(
                            JalaliDates.today(),
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    Tab.values().forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = {
                                Icon(
                                    when (t) {
                                        Tab.STAFF -> Icons.Default.People
                                        Tab.NOTES -> Icons.Default.EditNote
                                        Tab.REMINDERS -> Icons.Default.Notifications
                                        Tab.REPORTS -> Icons.Default.Assessment
                                        Tab.BIRTHDAYS -> Icons.Default.Cake
                                        Tab.CALENDAR -> Icons.Default.CalendarMonth
                                    },
                                    contentDescription = null
                                )
                            },
                            label = { Text(t.title) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (tab) {
                    Tab.STAFF -> StaffScreen(db)
                    Tab.NOTES -> NotesScreen(db)
                    Tab.REMINDERS -> RemindersScreen(db)
                    Tab.REPORTS -> ReportsScreen(db)
                    Tab.BIRTHDAYS -> AdvancedBirthdaysScreen(db)
                    Tab.CALENDAR -> JalaliCalendarScreen()
                }
            }
        }
    }
}

@Composable
private fun StaffScreen(db: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val staff by db.employees()
        .observeAll()
        .collectAsState(initial = emptyList())

    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Employee?>(null) }
    var formOpen by remember { mutableStateOf(false) }

    val import = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openInputStream(uri)!!
                            .use { it.readBytes() }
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
                                hireDateJalali = c.getOrElse(13) { "" }.trim(),
                                workplace = c.getOrElse(14) { "" }.trim(),
                                maritalStatus = c.getOrElse(15) { "" }.trim(),
                                childrenCount = c.getOrElse(16) { "0" }
                                    .trim().toIntOrNull() ?: 0,
                                insuranceType = c.getOrElse(17) { "" }.trim(),
                                serviceRecord = c.getOrElse(18) { "" }.trim(),
                                isargariStatus = c.getOrElse(19) { "" }.trim(),
                                currentStatus = c.getOrElse(20) { "" }.trim(),
                                organizationalUnit = c.getOrElse(21) { "" }.trim(),
                                accountNumber = c.getOrElse(22) { "" }.trim(),
                                iban = c.getOrElse(23) { "" }.trim()
                            )

                            runCatching {
                                db.employees().insert(item)
                                imported++
                            }
                        }
                    }

                    Toast.makeText(
                        context,
                        "$imported ردیف وارد شد.",
                        Toast.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "خطا در خواندن فایل: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val export = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    writeEmployeesCsv(context, uri, staff)
                }.onSuccess {
                    Toast.makeText(
                        context,
                        "فایل خروجی ذخیره شد.",
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure {
                    Toast.makeText(
                        context,
                        "خطا در خروجی: ${it.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("جست‌وجوی نام، کد ملی، کد پرسنلی یا کد مدرسه")
            },
            singleLine = true
        )

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = {
                    selected = null
                    formOpen = true
                },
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
            ) {
                Text("ورود Excel/CSV")
            }

            OutlinedButton(
                onClick = {
                    export.launch("hamkaran.csv")
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("خروجی CSV")
            }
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

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { e ->
                Card(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected = e
                            formOpen = true
                        }
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                e.fullName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("کد ملی: ${e.nationalCode} | پرسنلی: ${e.personnelCode}")
                            Text("جنسیت: ${e.gender} | موبایل: ${e.phone}")
                            Text("مدرک: ${e.education} | رشته: ${e.fieldOfStudy}")
                            Text("سمت: ${e.jobTitle} | کد مدرسه: ${e.schoolCode}")
                            Text(
                                "تولد: ${e.birthDateJalali} | استخدام: ${e.hireDateJalali}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    db.employees().delete(e)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Delete, "حذف")
                        }
                    }
                }
            }
        }
    }

    if (formOpen) {
        EmployeeDetailsDialog(
            employee = selected,
            onDismiss = {
                formOpen = false
            },
            onSave = { item ->
                scope.launch {
                    try {
                        if (selected == null) {
                            db.employees().insert(item)
                        } else {
                            db.employees().update(
                                item.copy(id = selected!!.id)
                            )
                        }
                        formOpen = false
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            "خطا در ذخیره اطلاعات: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun NotesScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val notes by db.notes()
        .observeAll()
        .collectAsState(initial = emptyList())

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        OutlinedTextField(
            title,
            { title = it },
            Modifier.fillMaxWidth(),
            label = { Text("عنوان یادداشت") }
        )

        OutlinedTextField(
            body,
            { body = it },
            Modifier.fillMaxWidth(),
            label = { Text("متن یادداشت") },
            minLines = 3
        )

        Button(
            onClick = {
                if (title.isNotBlank()) {
                    scope.launch {
                        db.notes().insert(
                            Note(title = title, body = body)
                        )
                        title = ""
                        body = ""
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("ثبت یادداشت")
        }

        LazyColumn {
            items(notes, key = { it.id }) { n ->
                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                n.title,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(n.body)
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    db.notes().delete(n)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Delete, "حذف")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemindersScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val reminders by db.reminders()
        .observeAll()
        .collectAsState(initial = emptyList())

    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(JalaliDates.today()) }
    var time by remember { mutableStateOf("09:00") }
    var repeat by remember { mutableStateOf("یک‌بار") }

    Column(
        Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        OutlinedTextField(
            title,
            { title = it },
            Modifier.fillMaxWidth(),
            label = { Text("عنوان یادآور") }
        )

        OutlinedTextField(
            details,
            { details = it },
            Modifier.fillMaxWidth(),
            label = { Text("توضیحات") }
        )

        OutlinedTextField(
            date,
            { date = it },
            Modifier.fillMaxWidth(),
            label = { Text("تاریخ شمسی") }
        )

        OutlinedTextField(
            time,
            { time = it },
            Modifier.fillMaxWidth(),
            label = { Text("ساعت (مثلاً 09:30)") }
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
        ) {
            Text("ثبت یادآور")
        }

        LazyColumn {
            items(reminders, key = { it.id }) { r ->
                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                r.title,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("${r.jalaliDate} - ${r.time} - ${r.repeatType}")
                            Text(r.details)
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    db.reminders().delete(r)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Delete, "حذف")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsScreen(db: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val staff by db.employees()
        .observeAll()
        .collectAsState(initial = emptyList())

    var schoolCode by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var education by remember { mutableStateOf("") }
    var fieldOfStudy by remember { mutableStateOf("") }
    var jobTitle by remember { mutableStateOf("") }
    var workplace by remember { mutableStateOf("") }
    var currentStatus by remember { mutableStateOf("") }

    var birthFrom by remember { mutableStateOf("") }
    var birthTo by remember { mutableStateOf("") }
    var hireFrom by remember { mutableStateOf("") }
    var hireTo by remember { mutableStateOf("") }

    val selectedColumns = remember {
        mutableStateListOf<Int>().apply {
            addAll(XlsxReportWriter.columns.indices.filter {
                it != 22 && it != 23
            })
        }
    }

    var pendingReport by remember {
        mutableStateOf<List<Employee>>(emptyList())
    }
    var pendingColumns by remember {
        mutableStateOf<List<Int>>(emptyList())
    }

    val export = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver
                            .openOutputStream(uri)
                            ?: error("امکان ایجاد فایل وجود ندارد")

                        XlsxReportWriter.write(
                            output,
                            pendingReport,
                            pendingColumns
                        )
                    }

                    Toast.makeText(
                        context,
                        "فایل Excel با موفقیت ذخیره شد.",
                        Toast.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "خطا در ساخت گزارش: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun normalizeDate(value: String): String {
        return JalaliDates.asciiDigits(value)
            .replace('-', '/')
            .replace('.', '/')
            .trim()
    }

    fun dateMatches(
        value: String,
        from: String,
        to: String
    ): Boolean {
        val date = normalizeDate(value)
        val start = normalizeDate(from)
        val end = normalizeDate(to)

        if (start.isNotBlank()) {
            if (date.isBlank() || date < start) return false
        }

        if (end.isNotBlank()) {
            if (date.isBlank() || date > end) return false
        }

        return true
    }

    val report = staff.filter { e ->
        (schoolCode.isBlank() || e.schoolCode.contains(schoolCode.trim(), true)) &&
        (gender.isBlank() || e.gender.contains(gender.trim(), true)) &&
        (education.isBlank() || e.education.contains(education.trim(), true)) &&
        (fieldOfStudy.isBlank() || e.fieldOfStudy.contains(fieldOfStudy.trim(), true)) &&
        (jobTitle.isBlank() || e.jobTitle.contains(jobTitle.trim(), true)) &&
        (workplace.isBlank() || e.workplace.contains(workplace.trim(), true)) &&
        (currentStatus.isBlank() || e.currentStatus.contains(currentStatus.trim(), true)) &&
        dateMatches(e.birthDateJalali, birthFrom, birthTo) &&
        dateMatches(e.hireDateJalali, hireFrom, hireTo)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        Text(
            "گزارش‌ساز همکاران",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "فیلترهای گزارش",
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            schoolCode,
            { schoolCode = it },
            Modifier.fillMaxWidth(),
            label = { Text("کد مدرسه") },
            singleLine = true
        )

        OutlinedTextField(
            gender,
            { gender = it },
            Modifier.fillMaxWidth(),
            label = { Text("جنسیت؛ مثلاً مرد یا زن") },
            singleLine = true
        )

        OutlinedTextField(
            education,
            { education = it },
            Modifier.fillMaxWidth(),
            label = { Text("مدرک تحصیلی") },
            singleLine = true
        )

        OutlinedTextField(
            fieldOfStudy,
            { fieldOfStudy = it },
            Modifier.fillMaxWidth(),
            label = { Text("رشته تحصیلی") },
            singleLine = true
        )

        OutlinedTextField(
            jobTitle,
            { jobTitle = it },
            Modifier.fillMaxWidth(),
            label = { Text("سمت") },
            singleLine = true
        )

        OutlinedTextField(
            workplace,
            { workplace = it },
            Modifier.fillMaxWidth(),
            label = { Text("محل کار") },
            singleLine = true
        )

        OutlinedTextField(
            currentStatus,
            { currentStatus = it },
            Modifier.fillMaxWidth(),
            label = { Text("وضعیت جاری") },
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "محدوده تاریخ تولد شمسی",
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            birthFrom,
            { birthFrom = it },
            Modifier.fillMaxWidth(),
            label = { Text("از تاریخ تولد؛ مثال ۱۳۶۰/۰۱/۰۱") },
            singleLine = true
        )

        OutlinedTextField(
            birthTo,
            { birthTo = it },
            Modifier.fillMaxWidth(),
            label = { Text("تا تاریخ تولد؛ مثال ۱۳۷۰/۱۲/۲۹") },
            singleLine = true
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "محدوده تاریخ استخدام شمسی",
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            hireFrom,
            { hireFrom = it },
            Modifier.fillMaxWidth(),
            label = { Text("از تاریخ استخدام") },
            singleLine = true
        )

        OutlinedTextField(
            hireTo,
            { hireTo = it },
            Modifier.fillMaxWidth(),
            label = { Text("تا تاریخ استخدام") },
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "پیش‌نمایش گزارش",
                    style = MaterialTheme.typography.titleMedium
                )

                Text("تعداد کل همکاران: ${staff.size}")
                Text(
                    "تعداد افراد مطابق فیلترها: ${report.size}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "ستون‌های خروجی Excel",
                style = MaterialTheme.typography.titleMedium
            )

            TextButton(
                onClick = {
                    selectedColumns.clear()
                    selectedColumns.addAll(XlsxReportWriter.columns.indices)
                }
            ) {
                Text("انتخاب همه")
            }
        }

        Text(
            "ستون‌های شماره حساب و شبا به‌صورت پیش‌فرض انتخاب نشده‌اند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
        )

        XlsxReportWriter.columns.forEachIndexed { index, column ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (index in selectedColumns) {
                            selectedColumns.remove(index)
                        } else {
                            selectedColumns.add(index)
                        }
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = index in selectedColumns,
                    onCheckedChange = { checked ->
                        if (checked && index !in selectedColumns) {
                            selectedColumns.add(index)
                        } else if (!checked) {
                            selectedColumns.remove(index)
                        }
                    }
                )

                Text(
                    column.title,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                if (selectedColumns.isEmpty()) {
                    Toast.makeText(
                        context,
                        "حداقل یک ستون انتخاب کن.",
                        Toast.LENGTH_LONG
                    ).show()
                } else if (report.isEmpty()) {
                    Toast.makeText(
                        context,
                        "هیچ همکاری با این فیلترها پیدا نشد.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    pendingReport = report.toList()
                    pendingColumns = selectedColumns.sorted().toList()
                    export.launch("gozaresh_hamkaran.xlsx")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = selectedColumns.isNotEmpty() && report.isNotEmpty()
        ) {
            Icon(Icons.Default.FileDownload, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("ساخت و ذخیره فایل Excel")
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "پیش‌نمایش افراد گزارش",
            style = MaterialTheme.typography.titleMedium
        )

        report.take(30).forEach { e ->
            ListItem(
                headlineContent = { Text(e.fullName) },
                supportingContent = {
                    Text("${e.schoolCode} | ${e.jobTitle} | ${e.personnelCode}")
                }
            )
            HorizontalDivider()
        }

        if (report.size > 30) {
            Text(
                "برای نمایش کامل ${report.size} نفر، فایل Excel را بساز.",
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
private fun BirthdaysScreen(db: AppDatabase) {
    val staff by db.employees()
        .observeAll()
        .collectAsState(initial = emptyList())

    val today = JalaliDates.monthDay(JalaliDates.today())

    val birthdays = staff.filter {
        JalaliDates.monthDay(it.birthDateJalali) == today &&
            today != null
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Text(
            "تولدهای امروز (${JalaliDates.today()})",
            style = MaterialTheme.typography.titleLarge
        )

        Text("تعداد: ${birthdays.size}")

        LazyColumn {
            items(birthdays, key = { it.id }) { e ->
                val age = JalaliDates.age(e.birthDateJalali)

                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "تولد ${e.fullName}",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            if (age != null) {
                                "تولد ${age} سالگی‌اش مبارک!"
                            } else {
                                "زادروزتان مبارک!"
                            }
                        )

                        Text(
                            "برای ارسال پیام: تولدت مبارک ${e.firstName} عزیز؛ " +
                                if (age != null) {
                                    "ورودت به ${age} سالگی مبارک."
                                } else {
                                    "بهترین‌ها را برایت آرزو داریم."
                                }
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
            ch == '"' && quoted &&
                i + 1 < text.length &&
                text[i + 1] == '"' -> {
                cell.append('"')
                i++
            }

            ch == '"' -> {
                quoted = !quoted
            }

            ch == ',' && !quoted -> {
                row.add(cell.toString())
                cell.clear()
            }

            (ch == '\n' || ch == '\r') && !quoted -> {
                row.add(cell.toString())
                cell.clear()

                if (row.any { it.isNotEmpty() }) {
                    result.add(row)
                }

                row = mutableListOf()

                if (
                    ch == '\r' &&
                    i + 1 < text.length &&
                    text[i + 1] == '\n'
                ) {
                    i++
                }
            }

            else -> {
                cell.append(ch)
            }
        }

        i++
    }

    row.add(cell.toString())

    if (row.any { it.isNotEmpty() }) {
        result.add(row)
    }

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

    val rows = listOf(header) + staff.map {
        listOf(
            it.nationalCode,
            it.personnelCode,
            it.firstName,
            it.lastName,
            it.fatherName,
            it.gender,
            it.phone,
            it.education,
            it.fieldOfStudy,
            it.jobTitle,
            it.schoolCode,
            it.birthCity,
            it.birthDateJalali,
            it.hireDateJalali,
            it.workplace,
            it.maritalStatus,
            it.childrenCount.toString(),
            it.insuranceType,
            it.serviceRecord,
            it.isargariStatus,
            it.currentStatus,
            it.organizationalUnit,
            it.accountNumber,
            it.iban
        )
    }

    context.contentResolver
        .openOutputStream(uri)!!
        .use { stream ->
            OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                writer.write("\uFEFF")

                rows.forEach { row ->
                    writer.write(
                        row.joinToString(",") { value ->
                            csvQuote(value)
                        } + "\r\n"
                    )
                }
            }
        }
}
