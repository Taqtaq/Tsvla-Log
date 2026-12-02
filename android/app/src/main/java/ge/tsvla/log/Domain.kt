package ge.tsvla.log

import java.math.BigDecimal
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

object ShiftMath {
    private val clock = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT)
    fun minutes(text: String): Int {
        val t = LocalTime.parse(text, clock)
        return t.hour * 60 + t.minute
    }
    fun time(value: Int) = String.format(Locale.ROOT, "%02d:%02d", value / 60, value % 60)
    fun tetri(text: String): Long {
        val clean = text.trim().replace(',', '.')
        require(Regex("[0-9]{1,6}(?:[.][0-9]{1,2})?").matches(clean))
        return BigDecimal(clean).movePointRight(2).longValueExact()
    }
    fun amount(value: Long) = BigDecimal.valueOf(value, 2).toPlainString()
    data class Result(val minutes: Int, val wageTet: Long, val expectedTet: Long)
    fun calc(start: Int, end: Int, pause: Int, rate: Long, tips: Long): Result {
        require(start in 0..1439 && end in 0..1439 && start != end)
        val duration = (end - start + 1440) % 1440
        require(pause in 0 until duration && rate in 0..99_999_999L && tips in 0..99_999_999L)
        val paid = duration - pause
        val wage = (rate * paid + 30) / 60
        return Result(paid, wage, wage + tips)
    }
    fun csvText(raw: String): String {
        val first = raw.trimStart().firstOrNull()
        val safe = if (raw.firstOrNull() in listOf('\t','\r','\n') || first in listOf('=', '+', '-', '@')) "'" + raw else raw
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
