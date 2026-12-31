
package ir.modiryar.app

import com.ibm.icu.util.Calendar
import com.ibm.icu.util.PersianCalendar

object JalaliDates {

    fun today(): String {
        val c = PersianCalendar()
        return "%04d/%02d/%02d".format(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun asciiDigits(value: String): String = value.map {
        when (it) {
            in '۰'..'۹' -> ('0'.code + it.code - '۰'.code).toChar()
            in '٠'..'٩' -> ('0'.code + it.code - '٠'.code).toChar()
            else -> it
        }
    }.joinToString("")

    fun monthDay(value: String): String? {
        val p = asciiDigits(value).split('/', '-', '.')
        if (p.size != 3) return null

        val m = p[1].toIntOrNull() ?: return null
        val d = p[2].toIntOrNull() ?: return null

        if (m !in 1..12 || d !in 1..31) return null
        return "%02d/%02d".format(m, d)
    }

    fun age(value: String): Int? {
        val p = asciiDigits(value).split('/', '-', '.')
        if (p.size != 3) return null

        val y = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        val d = p[2].toIntOrNull() ?: return null

        val now = PersianCalendar()
        var result = now.get(Calendar.YEAR) - y

        val nm = now.get(Calendar.MONTH) + 1
        val nd = now.get(Calendar.DAY_OF_MONTH)

        if (nm < m || (nm == m && nd < d)) result--

        return result.takeIf {
            it >= 0 && m in 1..12 && d in 1..31
        }
    }

    fun isBirthday(value: String): Boolean =
        monthDay(value) == monthDay(today())
}
