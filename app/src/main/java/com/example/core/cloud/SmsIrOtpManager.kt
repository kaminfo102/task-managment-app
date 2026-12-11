package com.example.core.cloud

import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Serializable
private data class SmsIrParameterDto(
    val name: String,
    val value: String,
)

@Serializable
private data class SmsIrVerifyRequestDto(
    val mobile: String,
    val templateId: Int,
    val parameters: List<SmsIrParameterDto>,
)

@Serializable
private data class SmsIrVerifyResponseDto(
    val status: Int = -1,
    val message: String = "",
)

sealed interface SmsIrSendResult {
    data class Sent(
        val verificationId: String,
        val normalizedMobile: String,
    ) : SmsIrSendResult

    data object MissingApiKey : SmsIrSendResult
    data object InvalidPhone : SmsIrSendResult
    data object NoInternet : SmsIrSendResult
    data class Failed(val message: String) : SmsIrSendResult
}

sealed interface SmsIrVerifyResult {
    data class Verified(val normalizedMobile: String) : SmsIrVerifyResult
    data object ExpiredOrMissing : SmsIrVerifyResult
    data object InvalidCode : SmsIrVerifyResult
    data object TooManyAttempts : SmsIrVerifyResult
}

class SmsIrOtpManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build(),
    private val apiKeyProvider: () -> String = { BuildConfig.SMS_IR_API_KEY },
    private val timeProviderMillis: () -> Long = { System.currentTimeMillis() },
    private val otpGenerator: (() -> String)? = null,
    private val httpPostOverride: ((url: String, apiKey: String, jsonBody: String) -> Pair<Int, String>)? = null,
) {
    private data class OtpSession(
        val verificationId: String,
        val normalizedMobile: String,
        val codeHash: String,
        val expiresAtMillis: Long,
        @Volatile var remainingAttempts: Int,
    )

    private val sessions = ConcurrentHashMap<String, OtpSession>()

    companion object {
        const val VERIFY_ENDPOINT = "https://api.sms.ir/v1/send/verify"
        const val TEMPLATE_NAME = "ksmk-otp"
        const val TEMPLATE_ID = 759122
        const val OTP_PARAMETER_NAME = "Code"
        const val DEFAULT_OTP_LENGTH = 6
        const val DEFAULT_OTP_EXPIRY_SECONDS = 180
        const val DEFAULT_RESEND_COOLDOWN_SECONDS = 60
        const val DEFAULT_MAX_ATTEMPTS = 5
        private val secureRandom = SecureRandom()
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun generateNumericOtp(length: Int): String {
            val safeLen = length.coerceIn(4, 8)
            return buildString(safeLen) {
                repeat(safeLen) { idx ->
                    val digit = if (idx == 0) 1 + secureRandom.nextInt(9) else secureRandom.nextInt(10)
                    append(digit)
                }
            }
        }

        fun toAsciiDigits(raw: String): String = buildString {
            raw.trim().forEach { ch ->
                when (ch) {
                    in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                    in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                    else -> append(ch)
                }
            }
        }

        fun normalizeIranMobile(rawInput: String): String? {
            val cleaned = toAsciiDigits(rawInput)
                .replace(" ", "")
                .replace("-", "")
                .replace("(", "")
                .replace(")", "")

            val local = when {
                cleaned.startsWith("+98") -> "0${cleaned.drop(3)}"
                cleaned.startsWith("0098") -> "0${cleaned.drop(4)}"
                cleaned.startsWith("98") && cleaned.length == 12 -> "0${cleaned.drop(2)}"
                cleaned.startsWith("9") && cleaned.length == 10 -> "0$cleaned"
                cleaned.startsWith("09") -> cleaned
                else -> return null
            }

            return if (local.matches(Regex("^09\\d{9}$"))) local else null
        }

        internal fun sha256Otp(mobile: String, code: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("$mobile:$code".toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }

    suspend fun sendOtp(
        rawPhone: String,
        templateIdOverride: Int = TEMPLATE_ID,
        otpParamNameOverride: String = OTP_PARAMETER_NAME,
        otpLengthOverride: Int = DEFAULT_OTP_LENGTH,
        otpExpirySecondsOverride: Int = DEFAULT_OTP_EXPIRY_SECONDS,
        maxAttemptsOverride: Int = DEFAULT_MAX_ATTEMPTS,
        gatewayUrlOverride: String = VERIFY_ENDPOINT,
    ): SmsIrSendResult = withContext(Dispatchers.IO) {
        val normalizedMobile = normalizeIranMobile(rawPhone)
            ?: return@withContext SmsIrSendResult.InvalidPhone

        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty() || apiKey == "YOUR_SMS_IR_API_KEY") {
            return@withContext SmsIrSendResult.MissingApiKey
        }

        val activeTemplateId = if (templateIdOverride > 0) templateIdOverride else TEMPLATE_ID
        val activeParamName = otpParamNameOverride.trim().ifEmpty { OTP_PARAMETER_NAME }
        val activeLength = otpLengthOverride.coerceIn(4, 8)
        val activeExpiryMillis = otpExpirySecondsOverride.coerceIn(60, 900) * 1000L
        val activeMaxAttempts = maxAttemptsOverride.coerceIn(1, 10)
        val activeGatewayUrl = gatewayUrlOverride.trim()
            .takeIf { it.startsWith("https://") && it.length in 8..200 }
            ?: VERIFY_ENDPOINT

        val otpCode = otpGenerator?.invoke() ?: generateNumericOtp(activeLength)
        val payloadJson = json.encodeToString(
            SmsIrVerifyRequestDto(
                mobile = normalizedMobile,
                templateId = activeTemplateId,
                parameters = listOf(SmsIrParameterDto(name = activeParamName, value = otpCode)),
            )
        )

        try {
            val (httpCode, responseBody) = if (httpPostOverride != null) {
                httpPostOverride.invoke(activeGatewayUrl, apiKey, payloadJson)
            } else {
                val request = Request.Builder()
                    .url(activeGatewayUrl)
                    .header("X-API-KEY", apiKey)
                    .header("Accept", "application/json")
                    .post(payloadJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                    .build()

                client.newCall(request).execute().use { response ->
                    response.code to (response.body?.string().orEmpty())
                }
            }

            val parsed = runCatching { json.decodeFromString<SmsIrVerifyResponseDto>(responseBody) }.getOrNull()
            val status = parsed?.status ?: -1
            val message = parsed?.message.orEmpty()

            if (httpCode in 200..299 && status == 1) {
                val vid = UUID.randomUUID().toString()
                val now = timeProviderMillis()
                sessions.entries.removeIf { it.value.expiresAtMillis <= now || it.value.normalizedMobile == normalizedMobile }
                sessions[vid] = OtpSession(
                    verificationId = vid,
                    normalizedMobile = normalizedMobile,
                    codeHash = sha256Otp(normalizedMobile, otpCode),
                    expiresAtMillis = now + activeExpiryMillis,
                    remainingAttempts = activeMaxAttempts,
                )
                SmsIrSendResult.Sent(vid, normalizedMobile)
            } else {
                val errDetail = message.ifBlank { "sms.ir HTTP $httpCode" }
                SmsIrSendResult.Failed(errDetail)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            SmsIrSendResult.NoInternet
        } catch (e: SocketTimeoutException) {
            SmsIrSendResult.NoInternet
        } catch (e: ConnectException) {
            SmsIrSendResult.NoInternet
        } catch (e: NoRouteToHostException) {
            SmsIrSendResult.NoInternet
        } catch (e: IOException) {
            SmsIrSendResult.NoInternet
        } catch (e: Exception) {
            SmsIrSendResult.Failed(e.localizedMessage ?: "sms.ir request failed")
        }
    }

    fun verifyOtp(verificationId: String, rawCode: String): SmsIrVerifyResult {
        val session = sessions[verificationId] ?: return SmsIrVerifyResult.ExpiredOrMissing
        val now = timeProviderMillis()
        if (now > session.expiresAtMillis) {
            sessions.remove(verificationId)
            return SmsIrVerifyResult.ExpiredOrMissing
        }
        if (session.remainingAttempts <= 0) {
            sessions.remove(verificationId)
            return SmsIrVerifyResult.TooManyAttempts
        }

        val cleanCode = toAsciiDigits(rawCode).trim()
        val expectedHash = sha256Otp(session.normalizedMobile, cleanCode)
        return if (cleanCode.length >= 4 && expectedHash == session.codeHash) {
            sessions.remove(verificationId)
            SmsIrVerifyResult.Verified(session.normalizedMobile)
        } else {
            session.remainingAttempts -= 1
            if (session.remainingAttempts <= 0) {
                sessions.remove(verificationId)
                SmsIrVerifyResult.TooManyAttempts
            } else {
                SmsIrVerifyResult.InvalidCode
            }
        }
    }
}
