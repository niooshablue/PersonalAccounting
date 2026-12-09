package ir.niooshablue.personalaccounting

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class PersianUtilsTest {
    @Test fun `Persian and Arabic digits are normalized`() {
        assertEquals("1234567890", "۱۲۳۴۵۶۷۸۹۰".toEnglishDigits())
        assertEquals("1234567890", "١٢٣٤٥٦٧٨٩٠".toEnglishDigits())
    }

    @Test fun `amount is formatted in groups of three`() {
        assertEquals("۱٬۲۳۴٬۵۶۷", 1_234_567L.formatAmount().replace(',', '٬'))
        assertEquals(1_234_567L, "۱٬۲۳۴٬۵۶۷ تومان".amountValue())
        assertEquals("۱۲,۳۴۵", "۱۲۳۴۵".formatAmountInput())
        assertEquals("", "".formatAmountInput())
    }

    @Test fun `Nowruz and leap Esfand correspond to known Gregorian dates`() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tehran"))
            assertEquals(JalaliCalendar.Date(1403, 1, 1), JalaliCalendar.fromMillis(localDate(2024, 3, 20)))
            assertEquals(JalaliCalendar.Date(1403, 12, 30), JalaliCalendar.fromMillis(localDate(2025, 3, 20)))
            assertEquals(JalaliCalendar.Date(1404, 1, 1), JalaliCalendar.fromMillis(localDate(2025, 3, 21)))
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test fun `Jalali conversion round trips across month boundaries in multiple timezones`() {
        val original = TimeZone.getDefault()
        try {
            listOf("UTC", "Asia/Tehran", "America/Los_Angeles", "Pacific/Kiritimati").forEach { zone ->
                TimeZone.setDefault(TimeZone.getTimeZone(zone))
                for (year in 1390..1410) {
                    for (month in 1..12) {
                        listOf(1, JalaliCalendar.monthLength(year, month)).forEach { day ->
                            val date = JalaliCalendar.Date(year, month, day)
                            assertEquals("$date in $zone", date, JalaliCalendar.fromMillis(JalaliCalendar.toMillis(date)))
                        }
                    }
                }
            }
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test fun `Esfand length follows date conversion leap years`() {
        assertEquals(30, JalaliCalendar.monthLength(1399, 12))
        assertEquals(29, JalaliCalendar.monthLength(1400, 12))
        assertEquals(30, JalaliCalendar.monthLength(1403, 12))
        assertEquals(29, JalaliCalendar.monthLength(1404, 12))
        assertEquals(31, JalaliCalendar.monthLength(1403, 1))
        assertEquals(30, JalaliCalendar.monthLength(1402, 7))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `Esfand 30 is rejected in a common year`() {
        JalaliCalendar.toMillis(JalaliCalendar.Date(1404, 12, 30))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `month outside calendar is rejected`() {
        JalaliCalendar.toMillis(JalaliCalendar.Date(1403, 13, 1))
    }

    private fun localDate(year: Int, month: Int, day: Int): Long = GregorianCalendar().apply {
        clear()
        set(year, month - 1, day, 12, 0, 0)
    }.timeInMillis
}
