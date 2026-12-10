package com.example.core.date

import com.example.core.l10n.AppLanguage
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor

enum class CalendarSystem { JALALI, GREGORIAN }

enum class WeekStartDay(val isoDayNumber: Int) {
    SATURDAY(6),
    SUNDAY(7),
    MONDAY(1),
}

/**
 * Timezone-independent civil date backed by epochDay (days since 1970-01-01).
 * All-day tasks store this epochDay directly so timezone changes never shift dates.
 */
data class CivilDate(val epochDay: Long) : Comparable<CivilDate> {
    override fun compareTo(other: CivilDate): Int = epochDay.compareTo(other.epochDay)

    fun plusDays(days: Long): CivilDate = CivilDate(epochDay + days)
    fun minusDays(days: Long): CivilDate = CivilDate(epochDay - days)

    /** ISO-8601 day of week: 1 = Monday .. 6 = Saturday, 7 = Sunday */
    fun isoDayOfWeek(): Int {
        // 1970-01-01 was Thursday (4)
        val mod = ((epochDay + 3) % 7 + 7) % 7
        return mod.toInt() + 1
    }

    fun toGregorian(): GregorianDate = JalaliCalendar.epochDayToGregorian(epochDay)
    fun toJalali(): JalaliDate = JalaliCalendar.epochDayToJalali(epochDay)

    fun format(language: AppLanguage, includeYear: Boolean = true): String {
        return if (language == AppLanguage.FA) {
            val j = toJalali()
            val monthName = JalaliCalendar.persianMonthName(j.month)
            if (includeYear) {
                "${PersianDigits.toPersian(j.day)} $monthName ${PersianDigits.toPersian(j.year)}"
            } else {
                "${PersianDigits.toPersian(j.day)} $monthName"
            }
        } else {
            val g = toGregorian()
            val monthName = JalaliCalendar.englishMonthShort(g.month)
            if (includeYear) "$monthName ${g.day}, ${g.year}" else "$monthName ${g.day}"
        }
    }

    fun formatNumeric(language: AppLanguage): String {
        return if (language == AppLanguage.FA) {
            val j = toJalali()
            val raw = "%04d/%02d/%02d".format(j.year, j.month, j.day)
            PersianDigits.toPersian(raw)
        } else {
            val g = toGregorian()
            "%04d-%02d-%02d".format(g.year, g.month, g.day)
        }
    }

    companion object {
        fun today(timeZone: TimeZone = TimeZone.getDefault()): CivilDate {
            val cal = Calendar.getInstance(timeZone)
            return fromGregorian(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
            )
        }

        fun fromGregorian(year: Int, month: Int, day: Int): CivilDate =
            CivilDate(JalaliCalendar.gregorianToEpochDay(year, month, day))

        fun fromJalali(year: Int, month: Int, day: Int): CivilDate =
            CivilDate(JalaliCalendar.jalaliToEpochDay(year, month, day))
    }
}

data class GregorianDate(val year: Int, val month: Int, val day: Int)

data class JalaliDate(val year: Int, val month: Int, val day: Int)

object PersianDigits {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toPersian(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersian(number: Int): String = toPersian(number.toString())
    fun toPersian(number: Long): String = toPersian(number.toString())

    fun toLatin(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatNumber(number: Int, language: AppLanguage): String =
        if (language == AppLanguage.FA) toPersian(number) else number.toString()

    fun normalizePersianSearch(input: String): String {
        val latinDigits = toLatin(input.trim().lowercase())
        val sb = StringBuilder(latinDigits.length)
        var lastWasSpace = false
        for (ch in latinDigits) {
            val mapped = when (ch) {
                'ي', 'ى', 'ئ' -> 'ی'
                'ك' -> 'ک'
                'ة' -> 'ه'
                'أ', 'إ', 'آ' -> 'ا'
                'ؤ' -> 'و'
                '\u200C' -> ' ' // ZWNJ normalized for search matching
                else -> ch
            }
            if (mapped.isWhitespace()) {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(mapped)
                lastWasSpace = false
            }
        }
        return sb.toString().trim()
    }
}

object JalaliCalendar {
    private const val UNIX_EPOCH_JDN = 2440588L

    // Breaks for official Iranian Solar Hijri calendar (Behdad Esfahbod / jalaali)
    private val breaks = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
    )

    private data class JalCalResult(val leap: Int, val gy: Int, val march: Int)

    private fun jalCal(jy: Int): JalCalResult {
        var jp = breaks[0]
        var jump = 0
        var leapJ = -14
        val gy = jy + 621

        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + (jump % 33) / 4
            jp = jm
        }
        var n = jy - jp
        leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
        if ((jump % 33) == 4 && (jump - n) == 4) {
            leapJ += 1
        }
        val leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG

        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4

        return JalCalResult(leap = leap, gy = gy, march = march)
    }

