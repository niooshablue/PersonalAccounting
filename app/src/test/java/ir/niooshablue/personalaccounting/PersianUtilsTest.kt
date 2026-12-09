package ir.niooshablue.personalaccounting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PersianUtilsTest {
    @Test fun `Persian and Arabic digits are normalized`() {
        assertEquals("1234567890", "۱۲۳۴۵۶۷۸۹۰".toEnglishDigits())
        assertEquals("1234567890", "١٢٣٤٥٦٧٨٩٠".toEnglishDigits())
    }

    @Test fun `amount is formatted in groups of three`() {
        assertEquals("۱٬۲۳۴٬۵۶۷", 1_234_567L.formatAmount().replace(',', '٬'))
        assertEquals(1_234_567L, "۱٬۲۳۴٬۵۶۷ تومان".amountValue())
    }

    @Test fun `Nowruz 1403 converts correctly`() {
        val millis = utcDate(2024, 3, 20)
        assertEquals(JalaliCalendar.Date(1403, 1, 1), JalaliCalendar.fromMillis(millis))
        assertEquals(JalaliCalendar.Date(1403, 1, 1), JalaliCalendar.fromMillis(JalaliCalendar.toMillis(JalaliCalendar.Date(1403, 1, 1))))
    }

    @Test fun `Jalali conversion round trips across month boundaries`() {
        listOf(
            JalaliCalendar.Date(1399, 12, 30),
            JalaliCalendar.Date(1400, 1, 1),
            JalaliCalendar.Date(1402, 12, 29),
            JalaliCalendar.Date(1403, 7, 1),
            JalaliCalendar.Date(1404, 1, 1)
        ).forEach { date -> assertEquals(date, JalaliCalendar.fromMillis(JalaliCalendar.toMillis(date))) }
    }

    @Test fun `Esfand length follows leap years`() {
        assertEquals(30, JalaliCalendar.monthLength(1399, 12))
        assertEquals(29, JalaliCalendar.monthLength(1400, 12))
        assertTrue(JalaliCalendar.monthLength(1403, 1) == 31)
        assertFalse(JalaliCalendar.monthLength(1402, 7) == 31)
    }

    private fun utcDate(year: Int, month: Int, day: Int): Long = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear(); set(year, month - 1, day, 12, 0, 0)
    }.timeInMillis
}
