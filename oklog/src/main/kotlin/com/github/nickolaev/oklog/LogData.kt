package com.github.nickolaev.oklog

import kotlinx.serialization.Serializable

/**
 * Data class representing the complete log data for a request/response pair.
 * Serialized to JSON (replacing the original Wire protobuf format).
 */
@Serializable
data class LogData(
    val request_method: String? = null,
    val request_url: String? = null,
    val protocol: String? = null,
    val request_content_type: String? = null,
    val request_content_length: Long? = null,
    val request_headers: List<HeaderData>? = null,
    val request_body_state: String? = null,
    val request_failed: Boolean? = null,
    val response_code: Int? = null,
    val response_message: String? = null,
    val response_duration_ms: Long? = null,
    val response_content_length: Long? = null,
    val response_headers: List<HeaderData>? = null,
    val response_body_state: String? = null,
    val response_body_size: Long? = null,
    val response_url: String? = null,
)

@Serializable
data class HeaderData(
    val name: String,
    val value: String,
)

/**
 * Body state enum matching the original OkLog values.
 */
enum class BodyState(val displayName: String) {
    PLAIN_BODY("PLAIN_BODY"),
    NO_BODY("NO_BODY"),
    ENCODED_BODY("ENCODED_BODY"),
    BINARY_BODY("BINARY_BODY"),
    CHARSET_MALFORMED("CHARSET_MALFORMED");
}

/**
 * Configuration for which log data fields to include.
 */
data class LogDataConfig(
    val requestMethod: Boolean = true,
    val requestUrl: Boolean = true,
    val protocol: Boolean = false,
    val requestContentType: Boolean = false,
    val requestContentLength: Boolean = true,
    val requestHeaders: Boolean = false,
    val requestBodyState: Boolean = true,
    val requestFailedState: Boolean = true,
    val responseCode: Boolean = true,
    val responseMessage: Boolean = true,
    val responseUrl: Boolean = false,
    val responseDuration: Boolean = true,
    val responseSize: Boolean = true,
    val responseBodyState: Boolean = true,
    val responseHeaders: Boolean = false,
) {
    fun any(): Boolean = requestMethod || requestUrl || protocol ||
        requestContentType || requestContentLength || requestHeaders ||
        requestBodyState || requestFailedState || responseCode ||
        responseMessage || responseUrl || responseDuration ||
        responseSize || responseBodyState || responseHeaders

    companion object {
        val ALL = LogDataConfig(
            requestMethod = true,
            requestUrl = true,
            protocol = true,
            requestContentType = true,
            requestContentLength = true,
            requestHeaders = true,
            requestBodyState = true,
            requestFailedState = true,
            responseCode = true,
            responseMessage = true,
            responseUrl = true,
            responseDuration = true,
            responseSize = true,
            responseBodyState = true,
            responseHeaders = true,
        )

        val NONE = LogDataConfig(
            requestMethod = false,
            requestUrl = false,
            protocol = false,
            requestContentType = false,
            requestContentLength = false,
            requestHeaders = false,
            requestBodyState = false,
            requestFailedState = false,
            responseCode = false,
            responseMessage = false,
            responseUrl = false,
            responseDuration = false,
            responseSize = false,
            responseBodyState = false,
            responseHeaders = false,
        )
    }
}
