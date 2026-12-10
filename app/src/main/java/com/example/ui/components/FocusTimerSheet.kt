package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.date.PersianDigits
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.data.db.TaskEntity
import com.example.data.db.TaskStatus
import com.example.data.preferences.CustomFocusPreset
import com.example.ui.FocusPreset
import com.example.ui.FocusTimerState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusTimerSheet(
    focusState: FocusTimerState,
    customPresets: List<CustomFocusPreset>,
    activeTasks: List<TaskEntity>,
    completedSessionsCount: Int,
    completedMinutesTotal: Int,
    onSelectPreset: (FocusPreset) -> Unit,
    onSelectCustomPreset: (CustomFocusPreset) -> Unit,
    onSetManualMinutes: (Int) -> Unit,
    onSaveCustomPreset: (id: String?, title: String, minutes: Int, isBreak: Boolean) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onSelectTask: (String?) -> Unit,
    onToggleRunning: () -> Unit,
    onStopAndReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var taskMenuOpen by remember { mutableStateOf(false) }
    var showManualMinutesDialog by remember { mutableStateOf(false) }
    var editingPresetTarget by remember { mutableStateOf<CustomFocusPreset?>(null) }
    var creatingNewPreset by remember { mutableStateOf(false) }

    val selectedTask = remember(focusState.selectedTaskId, activeTasks) {
        activeTasks.firstOrNull {
            it.id == focusState.selectedTaskId &&
                (it.status == TaskStatus.ACTIVE || it.status == TaskStatus.IN_PROGRESS)
        }
    }

    val progress = if (focusState.totalSeconds > 0) {
        focusState.remainingSeconds.toFloat() / focusState.totalSeconds.toFloat()
    } else 1f

    val mins = focusState.remainingSeconds / 60
    val secs = focusState.remainingSeconds % 60
    val rawClock = "%02d:%02d".format(mins, secs)
    val formattedClock = if (lang == AppLanguage.FA) PersianDigits.toPersian(rawClock) else rawClock

    val ringColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("focus_timer_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.HourglassBottom, null, tint = MaterialTheme.colorScheme.primary)
                    Text(strings.focusTimerTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = strings.close)
                }
            }

            // Mode switcher pills (built-in + user's saved custom presets + add custom button)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    FocusPreset.FOCUS to "${strings.focusModeLabel} (${PersianDigits.formatNumber(25, lang)})",
                    FocusPreset.SHORT_BREAK to "${strings.focusShortBreak} (${PersianDigits.formatNumber(5, lang)})",
                    FocusPreset.LONG_BREAK to "${strings.focusLongBreak} (${PersianDigits.formatNumber(15, lang)})",
                ).forEach { (preset, label) ->
                    FilterChip(
                        selected = focusState.activeCustomPresetId == null && focusState.preset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(label) },
                    )
                }

                customPresets.forEach { custom ->
                    val isSelected = focusState.activeCustomPresetId == custom.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCustomPreset(custom) },
                        label = {
                            Text(
                                text = "${custom.title} (${PersianDigits.formatNumber(custom.minutes, lang)})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    creatingNewPreset = false
                                    editingPresetTarget = custom
                                },
                                modifier = Modifier.size(20.dp),
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = strings.focusCustomPresetEdit, modifier = Modifier.size(14.dp))
                            }
                        },
                    )
                }

                FilterChip(
                    selected = false,
                    onClick = {
                        creatingNewPreset = true
                        editingPresetTarget = CustomFocusPreset(id = "", title = "", minutes = 45, isBreak = false)
                    },
                    leadingIcon = { Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.focusCustomPresetAdd) },
                    modifier = Modifier.testTag("add_custom_focus_preset_btn"),
                )
            }

            // Large Circular Ring Countdown (tap ring or Edit Duration pill to set minutes manually!)
            Box(
                modifier = Modifier
                    .size(204.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !focusState.isRunning) { showManualMinutesDialog = true },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val strokeWidth = 14.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formattedClock,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = focusState.activePresetTitle ?: when (focusState.preset) {
                            FocusPreset.FOCUS -> strings.focusModeLabel
                            FocusPreset.SHORT_BREAK -> strings.focusShortBreak
                            FocusPreset.LONG_BREAK -> strings.focusLongBreak
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!focusState.isRunning) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(Icons.Default.Tune, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(12.dp))
                                Text(
                                    text = strings.focusEditDuration,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Start/Pause & Stop controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                Button(
                    onClick = onToggleRunning,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("focus_toggle_btn"),
                ) {
                    Icon(
                        if (focusState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (focusState.isRunning) strings.focusPause else strings.focusStart)
                }
                OutlinedButton(
                    onClick = onStopAndReset,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("focus_stop_btn"),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.focusStop)
                }
            }

            // "Focusing On:" task selector
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { taskMenuOpen = true },
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = strings.focusingOnLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = selectedTask?.title ?: strings.focusSelectTaskHint,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                DropdownMenu(
                    expanded = taskMenuOpen,
                    onDismissRequest = { taskMenuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.focusSelectTaskHint) },
                        onClick = {
                            onSelectTask(null)
                            taskMenuOpen = false
                        },
                    )
                    activeTasks
                        .filter { it.status == TaskStatus.ACTIVE || it.status == TaskStatus.IN_PROGRESS }
                        .take(15)
                        .forEach { task ->
                            DropdownMenuItem(
                                text = { Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = {
                                    onSelectTask(task.id)
                                    taskMenuOpen = false
                                },
                            )
                        }
                }
            }

            // Logged focus total
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = "${strings.analyticsSessionsLabel}: ${PersianDigits.formatNumber(completedSessionsCount, lang)}  •  " +
                            "${PersianDigits.formatNumber(completedMinutesTotal, lang)} ${strings.durationMinutesSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }

    if (showManualMinutesDialog) {
        var minsInput by remember { mutableStateOf((focusState.totalSeconds / 60).coerceIn(1, 180).toString()) }
        AlertDialog(
            onDismissRequest = { showManualMinutesDialog = false },
            title = { Text(strings.focusEditDuration) },
            text = {
                OutlinedTextField(
                    value = minsInput,
                    onValueChange = { minsInput = it },
                    label = { Text(strings.focusDurationMinutesLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("focus_manual_minutes_input"),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = PersianDigits.toLatin(minsInput).toIntOrNull()?.coerceIn(1, 180)
                    if (parsed != null) {
                        onSetManualMinutes(parsed)
                    }
                    showManualMinutesDialog = false
                }) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showManualMinutesDialog = false }) { Text(strings.cancel) }
            },
        )
    }

    editingPresetTarget?.let { target ->
        var presetTitle by remember(target) { mutableStateOf(target.title) }
        var presetMins by remember(target) { mutableStateOf(target.minutes.toString()) }
        var isBreak by remember(target) { mutableStateOf(target.isBreak) }
        AlertDialog(
            onDismissRequest = { editingPresetTarget = null },
            title = { Text(if (creatingNewPreset) strings.focusCustomPresetAdd else strings.focusCustomPresetEdit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = presetTitle,
                        onValueChange = { presetTitle = it },
                        label = { Text(strings.focusCustomPresetTitleLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("custom_focus_title_input"),
                    )
                    OutlinedTextField(
                        value = presetMins,
                        onValueChange = { presetMins = it },
                        label = { Text(strings.focusDurationMinutesLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("custom_focus_minutes_input"),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isBreak = !isBreak },
                    ) {
                        Checkbox(checked = isBreak, onCheckedChange = { isBreak = it })
                        Text(strings.focusShortBreak, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!creatingNewPreset && target.id.isNotBlank()) {
                        TextButton(onClick = {
                            onDeleteCustomPreset(target.id)
                            editingPresetTarget = null
                        }) {
                            Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.delete, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(
                        enabled = presetTitle.isNotBlank() && (PersianDigits.toLatin(presetMins).toIntOrNull() ?: 0) > 0,
                        onClick = {
                            val parsed = PersianDigits.toLatin(presetMins).toIntOrNull()?.coerceIn(1, 180) ?: 25
                            onSaveCustomPreset(
                                if (creatingNewPreset) null else target.id,
                                presetTitle.trim(),
                                parsed,
                                isBreak,
                            )
                            editingPresetTarget = null
                        },
                    ) { Text(strings.save) }
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPresetTarget = null }) { Text(strings.cancel) }
            },
        )
    }
}
