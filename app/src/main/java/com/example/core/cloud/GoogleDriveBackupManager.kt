package com.example.core.cloud

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsResolution(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Failed(val message: String) : DriveAuthOutcome
}

class GoogleDriveBackupManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build(),
) {
    companion object {
        const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
        const val BACKUP_FILE_NAME = "roozchin_cloud_backup.rbackup"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    }

    suspend fun authorizeDriveAccess(activity: Activity): DriveAuthOutcome {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(SCOPE_DRIVE_FILE)))
                .build()
            val result = Identity.getAuthorizationClient(activity)
                .authorize(request)
                .await()

            val resolutionIntent = result.pendingIntent
            if (result.hasResolution() && resolutionIntent != null) {
                DriveAuthOutcome.NeedsResolution(resolutionIntent)
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthOutcome.Authorized(token)
                } else {
                    DriveAuthOutcome.Failed("Missing Drive access token")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DriveAuthOutcome.Failed(e.localizedMessage ?: "Drive authorization failed")
        }
    }

    fun extractTokenFromResolutionIntent(activity: Activity, data: Intent?): String? {
        if (data == null) return null
        return runCatching {
            val authResult = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
            authResult.accessToken?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    suspend fun uploadEncryptedBackup(accessToken: String, backupBytes: ByteArray): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val existingFileId = findExistingBackupFileId(accessToken)
                val metadataJson = JSONObject().apply {
                    put("name", BACKUP_FILE_NAME)
                    put("mimeType", "application/octet-stream")
                    put("description", "Roozchin encrypted backup & settings snapshot")
                }.toString()

                val multipartBody = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(
                        metadataJson.toRequestBody("application/json; charset=UTF-8".toMediaType())
                    )
                    .addPart(
                        backupBytes.toRequestBody("application/octet-stream".toMediaType())
                    )
                    .build()

                val requestBuilder = Request.Builder()
                    .header("Authorization", "Bearer $accessToken")

                val request = if (existingFileId != null) {
                    requestBuilder
                        .url("$DRIVE_UPLOAD_URL/$existingFileId?uploadType=multipart")
                        .patch(multipartBody)
                        .build()
                } else {
                    requestBuilder
                        .url("$DRIVE_UPLOAD_URL?uploadType=multipart")
                        .post(multipartBody)
                        .build()
                }

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Drive upload HTTP ${response.code}: $bodyStr")
                        )
                    }
                    val fileId = runCatching { JSONObject(bodyStr).optString("id") }.getOrDefault(existingFileId ?: "")
                    Result.success(fileId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadLatestEncryptedBackup(accessToken: String): Result<ByteArray?> =
        withContext(Dispatchers.IO) {
            try {
                val fileId = findExistingBackupFileId(accessToken) ?: return@withContext Result.success(null)
                val request = Request.Builder()
                    .url("$DRIVE_FILES_URL/$fileId?alt=media")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        return@withContext Result.failure(
                            IllegalStateException("Drive download HTTP ${response.code}: $errBody")
                        )
                    }
                    val bytes = response.body?.bytes()
                    Result.success(bytes)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun findExistingBackupFileId(accessToken: String): String? {
        val rawQuery = "name='$BACKUP_FILE_NAME' and trashed=false"
        val encodedQ = URLEncoder.encode(rawQuery, "UTF-8")
        val url = "$DRIVE_FILES_URL?q=$encodedQ&spaces=drive&orderBy=modifiedTime%20desc&pageSize=1&fields=files(id,name,modifiedTime)"
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            val files = runCatching { JSONObject(body).optJSONArray("files") }.getOrNull() ?: return null
            if (files.length() == 0) return null
            return files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
        }
    }
}
