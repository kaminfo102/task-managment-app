package com.example.ui.components

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.cloud.CloudAuthManager
import com.example.core.cloud.CloudSyncUiState
import com.example.core.cloud.RemoteAppConfig
import com.example.core.cloud.SmsIrOtpManager
import com.example.core.cloud.SmsIrSendResult
import com.example.core.cloud.SmsIrVerifyResult
import com.example.core.date.PersianDigits
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AccountAuthDialog(
    currentUser: FirebaseUser?,
    verifiedPhone: String,
    smsIrOtpManager: SmsIrOtpManager,
    remoteConfig: RemoteAppConfig = RemoteAppConfig(),
    isOnline: Boolean = true,
    isConfigSyncedFromServer: Boolean = false,
    onRefreshRemoteConfig: () -> Unit = {},
    cloudState: CloudSyncUiState?,
    isCloudBusy: Boolean,
    isDriveBusy: Boolean,
    onSuppressNextAutoLock: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSignedIn: (FirebaseUser) -> Unit,
    onPhoneSignedIn: (String) -> Unit,
    onSyncToCloud: () -> Unit,
    onPullFromCloud: () -> Unit,
    onDriveUpload: () -> Unit,
    onDriveRestore: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authTab by remember {
        mutableIntStateOf(if (remoteConfig.googleSignInEnabled || !remoteConfig.phoneOtpEnabled) 0 else 1)
    } // 0 = Gmail, 1 = Phone OTP (sms.ir)
    var isAuthLoading by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendCooldown by remember { mutableIntStateOf(0) }
    var authError by remember { mutableStateOf<String?>(null) }

    val isSignedInAny = currentUser != null || verifiedPhone.isNotBlank()
    val expectedOtpLength = remoteConfig.smsOtpLength.toInt().coerceIn(4, 8)

    LaunchedEffect(isOnline) {
        if (isOnline) {
            onRefreshRemoteConfig()
        }
    }

    LaunchedEffect(remoteConfig.googleSignInEnabled, remoteConfig.phoneOtpEnabled) {
        if (authTab == 0 && !remoteConfig.googleSignInEnabled && remoteConfig.phoneOtpEnabled) {
            authTab = 1
        } else if (authTab == 1 && !remoteConfig.phoneOtpEnabled && remoteConfig.googleSignInEnabled) {
            authTab = 0
        }
    }

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown--
        }
    }

    fun triggerGoogleSignIn() {
        if (!isOnline) {
            authError = strings.noInternetActionError
            return
        }
        val activity = context as? Activity
        if (activity == null) {
            authError = "Activity context required"
            return
        }
        authError = null
        isAuthLoading = true
        onSuppressNextAutoLock()
        CloudAuthManager.onGoogleSignInClicked(
            activity = activity,
            credentialManager = credentialManager,
            onAuthSuccess = { user ->
                isAuthLoading = false
                onShowMessage(strings.authSignedInSuccessMsg)
                onSignedIn(user)
            },
            onAuthError = { msg ->
                isAuthLoading = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = {
                isAuthLoading = false
            },
        )
    }

    fun triggerSmsIrOtpSend() {
        if (!isOnline) {
            authError = strings.noInternetActionError
            return
        }
        if (!remoteConfig.phoneOtpEnabled) {
            authError = remoteConfig.smsDisabledMessage.ifBlank { strings.authMethodDisabledByAdmin }
            return
        }
        authError = null
        isAuthLoading = true
        scope.launch {
            val res = smsIrOtpManager.sendOtp(
                rawPhone = phoneInput,
                templateIdOverride = remoteConfig.smsTemplateId.toInt(),
                otpParamNameOverride = remoteConfig.smsOtpParamName,
                otpLengthOverride = expectedOtpLength,
                otpExpirySecondsOverride = remoteConfig.smsOtpExpirySeconds.toInt(),
                maxAttemptsOverride = remoteConfig.smsMaxAttempts.toInt(),
                gatewayUrlOverride = remoteConfig.smsGatewayUrl,
            )
            isAuthLoading = false
            when (res) {
                is SmsIrSendResult.Sent -> {
                    verificationId = res.verificationId
                    resendCooldown = remoteConfig.smsResendCooldownSeconds.toInt().coerceIn(15, 300)
                    onShowMessage(strings.authOtpSentMsg)
                }
                SmsIrSendResult.InvalidPhone -> {
                    authError = strings.authInvalidPhoneMsg
                }
                SmsIrSendResult.MissingApiKey -> {
                    authError = strings.smsIrMissingKeyMsg
                }
                SmsIrSendResult.NoInternet -> {
                    authError = strings.noInternetActionError
                }
                is SmsIrSendResult.Failed -> {
                    authError = res.message
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isSignedInAny) Icons.Default.CloudSync else Icons.Default.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = strings.accountCloudTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isOnline) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("auth_offline_warning"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = strings.noInternetActionError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                if (!isSignedInAny) {
                    Text(
                        text = strings.accountCloudSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = authTab == 0,
                            onClick = { authTab = 0; authError = null },
                            label = { Text(strings.authGoogleTab, maxLines = 1) },
                            leadingIcon = { Icon(Icons.Default.Email, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f).testTag("auth_tab_google"),
                        )
                        FilterChip(
                            selected = authTab == 1,
                            onClick = { authTab = 1; authError = null },
                            label = { Text(strings.authPhoneTab, maxLines = 1) },
                            leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f).testTag("auth_tab_phone"),
                        )
                    }

                    if (authTab == 0) {
                        if (!remoteConfig.googleSignInEnabled) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = strings.authMethodDisabledByAdmin,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                )
                            }
                        } else {
                            Button(
                                onClick = { triggerGoogleSignIn() },
                                enabled = !isAuthLoading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("google_sign_in_btn"),
                            ) {
                                if (isAuthLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(Icons.Default.Email, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.authSignInWithGoogle)
                                }
                            }
                        }
                    } else {
                        if (!remoteConfig.phoneOtpEnabled) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = remoteConfig.smsDisabledMessage.ifBlank { strings.authMethodDisabledByAdmin },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                )
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isConfigSyncedFromServer) Icons.Default.CloudDone else Icons.Default.WifiOff,
                                                contentDescription = null,
                                                tint = if (isConfigSyncedFromServer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = if (isConfigSyncedFromServer) {
                                                    strings.remoteConfigSyncedOnlineLabel
                                                } else {
                                                    strings.remoteConfigOfflineCacheLabel
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isConfigSyncedFromServer) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                        Text(
                                            text = "${remoteConfig.smsTemplateName} • #${remoteConfig.smsTemplateId} (${PersianDigits.formatNumber(expectedOtpLength, lang)}x)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (!isOnline) {
                                                authError = strings.noInternetActionError
                                            } else {
                                                authError = null
                                                onRefreshRemoteConfig()
                                            }
                                        },
                                        modifier = Modifier.testTag("refresh_sms_config_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = strings.refreshRemoteConfigLabel,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it; authError = null },
                                label = { Text(strings.authPhoneLabel) },
                                placeholder = { Text("09123456789") },
                                leadingIcon = { Icon(Icons.Default.PhoneAndroid, null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("phone_auth_input"),
                            )

                            if (verificationId == null) {
                                Button(
                                    onClick = { triggerSmsIrOtpSend() },
                                    enabled = !isAuthLoading && phoneInput.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("send_otp_btn"),
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Icon(Icons.Default.Sms, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.authSendOtp)
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = otpCode,
                                    onValueChange = { raw ->
                                        otpCode = raw.filter { it.isDigit() || it in '۰'..'۹' || it in '٠'..'٩' }
                                            .take(expectedOtpLength)
                                        authError = null
                                    },
                                    label = { Text(strings.authOtpCodeLabel) },
                                    leadingIcon = { Icon(Icons.Default.Key, null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("otp_code_input"),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            val vid = verificationId ?: return@Button
                                            authError = null
                                            when (val verifyRes = smsIrOtpManager.verifyOtp(vid, otpCode)) {
                                                is SmsIrVerifyResult.Verified -> {
                                                    onShowMessage(strings.authSignedInSuccessMsg)
                                                    onPhoneSignedIn(verifyRes.normalizedMobile)
                                                }
                                                SmsIrVerifyResult.InvalidCode -> {
                                                    authError = strings.authInvalidOtpMsg
                                                }
                                                SmsIrVerifyResult.ExpiredOrMissing -> {
                                                    verificationId = null
                                                    otpCode = ""
                                                    authError = strings.smsIrOtpExpiredMsg
                                                }
                                                SmsIrVerifyResult.TooManyAttempts -> {
                                                    verificationId = null
                                                    otpCode = ""
                                                    authError = strings.smsIrTooManyAttemptsMsg
                                                }
                                            }
                                        },
                                        enabled = !isAuthLoading && otpCode.trim().length >= expectedOtpLength,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).testTag("verify_otp_btn"),
                                    ) {
                                        Text(strings.authVerifyOtp)
                                    }

                                    OutlinedButton(
                                        onClick = { triggerSmsIrOtpSend() },
                                        enabled = !isAuthLoading && resendCooldown == 0,
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        val cooldownText = if (resendCooldown > 0) {
                                            "${PersianDigits.formatNumber(resendCooldown, lang)}s"
                                        } else {
                                            strings.authResendOtp
                                        }
                                        Text(cooldownText, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val primaryTitle = currentUser?.displayName?.takeIf { it.isNotBlank() }
                        ?: currentUser?.email?.takeIf { it.isNotBlank() }
                        ?: verifiedPhone.takeIf { it.isNotBlank() }
                        ?: currentUser?.uid?.take(12).orEmpty()

                    val secondarySubtitle = listOfNotNull(
                        currentUser?.email?.takeIf { it.isNotBlank() },
                        verifiedPhone.takeIf { it.isNotBlank() } ?: currentUser?.phoneNumber?.takeIf { it.isNotBlank() },
                    ).distinct().joinToString(" • ")

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = primaryTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (secondarySubtitle.isNotBlank()) {
                                    Text(
                                        text = secondarySubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    if (currentUser != null) {
                        when (cloudState) {
                            is CloudSyncUiState.Ready -> {
                                Text(
                                    text = String.format(
                                        strings.cloudLastSyncTasksGoalsFormat,
                                        cloudState.cloudTaskCount,
                                        cloudState.cloudGoalCount,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            is CloudSyncUiState.Error -> {
                                Text(
                                    text = cloudState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            else -> Unit
                        }

                        if (remoteConfig.cloudSyncEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        if (!isOnline) authError = strings.noInternetActionError
                                        else {
                                            authError = null
                                            onSyncToCloud()
                                        }
                                    },
                                    enabled = !isCloudBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("cloud_sync_now_btn"),
                                ) {
                                    if (isCloudBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.cloudSyncNow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (!isOnline) authError = strings.noInternetActionError
                                        else {
                                            authError = null
                                            onPullFromCloud()
                                        }
                                    },
                                    enabled = !isCloudBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("cloud_pull_btn"),
                                ) {
                                    Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.cloudRestoreFromCloud, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else {
                            Text(
                                text = strings.cloudFeatureDisabledByAdmin,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                        Text(
                            text = strings.driveBackupTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        if (remoteConfig.driveBackupEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        if (!isOnline) authError = strings.noInternetActionError
                                        else {
                                            authError = null
                                            onDriveUpload()
                                        }
                                    },
                                    enabled = !isDriveBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("drive_upload_btn"),
                                ) {
                                    if (isDriveBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Icon(Icons.Default.Backup, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.driveUploadBackup, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (!isOnline) authError = strings.noInternetActionError
                                        else {
                                            authError = null
                                            onDriveRestore()
                                        }
                                    },
                                    enabled = !isDriveBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("drive_restore_btn"),
                                ) {
                                    Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.driveRestoreBackup, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else {
                            Text(
                                text = strings.cloudFeatureDisabledByAdmin,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        // Signed in with SMS.ir phone OTP; offer optional Google link for Cloud Sync & Drive
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = strings.authConnectGoogleForCloudMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (remoteConfig.googleSignInEnabled) {
                                    Button(
                                        onClick = { triggerGoogleSignIn() },
                                        enabled = !isAuthLoading,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("connect_google_from_phone_btn"),
                                    ) {
                                        if (isAuthLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        } else {
                                            Icon(Icons.Default.Email, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.authSignInWithGoogle)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = strings.authMethodDisabledByAdmin,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.authSignOut)
                    }
                }

                if (!authError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = authError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        },
    )
}
