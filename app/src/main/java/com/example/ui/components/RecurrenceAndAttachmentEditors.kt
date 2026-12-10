package com.example.ui.components

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.attachments.AttachmentStorageManager
import com.example.core.date.CalendarSystem
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.MonthlyMissingDayPolicy
import com.example.core.date.PersianDigits
import com.example.core.date.RecurrenceEndType
import com.example.core.date.RecurrenceFrequency
import com.example.core.date.RecurrenceRule
import com.example.core.date.WeekStartDay
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.data.db.AttachmentEntity

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurrenceEditorSection(
    rule: RecurrenceRule?,
    weekStartDay: WeekStartDay,
    onRuleChanged: (RecurrenceRule?) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val currentCalendar = if (lang == AppLanguage.FA) CalendarSystem.JALALI else CalendarSystem.GREGORIAN
    val activeRule = rule ?: RecurrenceRule(frequency = RecurrenceFrequency.NONE, calendarType = currentCalendar)
    var showEndDatePicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.recurrenceLabel, style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                RecurrenceFrequency.NONE to strings.recurrenceNone,
                RecurrenceFrequency.DAILY to strings.recurrenceDaily,
                RecurrenceFrequency.WEEKLY to strings.recurrenceWeekly,
                RecurrenceFrequency.MONTHLY to strings.recurrenceMonthly,
            ).forEach { (freq, label) ->
                FilterChip(
                    selected = activeRule.frequency == freq,
                    onClick = {
                        if (freq == RecurrenceFrequency.NONE) {
                            onRuleChanged(null)
                        } else {
                            onRuleChanged(
                                activeRule.copy(
                                    frequency = freq,
                                    calendarType = currentCalendar,
                                )
                            )
                        }
                    },
                    label = { Text(label) },
                )
            }
        }

        if (activeRule.frequency == RecurrenceFrequency.WEEKLY) {
            val weekdays = remember(weekStartDay) { JalaliCalendar.orderedWeekdays(weekStartDay) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                weekdays.forEach { isoDay ->
                    val label = if (lang == AppLanguage.FA) {
                        JalaliCalendar.persianWeekdayShort(isoDay)
                    } else {
                        JalaliCalendar.englishWeekdayShort(isoDay)
                    }
                    val selected = isoDay in activeRule.weeklyIsoDays
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val nextDays = if (selected) activeRule.weeklyIsoDays - isoDay else activeRule.weeklyIsoDays + isoDay
                            onRuleChanged(activeRule.copy(weeklyIsoDays = nextDays))
                        },
                        label = { Text(label) },
                    )
                }
            }
        }

        if (activeRule.frequency == RecurrenceFrequency.MONTHLY) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(strings.recurrenceMonthlyPolicyTitle, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeRule.monthlyMissingDayPolicy == MonthlyMissingDayPolicy.LAST_VALID_DAY,
                            onClick = {
                                onRuleChanged(activeRule.copy(monthlyMissingDayPolicy = MonthlyMissingDayPolicy.LAST_VALID_DAY))
                            },
                            label = { Text(strings.recurrencePolicyLastValid) },
                        )
                        FilterChip(
                            selected = activeRule.monthlyMissingDayPolicy == MonthlyMissingDayPolicy.SKIP_MONTH,
                            onClick = {
                                onRuleChanged(activeRule.copy(monthlyMissingDayPolicy = MonthlyMissingDayPolicy.SKIP_MONTH))
                            },
                            label = { Text(strings.recurrencePolicySkipMonth) },
                        )
                    }
                    Text(
                        strings.recurrencePolicyExplain,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (activeRule.isRecurring) {
            Text(strings.recurrenceEndLabel, style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeRule.endType == RecurrenceEndType.NEVER,
                    onClick = { onRuleChanged(activeRule.copy(endType = RecurrenceEndType.NEVER)) },
                    label = { Text(strings.recurrenceEndNever) },
                )
                FilterChip(
                    selected = activeRule.endType == RecurrenceEndType.UNTIL_DATE,
                    onClick = { showEndDatePicker = true },
                    label = {
                        val dateTxt = activeRule.endEpochDay?.let { " (${CivilDate(it).format(lang)})" } ?: ""
                        Text("${strings.recurrenceEndUntil}$dateTxt")
                    },
                )
                FilterChip(
                    selected = activeRule.endType == RecurrenceEndType.COUNT,
                    onClick = {
                        onRuleChanged(
                            activeRule.copy(
                                endType = RecurrenceEndType.COUNT,
                                maxCount = activeRule.maxCount ?: 5,
                            )
                        )
                    },
                    label = { Text(strings.recurrenceEndCount) },
                )
            }

            if (activeRule.endType == RecurrenceEndType.COUNT) {
                OutlinedTextField(
                    value = (activeRule.maxCount ?: 5).toString(),
                    onValueChange = { raw ->
                        val num = PersianDigits.toLatin(raw).toIntOrNull()?.coerceIn(1, 365)
                        if (num != null) onRuleChanged(activeRule.copy(maxCount = num))
                    },
                    label = { Text(strings.recurrenceEndCount) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(0.5f),
                )
            }
        }
    }

    if (showEndDatePicker) {
        RoozchinDatePickerDialog(
            initialDate = activeRule.endEpochDay?.let { CivilDate(it) } ?: CivilDate.today().plusDays(30),
            weekStartDay = weekStartDay,
            onDismiss = { showEndDatePicker = false },
            onConfirmDate = { picked ->
                onRuleChanged(activeRule.copy(endType = RecurrenceEndType.UNTIL_DATE, endEpochDay = picked.epochDay))
                showEndDatePicker = false
            },
        )
    }
}

