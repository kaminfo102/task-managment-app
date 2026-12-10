package com.example.core.date

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class RecurrenceFrequency {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
}

@Serializable
enum class MonthlyMissingDayPolicy {
    /** If target month lacks day (e.g. 31st in Mehr/Esfand), clamp to last valid day of that month */
    LAST_VALID_DAY,
    /** Skip any month that does not contain the anchor day */
    SKIP_MONTH,
}

@Serializable
enum class RecurrenceEndType {
    NEVER,
    UNTIL_DATE,
    COUNT,
}

@Serializable
data class RecurrenceRule(
    val frequency: RecurrenceFrequency = RecurrenceFrequency.NONE,
    val interval: Int = 1,
    val calendarType: CalendarSystem = CalendarSystem.JALALI,
    val weeklyIsoDays: Set<Int> = emptySet(),
    val monthlyMissingDayPolicy: MonthlyMissingDayPolicy = MonthlyMissingDayPolicy.LAST_VALID_DAY,
    val endType: RecurrenceEndType = RecurrenceEndType.NEVER,
    val endEpochDay: Long? = null,
    val maxCount: Int? = null,
    val zoneId: String? = null,
) {
    val isRecurring: Boolean get() = frequency != RecurrenceFrequency.NONE

    fun toJson(): String = json.encodeToString(this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun fromJson(raw: String?): RecurrenceRule? {
            if (raw.isNullOrBlank()) return null
            return runCatching { json.decodeFromString<RecurrenceRule>(raw) }.getOrNull()
                ?.takeIf { it.isRecurring }
        }
    }
}

object RecurrenceEngine {

