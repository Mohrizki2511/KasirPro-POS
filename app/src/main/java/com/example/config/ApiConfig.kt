package com.example.config

object ApiConfig {
    const val API_URL = "PASTE_URL_WEB_APP_/exec_DI_SINI"
    const val APP_API_VERSION = "1.0.0"
    const val PLACEHOLDER_URL = "PASTE_URL_WEB_APP_/exec_DI_SINI"

    fun isConfiguredUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        return trimmed.isNotBlank() &&
            trimmed != PLACEHOLDER_URL &&
            (trimmed.startsWith("https://") || trimmed.startsWith("http://"))
    }

    val isConfigured: Boolean
        get() = isConfiguredUrl(API_URL)
}
