package com.jibyar.app

import com.jibyar.app.core.JalaliCalendar
import com.jibyar.app.core.JalaliDate
import com.jibyar.app.core.Persian
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JalaliCalendarTest {

    @Test
    fun gregorianToJalali_knownDates() {
        assertEquals(JalaliDate(1405, 10, 10), JalaliCalendar.fromGregorian(2026, 12, 31))
        assertEquals(JalaliDate(1404, 10, 11), JalaliCalendar.fromGregorian(2026, 1, 1))
        assertEquals(JalaliDate(1403, 1, 1), JalaliCalendar.fromGregorian(2024, 3, 20))
        assertEquals(JalaliDate(1403, 12, 30), JalaliCalendar.fromGregorian(2025, 3, 20))
        assertEquals(JalaliDate(1404, 1, 1), JalaliCalendar.fromGregorian(2025, 3, 21))
        assertEquals(JalaliDate(1405, 1, 1), JalaliCalendar.fromGregorian(2026, 3, 21))
        assertEquals(JalaliDate(1378, 10, 11), JalaliCalendar.fromGregorian(2000, 1, 1))
        assertEquals(JalaliDate(1402, 12, 10), JalaliCalendar.fromGregorian(2024, 2, 29))
    }

    @Test
    fun jalaliToGregorian_knownDates() {
        assertEquals(listOf(2026, 12, 31), JalaliCalendar.toGregorian(JalaliDate(1405, 10, 10)).toList())
        assertEquals(listOf(2024, 3, 20), JalaliCalendar.toGregorian(JalaliDate(1403, 1, 1)).toList())
        assertEquals(listOf(2025, 3, 21), JalaliCalendar.toGregorian(JalaliDate(1404, 1, 1)).toList())
        assertEquals(listOf(2026, 3, 21), JalaliCalendar.toGregorian(JalaliDate(1405, 1, 1)).toList())
    }

    @Test
    fun roundTrip_overManyDays() {
        for (jdn in 2451545..2462500 step 37) {
            val date = JalaliCalendar.fromJdn(jdn)
            assertEquals(jdn, date.jdn())
        }
    }

    @Test
    fun leapYears() {
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertFalse(JalaliCalendar.isLeapYear(1404))
        assertFalse(JalaliCalendar.isLeapYear(1405))
        assertTrue(JalaliCalendar.isLeapYear(1408))
        assertEquals(30, JalaliCalendar.monthLength(1403, 12))
        assertEquals(29, JalaliCalendar.monthLength(1404, 12))
        assertEquals(31, JalaliCalendar.monthLength(1405, 1))
        assertEquals(30, JalaliCalendar.monthLength(1405, 7))
    }

    @Test
    fun addMonths_clampsDay() {
        assertEquals(JalaliDate(1405, 7, 30), JalaliCalendar.addMonths(JalaliDate(1405, 6, 31), 1))
        assertEquals(JalaliDate(1405, 2, 31), JalaliCalendar.addMonths(JalaliDate(1405, 1, 31), 1))
        assertEquals(JalaliDate(1406, 1, 30), JalaliCalendar.addMonths(JalaliDate(1405, 12, 30), 1))
        assertEquals(JalaliDate(1404, 12, 29), JalaliCalendar.addMonths(JalaliDate(1405, 1, 29), -1))
        assertEquals(JalaliDate(1404, 12, 29), JalaliCalendar.addMonths(JalaliDate(1405, 1, 30), -1))
    }

    @Test
    fun formattingAndDigits() {
        val date = JalaliDate(1405, 10, 10)
        assertEquals("10 دی 1405", date.formatLong())
        assertEquals("دی 1405", date.formatMonthYear())
        assertEquals("10 دی", date.formatDayMonth())
        assertEquals("1405-10-10", date.iso())
        assertEquals("1405-10", date.monthKey())
        assertEquals("پنجشنبه", JalaliCalendar.weekdayName(date))
        // 2024-03-20 = 1403/01/01 = چهارشنبه
        assertEquals("چهارشنبه", JalaliCalendar.weekdayName(JalaliDate(1403, 1, 1)))
        assertEquals(JalaliDate(1405, 10, 10), JalaliDate.fromIso("1405-10-10"))
        assertNull(JalaliDate.fromIso("1405-13-10"))
    }

    @Test
    fun daysBetweenAndPlusDays() {
        val a = JalaliDate(1405, 10, 10)
        val b = JalaliDate(1405, 10, 15)
        assertEquals(5, a.daysUntil(b))
        assertEquals(-5, b.daysUntil(a))
        assertEquals(b, a.plusDays(5))
    }

    @Test
    fun persianDigitsRoundTrip() {
        // از نسخه‌ی 1.1.0 همه‌ی اعداد نمایشی با ارقام انگلیسی هستند
        assertEquals("1234567890", Persian.toFa("1234567890"))
        assertEquals("1234567890", Persian.toEn("۱۲۳۴۵۶۷۸۹۰"))
        assertEquals("1234567890", Persian.toEn("١٢٣٤٥٦٧٨٩٠"))
        assertEquals(250000L, Persian.parseLong("۲۵۰,۰۰۰"))
        assertEquals(250000L, Persian.parseLong("٢٥٠,٠٠٠"))
        assertEquals(250000L, Persian.parseLong("250,000"))
        assertEquals(250000L, Persian.parseLong("250000"))
        assertNull(Persian.parseLong(""))
        assertEquals("250,000", Persian.money(250000))
        assertEquals("-5,000", Persian.money(-5000))
        assertEquals("250,000", Persian.group(250000))
        assertEquals("1,250,000", Persian.group(1250000))
    }
}
