package ir.niooshablue.personalaccounting

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

private val faDigits = charArrayOf('۰','۱','۲','۳','۴','۵','۶','۷','۸','۹')
private val arDigits = charArrayOf('٠','١','٢','٣','٤','٥','٦','٧','٨','٩')

fun String.toEnglishDigits(): String = buildString {
    this@toEnglishDigits.forEach { ch ->
        val fa = faDigits.indexOf(ch)
        val ar = arDigits.indexOf(ch)
        append(when {
            fa >= 0 -> ('0'.code + fa).toChar()
            ar >= 0 -> ('0'.code + ar).toChar()
            else -> ch
        })
    }
}

fun String.toPersianDigits(): String = map { ch -> if (ch in '0'..'9') faDigits[ch - '0'] else ch }.joinToString("")
fun Long.formatAmount(): String = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(this).toPersianDigits()
fun String.amountValue(): Long = toEnglishDigits().filter(Char::isDigit).toLongOrNull() ?: 0L
fun String.formatAmountInput(): String = amountValue().takeIf { it > 0 }?.formatAmount().orEmpty()

object JalaliCalendar {
    data class Date(val year: Int, val month: Int, val day: Int) {
        fun label(): String = "%04d/%02d/%02d".format(Locale.US, year, month, day).toPersianDigits()
    }

    val monthNames = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

    fun fromMillis(millis: Long): Date {
        val c = GregorianCalendar().apply { timeInMillis = millis }
        return gregorianToJalali(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun toMillis(date: Date): Long {
        require(date.month in 1..12) { "ماه نامعتبر است" }
        require(date.day in 1..monthLength(date.year, date.month)) { "روز نامعتبر است" }
        val g = jalaliToGregorian(date.year, date.month, date.day)
        return GregorianCalendar().apply {
            clear()
            isLenient = false
            set(g[0], g[1] - 1, g[2], 12, 0, 0)
        }.timeInMillis
    }

    fun monthLength(year: Int, month: Int): Int {
        require(month in 1..12) { "ماه نامعتبر است" }
        return when {
            month <= 6 -> 31
            month <= 11 -> 30
            isLeap(year) -> 30
            else -> 29
        }
    }

    // Derive leap years from the same conversion used for dates. Mixing the
    // 2820-year arithmetic rule with this conversion misclassified 1403/1404.
    private fun isLeap(year: Int): Boolean {
        fun startOfYear(jy: Int): Long {
            val g = jalaliToGregorian(jy, 1, 1)
            return GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(g[0], g[1] - 1, g[2], 0, 0, 0)
            }.timeInMillis
        }
        return (startOfYear(year + 1) - startOfYear(year)) / 86_400_000L == 366L
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Date {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 + gd + gdm[gm - 1]
        val jy = -1595 + 33 * (days / 12053)
        days %= 12053
        var resultYear = jy + 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            resultYear += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) { jm = 1 + days / 31; jd = 1 + days % 31 }
        else { jm = 7 + (days - 186) / 30; jd = 1 + (days - 186) % 30 }
        return Date(resultYear, jm, jd)
    }

    private fun jalaliToGregorian(jyInput: Int, jm: Int, jd: Int): IntArray {
        val jy = jyInput + 1595
        var days = -355668 + 365 * jy + (jy / 33) * 8 + ((jy % 33) + 3) / 4 + jd + if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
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
        val salA = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > salA[gm]) { gd -= salA[gm]; gm++ }
        return intArrayOf(gy, gm, gd)
    }
}

fun Long.jalaliLabel(): String = JalaliCalendar.fromMillis(this).label()
