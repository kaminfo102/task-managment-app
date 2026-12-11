package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Upcoming
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.cloud.RemoteAppConfig
import com.example.core.date.CivilDate
import com.example.core.date.PersianDigits
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.data.db.TaskEntity
import com.example.data.db.TaskPriority
import com.example.data.db.TaskStatus
import com.example.ui.RoozchinUiState
import com.example.ui.TaskSortOption
import com.example.ui.components.TaskCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.BentoBlushBg
import com.example.ui.theme.BentoYellowBg
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralDarkContainer
import com.example.ui.theme.LocalRoozchinSpacing
import com.example.ui.theme.ThemeMode
import java.util.Calendar

private enum class TodayQuickTab { TODAY, UPCOMING, INBOX, ALL }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    state: RoozchinUiState,
    filteredTasks: List<TaskEntity>,
    onSearchChange: (String) -> Unit,
    onPriorityFilter: (TaskPriority?) -> Unit,
    onStatusFilter: (TaskStatus?) -> Unit,
    onGoalFilter: (String?) -> Unit,
    onSortChange: (TaskSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onRescheduleTask: (TaskEntity) -> Unit,
    onArchiveTask: (TaskEntity) -> Unit,
    onTrashTask: (TaskEntity) -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    onDeleteForever: (String) -> Unit,
    onOpenFocusTimer: () -> Unit,
    onStartFocusOnTask: (TaskEntity) -> Unit,
    onSetTaskStatus: (TaskEntity, TaskStatus) -> Unit,
    onOpenProfile: () -> Unit,
    isCloudSignedIn: Boolean = false,
    isOnline: Boolean = true,
    remoteConfig: RemoteAppConfig = RemoteAppConfig(),
    onOpenCloudAccount: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onRetryConnection: () -> Unit = {},
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val spacing = LocalRoozchinSpacing.current
    val today = remember { CivilDate.today() }
    var showFilters by remember { mutableStateOf(false) }
    var quickTab by rememberSaveable { mutableStateOf(TodayQuickTab.TODAY) }
    var dismissedAnnouncement by rememberSaveable(remoteConfig.announcementText) { mutableStateOf(false) }

    val isDarkTheme = when (state.preferences.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val greeting = remember(strings) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> strings.greetingMorning
            hour < 17 -> strings.greetingAfternoon
            else -> strings.greetingEvening
        }
    }

    val goalsById = remember(state.goals) { state.goals.associateBy { it.id } }
    val checklistByTask = remember(state.checklistItems) { state.checklistItems.groupBy { it.taskId } }
    val attachmentsByTask = remember(state.attachments) { state.attachments.groupBy { it.taskId } }

    fun TaskEntity.isOngoing(): Boolean = status == TaskStatus.ACTIVE || status == TaskStatus.IN_PROGRESS

    val activeAndCompleted = remember(state.tasks) {
        state.tasks.filter { it.isOngoing() || it.status == TaskStatus.COMPLETED }
    }
    val totalTaskCount = activeAndCompleted.size
    val completedTaskCount = activeAndCompleted.count { it.status == TaskStatus.COMPLETED }
    val completePct = if (totalTaskCount > 0) (completedTaskCount * 100) / totalTaskCount else 0
    val pendingPct = if (totalTaskCount > 0) 100 - completePct else 0

    val isDefaultActiveView = state.filter.statusFilter == TaskStatus.ACTIVE &&
        state.filter.searchQuery.isBlank() &&
        state.filter.priorityFilter == null &&
        state.filter.goalFilterId == null

    val overdueTasks = remember(filteredTasks, today) {
        filteredTasks.filter { it.isOngoing() && it.dueEpochDay != null && it.dueEpochDay < today.epochDay }
    }
    val todayTasks = remember(filteredTasks, today) {
        filteredTasks.filter { it.isOngoing() && it.dueEpochDay == today.epochDay }
    }
    val inboxTasks = remember(filteredTasks) {
        filteredTasks.filter { it.isOngoing() && it.dueEpochDay == null }
    }
    val upcomingTasks = remember(filteredTasks, today) {
        filteredTasks.filter { it.isOngoing() && it.dueEpochDay != null && it.dueEpochDay > today.epochDay }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("today_screen"),
        contentPadding = PaddingValues(
            horizontal = spacing.screenHorizontal,
            vertical = 8.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Compact Greeting Header (caption + single-line ellipsized user name) + Streak + Focus Shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    UserAvatar(
                        avatarPath = state.preferences.profileAvatarPath,
                        avatarUpdatedAt = state.preferences.profileAvatarUpdatedAt,
                        displayName = state.preferences.profileName,
                        colorIndex = state.preferences.profileAvatarColorIndex,
                        size = 40.dp,
                        contentDescription = strings.profileTitle,
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("today_profile_avatar"),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = "$greeting • ${today.format(lang, includeYear = false)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = state.preferences.profileName.ifBlank { strings.appName },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.reportSummary.currentStreakDays > 0) {
                        Surface(
                            color = if (isDarkTheme) MaterialTheme.colorScheme.tertiaryContainer else AmberTertiary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = strings.analyticsStreakLabel,
                                    tint = CoralAccent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = PersianDigits.formatNumber(state.reportSummary.currentStreakDays, lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenFocusTimer,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("today_focus_timer_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassBottom,
                                contentDescription = strings.focusTimerTitle,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.focusActionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenCloudAccount,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCloudSignedIn) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("today_cloud_account_btn"),
                    ) {
                        Box(
                            modifier = Modifier.padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isCloudSignedIn) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = strings.accountCloudTitle,
                                tint = if (isCloudSignedIn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenAbout,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("today_about_help_btn"),
                    ) {
                        Box(
                            modifier = Modifier.padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = strings.aboutUsTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Real-time Offline / No Internet Alert Banner
        if (!isOnline) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_offline_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.noInternetBannerTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = strings.noInternetBannerBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        TextButton(
                            onClick = onRetryConnection,
                            modifier = Modifier.testTag("today_offline_retry_btn"),
                        ) {
                            Text(
                                text = strings.retryConnectionLabel,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Live Admin Maintenance / Announcement Banner (controlled from External Admin Panel)
        val hasAnnouncement = remoteConfig.announcementText.isNotBlank() && !dismissedAnnouncement
        if (remoteConfig.maintenanceMode || hasAnnouncement) {
            item {
                val isMaint = remoteConfig.maintenanceMode
                Surface(
                    color = if (isMaint) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_admin_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isMaint) Icons.Default.WarningAmber else Icons.Default.Campaign,
                            contentDescription = null,
                            tint = if (isMaint) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (isMaint) strings.adminMaintenanceTitle else strings.adminAnnouncementLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isMaint) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = if (isMaint && remoteConfig.announcementText.isBlank()) {
                                    strings.adminMaintenanceBody
                                } else {
                                    remoteConfig.announcementText
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isMaint) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        if (!isMaint) {
                            IconButton(
                                onClick = { dismissedAnnouncement = true },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.dismissLabel,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Bento Summary Grid (keeps visual charm while exposing more task rows immediately)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AmberTertiary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Assignment,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = strings.totalTasksLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = PersianDigits.formatNumber(totalTaskCount, lang),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val completeCardBg = if (isDarkTheme) MaterialTheme.colorScheme.tertiaryContainer else BentoYellowBg
                    val pendingCardBg = if (isDarkTheme) CoralDarkContainer else BentoBlushBg

                    Surface(
                        color = completeCardBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Text(
                                        text = strings.completeStatusLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDarkTheme) MaterialTheme.colorScheme.onTertiaryContainer else Color(0xFF1E2A27),
                                    )
                                }
                                Text(
                                    text = "${PersianDigits.formatNumber(completePct, lang)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (completePct / 100f).coerceIn(0f, 1f) },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }

                    Surface(
                        color = pendingCardBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(CoralAccent)
                                    )
                                    Text(
                                        text = strings.pendingStatusLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDarkTheme) MaterialTheme.colorScheme.onSurface else Color(0xFF2B1C19),
                                    )
                                }
                                Text(
                                    text = "${PersianDigits.formatNumber(pendingPct, lang)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralAccent,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (pendingPct / 100f).coerceIn(0f, 1f) },
                                color = CoralAccent,
                                trackColor = CoralAccent.copy(alpha = 0.2f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }
            }
        }

        // Global Search + Filter button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.filter.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = strings.search) },
                    trailingIcon = {
                        if (state.filter.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = strings.clearFilters)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("today_search_input"),
                )
                FilterChip(
                    selected = showFilters || state.filter.statusFilter != TaskStatus.ACTIVE || state.filter.priorityFilter != null || state.filter.goalFilterId != null,
                    onClick = { showFilters = !showFilters },
                    leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(strings.filterAll) },
                    modifier = Modifier.testTag("today_filter_toggle"),
                )
            }
        }

        // Expandable Filters & Sort
        item {
            AnimatedVisibility(visible = showFilters) {
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.filterStatus, style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = onClearFilters) { Text(strings.clearFilters) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                TaskStatus.ACTIVE to strings.statusActive,
                                TaskStatus.IN_PROGRESS to strings.statusInProgress,
                                TaskStatus.COMPLETED to strings.statusCompleted,
                                TaskStatus.ARCHIVED to strings.statusArchived,
                                TaskStatus.TRASHED to strings.statusTrashed,
                                null to strings.filterAll,
                            ).forEach { (st, label) ->
                                FilterChip(
                                    selected = state.filter.statusFilter == st,
                                    onClick = { onStatusFilter(st) },
                                    label = { Text(label) },
                                )
                            }
                        }

                        Text(strings.filterPriority, style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = state.filter.priorityFilter == null,
                                onClick = { onPriorityFilter(null) },
                                label = { Text(strings.filterAll) },
                            )
                            listOf(
                                TaskPriority.LOW to strings.priorityLow,
                                TaskPriority.MEDIUM to strings.priorityMedium,
                                TaskPriority.HIGH to strings.priorityHigh,
                                TaskPriority.URGENT to strings.priorityUrgent,
                            ).forEach { (p, label) ->
                                FilterChip(
                                    selected = state.filter.priorityFilter == p,
                                    onClick = { onPriorityFilter(p) },
                                    label = { Text(label) },
                                )
                            }
                        }

                        if (state.goals.isNotEmpty()) {
                            Text(strings.filterGoal, style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = state.filter.goalFilterId == null,
                                    onClick = { onGoalFilter(null) },
                                    label = { Text(strings.filterAll) },
                                )
                                state.goals.forEach { g ->
                                    FilterChip(
                                        selected = state.filter.goalFilterId == g.id,
                                        onClick = { onGoalFilter(g.id) },
                                        label = { Text(g.title) },
                                    )
                                }
                            }
                        }

                        Text(strings.sortLabel, style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                TaskSortOption.DUE_DATE to strings.sortDueDate,
                                TaskSortOption.PRIORITY to strings.sortPriority,
                                TaskSortOption.TITLE to strings.sortTitle,
                            ).forEach { (opt, label) ->
                                FilterChip(
                                    selected = state.filter.sortOption == opt,
                                    onClick = { onSortChange(opt) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isDefaultActiveView) {
            // Quick Segmented Tabs (Image 2 Screen 2: Today | Upcoming | Inbox | All)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            TodayQuickTab.TODAY to strings.today,
                            TodayQuickTab.UPCOMING to strings.upcomingTabLabel,
                            TodayQuickTab.INBOX to strings.inboxSection,
                            TodayQuickTab.ALL to strings.filterAll,
                        ).forEach { (tab, label) ->
                            val selected = quickTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                                    )
                                    .clickable { quickTab = tab }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            when (quickTab) {
                TodayQuickTab.TODAY -> {
                    if (overdueTasks.isNotEmpty()) {
                        item {
                            SectionHeader(
                                icon = Icons.Default.WarningAmber,
                                title = strings.overdueSection,
                                tint = CoralAccent,
                            )
                        }
                        items(overdueTasks, key = { "overdue_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.onGoingSection,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(onClick = { quickTab = TodayQuickTab.ALL }) {
                                Text(strings.seeAll, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    if (todayTasks.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = strings.emptyTodayTitle,
                                hint = strings.emptyTodayHint,
                            )
                        }
                    } else {
                        items(todayTasks, key = { "today_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }

                    if (inboxTasks.isNotEmpty()) {
                        item {
                            SectionHeader(
                                icon = Icons.Default.Inbox,
                                title = strings.inboxSection,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        items(inboxTasks.take(4), key = { "inbox_preview_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }
                }

                TodayQuickTab.UPCOMING -> {
                    item {
                        SectionHeader(
                            icon = Icons.Default.Upcoming,
                            title = strings.upcomingTabLabel,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (upcomingTasks.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = strings.emptyTodayTitle,
                                hint = strings.emptyTodayHint,
                            )
                        }
                    } else {
                        items(upcomingTasks, key = { "upcoming_tab_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }
                }

                TodayQuickTab.INBOX -> {
                    item {
                        SectionHeader(
                            icon = Icons.Default.Inbox,
                            title = strings.inboxSection,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (inboxTasks.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = strings.emptyInboxTitle,
                                hint = strings.emptyInboxHint,
                            )
                        }
                    } else {
                        items(inboxTasks, key = { "inbox_tab_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }
                }

                TodayQuickTab.ALL -> {
                    if (overdueTasks.isNotEmpty()) {
                        item {
                            SectionHeader(
                                icon = Icons.Default.WarningAmber,
                                title = strings.overdueSection,
                                tint = CoralAccent,
                            )
                        }
                        items(overdueTasks, key = { "all_overdue_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            icon = Icons.Default.Today,
                            title = strings.dueTodaySection,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (todayTasks.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = strings.emptyTodayTitle,
                                hint = strings.emptyTodayHint,
                            )
                        }
                    } else {
                        items(todayTasks, key = { "all_today_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }

                    if (upcomingTasks.isNotEmpty()) {
                        item {
                            SectionHeader(
                                icon = Icons.Default.Upcoming,
                                title = strings.upcomingTabLabel,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(upcomingTasks, key = { "all_upcoming_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }

                    if (inboxTasks.isNotEmpty()) {
                        item {
                            SectionHeader(
                                icon = Icons.Default.Inbox,
                                title = strings.inboxSection,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        items(inboxTasks, key = { "all_inbox_${it.id}" }) { task ->
                            val checks = checklistByTask[task.id].orEmpty()
                            TaskCard(
                                task = task,
                                goal = task.goalId?.let { goalsById[it] },
                                checklistDoneCount = checks.count { it.isDone },
                                checklistTotalCount = checks.size,
                                attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                                use24HourTime = state.preferences.use24HourTime,
                                onToggleComplete = { onToggleTask(task) },
                                onClick = { onEditTask(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onArchive = { onArchiveTask(task) },
                                onDelete = { onTrashTask(task) },
                                onStartFocus = { onStartFocusOnTask(task) },
                                onSetInProgress = {
                                    onSetTaskStatus(
                                        task,
                                        if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        } else {
            if (filteredTasks.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = strings.emptyTodayTitle,
                        hint = strings.clearFilters,
                    )
                }
            } else {
                items(filteredTasks, key = { "filtered_${it.id}" }) { task ->
                    val checks = checklistByTask[task.id].orEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TaskCard(
                            task = task,
                            goal = task.goalId?.let { goalsById[it] },
                            checklistDoneCount = checks.count { it.isDone },
                            checklistTotalCount = checks.size,
                            attachmentCount = attachmentsByTask[task.id]?.size ?: 0,
                            use24HourTime = state.preferences.use24HourTime,
                            onToggleComplete = { onToggleTask(task) },
                            onClick = { onEditTask(task) },
                            onReschedule = { onRescheduleTask(task) },
                            onArchive = { onArchiveTask(task) },
                            onDelete = { onTrashTask(task) },
                            onStartFocus = { onStartFocusOnTask(task) },
                            onSetInProgress = {
                                onSetTaskStatus(
                                    task,
                                    if (task.status == TaskStatus.IN_PROGRESS) TaskStatus.ACTIVE else TaskStatus.IN_PROGRESS,
                                )
                            },
                        )
                        if (task.status == TaskStatus.ARCHIVED || task.status == TaskStatus.TRASHED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { onRestoreTask(task) }) {
                                    Icon(Icons.Default.RestoreFromTrash, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.restore)
                                }
                                if (task.status == TaskStatus.TRASHED) {
                                    TextButton(onClick = { onDeleteForever(task.id) }) {
                                        Icon(Icons.Default.DeleteForever, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.deleteForever, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color,
) {
    Row(
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = tint)
    }
}

@Composable
private fun EmptySectionCard(title: String, hint: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
