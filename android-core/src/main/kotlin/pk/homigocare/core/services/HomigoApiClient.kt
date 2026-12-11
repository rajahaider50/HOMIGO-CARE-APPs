package pk.homigocare.core.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject
import pk.homigocare.core.BuildConfig
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.LanguageCode
import java.io.File
import java.util.concurrent.TimeUnit

class ApiException(
    val code: String,
    override val message: String,
    val status: Int = 400,
    val rawBody: String? = null,
) : Exception(message)

data class OtpSendResult(
    val demo: Boolean,
    val hint: String?,
    val expiresInSec: Int,
)

data class OtpVerifyResult(
    val customToken: String,
    val uid: String,
    val role: String,
    val isNewUser: Boolean,
    val status: String,
)

data class SessionRoleResult(
    val uid: String,
    val role: String,
    val isNewUser: Boolean,
    val status: String,
)

data class SignedUploadParams(
    val timestamp: Long,
    val signature: String,
    val apiKey: String,
    val cloudName: String,
    val folder: String,
    val publicId: String,
    val type: String,
)

data class CloudinaryUploadResult(
    val secureUrl: String,
    val publicId: String,
)

object HomigoConfig {
    val apiBaseUrl: String
        get() = BuildConfig.HOMIGO_API_BASE_URL.trimEnd('/')
    val firestoreDatabaseId: String
        get() = BuildConfig.HOMIGO_FIRESTORE_DATABASE_ID
    val rtdbUrl: String
        get() = BuildConfig.HOMIGO_FIREBASE_DATABASE_URL
}

/**
 * HTTP client for HOMIGO CARE's Vercel Serverless API and Cloudinary uploads.
 */