@Composable
fun AttachmentsEditorSection(
    attachments: List<AttachmentEntity>,
    attachmentManager: AttachmentStorageManager,
    onAddClick: () -> Unit,
    onDeleteAttachment: (AttachmentEntity) -> Unit,
    onMissingFileError: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var previewTarget by remember { mutableStateOf<AttachmentEntity?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(strings.attachmentsLabel, style = MaterialTheme.typography.titleSmall)
            OutlinedButton(
                onClick = onAddClick,
                modifier = Modifier.testTag("add_attachment_button"),
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.addAttachment)
            }
        }
        Text(
            strings.attachmentLimitNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        attachments.forEach { att ->
            val kb = (att.sizeBytes / 1024L).coerceAtLeast(1L)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (att.mimeType.startsWith("image/")) Icons.Default.Image else Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = att.originalName,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${PersianDigits.formatNumber(kb.toInt(), lang)} KB",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (att.mimeType.startsWith("image/") || att.mimeType.startsWith("text/")) {
                        TextButton(onClick = {
                            if (attachmentManager.fileFor(att).exists()) {
                                previewTarget = att
                            } else {
                                onMissingFileError()
                            }
                        }) {
                            Text(strings.previewAttachment)
                        }
                    }
                    IconButton(onClick = {
                        val intent = attachmentManager.buildOpenIntent(att)
                        if (intent != null) {
                            runCatching { context.startActivity(intent) }
                                .onFailure {
                                    val fallback = runCatching {
                                        attachmentManager.buildShareIntent(att)?.let { share ->
                                            context.startActivity(Intent.createChooser(share, att.originalName))
                                        }
                                    }.isSuccess
                                    if (!fallback) onMissingFileError()
                                }
                        } else {
                            onMissingFileError()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = strings.openAttachment)
                    }
                    IconButton(onClick = {
                        val share = attachmentManager.buildShareIntent(att)
                        if (share != null) {
                            runCatching {
                                context.startActivity(Intent.createChooser(share, att.originalName))
                            }.onFailure {
                                onMissingFileError()
                            }
                        } else {
                            onMissingFileError()
                        }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = strings.shareAttachment)
                    }
                    IconButton(onClick = { onDeleteAttachment(att) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete)
                    }
                }
            }
        }
    }

    previewTarget?.let { att ->
        val file = attachmentManager.fileFor(att)
        AlertDialog(
            onDismissRequest = { previewTarget = null },
            title = { Text(att.originalName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                if (att.mimeType.startsWith("image/") && file.exists()) {
                    val bitmap = remember(file.absolutePath) {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = att.originalName,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text(strings.attachmentMissingFile)
                    }
                } else if (att.mimeType.startsWith("text/") && file.exists()) {
                    val content = remember(file.absolutePath) {
                        runCatching { file.readText().take(2000) }.getOrDefault("")
                    }
                    Text(content, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(strings.attachmentMissingFile)
                }
            },
            confirmButton = {
                TextButton(onClick = { previewTarget = null }) { Text(strings.close) }
            },
        )
    }
}
