
package ir.modiryar.app

import java.util.Calendar
import java.util.TimeZone

object JalaliDates {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun today(): String {
        val calendar = Calendar.getInstance(TimeZone.getDefault())
        val jalali = gregorianToJalali(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        return "%04d/%02d/%02d".format(
            jalali[0], jalali[1], jalali[2]
        )
    }

    fun asciiDigits(value: String): String {
        return value.map {
            when (it) {
                in '۰'..'۹' ->
                    ('0'.code + it.code - '۰'.code).toChar()
                in '٠'..'٩' ->
                    ('0'.code + it.code - '٠'.code).toChar()
                else -> it
            }
        }.joinToString("")
    }

    fun monthDay(value: String): String? {
        val p = parse(value) ?: return null
        val month = p[1]
        val day = p[2]
        if (month !in 1..12) return null
        if (day !in 1..monthLength(p[0], month)) return null
        return "%02d/%02d".format(month, day)
    }

    fun age(value: String): Int? {
        val p = parse(value) ?: return null
        val year = p[0]
        val month = p[1]
        val day = p[2]
        if (!isValid(year, month, day)) return null

        val now = parse(today()) ?: return null
        var result = now[0] - year

        if (now[1] < month ||
            (now[1] == month && now[2] < day)
        ) {
            result--
        }

        return result.takeIf { it >= 0 }
    }

    fun isBirthday(value: String): Boolean {
        return monthDay(value) != null &&
            monthDay(value) == monthDay(today())
    }

    // تعداد روز باقی‌مانده تا تولد بعدی
    fun daysUntilBirthday(value: String): Int? {
        val birth = parse(value) ?: return null
        val todayParts = parse(today()) ?: return null

        val birthMonth = birth[1]
        val birthDay = birth[2]

        if (birthMonth !in 1..12 || birthDay !in 1..31) {
            return null
        }

        val currentYear = todayParts[0]
        val todayDate = jalaliDateToUtc(
            todayParts[0], todayParts[1], todayParts[2]
        )

        var targetYear = currentYear
        var targetDay = minOf(
            birthDay,
            monthLength(targetYear, birthMonth)
        )

        var targetDate = jalaliDateToUtc(
            targetYear, birthMonth, targetDay
        )

        if (targetDate.timeInMillis < todayDate.timeInMillis) {
            targetYear++
            targetDay = minOf(
                birthDay,
                monthLength(targetYear, birthMonth)
            )
            targetDate = jalaliDateToUtc(
                targetYear, birthMonth, targetDay
            )
        }

        return ((targetDate.timeInMillis -
            todayDate.timeInMillis) / DAY_MS).toInt()
    }

    // سن فرد در تولد بعدی
    fun ageAtNextBirthday(value: String): Int? {
        val birth = parse(value) ?: return null
        val remaining = daysUntilBirthday(value) ?: return null
        val currentAge = age(value) ?: return null

        return if (remaining == 0) {
            currentAge
        } else {
            val todayParts = parse(today()) ?: return null
            val nextYear = todayParts[0] +
                if (birth[1] < todayParts[1] ||
                    (birth[1] == todayParts[1] &&
                        birth[2] < todayParts[2])
                ) 1 else 0

            nextYear - birth[0]
        }
    }

    private fun parse(value: String): IntArray? {
        val p = asciiDigits(value.trim())
            .split('/', '-', '.')
        if (p.size != 3) return null

        val year = p[0].toIntOrNull() ?: return null
        val month = p[1].toIntOrNull() ?: return null
        val day = p[2].toIntOrNull() ?: return null

        return intArrayOf(year, month, day)
    }

    private fun isValid(
        year: Int,
        month: Int,
        day: Int
    ): Boolean {
        return year > 0 &&
            month in 1..12 &&
            day in 1..monthLength(year, month)
    }

    private fun monthLength(year: Int, month: Int): Int {
        if (month !in 1..12) return 0
        if (month <= 6) return 31
        if (month <= 11) return 30

        val start = jalaliDateToUtc(year, 12, 1)
        val next = jalaliDateToUtc(year + 1, 1, 1)
        return ((next.timeInMillis - start.timeInMillis) /
            DAY_MS).toInt()
    }

    private fun jalaliDateToUtc(
        year: Int,
        month: Int,
        day: Int
    ): Calendar {
        val date = jalaliToGregorian(year, month, day)
        return Calendar.getInstance(
            TimeZone.getTimeZone("UTC")
        ).apply {
            clear()
            set(date[0], date[1] - 1, date[2])
        }
    }

    private fun jalaliToGregorian(
        jyInput: Int,
        jm: Int,
        jd: Int
    ): IntArray {
        val jy = jyInput + 1595

        var days = -355668 +
            365 * jy +
            (jy / 33) * 8 +
            ((jy % 33 + 3) / 4) +
            jd

        days += if (jm < 7) {
            (jm - 1) * 31
        } else {
            (jm - 7) * 30 + 186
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

        val lengths = intArrayOf(
            0, 31, if (leap) 29 else 28,
            31, 30, 31, 30, 31, 31, 30, 31, 30, 31
        )

        var gm = 1
        while (gm <= 12 && gd > lengths[gm]) {
            gd -= lengths[gm]
            gm++
        }

        return intArrayOf(gy.toInt(), gm, gd.toInt())
    }

    private fun gregorianToJalali(
        gy: Int,
        gm: Int,
        gd: Int
    ): IntArray {
        val gDays = intArrayOf(
            0, 31, 59, 90, 120, 151,
            181, 212, 243, 273, 304, 334
        )

        var jy = if (gy > 1600) 979 else 0
        val year = if (gy > 1600) gy - 1600 else gy - 621
        val gy2 = if (gm > 2) year + 1 else year

        var days = 365 * year +
            (gy2 + 3) / 4 -
            (gy2 + 99) / 100 +
            (gy2 + 399) / 400 -
            80 + gd + gDays[gm - 1]

        jy += 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461

        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }

        val jm: Int
        val jd: Int

        if (days < 186) {
            jm = 1 + days / 31
            jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30
            jd = 1 + (days - 186) % 30
        }

        return intArrayOf(jy, jm, jd)
    }
}
