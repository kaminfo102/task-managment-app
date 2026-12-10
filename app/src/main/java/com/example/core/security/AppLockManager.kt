package com.example.core.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.data.preferences.LockMethod
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

enum class BiometricFeatureState {
    READY,
    NOT_ENROLLED,
    UNSUPPORTED,
}

data class SecurityCapabilities(
    val fingerprintState: BiometricFeatureState,
    val faceState: BiometricFeatureState,
    val deviceCredentialReady: Boolean,
) {
    val anyBiometricReady: Boolean
        get() = fingerprintState == BiometricFeatureState.READY || faceState == BiometricFeatureState.READY
}

/**
 * Manages App Lock credentials securely:
 * - Supports phone's native Pattern / Screen Lock via Android System Device Credential.
 * - Never stores plaintext PIN or password.
 * - Uses PBKDF2WithHmacSHA256 (120k iterations) + random 16-byte salt.
 * - Encrypts salt+hash metadata at rest using an AndroidKeyStore AES-256-GCM key.
 * - Enforces rate limiting & persistent lockout after 5 failed attempts.
 */
class AppLockManager(private val context: Context) {

    companion object {
        private const val KEY_ALIAS = "roozchin_lock_keystore_aes"
        private const val SECRET_FILE_NAME = "roozchin_lock_meta.enc"
        private const val PBKDF2_ITERATIONS = 120_000
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
    }

    private val secretFile: File get() = File(context.filesDir, SECRET_FILE_NAME)

    fun inspectSecurityCapabilities(): SecurityCapabilities {
        val pm = context.packageManager
        val bm = BiometricManager.from(context)
        val authStatus = bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )

        val hasFingerprintHw = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        val fingerprintState = when {
            !hasFingerprintHw -> BiometricFeatureState.UNSUPPORTED
            authStatus == BiometricManager.BIOMETRIC_SUCCESS -> BiometricFeatureState.READY
            authStatus == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricFeatureState.NOT_ENROLLED
            else -> BiometricFeatureState.UNSUPPORTED
        }

