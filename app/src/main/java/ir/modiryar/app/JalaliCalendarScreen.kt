
package ir.modiryar.app

import android.icu.util.PersianCalendar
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
import java.util.Locale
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

private fun persianCalendar(
    year: Int,
    month: Int,
    day: Int = 1
): PersianCalendar {
    return PersianCalendar(
        TimeZone.getDefault(),
        Locale("fa", "IR")
    ).apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
    }
}

private fun persianDigits(value: Int): String {
    val digits = "۰۱۲۳۴۵۶۷۸۹"
    return value.toString().map {
        if (it in '0'..'9') digits[it - '0'] else it
    }.joinToString("")
}

@Composable
fun JalaliCalendarScreen() {
    val today = remember {
        PersianCalendar(
            TimeZone.getDefault(),
            Locale("fa", "IR")
        )
    }

    var selectedYear by remember {
        mutableStateOf(today.get(Calendar.YEAR))
    }

    var selectedMonth by remember {
        mutableStateOf(today.get(Calendar.MONTH) + 1)
    }

    var yearInput by remember {
        mutableStateOf(today.get(Calendar.YEAR).toString())
    }

    var monthInput by remember {
        mutableStateOf((today.get(Calendar.MONTH) + 1).toString())
    }

    val todayYear = today.get(Calendar.YEAR)
    val todayMonth = today.get(Calendar.MONTH) + 1
    val todayDay = today.get(Calendar.DAY_OF_MONTH)

    val firstDay = remember(selectedYear, selectedMonth) {
        persianCalendar(selectedYear, selectedMonth)
    }

    val daysInMonth = remember(selectedYear, selectedMonth) {
        firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // شنبه اولین روز هفته است.
    val firstWeekday = remember(selectedYear, selectedMonth) {
        firstDay.get(Calendar.DAY_OF_WEEK) % 7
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
                val y = yearInput.toIntOrNull()
                val m = monthInput.toIntOrNull()

                if (
                    y != null &&
                    y in 1..3000 &&
                    m != null &&
                    m in 1..12
                ) {
                    selectedYear = y
                    selectedMonth = m
                    yearInput = y.toString()
                    monthInput = m.toString()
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