    /**
     * Expands occurrence epochDays for a recurring task starting at [anchorEpochDay]
     * within [rangeStartEpochDay]..[rangeEndEpochDay] (inclusive).
     * Never invents occurrences before [anchorEpochDay].
     */
    fun occurrencesInRange(
        anchorEpochDay: Long,
        rule: RecurrenceRule,
        rangeStartEpochDay: Long,
        rangeEndEpochDay: Long,
        skippedDays: Set<Long> = emptySet(),
    ): List<Long> {
        if (!rule.isRecurring) {
            return if (anchorEpochDay in rangeStartEpochDay..rangeEndEpochDay && anchorEpochDay !in skippedDays) {
                listOf(anchorEpochDay)
            } else emptyList()
        }

        val interval = rule.interval.coerceAtLeast(1)
        val hardEnd = when (rule.endType) {
            RecurrenceEndType.UNTIL_DATE -> minOf(rangeEndEpochDay, rule.endEpochDay ?: rangeEndEpochDay)
            else -> rangeEndEpochDay
        }
        if (hardEnd < anchorEpochDay) return emptyList()

        val maxOccurrences = if (rule.endType == RecurrenceEndType.COUNT) {
            (rule.maxCount ?: 1).coerceAtLeast(1)
        } else Int.MAX_VALUE

        val result = mutableListOf<Long>()
        var generatedCount = 0

        when (rule.frequency) {
            RecurrenceFrequency.NONE -> Unit

            RecurrenceFrequency.DAILY -> {
                var day = anchorEpochDay
                while (day <= hardEnd && generatedCount < maxOccurrences) {
                    generatedCount++
                    if (day >= rangeStartEpochDay && day !in skippedDays) {
                        result.add(day)
                    }
                    day += interval
                }
            }

            RecurrenceFrequency.WEEKLY -> {
                val anchorDate = CivilDate(anchorEpochDay)
                val targetDays = rule.weeklyIsoDays.ifEmpty { setOf(anchorDate.isoDayOfWeek()) }
                // Align to ISO weeks from anchor
                val anchorMonday = anchorEpochDay - (anchorDate.isoDayOfWeek() - 1)
                var weekOffset = 0L
                while (generatedCount < maxOccurrences) {
                    val weekStart = anchorMonday + weekOffset * 7L
                    if (weekStart > hardEnd) break
                    // Iterate Monday..Sunday in order
                    for (isoDay in 1..7) {
                        if (isoDay !in targetDays) continue
                        val candidate = weekStart + (isoDay - 1)
                        if (candidate < anchorEpochDay) continue
                        if (candidate > hardEnd) return result
                        generatedCount++
                        if (candidate >= rangeStartEpochDay && candidate !in skippedDays) {
                            result.add(candidate)
                        }
                        if (generatedCount >= maxOccurrences) return result
                    }
                    weekOffset += interval
                }
            }

            RecurrenceFrequency.MONTHLY -> {
                val anchorJ = JalaliCalendar.epochDayToJalali(anchorEpochDay)
                val anchorG = JalaliCalendar.epochDayToGregorian(anchorEpochDay)
                val anchorDayOfMonth = if (rule.calendarType == CalendarSystem.JALALI) anchorJ.day else anchorG.day
                var monthStep = 0
                // Safety cap of 600 steps (50 years)
                while (monthStep < 600 && generatedCount < maxOccurrences) {
                    val candidate = if (rule.calendarType == CalendarSystem.JALALI) {
                        val totalMonths = (anchorJ.year * 12 + (anchorJ.month - 1)) + monthStep * interval
                        val targetYear = totalMonths / 12
                        val targetMonth = (totalMonths % 12) + 1
                        val maxLen = JalaliCalendar.jalaliMonthLength(targetYear, targetMonth)
                        if (anchorDayOfMonth > maxLen) {
                            when (rule.monthlyMissingDayPolicy) {
                                MonthlyMissingDayPolicy.LAST_VALID_DAY ->
                                    JalaliCalendar.jalaliToEpochDay(targetYear, targetMonth, maxLen)
                                MonthlyMissingDayPolicy.SKIP_MONTH -> null
                            }
                        } else {
                            JalaliCalendar.jalaliToEpochDay(targetYear, targetMonth, anchorDayOfMonth)
                        }
                    } else {
                        val totalMonths = (anchorG.year * 12 + (anchorG.month - 1)) + monthStep * interval
                        val targetYear = totalMonths / 12
                        val targetMonth = (totalMonths % 12) + 1
                        val maxLen = JalaliCalendar.gregorianMonthLength(targetYear, targetMonth)
                        if (anchorDayOfMonth > maxLen) {
                            when (rule.monthlyMissingDayPolicy) {
                                MonthlyMissingDayPolicy.LAST_VALID_DAY ->
                                    JalaliCalendar.gregorianToEpochDay(targetYear, targetMonth, maxLen)
                                MonthlyMissingDayPolicy.SKIP_MONTH -> null
                            }
                        } else {
                            JalaliCalendar.gregorianToEpochDay(targetYear, targetMonth, anchorDayOfMonth)
                        }
                    }

                    if (candidate != null) {
                        if (candidate > hardEnd) break
                        generatedCount++
                        if (candidate >= rangeStartEpochDay && candidate !in skippedDays) {
                            result.add(candidate)
                        }
                    }
                    monthStep++
                }
            }
        }
        return result
    }

    /**
     * Finds the next valid occurrence on or after [fromEpochDay] for quick rescheduling/upcoming preview.
     */
    fun nextOccurrenceOnOrAfter(
        anchorEpochDay: Long,
        rule: RecurrenceRule,
        fromEpochDay: Long,
        skippedDays: Set<Long> = emptySet(),
    ): Long? {
        val searchStart = maxOf(anchorEpochDay, fromEpochDay)
        val list = occurrencesInRange(
            anchorEpochDay = anchorEpochDay,
            rule = rule,
            rangeStartEpochDay = searchStart,
            rangeEndEpochDay = searchStart + 400L,
            skippedDays = skippedDays,
        )
        return list.firstOrNull()
    }
}
