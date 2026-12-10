package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.date.PersianDigits
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.CoralAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditorSheet(
    prefs: UserPreferences,
    completedCount: Int,
    streakDays: Int,
    onSuppressNextAutoLock: () -> Unit,
    onPickAvatarUri: (Uri) -> Unit,
    onRemoveAvatar: () -> Unit,
    onSaveProfile: (name: String, role: String, email: String, bio: String, colorIndex: Int) -> Unit,
    onShowMessage: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(prefs.profileName) { mutableStateOf(prefs.profileName) }
    var role by remember(prefs.profileRole) { mutableStateOf(prefs.profileRole) }
    var email by remember(prefs.profileEmail) { mutableStateOf(prefs.profileEmail) }
    var bio by remember(prefs.profileBio) { mutableStateOf(prefs.profileBio) }
    var colorIndex by remember(prefs.profileAvatarColorIndex) { mutableIntStateOf(prefs.profileAvatarColorIndex) }

    val legacyPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPickAvatarUri(uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickAvatarUri(uri)
        }
    }

    fun launchImagePicker() {
        onSuppressNextAutoLock()
        val launchedPrimary = runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.isSuccess
        if (!launchedPrimary) {
            runCatching {
                legacyPhotoPickerLauncher.launch("image/*")
            }.onFailure {
                onShowMessage(strings.profilePhotoErrorMsg)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("profile_editor_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.profileTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = strings.close)
                }
            }

            // Large Avatar Preview + Photo Picker Controls (Zero-permission Photo Picker + GetContent fallback)
            UserAvatar(
                avatarPath = prefs.profileAvatarPath,
                avatarUpdatedAt = prefs.profileAvatarUpdatedAt,
                displayName = name,
                colorIndex = colorIndex,
                size = 86.dp,
                showEditBadge = true,
                contentDescription = strings.profileTitle,
                onClick = { launchImagePicker() },
                modifier = Modifier.testTag("profile_avatar_preview"),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { launchImagePicker() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("profile_pick_photo_btn"),
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.profileChangePhoto)
                }
                if (prefs.profileAvatarPath.isNotBlank()) {
                    OutlinedButton(
                        onClick = onRemoveAvatar,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("profile_remove_photo_btn"),
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.profileRemovePhoto, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Default Avatar Color Preset Dots
            if (prefs.profileAvatarPath.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.profileAvatarStyleLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProfileAvatarPaletteColors.forEachIndexed { idx, pair ->
                        val isSel = colorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                                .clickable { colorIndex = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSel) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Mini Personal Productivity Stats Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProfileStatBadge(
                    icon = Icons.Default.TaskAlt,
                    tint = MaterialTheme.colorScheme.primary,
                    value = PersianDigits.formatNumber(completedCount, lang),
                    label = strings.completeStatusLabel,
                    modifier = Modifier.weight(1f),
                )
                ProfileStatBadge(
                    icon = Icons.Default.LocalFireDepartment,
                    tint = CoralAccent,
                    value = "${PersianDigits.formatNumber(streakDays, lang)} ${strings.analyticsDaysSuffix}",
                    label = strings.analyticsStreakLabel,
                    modifier = Modifier.weight(1f),
                )
                ProfileStatBadge(
                    icon = Icons.Default.HourglassBottom,
                    tint = MaterialTheme.colorScheme.secondary,
                    value = "${PersianDigits.formatNumber(prefs.focusMinutesTotal, lang)} ${strings.durationMinutesSuffix}",
                    label = strings.analyticsFocusTotalLabel,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.profileNameLabel) },
                leadingIcon = { Icon(Icons.Default.Person, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
            )

            OutlinedTextField(
                value = role,
                onValueChange = { role = it },
                label = { Text(strings.profileRoleLabel) },
                leadingIcon = { Icon(Icons.Default.Badge, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("profile_role_input"),
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(strings.profileEmailLabel) },
                leadingIcon = { Icon(Icons.Default.Email, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("profile_email_input"),
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text(strings.profileBioLabel) },
                leadingIcon = { Icon(Icons.Default.Notes, null) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("profile_bio_input"),
            )

            Button(
                onClick = {
                    onSaveProfile(name, role, email, bio, colorIndex)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("profile_save_btn"),
            ) {
                Text(strings.save)
            }
        }
    }
}

@Composable
private fun ProfileStatBadge(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
