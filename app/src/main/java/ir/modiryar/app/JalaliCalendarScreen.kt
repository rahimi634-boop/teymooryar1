
package ir.modiryar.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.TimeZone

private val jalaliMonthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد",
    "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر",
    "دی", "بهمن", "اسفند"
)

private val jalaliWeekDays = listOf(
    "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه",
    "چهارشنبه", "پنجشنبه", "جمعه"
)

private fun jalaliToGregorian(
    jalaliYear: Int,
    jalaliMonth: Int,
    jalaliDay: Int
): IntArray {
    var jy = jalaliYear + 1595

    var days = -355668 +
        365 * jy +
        (jy / 33) * 8 +
        ((jy % 33 + 3) / 4) +
        jalaliDay

    days += if (jalaliMonth < 7) {
        (jalaliMonth - 1) * 31
    } else {
        (jalaliMonth - 7) * 30 + 186
    }

    var gy = 400 * (days / 146097)
    days %= 146097

    if (days > 36524) {
        gy += 100 * ((days - 1) / 36524)
        days = (days - 1) % 36524
        if (days >= 365) days++
    }

    gy += 4 * (days / 1461)
    days %= 1461

    if (days > 365) {
        gy += (days - 1) / 365
        days = (days - 1) % 365
    }

    var gd = days + 1
    val leap = gy % 4 == 0 &&
        (gy % 100 != 0 || gy % 400 == 0)

    val monthLengths = intArrayOf(
        0, 31, if (leap) 29 else 28,
        31, 30, 31, 30, 31, 31, 30, 31, 30, 31
    )

    var gm = 1
    while (gm <= 12 && gd > monthLengths[gm]) {
        gd -= monthLengths[gm]
        gm++
    }

    return intArrayOf(gy.toInt(), gm, gd.toInt())
}

private fun gregorianCalendar(
    jalaliYear: Int,
    jalaliMonth: Int,
    jalaliDay: Int = 1
): Calendar {
    val date = jalaliToGregorian(
        jalaliYear,
        jalaliMonth,
        jalaliDay
    )

    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(date[0], date[1] - 1, date[2])
    }
}

private fun jalaliMonthLength(year: Int, month: Int): Int {
    val first = gregorianCalendar(year, month, 1)
    val nextYear = if (month == 12) year + 1 else year
    val nextMonth = if (month == 12) 1 else month + 1
    val next = gregorianCalendar(nextYear, nextMonth, 1)

    val difference = next.timeInMillis - first.timeInMillis
    return (difference / (24L * 60L * 60L * 1000L)).toInt()
}

private fun persianDigits(value: Int): String {
    val digits = "۰۱۲۳۴۵۶۷۸۹"
    return value.toString().map {
        if (it in '0'..'9') digits[it - '0'] else it
    }.joinToString("")
}

@Composable
fun JalaliCalendarScreen() {
    val todayString = remember { JalaliDates.today() }
    val todayParts = remember(todayString) {
        todayString.split("/").mapNotNull { it.toIntOrNull() }
    }

    val todayYear = todayParts.getOrElse(0) { 1400 }
    val todayMonth = todayParts.getOrElse(1) { 1 }
    val todayDay = todayParts.getOrElse(2) { 1 }

    var selectedYear by remember {
        mutableStateOf(todayYear)
    }
    var selectedMonth by remember {
        mutableStateOf(todayMonth)
    }
    var yearInput by remember {
        mutableStateOf(todayYear.toString())
    }
    var monthInput by remember {
        mutableStateOf(todayMonth.toString())
    }

    val daysInMonth = remember(selectedYear, selectedMonth) {
        jalaliMonthLength(selectedYear, selectedMonth)
    }

    // در تقویم شمسی، شنبه اولین روز هفته است.
    val firstWeekday = remember(selectedYear, selectedMonth) {
        gregorianCalendar(selectedYear, selectedMonth)
            .get(Calendar.DAY_OF_WEEK) % 7
    }

    val calendarCells = remember(
        selectedYear,
        selectedMonth,
        daysInMonth,
        firstWeekday
    ) {
        List(firstWeekday) { 0 } + (1..daysInMonth).toList()
    }

    fun changeMonth(amount: Int) {
        var newYear = selectedYear
        var newMonth = selectedMonth + amount

        if (newMonth > 12) {
            newMonth = 1
            newYear++
        } else if (newMonth < 1) {
            newMonth = 12
            newYear--
        }

        selectedYear = newYear
        selectedMonth = newMonth
        yearInput = newYear.toString()
        monthInput = newMonth.toString()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "تقویم شمسی",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${jalaliMonthNames[selectedMonth - 1]} ${persianDigits(selectedYear)}",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { changeMonth(-1) }) {
                        Text("ماه قبل")
                    }

                    TextButton(
                        onClick = {
                            selectedYear = todayYear
                            selectedMonth = todayMonth
                            yearInput = todayYear.toString()
                            monthInput = todayMonth.toString()
                        }
                    ) {
                        Text("امروز")
                    }

                    TextButton(onClick = { changeMonth(1) }) {
                        Text("ماه بعد")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "رفتن مستقیم به ماه و سال",
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = monthInput,
                onValueChange = {
                    monthInput = JalaliDates.asciiDigits(it)
                        .filter { ch -> ch in '0'..'9' }
                        .take(2)
                },
                label = { Text("ماه (۱ تا ۱۲)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )

            OutlinedTextField(
                value = yearInput,
                onValueChange = {
                    yearInput = JalaliDates.asciiDigits(it)
                        .filter { ch -> ch in '0'..'9' }
                        .take(4)
                },
                label = { Text("سال") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        Button(
            onClick = {
                val year = yearInput.toIntOrNull()
                val month = monthInput.toIntOrNull()

                if (
                    year != null &&
                    year in 1..3000 &&
                    month != null &&
                    month in 1..12
                ) {
                    selectedYear = year
                    selectedMonth = month
                    yearInput = year.toString()
                    monthInput = month.toString()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("نمایش تاریخ انتخابی")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            jalaliWeekDays.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(calendarCells) { day ->
                if (day == 0) {
                    Spacer(modifier = Modifier.height(44.dp))
                } else {
                    val isToday =
                        selectedYear == todayYear &&
                        selectedMonth == todayMonth &&
                        day == todayDay

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        colors = androidx.compose.material3.CardDefaults
                            .cardColors(
                                containerColor = if (isToday) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = persianDigits(day),
                                color = if (isToday) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = if (isToday) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
