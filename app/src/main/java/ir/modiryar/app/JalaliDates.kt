
package ir.modiryar.app

import java.util.Calendar
import java.util.TimeZone

object JalaliDates {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun today(): String {
        val c = Calendar.getInstance()
        val j = gregorianToJalali(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        )
        return format(j[0], j[1], j[2])
    }

    fun asciiDigits(value: String): String =
        value.map {
            when (it) {
                in '۰'..'۹' -> ('0'.code + it.code - '۰'.code).toChar()
                in '٠'..'٩' -> ('0'.code + it.code - '٠'.code).toChar()
                else -> it
            }
        }.joinToString("")

    fun monthDay(value: String): String? {
        val p = parse(value) ?: return null
        if (!isValid(p[0], p[1], p[2])) return null
        return "%02d/%02d".format(p[1], p[2])
    }

    fun age(value: String): Int? {
        val b = parse(value) ?: return null
        if (!isValid(b[0], b[1], b[2])) return null
        val n = parse(today()) ?: return null

        var result = n[0] - b[0]
        if (n[1] < b[1] || (n[1] == b[1] && n[2] < b[2])) {
            result--
        }
        return result.takeIf { it >= 0 }
    }

    fun isBirthday(value: String): Boolean =
        monthDay(value) != null && monthDay(value) == monthDay(today())

    fun daysUntilBirthday(value: String): Int? {
        val b = parse(value) ?: return null
        if (!isValid(b[0], b[1], b[2])) return null

        val n = parse(today()) ?: return null
        var year = n[0]
        var day = minOf(b[2], monthLength(year, b[1]))

        var target = jalaliDateToUtc(year, b[1], day)
        val current = jalaliDateToUtc(n[0], n[1], n[2])

        if (target.timeInMillis < current.timeInMillis) {
            year++
            day = minOf(b[2], monthLength(year, b[1]))
            target = jalaliDateToUtc(year, b[1], day)
        }

        return ((target.timeInMillis - current.timeInMillis) / DAY_MS).toInt()
    }

    fun nextBirthdayDate(value: String): String? {
        val b = parse(value) ?: return null
        if (!isValid(b[0], b[1], b[2])) return null

        val n = parse(today()) ?: return null
        var year = n[0]
        var day = minOf(b[2], monthLength(year, b[1]))

        var target = jalaliDateToUtc(year, b[1], day)
        val current = jalaliDateToUtc(n[0], n[1], n[2])

        if (target.timeInMillis < current.timeInMillis) {
            year++
            day = minOf(b[2], monthLength(year, b[1]))
        }

        return format(year, b[1], day)
    }

    fun ageAtNextBirthday(value: String): Int? {
        val b = parse(value) ?: return null
        val next = nextBirthdayDate(value) ?: return null
        val n = parse(next) ?: return null
        return (n[0] - b[0]).takeIf { it >= 0 }
    }

    fun daysFromToday(date: String): Int? {
        val p = parse(date) ?: return null
        if (!isValid(p[0], p[1], p[2])) return null
        val n = parse(today()) ?: return null

        val a = jalaliDateToUtc(n[0], n[1], n[2])
        val b = jalaliDateToUtc(p[0], p[1], p[2])
        return ((b.timeInMillis - a.timeInMillis) / DAY_MS).toInt()
    }

    fun formatDate(year: Int, month: Int, day: Int): String =
        format(year, month, day)

    private fun format(year: Int, month: Int, day: Int): String =
        "%04d/%02d/%02d".format(year, month, day)

    private fun parse(value: String): IntArray? {
        val p = asciiDigits(value.trim()).split('/', '-', '.')
        if (p.size != 3) return null
        val y = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        val d = p[2].toIntOrNull() ?: return null
        return intArrayOf(y, m, d)
    }

    private fun isValid(year: Int, month: Int, day: Int): Boolean =
        year > 0 && month in 1..12 && day in 1..monthLength(year, month)

    private fun monthLength(year: Int, month: Int): Int {
        if (month !in 1..12) return 0
        if (month <= 6) return 31
        if (month <= 11) return 30

        val a = jalaliDateToUtc(year, 12, 1)
        val b = jalaliDateToUtc(year + 1, 1, 1)
        return ((b.timeInMillis - a.timeInMillis) / DAY_MS).toInt()
    }

    private fun jalaliDateToUtc(year: Int, month: Int, day: Int): Calendar {
        val g = jalaliToGregorian(year, month, day)
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(g[0], g[1] - 1, g[2])
        }
    }

    private fun jalaliToGregorian(
        jyInput: Int,
        jm: Int,
        jd: Int
    ): IntArray {
        val jy = jyInput + 1595
        var days = -355668 + 365 * jy +
            (jy / 33) * 8 + ((jy % 33 + 3) / 4) + jd

        days += if (jm < 7) (jm - 1) * 31
        else (jm - 7) * 30 + 186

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
        val leap = gy % 4 == 0 && (gy % 100 != 0 || gy % 400 == 0)
        val lengths = intArrayOf(
            0, 31, if (leap) 29 else 28, 31, 30, 31,
            30, 31, 31, 30, 31, 30, 31
        )

        var gm = 1
        while (gm <= 12 && gd > lengths[gm]) {
            gd -= lengths[gm]
            gm++
        }
        return intArrayOf(gy.toInt(), gm, gd.toInt())
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): IntArray {
        val gDays = intArrayOf(
            0, 31, 59, 90, 120, 151,
            181, 212, 243, 273, 304, 334
        )

        var jy = if (gy > 1600) 979 else 0
        val year = if (gy > 1600) gy - 1600 else gy - 621
        val gy2 = if (gm > 2) year + 1 else year

        var days = 365 * year +
            (gy2 + 3) / 4 - (gy2 + 99) / 100 +
            (gy2 + 399) / 400 - 80 + gd + gDays[gm - 1]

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
