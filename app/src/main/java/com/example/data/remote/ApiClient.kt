package com.example.data.remote

import com.example.config.ApiConfig
import com.example.data.local.LocalStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ApiResponse(
    val success: Boolean,
    val message: String,
    val code: String?,
    val data: JSONObject
)

class ApiException(
    override val message: String,
    val code: String? = null,
    val isNetworkError: Boolean = false
) : Exception(message)

class ApiClient(
    private val localStore: LocalStore,
    private val onSessionExpired: (String) -> Unit
) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val plainTextMediaType = "text/plain;charset=utf-8".toMediaType()

    fun resolvedApiUrl(): String {
        val custom = localStore.getApiUrl()
        return if (ApiConfig.isConfiguredUrl(custom)) custom!! else ApiConfig.API_URL
    }

    suspend fun apiCall(action: String, payload: JSONObject = JSONObject()): ApiResponse {
        val targetUrl = resolvedApiUrl()
        if (!ApiConfig.isConfiguredUrl(targetUrl)) {
            throw ApiException(
                message = "URL Web App belum dikonfigurasi.",
                code = "NOT_CONFIGURED",
                isNetworkError = false
            )
        }

        val canRetryNetwork = action.startsWith("get") ||
            action == "ping" ||
            payload.optString("clientId").isNotBlank()

        val maxNetworkAttempts = if (canRetryNetwork) 3 else 1
        var attempt = 0
        var busyRetried = false

        while (true) {
            attempt++
            try {
                val response = executeSinglePost(action, payload)
                when (response.code) {
                    "BUSY" -> {
                        if (!busyRetried) {
                            busyRetried = true
                            delay(1200L)
                            attempt-- // do not count BUSY retry against network attempt limit
                            continue
                        }
                        throw ApiException(
                            message = response.message.ifBlank { "Server sedang sibuk, silakan coba lagi." },
                            code = "BUSY"
                        )
                    }
                    "AUTH" -> {
                        localStore.clearSession()
                        onSessionExpired("Sesi berakhir, silakan masuk kembali.")
                        throw ApiException(
                            message = response.message.ifBlank { "Sesi berakhir." },
                            code = "AUTH"
                        )
                    }
                    "LOCKED" -> {
                        throw ApiException(
                            message = response.message.ifBlank { "Akun terkunci sementara." },
                            code = "LOCKED"
                        )
                    }
                    else -> {
                        if (!response.success) {
                            throw ApiException(
                                message = response.message.ifBlank { "Permintaan gagal diproses server." },
                                code = response.code
                            )
                        }
                        return response
                    }
                }
            } catch (e: ApiException) {
                throw e
            } catch (e: IOException) {
                if (attempt < maxNetworkAttempts) {
                    delay(500L * attempt)
                    continue
                }
                throw ApiException(
                    message = "Gagal terhubung ke server. Periksa koneksi internet Anda.",
                    isNetworkError = true
                )
            } catch (e: Throwable) {
                throw ApiException(
                    message = e.message ?: "Terjadi kesalahan tidak terduga.",
                    isNetworkError = false
                )
            }
        }
    }

    private suspend fun executeSinglePost(action: String, payload: JSONObject): ApiResponse =
        withContext(Dispatchers.IO) {
            val token = localStore.getToken().orEmpty()
            val bodyJson = JSONObject().apply {
                put("action", action)
                put("token", token)
                put("payload", payload)
            }

            val requestBody = bodyJson.toString().toRequestBody(plainTextMediaType)
            val request = Request.Builder()
                .url(resolvedApiUrl())
                .post(requestBody)
                // Strictly only Content-Type: text/plain;charset=utf-8
                .header("Content-Type", "text/plain;charset=utf-8")
                .build()

            client.newCall(request).execute().use { httpResponse ->
                val rawBody = httpResponse.body?.string().orEmpty()
                if (rawBody.isBlank()) {
                    throw IOException("Empty response (${httpResponse.code})")
                }
                val json = try {
                    JSONObject(rawBody)
                } catch (_: Throwable) {
                    throw ApiException(
                        message = "Respons server tidak valid (${httpResponse.code}). Pastikan URL Web App /exec benar.",
                        isNetworkError = false
                    )
                }

                val success = json.optBoolean("success", false)
                val message = json.optString("message", "")
                val dataObj = json.optJSONObject("data") ?: JSONObject()
                val code = json.optString("code", "").takeIf { it.isNotBlank() }
                    ?: dataObj.optString("code", "").takeIf { it.isNotBlank() }

                ApiResponse(
                    success = success,
                    message = message,
                    code = code,
                    data = dataObj
                )
            }
        }
}
