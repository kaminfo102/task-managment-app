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
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

@Keep
@IgnoreExtraProperties
data class RemoteAppConfig(
    val googleSignInEnabled: Boolean = true,
    val phoneOtpEnabled: Boolean = true,
    val smsTemplateId: Long = SmsIrOtpManager.TEMPLATE_ID.toLong(),
    val smsTemplateName: String = SmsIrOtpManager.TEMPLATE_NAME,
    val smsOtpParamName: String = SmsIrOtpManager.OTP_PARAMETER_NAME,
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
            val minVer = ((raw["minVersionCode"] as? Number)?.toLong() ?: 1L).coerceIn(1L, 999_999L)
            val announcement = (raw["announcementText"] as? String)?.trim()?.take(500).orEmpty()
            val updatedBy = (raw["updatedBy"] as? String)?.trim()?.take(160).orEmpty()

            return RemoteAppConfig(
                googleSignInEnabled = raw["googleSignInEnabled"] as? Boolean ?: true,
                phoneOtpEnabled = raw["phoneOtpEnabled"] as? Boolean ?: true,
                smsTemplateId = templateId,
                smsTemplateName = templateName,
                smsOtpParamName = paramName,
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

class RemoteAppConfigRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeConfig(): Flow<RemoteAppConfig> = flow {
        emitAll(
            db.collection(RemoteAppConfig.COLLECTION_NAME)
                .document(RemoteAppConfig.DOCUMENT_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            RemoteAppConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ) ?: RemoteAppConfig.fromRawMap(snapshot.data)
                    } else {
                        RemoteAppConfig()
                    }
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
                    emit(RemoteAppConfig())
                }
        )
    }
}
