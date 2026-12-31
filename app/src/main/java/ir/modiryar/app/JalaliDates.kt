
package ir.modiryar.app

import java.util.Calendar
import java.util.TimeZone

object JalaliDates {

    fun today(): String {
        val calendar = Calendar.getInstance(TimeZone.getDefault())

        val gy = calendar.get(Calendar.YEAR)
        val gm = calendar.get(Calendar.MONTH) + 1
        val gd = calendar.get(Calendar.DAY_OF_MONTH)

        val jalali = gregorianToJalali(gy, gm, gd)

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
        val p = asciiDigits(value).split('/', '-', '.')
        if (p.size != 3) return null

        val month = p[1].toIntOrNull() ?: return null
        val day = p[2].toIntOrNull() ?: return null

        if (month !in 1..12) return null

        val maxDay = if (month <= 6) 31 else 30
        if (day !in 1..maxDay) return null

        return "%02d/%02d".format(month, day)
    }

    fun age(value: String): Int? {
        val p = asciiDigits(value).split('/', '-', '.')
        if (p.size != 3) return null

        val year = p[0].toIntOrNull() ?: return null
        val month = p[1].toIntOrNull() ?: return null
        val day = p[2].toIntOrNull() ?: return null

        if (month !in 1..12) return null
        if (day !in 1..if (month <= 6) 31 else 30) return null

        val now = today().split("/")
        val currentYear = now[0].toInt()
        val currentMonth = now[1].toInt()
        val currentDay = now[2].toInt()

        var result = currentYear - year

        if (currentMonth < month ||
            (currentMonth == month && currentDay < day)
        ) {
            result--
        }

        return result.takeIf { it >= 0 }
    }

    fun isBirthday(value: String): Boolean {
        return monthDay(value) == monthDay(today())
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
