package com.example.core.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class RemoteAppConfig(
    val googleSignInEnabled: Boolean = true,
    val phoneOtpEnabled: Boolean = true,
    val smsTemplateId: Long = SmsIrOtpManager.TEMPLATE_ID.toLong(),
    val smsTemplateName: String = SmsIrOtpManager.TEMPLATE_NAME,
    val smsOtpParamName: String = SmsIrOtpManager.OTP_PARAMETER_NAME,
    val smsOtpLength: Long = SmsIrOtpManager.DEFAULT_OTP_LENGTH.toLong(),
    val smsOtpExpirySeconds: Long = SmsIrOtpManager.DEFAULT_OTP_EXPIRY_SECONDS.toLong(),
    val smsResendCooldownSeconds: Long = SmsIrOtpManager.DEFAULT_RESEND_COOLDOWN_SECONDS.toLong(),
    val smsMaxAttempts: Long = SmsIrOtpManager.DEFAULT_MAX_ATTEMPTS.toLong(),
    val smsGatewayUrl: String = SmsIrOtpManager.VERIFY_ENDPOINT,
    val smsDisabledMessage: String = "",
    val cloudSyncEnabled: Boolean = true,
    val driveBackupEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val announcementText: String = "",
    val minVersionCode: Long = 1L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val COLLECTION_NAME = "app_config"
        const val DOCUMENT_ID = "settings"
        const val DOCUMENT_PATH = "$COLLECTION_NAME/$DOCUMENT_ID"

        fun fromRawMap(raw: Map<String, Any?>?): RemoteAppConfig {
            if (raw == null) return RemoteAppConfig()
            val templateId = ((raw["smsTemplateId"] as? Number)?.toLong()
                ?: SmsIrOtpManager.TEMPLATE_ID.toLong()).coerceIn(1L, 99_999_999L)
            val templateName = (raw["smsTemplateName"] as? String)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.take(64)
                ?: SmsIrOtpManager.TEMPLATE_NAME
            val paramName = (raw["smsOtpParamName"] as? String)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.take(32)
                ?: SmsIrOtpManager.OTP_PARAMETER_NAME
            val otpLength = ((raw["smsOtpLength"] as? Number)?.toLong()
                ?: SmsIrOtpManager.DEFAULT_OTP_LENGTH.toLong()).coerceIn(4L, 8L)
            val otpExpirySeconds = ((raw["smsOtpExpirySeconds"] as? Number)?.toLong()
                ?: SmsIrOtpManager.DEFAULT_OTP_EXPIRY_SECONDS.toLong()).coerceIn(60L, 900L)
            val resendCooldownSeconds = ((raw["smsResendCooldownSeconds"] as? Number)?.toLong()
                ?: SmsIrOtpManager.DEFAULT_RESEND_COOLDOWN_SECONDS.toLong()).coerceIn(15L, 300L)
            val maxAttempts = ((raw["smsMaxAttempts"] as? Number)?.toLong()
                ?: SmsIrOtpManager.DEFAULT_MAX_ATTEMPTS.toLong()).coerceIn(1L, 10L)
            val gatewayUrl = (raw["smsGatewayUrl"] as? String)
                ?.trim()
                ?.takeIf { it.startsWith("https://") && it.length in 8..200 }
                ?: SmsIrOtpManager.VERIFY_ENDPOINT
            val smsDisabledMsg = (raw["smsDisabledMessage"] as? String)?.trim()?.take(300).orEmpty()
            val minVer = ((raw["minVersionCode"] as? Number)?.toLong() ?: 1L).coerceIn(1L, 999_999L)
            val announcement = (raw["announcementText"] as? String)?.trim()?.take(500).orEmpty()
            val updatedBy = (raw["updatedBy"] as? String)?.trim()?.take(160).orEmpty()

            return RemoteAppConfig(
                googleSignInEnabled = raw["googleSignInEnabled"] as? Boolean ?: true,
                phoneOtpEnabled = raw["phoneOtpEnabled"] as? Boolean ?: true,
                smsTemplateId = templateId,
                smsTemplateName = templateName,
                smsOtpParamName = paramName,
                smsOtpLength = otpLength,
                smsOtpExpirySeconds = otpExpirySeconds,
                smsResendCooldownSeconds = resendCooldownSeconds,
                smsMaxAttempts = maxAttempts,
                smsGatewayUrl = gatewayUrl,
                smsDisabledMessage = smsDisabledMsg,
                cloudSyncEnabled = raw["cloudSyncEnabled"] as? Boolean ?: true,
                driveBackupEnabled = raw["driveBackupEnabled"] as? Boolean ?: true,
                maintenanceMode = raw["maintenanceMode"] as? Boolean ?: false,
                announcementText = announcement,
                minVersionCode = minVer,
                updatedBy = updatedBy,
                updatedAt = raw["updatedAt"] as? Timestamp,
            )
        }
    }
}

data class RemoteConfigState(
    val config: RemoteAppConfig = RemoteAppConfig(),
    val isSyncedFromServer: Boolean = false,
    val syncError: Boolean = false,
)

class RemoteAppConfigRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val serverOverrideState = MutableStateFlow<RemoteConfigState?>(null)

    fun observeConfigState(): Flow<RemoteConfigState> {
        val snapshotFlow = flow {
            emitAll(
                db.collection(RemoteAppConfig.COLLECTION_NAME)
                    .document(RemoteAppConfig.DOCUMENT_ID)
                    .snapshots(MetadataChanges.INCLUDE)
                    .map { snapshot ->
                        val parsed = if (snapshot.exists()) {
                            RemoteAppConfig.fromRawMap(snapshot.data)
                        } else {
                            RemoteAppConfig()
                        }
                        RemoteConfigState(
                            config = parsed,
                            isSyncedFromServer = !snapshot.metadata.isFromCache,
                            syncError = false,
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val toLog = firestoreError ?: (error as? Exception)
                        if (toLog != null && FirebaseAuth.getInstance().currentUser != null) {
                            handleFirestoreError(toLog, OperationType.GET, RemoteAppConfig.DOCUMENT_PATH)
                        }
                        emit(
                            RemoteConfigState(
                                config = RemoteAppConfig(),
                                isSyncedFromServer = false,
                                syncError = true,
                            )
                        )
                    }
            )
        }

        return combine(snapshotFlow, serverOverrideState) { live, serverFetch ->
            if (live.isSyncedFromServer) {
                live
            } else {
                serverFetch ?: live
            }
        }
    }

    fun observeConfig(): Flow<RemoteAppConfig> = observeConfigState().map { it.config }

    suspend fun fetchLatestFromServer(): Result<RemoteAppConfig> {
        return try {
            val snapshot = db.collection(RemoteAppConfig.COLLECTION_NAME)
                .document(RemoteAppConfig.DOCUMENT_ID)
                .get(Source.SERVER)
                .await()
            val config = if (snapshot.exists()) {
                RemoteAppConfig.fromRawMap(snapshot.data)
            } else {
                RemoteAppConfig()
            }
            serverOverrideState.value = RemoteConfigState(
                config = config,
                isSyncedFromServer = true,
                syncError = false,
            )
            Result.success(config)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (FirebaseAuth.getInstance().currentUser != null) {
                handleFirestoreError(e, OperationType.GET, RemoteAppConfig.DOCUMENT_PATH)
            }
            Result.failure(e)
        }
    }
}