        val hasFaceHw = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            pm.hasSystemFeature(PackageManager.FEATURE_FACE)
        val faceState = when {
            !hasFaceHw -> BiometricFeatureState.UNSUPPORTED
            authStatus == BiometricManager.BIOMETRIC_SUCCESS -> BiometricFeatureState.READY
            authStatus == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricFeatureState.NOT_ENROLLED
            else -> BiometricFeatureState.UNSUPPORTED
        }

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val deviceCredentialReady = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            (km?.isDeviceSecure == true) ||
                bm.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            km?.isDeviceSecure == true
        }

        return SecurityCapabilities(
            fingerprintState = fingerprintState,
            faceState = faceState,
            deviceCredentialReady = deviceCredentialReady,
        )
    }

    fun isBiometricAvailable(): Boolean {
        val caps = inspectSecurityCapabilities()
        return caps.anyBiometricReady || caps.deviceCredentialReady
    }

    fun isMethodSupportedAndReady(method: LockMethod): Boolean {
        val caps = inspectSecurityCapabilities()
        return when (method) {
            LockMethod.FINGERPRINT -> caps.fingerprintState == BiometricFeatureState.READY
            LockMethod.FACE -> caps.faceState == BiometricFeatureState.READY
            LockMethod.PATTERN -> caps.deviceCredentialReady
            LockMethod.BIOMETRIC -> caps.anyBiometricReady || caps.deviceCredentialReady
            else -> true
        }
    }

    fun hasCustomCredential(): Boolean {
        val data = readMeta() ?: return false
        return data.optString("hash").isNotEmpty() && data.optString("salt").isNotEmpty()
    }

    fun getStoredCustomMethod(): LockMethod? {
        val raw = readMeta()?.optString("method", "") ?: return null
        return runCatching { LockMethod.valueOf(raw) }.getOrNull()
    }

    fun saveCustomCredential(method: LockMethod, rawSecret: String) {
        require(rawSecret.isNotEmpty())
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(rawSecret, salt)
        val meta = (readMeta() ?: JSONObject()).apply {
            put("method", method.name)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            put("failedAttempts", 0)
            put("lockoutUntilWall", 0L)
        }
        writeMeta(meta)
    }

    fun clearCredential() {
        if (secretFile.exists()) secretFile.delete()
    }

    fun remainingLockoutSeconds(): Int {
        val meta = readMeta() ?: return 0
        val nowWall = System.currentTimeMillis()
        val untilWall = meta.optLong("lockoutUntilWall", 0L)
        if (untilWall > nowWall) {
            return ((untilWall - nowWall + 999L) / 1000L).toInt()
        }
        return 0
    }

    sealed class VerifyResult {
        data object Success : VerifyResult()
        data class Wrong(val remainingAttempts: Int) : VerifyResult()
        data class LockedOut(val secondsRemaining: Int) : VerifyResult()
    }

    fun verifyCustomCredential(rawInput: String): VerifyResult {
        val meta = readMeta() ?: return VerifyResult.Wrong(MAX_FAILED_ATTEMPTS)
        val lockoutSecs = remainingLockoutSeconds()
        if (lockoutSecs > 0) return VerifyResult.LockedOut(lockoutSecs)

        val saltB64 = meta.optString("salt", "")
        val hashB64 = meta.optString("hash", "")
        if (saltB64.isEmpty() || hashB64.isEmpty()) return VerifyResult.Wrong(MAX_FAILED_ATTEMPTS)

        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(hashB64, Base64.NO_WRAP)
        val actualHash = pbkdf2(rawInput, salt)

        return if (MessageDigest.isEqual(expectedHash, actualHash)) {
            meta.put("failedAttempts", 0)
            meta.put("lockoutUntilWall", 0L)
            writeMeta(meta)
            VerifyResult.Success
        } else {
            val attempts = meta.optInt("failedAttempts", 0) + 1
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                meta.put("failedAttempts", 0)
                meta.put("lockoutUntilWall", System.currentTimeMillis() + LOCKOUT_DURATION_MS)
                writeMeta(meta)
                VerifyResult.LockedOut((LOCKOUT_DURATION_MS / 1000L).toInt())
            } else {
                meta.put("failedAttempts", attempts)
                writeMeta(meta)
                VerifyResult.Wrong(MAX_FAILED_ATTEMPTS - attempts)
            }
        }
    }

    /**
     * Authenticates using the phone's own Pattern / Screen Lock credential.
     * - API 30+: BiometricPrompt with DEVICE_CREDENTIAL authenticator.
     * - API 24..29: KeyguardManager.createConfirmDeviceCredentialIntent launched via activity result.
     */
    @Suppress("DEPRECATION")
    fun authenticateDeviceCredential(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onErrorOrFallback: (String) -> Unit,
        onLaunchLegacyIntent: (Intent) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val executor = ContextCompat.getMainExecutor(activity)
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            super.onAuthenticationError(errorCode, errString)
                            onErrorOrFallback(errString.toString())
                        }
                    },
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build()
                prompt.authenticate(info)
            }.onFailure {
                onErrorOrFallback(it.message ?: "Device lock error")
            }
        } else {
            val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val intent = km?.createConfirmDeviceCredentialIntent(title, subtitle)
            if (intent != null) {
                onLaunchLegacyIntent(intent)
            } else {
                onErrorOrFallback("Device pattern / screen lock is not set")
            }
        }
    }

    fun authenticateBiometric(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onErrorOrFallback: (String) -> Unit,
    ) {
        runCatching {
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        onErrorOrFallback(errString.toString())
                    }
                },
            )
            val infoBuilder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                infoBuilder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                infoBuilder.setNegativeButtonText(negativeButtonText)
            }
            prompt.authenticate(infoBuilder.build())
        }.onFailure {
            onErrorOrFallback(it.message ?: "Biometric prompt unavailable")
        }
    }

    private fun pbkdf2(secret: String, salt: ByteArray): ByteArray {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        return factory.generateSecret(spec).encoded
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun writeMeta(json: JSONObject) {
        val plaintext = json.toString().toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        val envelope = JSONObject().apply {
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ct", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }
        secretFile.writeText(envelope.toString(), Charsets.UTF_8)
    }

    private fun readMeta(): JSONObject? {
        if (!secretFile.exists()) return null
        return runCatching {
            val envelope = JSONObject(secretFile.readText(Charsets.UTF_8))
            val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
            val ct = Base64.decode(envelope.getString("ct"), Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(ct)
            JSONObject(String(plain, Charsets.UTF_8))
        }.getOrNull()
    }
}