    fun isJalaliLeapYear(jy: Int): Boolean {
        if (jy < -61 || jy >= 3178) {
            // Fallback arithmetic 33-year cycle outside table
            val r = ((jy % 33) + 33) % 33
            return r in setOf(1, 5, 9, 13, 17, 22, 26, 30)
        }
        return jalCal(jy).leap == 0
    }

    fun isGregorianLeapYear(gy: Int): Boolean =
        (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)

    fun jalaliMonthLength(jy: Int, jm: Int): Int = when {
        jm in 1..6 -> 31
        jm in 7..11 -> 30
        jm == 12 -> if (isJalaliLeapYear(jy)) 30 else 29
        else -> 0
    }

    fun gregorianMonthLength(gy: Int, gm: Int): Int = when (gm) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isGregorianLeapYear(gy)) 29 else 28
        else -> 0
    }

    fun isValidJalaliDate(year: Int, month: Int, day: Int): Boolean {
        if (year !in 1200..1600) return false
        if (month !in 1..12) return false
        val maxDay = jalaliMonthLength(year, month)
        return day in 1..maxDay
    }

    fun isValidGregorianDate(year: Int, month: Int, day: Int): Boolean {
        if (year !in 1900..2200) return false
        if (month !in 1..12) return false
        val maxDay = gregorianMonthLength(year, month)
        return day in 1..maxDay
    }

    fun gregorianToEpochDay(gy: Int, gm: Int, gd: Int): Long {
        var year = gy.toLong()
        if (gm <= 2) year -= 1L
        val era = (if (year >= 0) year else year - 399L) / 400L
        val yoe = year - era * 400L
        val doy = (153L * (gm + (if (gm > 2) -3 else 9)) + 2L) / 5L + gd - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    fun epochDayToGregorian(epochDay: Long): GregorianDate {
        val z = epochDay + 719468L
        val era = (if (z >= 0) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + (if (mp < 10L) 3L else -9L)
        val finalY = y + (if (m <= 2L) 1L else 0L)
        return GregorianDate(finalY.toInt(), m.toInt(), d.toInt())
    }

    fun jalaliToEpochDay(jy: Int, jm: Int, jd: Int): Long {
        val r = jalCal(jy)
        val nowruzEpoch = gregorianToEpochDay(r.gy, 3, r.march)
        return nowruzEpoch + (jm - 1) * 31L - (jm / 7) * (jm - 7).toLong() + (jd - 1).toLong()
    }

    fun epochDayToJalali(epochDay: Long): JalaliDate {
        val jdn = epochDay + UNIX_EPOCH_JDN
        val g = epochDayToGregorian(epochDay)
        var jy = g.year - 621
        val r = jalCal(jy)
        val jdn1f = gregorianToEpochDay(r.gy, 3, r.march) + UNIX_EPOCH_JDN
        var k = (jdn - jdn1f).toInt()
        if (k >= 0) {
            return if (k <= 185) {
                val jm = 1 + k / 31
                val jd = (k % 31) + 1
                JalaliDate(jy, jm, jd)
            } else {
                k -= 186
                val jm = 7 + k / 30
                val jd = (k % 30) + 1
                JalaliDate(jy, jm, jd)
            }
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
            val jm = 7 + k / 30
            val jd = (k % 30) + 1
            return JalaliDate(jy, jm, jd)
        }
    }

    fun persianMonthName(month: Int): String = when (month) {
        1 -> "فروردین"
        2 -> "اردیبهشت"
        3 -> "خرداد"
        4 -> "تیر"
        5 -> "مرداد"
        6 -> "شهریور"
        7 -> "مهر"
        8 -> "آبان"
        9 -> "آذر"
        10 -> "دی"
        11 -> "بهمن"
        12 -> "اسفند"
        else -> ""
    }

    fun englishMonthName(month: Int): String = when (month) {
        1 -> "January"
        2 -> "February"
        3 -> "March"
        4 -> "April"
        5 -> "May"
        6 -> "June"
        7 -> "July"
        8 -> "August"
        9 -> "September"
        10 -> "October"
        11 -> "November"
        12 -> "December"
        else -> ""
    }

    fun englishMonthShort(month: Int): String = englishMonthName(month).take(3)

    fun persianWeekdayFull(isoDay: Int): String = when (isoDay) {
        6 -> "شنبه"
        7 -> "یکشنبه"
        1 -> "دوشنبه"
        2 -> "سه‌شنبه"
        3 -> "چهارشنبه"
        4 -> "پنج‌شنبه"
        5 -> "جمعه"
        else -> ""
    }

    fun persianWeekdayShort(isoDay: Int): String = when (isoDay) {
        6 -> "ش"
        7 -> "ی"
        1 -> "د"
        2 -> "س"
        3 -> "چ"
        4 -> "پ"
        5 -> "ج"
        else -> ""
    }

    fun englishWeekdayFull(isoDay: Int): String = when (isoDay) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> ""
    }

    fun englishWeekdayShort(isoDay: Int): String = englishWeekdayFull(isoDay).take(3)

    fun orderedWeekdays(weekStart: WeekStartDay): List<Int> {
        val all = listOf(6, 7, 1, 2, 3, 4, 5) // Sat..Fri
        val idx = all.indexOf(weekStart.isoDayNumber)
        return all.drop(idx) + all.take(idx)
    }

    fun weekStartForDate(date: CivilDate, weekStart: WeekStartDay): CivilDate {
        val current = date.isoDayOfWeek()
        val ordered = orderedWeekdays(weekStart)
        val offset = ordered.indexOf(current)
        return date.minusDays(offset.toLong())
    }

    fun formatTime(minutesOfDay: Int, use24Hour: Boolean, language: AppLanguage): String {
        val h = (minutesOfDay / 60).coerceIn(0, 23)
        val m = (minutesOfDay % 60).coerceIn(0, 59)
        val raw = if (use24Hour) {
            "%02d:%02d".format(h, m)
        } else {
            val isPm = h >= 12
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            val suffix = if (language == AppLanguage.FA) {
                if (isPm) "ب.ظ" else "ق.ظ"
            } else {
                if (isPm) "PM" else "AM"
            }
            "%d:%02d %s".format(h12, m, suffix)
        }
        return if (language == AppLanguage.FA) PersianDigits.toPersian(raw) else raw
    }

    /**
     * Converts a civil date + local time-of-day (minutes) to epoch millis in the given timezone.
     */
    fun toLocalEpochMillis(epochDay: Long, minutesOfDay: Int, zoneId: String?): Long {
        val tz = if (zoneId.isNullOrBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(zoneId)
        val g = epochDayToGregorian(epochDay)
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, g.year)
            set(Calendar.MONTH, g.month - 1)
            set(Calendar.DAY_OF_MONTH, g.day)
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * Parses manual numeric date input supporting both Persian and Latin digits, e.g. "1404/01/15" or "۱۴۰۴-۱-۱۵".
     */
    fun parseManualDate(
        rawInput: String,
        calendarSystem: CalendarSystem,
        minDate: CivilDate? = null,
        maxDate: CivilDate? = null,
    ): DateParseResult {
        val normalized = PersianDigits.toLatin(rawInput.trim())
            .replace('-', '/')
            .replace('.', '/')
        val parts = normalized.split('/').filter { it.isNotEmpty() }
        if (parts.size != 3) return DateParseResult.InvalidFormat
        val y = parts[0].toIntOrNull() ?: return DateParseResult.InvalidFormat
        val m = parts[1].toIntOrNull() ?: return DateParseResult.InvalidFormat
        val d = parts[2].toIntOrNull() ?: return DateParseResult.InvalidFormat

        val date = if (calendarSystem == CalendarSystem.JALALI) {
            if (m !in 1..12) return DateParseResult.InvalidMonth
            val maxD = jalaliMonthLength(y, m)
            if (maxD == 0 || d !in 1..maxD || y !in 1200..1600) {
                return DateParseResult.InvalidDay(monthLength = maxD)
            }
            CivilDate.fromJalali(y, m, d)
        } else {
            if (m !in 1..12) return DateParseResult.InvalidMonth
            val maxD = gregorianMonthLength(y, m)
            if (maxD == 0 || d !in 1..maxD || y !in 1900..2200) {
                return DateParseResult.InvalidDay(monthLength = maxD)
            }
            CivilDate.fromGregorian(y, m, d)
        }

        if (minDate != null && date < minDate) return DateParseResult.OutOfBounds(isBeforeMin = true)
        if (maxDate != null && date > maxDate) return DateParseResult.OutOfBounds(isBeforeMin = false)
        return DateParseResult.Success(date)
    }

    sealed class DateParseResult {
        data class Success(val date: CivilDate) : DateParseResult()
        data object InvalidFormat : DateParseResult()
        data object InvalidMonth : DateParseResult()
        data class InvalidDay(val monthLength: Int) : DateParseResult()
        data class OutOfBounds(val isBeforeMin: Boolean) : DateParseResult()
    }
}