class HomigoApiClient(
    private val baseUrl: String = HomigoConfig.apiBaseUrl,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun sendOtp(phone: String, role: String): OtpSendResult {
        val res = postJson(
            path = "/otp/send",
            payload = JSONObject().apply {
                put("phone", phone)
                put("role", role)
            },
        )
        return OtpSendResult(
            demo = res.optBoolean("demo", false),
            hint = res.optString("hint").takeIf { it.isNotBlank() },
            expiresInSec = res.optInt("expiresInSec", 300),
        )
    }

    suspend fun verifyOtp(phone: String, code: String, role: String): OtpVerifyResult {
        val res = postJson(
            path = "/otp/verify",
            payload = JSONObject().apply {
                put("phone", phone)
                put("code", code)
                put("role", role)
            },
        )
        return OtpVerifyResult(
            customToken = res.optString("customToken"),
            uid = res.optString("uid"),
            role = res.optString("role", role),
            isNewUser = res.optBoolean("isNewUser", false),
            status = res.optString("status", "DRAFT"),
        )
    }

    suspend fun syncSessionRole(
        idToken: String,
        role: String,
        fullName: String? = null,
        email: String? = null,
        phone: String? = null,
        authProvider: String? = null,
    ): SessionRoleResult {
        val payload = JSONObject().apply {
            put("role", role)
            if (!fullName.isNullOrBlank()) put("fullName", fullName.trim())
            if (!email.isNullOrBlank()) put("email", email.trim())
            if (!phone.isNullOrBlank()) put("phone", phone.trim())
            if (!authProvider.isNullOrBlank()) put("authProvider", authProvider)
        }
        val res = postJson(
            path = "/auth/session-role",
            payload = payload,
            idToken = idToken,
        )
        return SessionRoleResult(
            uid = res.optString("uid"),
            role = res.optString("role", role),
            isNewUser = res.optBoolean("isNewUser", false),
            status = res.optString("status", "DRAFT"),
        )
    }

    suspend fun signUpload(
        idToken: String,
        purpose: String,
        docType: String? = null,
    ): SignedUploadParams {
        val payload = JSONObject().apply {
            put("purpose", purpose)
            if (!docType.isNullOrBlank()) put("docType", docType)
        }
        val res = postJson(
            path = "/upload/sign",
            payload = payload,
            idToken = idToken,
        )
        return SignedUploadParams(
            timestamp = res.getLong("timestamp"),
            signature = res.getString("signature"),
            apiKey = res.getString("apiKey"),
            cloudName = res.getString("cloudName"),
            folder = res.getString("folder"),
            publicId = res.getString("publicId"),
            type = res.optString("type", "upload"),
        )
    }

    suspend fun uploadToCloudinary(
        file: File,
        params: SignedUploadParams,
    ): CloudinaryUploadResult = withContext(Dispatchers.IO) {
        val targetUrl = "https://api.cloudinary.com/v1_1/${params.cloudName}/auto/upload"
        HomigoConsole.network("Cloudinary", "Uploading ${params.folder}/${params.publicId} (${params.type})")

        val mime = when {
            file.name.endsWith(".png", ignoreCase = true) -> "image/png"
            file.name.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            else -> "image/jpeg"
        }.toMediaType()

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("api_key", params.apiKey)
            .addFormDataPart("timestamp", params.timestamp.toString())
            .addFormDataPart("signature", params.signature)
            .addFormDataPart("folder", params.folder)
            .addFormDataPart("public_id", params.publicId)
            .addFormDataPart("overwrite", "true")
            .addFormDataPart("type", params.type)
            .addFormDataPart("file", file.name, file.asRequestBody(mime))
            .build()

        val request = Request.Builder()
            .url(targetUrl)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val parsed = safeDecodeObject(raw, response.code, targetUrl)
            if (!response.isSuccessful) {
                val errMsg = parsed.optJSONObject("error")?.optString("message")
                    ?.takeIf { it.isNotBlank() }
                    ?: "Cloudinary upload failed (${response.code})"
                val ex = ApiException(
                    code = "UPLOAD_FAILED",
                    message = errMsg,
                    status = response.code,
                    rawBody = raw,
                )
                HomigoConsole.error("Cloudinary", ex)
                throw ex
            }
            CloudinaryUploadResult(
                secureUrl = parsed.optString("secure_url"),
                publicId = parsed.optString("public_id").ifBlank { "${params.folder}/${params.publicId}" },
            )
        }
    }

    suspend fun notifyEvent(
        idToken: String,
        event: String,
        refId: String,
    ) {
        postJson(
            path = "/notify",
            payload = JSONObject().apply {
                put("event", event)
                put("refId", refId)
            },
            idToken = idToken,
        )
    }

    private suspend fun postJson(
        path: String,
        payload: JSONObject,
        idToken: String? = null,
    ): JSONObject = withContext(Dispatchers.IO) {
        val normalizedBase = baseUrl.trimEnd('/')
        val url = "$normalizedBase$path"
        HomigoConsole.network("API", "POST $url")
        val builder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
        if (!idToken.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $idToken")
        }
        try {
            client.newCall(builder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val parsed = if (raw.isBlank()) JSONObject() else safeDecodeObject(raw, response.code, url)
                if (!response.isSuccessful || parsed.optBoolean("ok", true) == false) {
                    val errObj = parsed.optJSONObject("error")
                    val code = errObj?.optString("code")?.takeIf { it.isNotBlank() } ?: "API_ERROR"
                    val msg = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: "Request failed (${response.code})"
                    val ex = ApiException(code = code, message = msg, status = response.code, rawBody = raw)
                    HomigoConsole.error("API", ex, details = "POST $url -> HTTP ${response.code}")
                    throw ex
                }
                HomigoConsole.network("API", "OK ${response.code} POST $path")
                parsed
            }
        } catch (t: Throwable) {
            if (t !is ApiException) {
                HomigoConsole.error("API", t, details = "POST $url failed")
            }
            throw t
        }
    }

    private fun safeDecodeObject(body: String, statusCode: Int, targetUrl: String): JSONObject {
        val trimmed = body.trimStart()
        if (trimmed.startsWith("<")) {
            val looksLikeVercelSso = trimmed.contains("vercel", ignoreCase = true) ||
                statusCode == 401 || statusCode == 403
            val ex = ApiException(
                code = if (looksLikeVercelSso) "VERCEL_SSO_BLOCKED" else "HTML_RESPONSE",
                message = if (looksLikeVercelSso) {
                    "Vercel Deployment Protection (SSO) blocked $targetUrl (HTTP $statusCode)."
                } else {
                    "Expected JSON from $targetUrl but received HTML (HTTP $statusCode)."
                },
                status = statusCode,
                rawBody = trimmed.take(240),
            )
            HomigoConsole.error("API", ex)
            throw ex
        }
        return try {
            JSONObject(body)
        } catch (e: JSONException) {
            val ex = ApiException(
                code = "INVALID_JSON",
                message = "Malformed JSON from $targetUrl (HTTP $statusCode): ${e.message}",
                status = statusCode,
                rawBody = trimmed.take(240),
            )
            HomigoConsole.error("API", ex)
            throw ex
        }
    }
}

object ErrorMapper {
    fun localize(error: Throwable, lang: LanguageCode): String {
        if (error is ApiException) {
            return when (error.code) {
                "OTP_COOLDOWN" -> HomigoStrings.tr(lang, "otp_cooldown")
                "OTP_LOCKED" -> HomigoStrings.tr(lang, "otp_locked")
                "OTP_EXPIRED" -> HomigoStrings.tr(lang, "otp_expired")
                "OTP_INVALID" -> HomigoStrings.tr(lang, "otp_invalid")
                "WHATSAPP_DELIVERY_FAILED" -> HomigoStrings.tr(lang, "whatsapp_failed")
                "ACCOUNT_SUSPENDED" -> HomigoStrings.tr(lang, "account_suspended")
                "INVALID_PHONE" -> HomigoStrings.tr(lang, "phone_invalid")
                else -> error.message
            }
        }
        val msg = error.message ?: error.toString()
        if (msg.contains("ApiException: 10") || msg.contains("sign_in_failed")) {
            return "Google Sign-In SHA-1/SHA-256 or Web Client ID is missing in google-services.json."
        }
        return msg
    }
}
