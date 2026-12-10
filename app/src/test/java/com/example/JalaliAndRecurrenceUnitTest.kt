package com.example

import com.example.core.date.CalendarSystem
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.MonthlyMissingDayPolicy
import com.example.core.date.PersianDigits
import com.example.core.date.RecurrenceEngine
import com.example.core.date.RecurrenceFrequency
import com.example.core.date.RecurrenceRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JalaliAndRecurrenceUnitTest {

    @Test
    fun `jalali gregorian roundtrip across nowruz and leap years`() {
        // 1403 is a leap year (30 Esfand = 2025-03-20)
        assertTrue(JalaliCalendar.isJalaliLeapYear(1403))
        assertEquals(30, JalaliCalendar.jalaliMonthLength(1403, 12))
        val leapEsfand = CivilDate.fromJalali(1403, 12, 30)
        assertEquals(CivilDate.fromGregorian(2025, 3, 20), leapEsfand)
        assertEquals(1403, leapEsfand.toJalali().year)
        assertEquals(12, leapEsfand.toJalali().month)
        assertEquals(30, leapEsfand.toJalali().day)

        // Nowruz 1404 = 2025-03-21
        val nowruz1404 = CivilDate.fromJalali(1404, 1, 1)
        assertEquals(CivilDate.fromGregorian(2025, 3, 21), nowruz1404)
        assertEquals(leapEsfand.epochDay + 1L, nowruz1404.epochDay)

        // 1404 is NOT a leap year (29 Esfand = 2026-03-20)
        assertFalse(JalaliCalendar.isJalaliLeapYear(1404))
        assertEquals(29, JalaliCalendar.jalaliMonthLength(1404, 12))
        val end1404 = CivilDate.fromJalali(1404, 12, 29)
        assertEquals(CivilDate.fromGregorian(2026, 3, 20), end1404)
        assertEquals(CivilDate.fromGregorian(2026, 3, 21), CivilDate.fromJalali(1405, 1, 1))
    }

    @Test
    fun `manual jalali date parsing accepts persian and latin digits and validates esfand`() {
        val valid = JalaliCalendar.parseManualDate("۱۴۰۳/۱۲/۳۰", CalendarSystem.JALALI)
        assertTrue(valid is JalaliCalendar.DateParseResult.Success)

        val invalidLeapDay = JalaliCalendar.parseManualDate("1404/12/30", CalendarSystem.JALALI)
        assertTrue(invalidLeapDay is JalaliCalendar.DateParseResult.InvalidDay)
        assertEquals(29, (invalidLeapDay as JalaliCalendar.DateParseResult.InvalidDay).monthLength)
    }

    @Test
    fun `persian search normalization unifies yeh kaf and digits`() {
        val a = PersianDigits.normalizePersianSearch("كتاب يادگيري ۱۴۰۴")
        val b = PersianDigits.normalizePersianSearch("کتاب یادگیری 1404")
        assertEquals(a, b)
    }

    @Test
    fun `jalali monthly recurrence handles 31st day with last valid day vs skip month`() {
        val anchor = CivilDate.fromJalali(1404, 6, 31).epochDay // 31 Shahrivar 1404
        val end = CivilDate.fromJalali(1404, 12, 29).epochDay // End of 1404 (29 Esfand)

        val clampRule = RecurrenceRule(
            frequency = RecurrenceFrequency.MONTHLY,
            calendarType = CalendarSystem.JALALI,
            monthlyMissingDayPolicy = MonthlyMissingDayPolicy.LAST_VALID_DAY,
        )
        val clamped = RecurrenceEngine.occurrencesInRange(anchor, clampRule, anchor, end)
        // Shahrivar 31, Mehr 30, Aban 30, Azar 30, Dey 30, Bahman 30, Esfand 29 -> 7 occurrences
        assertEquals(7, clamped.size)
        assertEquals(CivilDate.fromJalali(1404, 7, 30).epochDay, clamped[1])
        assertEquals(CivilDate.fromJalali(1404, 12, 29).epochDay, clamped.last())

        val skipRule = clampRule.copy(monthlyMissingDayPolicy = MonthlyMissingDayPolicy.SKIP_MONTH)
        val skipped = RecurrenceEngine.occurrencesInRange(anchor, skipRule, anchor, end)
        // Only Shahrivar 31 exists in 6..12
        assertEquals(listOf(anchor), skipped)
    }
}
