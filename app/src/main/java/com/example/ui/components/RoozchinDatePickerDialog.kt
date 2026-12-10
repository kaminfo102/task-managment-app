package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.date.CalendarSystem
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.PersianDigits
import com.example.core.date.WeekStartDay
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings

@Composable
fun RoozchinDatePickerDialog(
    initialDate: CivilDate = CivilDate.today(),
    weekStartDay: WeekStartDay = WeekStartDay.SATURDAY,
    allowRangeMode: Boolean = false,
    minDate: CivilDate? = null,
    maxDate: CivilDate? = null,
    onDismiss: () -> Unit,
    onConfirmDate: (CivilDate) -> Unit,
    onConfirmRange: ((CivilDate, CivilDate) -> Unit)? = null,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val calendarSystem = if (lang == AppLanguage.FA) CalendarSystem.JALALI else CalendarSystem.GREGORIAN

    val initialYmd = remember(initialDate, calendarSystem) {
        if (calendarSystem == CalendarSystem.JALALI) {
            val j = initialDate.toJalali()
            Triple(j.year, j.month, j.day)
        } else {
            val g = initialDate.toGregorian()
            Triple(g.year, g.month, g.day)
        }
    }

    var displayYear by remember { mutableIntStateOf(initialYmd.first) }
    var displayMonth by remember { mutableIntStateOf(initialYmd.second) }
    var selectedStart by remember { mutableStateOf(initialDate) }
    var selectedEnd by remember { mutableStateOf<CivilDate?>(null) }
    var rangeMode by remember { mutableStateOf(false) }

    var manualInput by remember { mutableStateOf(initialDate.formatNumeric(lang)) }
    var manualError by remember { mutableStateOf<String?>(null) }

    var showMonthDropdown by remember { mutableStateOf(false) }
    var showYearDropdown by remember { mutableStateOf(false) }

    val yearRange = if (calendarSystem == CalendarSystem.JALALI) (1395..1420) else (2015..2040)

    fun syncToDate(date: CivilDate) {
        selectedStart = date
        manualInput = date.formatNumeric(lang)
        manualError = null
        if (calendarSystem == CalendarSystem.JALALI) {
            val j = date.toJalali()
            displayYear = j.year
            displayMonth = j.month
        } else {
            val g = date.toGregorian()
            displayYear = g.year
            displayMonth = g.month
        }
    }

    val monthLength = if (calendarSystem == CalendarSystem.JALALI) {
        JalaliCalendar.jalaliMonthLength(displayYear, displayMonth)
    } else {
        JalaliCalendar.gregorianMonthLength(displayYear, displayMonth)
    }

    val firstDayOfMonth = if (calendarSystem == CalendarSystem.JALALI) {
        CivilDate.fromJalali(displayYear, displayMonth, 1)
    } else {
        CivilDate.fromGregorian(displayYear, displayMonth, 1)
    }

    val orderedWeekdays = remember(weekStartDay) { JalaliCalendar.orderedWeekdays(weekStartDay) }
    val leadingEmptySlots = orderedWeekdays.indexOf(firstDayOfMonth.isoDayOfWeek()).coerceAtLeast(0)
    val cells: List<CivilDate?> = buildList {
        repeat(leadingEmptySlots) { add(null) }
        for (d in 1..monthLength) {
            add(
                if (calendarSystem == CalendarSystem.JALALI) {
                    CivilDate.fromJalali(displayYear, displayMonth, d)
                } else {
                    CivilDate.fromGregorian(displayYear, displayMonth, d)
                }
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.pickDate, style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = {
                        val today = CivilDate.today()
                        syncToDate(today)
                        if (rangeMode) selectedEnd = null
                    },
                    modifier = Modifier.testTag("date_picker_jump_today"),
                ) {
                    Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.jumpToToday)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (allowRangeMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.selectRangeMode, style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = rangeMode,
                            onCheckedChange = {
                                rangeMode = it
                                selectedEnd = if (it) selectedStart else null
                            },
                        )
                    }
                }

                // Month + Year selectors + prev/next arrows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 1) {
                                displayMonth = 12
                                displayYear -= 1
                            } else {
                                displayMonth -= 1
                            }
                        },
                        modifier = Modifier.testTag("date_picker_prev_month"),
                    ) {
                        Icon(
                            if (lang == AppLanguage.FA) Icons.AutoMirrored.Filled.KeyboardArrowRight
                            else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box {
                            FilterChip(
                                selected = false,
                                onClick = { showMonthDropdown = true },
                                label = {
                                    Text(
                                        if (calendarSystem == CalendarSystem.JALALI) {
                                            JalaliCalendar.persianMonthName(displayMonth)
                                        } else {
                                            JalaliCalendar.englishMonthName(displayMonth)
                                        }
                                    )
                                },
                            )
                            DropdownMenu(
                                expanded = showMonthDropdown,
                                onDismissRequest = { showMonthDropdown = false },
                            ) {
                                (1..12).forEach { m ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (calendarSystem == CalendarSystem.JALALI) {
                                                    JalaliCalendar.persianMonthName(m)
                                                } else {
                                                    JalaliCalendar.englishMonthName(m)
                                                }
                                            )
                                        },
                                        onClick = {
                                            displayMonth = m
                                            showMonthDropdown = false
                                        },
                                    )
                                }
                            }
                        }

                        Box {
                            FilterChip(
                                selected = false,
                                onClick = { showYearDropdown = true },
                                label = { Text(PersianDigits.formatNumber(displayYear, lang)) },
                            )
                            DropdownMenu(
                                expanded = showYearDropdown,
                                onDismissRequest = { showYearDropdown = false },
                            ) {
                                yearRange.forEach { y ->
                                    DropdownMenuItem(
                                        text = { Text(PersianDigits.formatNumber(y, lang)) },
                                        onClick = {
                                            displayYear = y
                                            showYearDropdown = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (displayMonth == 12) {
                                displayMonth = 1
                                displayYear += 1
                            } else {
                                displayMonth += 1
                            }
                        },
                        modifier = Modifier.testTag("date_picker_next_month"),
                    ) {
                        Icon(
                            if (lang == AppLanguage.FA) Icons.AutoMirrored.Filled.KeyboardArrowLeft
                            else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next month",
                        )
                    }
                }

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    orderedWeekdays.forEach { isoDay ->
                        val label = if (lang == AppLanguage.FA) {
                            JalaliCalendar.persianWeekdayShort(isoDay)
                        } else {
                            JalaliCalendar.englishWeekdayShort(isoDay).take(2)
                        }
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Calendar grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp),
                    userScrollEnabled = false,
                ) {
                    items(cells) { cellDate ->
                        if (cellDate == null) {
                            Box(modifier = Modifier.aspectRatio(1f))
                        } else {
                            val isDisabled = (minDate != null && cellDate < minDate) ||
                                (maxDate != null && cellDate > maxDate)
                            val isSelectedStart = cellDate == selectedStart
                            val isSelectedEnd = rangeMode && cellDate == selectedEnd
                            val inRange = rangeMode && selectedEnd != null &&
                                cellDate >= selectedStart && cellDate <= selectedEnd!!
                            val isToday = cellDate == CivilDate.today()

                            val dayNumber = if (calendarSystem == CalendarSystem.JALALI) {
                                cellDate.toJalali().day
                            } else {
                                cellDate.toGregorian().day
                            }

                            val bgColor = when {
                                isSelectedStart || isSelectedEnd -> MaterialTheme.colorScheme.primary
                                inRange -> MaterialTheme.colorScheme.primaryContainer
                                isToday -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val textColor = when {
                                isDisabled -> MaterialTheme.colorScheme.outline
                                isSelectedStart || isSelectedEnd -> MaterialTheme.colorScheme.onPrimary
                                inRange -> MaterialTheme.colorScheme.onPrimaryContainer
                                isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Box(
                                modifier = Modifier
                                    .padding(2.dp)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(bgColor)
                                    .clickable(enabled = !isDisabled) {
                                        if (!rangeMode) {
                                            syncToDate(cellDate)
                                        } else {
                                            if (selectedEnd != null || cellDate < selectedStart) {
                                                selectedStart = cellDate
                                                selectedEnd = null
                                            } else {
                                                selectedEnd = cellDate
                                            }
                                            manualInput = selectedStart.formatNumeric(lang)
                                            manualError = null
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = PersianDigits.formatNumber(dayNumber, lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelectedStart || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = textColor,
                                )
                            }
                        }
                    }
                }

                // Manual date entry supporting Persian and Latin digits
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = { raw ->
                        manualInput = raw
                        when (val parsed = JalaliCalendar.parseManualDate(raw, calendarSystem, minDate, maxDate)) {
                            is JalaliCalendar.DateParseResult.Success -> {
                                manualError = null
                                selectedStart = parsed.date
                                if (calendarSystem == CalendarSystem.JALALI) {
                                    val j = parsed.date.toJalali()
                                    displayYear = j.year
                                    displayMonth = j.month
                                } else {
                                    val g = parsed.date.toGregorian()
                                    displayYear = g.year
                                    displayMonth = g.month
                                }
                            }
                            JalaliCalendar.DateParseResult.InvalidFormat -> manualError = strings.dateInvalidFormat
                            JalaliCalendar.DateParseResult.InvalidMonth -> manualError = strings.dateInvalidMonth
                            is JalaliCalendar.DateParseResult.InvalidDay -> {
                                manualError = "${strings.dateInvalidDayPrefix}${PersianDigits.formatNumber(parsed.monthLength, lang)}"
                            }
                            is JalaliCalendar.DateParseResult.OutOfBounds -> manualError = strings.dateOutOfBounds
                        }
                    },
                    label = { Text(strings.manualDateLabel) },
                    placeholder = {
                        Text(
                            if (calendarSystem == CalendarSystem.JALALI) strings.manualDatePlaceholderJalali
                            else strings.manualDatePlaceholderGregorian
                        )
                    },
                    isError = manualError != null,
                    supportingText = manualError?.let { err -> { Text(err) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("date_picker_manual_input"),
                )

                if (rangeMode) {
                    val endVal = selectedEnd ?: selectedStart
                    Text(
                        text = "${strings.rangeStartLabel}: ${selectedStart.format(lang)}   •   ${strings.rangeEndLabel}: ${endVal.format(lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (manualError != null) return@TextButton
                    if (rangeMode && onConfirmRange != null) {
                        val endVal = selectedEnd ?: selectedStart
                        if (selectedStart > endVal) {
                            manualError = strings.dateRangeOrderError
                        } else {
                            onConfirmRange(selectedStart, endVal)
                        }
                    } else {
                        onConfirmDate(selectedStart)
                    }
                },
                enabled = manualError == null,
                modifier = Modifier.testTag("date_picker_confirm"),
            ) {
                Text(strings.confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}
