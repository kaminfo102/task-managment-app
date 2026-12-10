package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pattern
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.core.date.PersianDigits
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.core.security.AppLockManager
import com.example.data.preferences.LockMethod
import kotlinx.coroutines.delay

@Composable
fun AppLockOverlay(
    lockMethod: LockMethod,
    appLockManager: AppLockManager,
    onSuppressNextAutoLock: () -> Unit,
    onVerifyCredential: (String) -> AppLockManager.VerifyResult,
    onUnlocked: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    val isSystemPromptLock = lockMethod == LockMethod.FINGERPRINT ||
        lockMethod == LockMethod.FACE ||
        lockMethod == LockMethod.BIOMETRIC ||
        lockMethod == LockMethod.PATTERN

    var input by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var lockoutSecs by remember { mutableIntStateOf(appLockManager.remainingLockoutSeconds()) }
    var useFallbackInput by remember { mutableStateOf(!isSystemPromptLock) }

    val legacyDeviceLockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onUnlocked()
        } else {
            errorMsg = strings.wrongCredentialError
        }
    }

    LaunchedEffect(lockoutSecs) {
        if (lockoutSecs > 0) {
            delay(1000L)
            lockoutSecs = appLockManager.remainingLockoutSeconds()
        }
    }

    val promptSubtitle = when (lockMethod) {
        LockMethod.FINGERPRINT -> strings.unlockWithFingerprint
        LockMethod.FACE -> strings.unlockWithFace
        LockMethod.PATTERN -> strings.unlockWithPhonePattern
        else -> strings.unlockWithBiometric
    }

    fun triggerSystemAuth() {
        if (activity == null) return
        val caps = appLockManager.inspectSecurityCapabilities()
        if (lockMethod == LockMethod.PATTERN) {
            if (caps.deviceCredentialReady) {
                onSuppressNextAutoLock()
                appLockManager.authenticateDeviceCredential(
                    activity = activity,
                    title = strings.appName,
                    subtitle = strings.unlockWithPhonePattern,
                    onSuccess = onUnlocked,
                    onErrorOrFallback = { err ->
                        if (appLockManager.hasCustomCredential()) {
                            useFallbackInput = true
                        } else {
                            errorMsg = err
                        }
                    },
                    onLaunchLegacyIntent = { intent ->
                        runCatching { legacyDeviceLockLauncher.launch(intent) }
                            .onFailure { errorMsg = strings.lockDevicePatternUnavailable }
                    },
                )
            } else if (appLockManager.hasCustomCredential()) {
                useFallbackInput = true
            } else {
                errorMsg = strings.lockDevicePatternUnavailable
            }
        } else if (appLockManager.isBiometricAvailable()) {
            onSuppressNextAutoLock()
            appLockManager.authenticateBiometric(
                activity = activity,
                title = strings.appName,
                subtitle = promptSubtitle,
                negativeButtonText = strings.cancel,
                onSuccess = onUnlocked,
                onErrorOrFallback = { err ->
                    if (appLockManager.hasCustomCredential()) {
                        useFallbackInput = true
                    } else {
                        errorMsg = err
                    }
                },
            )
        } else if (appLockManager.hasCustomCredential()) {
            useFallbackInput = true
        } else {
            errorMsg = strings.lockBiometricUnavailable
        }
    }

    LaunchedEffect(lockMethod) {
        if (isSystemPromptLock) {
            triggerSystemAuth()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("app_lock_overlay"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (lockMethod) {
                        LockMethod.FINGERPRINT -> Icons.Default.Fingerprint
                        LockMethod.FACE -> Icons.Default.Face
                        LockMethod.PATTERN -> Icons.Default.Pattern
                        else -> Icons.Default.Lock
                    },
                    contentDescription = strings.lockMethodLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(strings.appName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            if (lockoutSecs > 0) {
                Text(
                    text = "${strings.tooManyAttemptsLocked} (${PersianDigits.formatNumber(lockoutSecs, lang)})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            } else if (!useFallbackInput && isSystemPromptLock) {
                Button(
                    onClick = { triggerSystemAuth() },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = when (lockMethod) {
                            LockMethod.FACE -> Icons.Default.Face
                            LockMethod.PATTERN -> Icons.Default.Pattern
                            else -> Icons.Default.Fingerprint
                        },
                        contentDescription = null,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(promptSubtitle)
                }
                errorMsg?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (appLockManager.hasCustomCredential()) {
                    TextButton(onClick = { useFallbackInput = true }) {
                        Text(strings.useFallbackCredential)
                    }
                }
            } else {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; errorMsg = null },
                    label = { Text(strings.enterCredentialPrompt) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("lock_credential_input"),
                )

                errorMsg?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        when (val res = onVerifyCredential(PersianDigits.toLatin(input))) {
                            AppLockManager.VerifyResult.Success -> onUnlocked()
                            is AppLockManager.VerifyResult.Wrong -> {
                                errorMsg = strings.wrongCredentialError
                                input = ""
                            }
                            is AppLockManager.VerifyResult.LockedOut -> {
                                lockoutSecs = res.secondsRemaining
                                input = ""
                            }
                        }
                    },
                    enabled = input.isNotEmpty() && lockoutSecs == 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("lock_unlock_button"),
                ) {
                    Text(strings.confirm)
                }
                if (isSystemPromptLock) {
                    TextButton(onClick = {
                        useFallbackInput = false
                        triggerSystemAuth()
                    }) {
                        Text(promptSubtitle)
                    }
                }
            }
        }
    }
}
