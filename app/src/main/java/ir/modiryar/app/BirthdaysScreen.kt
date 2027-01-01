package ir.modiryar.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.modiryar.app.data.AppDatabase
import ir.modiryar.app.data.Employee

private data class BirthdayItem(
    val employee: Employee,
    val daysLeft: Int,
    val nextDate: String,
    val nextAge: Int?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedBirthdaysScreen(db: AppDatabase) {
    val staff by db.employees()
        .observeAll()
        .collectAsState(initial = emptyList())

    val today = JalaliDates.today()

    var filter by remember { mutableStateOf("امروز") }
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today) }

    val filters = listOf(
        "امروز",
        "۷ روز",
        "۱۵ روز",
        "۳۰ روز",
        "بازه دلخواه"
    )

    val customStart = JalaliDates.daysFromToday(startDate)
    val customEnd = JalaliDates.daysFromToday(endDate)

    val customRangeValid =
        customStart != null &&
        customEnd != null &&
        customStart >= 0 &&
        customEnd >= customStart

    val birthdayItems = staff.mapNotNull { employee ->
        val days = JalaliDates.daysUntilBirthday(
            employee.birthDateJalali
        ) ?: return@mapNotNull null

        val nextDate = JalaliDates.nextBirthdayDate(
            employee.birthDateJalali
        ) ?: return@mapNotNull null

        BirthdayItem(
            employee = employee,
            daysLeft = days,
            nextDate = nextDate,
            nextAge = JalaliDates.ageAtNextBirthday(
                employee.birthDateJalali
            )
        )
    }.filter { item ->
        when (filter) {
            "امروز" -> item.daysLeft == 0
            "۷ روز" -> item.daysLeft in 0..7
            "۱۵ روز" -> item.daysLeft in 0..15
            "۳۰ روز" -> item.daysLeft in 0..30
            "بازه دلخواه" -> {
                customRangeValid &&
                    item.daysLeft in customStart!!..customEnd!!
            }
            else -> false
        }
    }.sortedWith(
        compareBy<BirthdayItem> { it.daysLeft }
            .thenBy { it.employee.firstName }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Text(
            "مدیریت تولد همکاران",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(4.dp))

        Text(
            "امروز: $today",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "انتخاب بازه نمایش",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filters.take(3).forEach { value ->
                FilterChip(
                    selected = filter == value,
                    onClick = { filter = value },
                    label = { Text(value) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filters.drop(3).forEach { value ->
                FilterChip(
                    selected = filter == value,
                    onClick = { filter = value },
                    label = { Text(value) }
                )
            }
        }

        if (filter == "بازه دلخواه") {
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = startDate,
                onValueChange = { startDate = it },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("از تاریخ شمسی")
                },
                placeholder = {
                    Text("۱۴۰۵/۰۱/۰۱")
                },
                singleLine = true
            )

            OutlinedTextField(
                value = endDate,
                onValueChange = { endDate = it },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("تا تاریخ شمسی")
                },
                placeholder = {
                    Text("۱۴۰۵/۱۲/۲۹")
                },
                singleLine = true
            )

            if (!customRangeValid) {
                Text(
                    "تاریخ‌ها را معتبر وارد کن؛ تاریخ پایان باید بعد از تاریخ شروع و هر دو از امروز به بعد باشند.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    "نتیجه جست‌وجو",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    "تعداد تولدها: ${birthdayItems.size}",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    "تعداد کل همکاران: ${staff.size}"
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (birthdayItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text(
                    if (filter == "بازه دلخواه" && !customRangeValid) {
                        "ابتدا بازه تاریخ را اصلاح کن."
                    } else {
                        "در این بازه تولدی ثبت نشده است."
                    },
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    birthdayItems,
                    key = { it.employee.id }
                ) { item ->
                    val employee = item.employee

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                employee.fullName,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                "تاریخ تولد بعدی: ${item.nextDate}"
                            )

                            Text(
                                when (item.daysLeft) {
                                    0 -> "امروز روز تولد این همکار است."
                                    1 -> "فردا تولد این همکار است."
                                    else -> "${item.daysLeft} روز تا تولد باقی مانده است."
                                },
                                color = if (item.daysLeft == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )

                            if (item.nextAge != null) {
                                Text(
                                    "سن در تولد پیش‌رو: ${item.nextAge} سال"
                                )
                            }

                            if (employee.phone.isNotBlank()) {
                                Text(
                                    "موبایل: ${employee.phone}"
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            Text(
                                if (item.daysLeft == 0) {
                                    "متن پیشنهادی: تولدت مبارک ${employee.firstName} عزیز؛ بهترین‌ها را برایت آرزو داریم."
                                } else {
                                    "متن پیشنهادی: ${employee.firstName} عزیز، پیشاپیش تولدت مبارک."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}
