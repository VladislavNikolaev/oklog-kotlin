package com.github.nickolaev.oklog

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import java.io.EOFException
import java.nio.charset.Charset
import java.util.concurrent.TimeUnit

/**
 * OkLog interceptor for OkHttp 4.x / 5.x.
 *
 * Intercepts HTTP requests and responses, encodes them into a URL,
 * and logs it for viewing in a browser via the ResponseEcho viewer.
 *
 * Usage:
 * ```kotlin
 * val interceptor = OkLogInterceptor.builder()
 *     .withAllLogData()
 *     .build()
 *
 * val client = OkHttpClient.Builder()
 *     .addInterceptor(interceptor)
 *     .build()
 * ```
 */
class OkLogInterceptor private constructor(
    private val baseUrl: String,
    private val logInterceptor: LogInterceptor?,
    private val logger: OkLogLogger,
    private val withRequestBody: Boolean,
    private val logDataConfig: LogDataConfig,
) : Interceptor {

    companion object {
        private const val LOG_TAG = "OKLOG"
        private const val DEFAULT_BASE_URL = "https://response-echo.vercel.app"
        private const val LOG_URL_BASE_PATH = "/v1/"
        private const val LOG_URL_ECHO_PATH = "re/"
        private const val LOG_URL_INFO_PATH = "r/"
        private const val QUERY_PARAM_REQUEST_BODY = "qb"
        private const val QUERY_PARAM_DATA = "d"
        private const val EMPTY_RESPONSE_BODY = "0"
        private val UTF8 = Charsets.UTF_8

        @JvmStatic
        fun builder(): Builder = Builder()
    }

    private val json = Json {
        encodeDefaults = false
        ignoreUnknownKeys = true
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        // Process request
        val requestData = processRequest(chain, request)

        // Execute the request
        val startNs = System.nanoTime()
        val response: Response
        try {
            response = chain.proceed(request)
        } catch (e: Exception) {
            requestData.requestFailed = true
            val logData = buildLogData(requestData, null, 0)
            logUrl(requestData, null, logData)
            throw e
        }
        val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)

        // Process response
        val responseData = processResponse(response)
        val logData = buildLogData(requestData, responseData, durationMs)
        logUrl(requestData, responseData, logData)

        return response
    }

    // region Request Processing

    private fun processRequest(chain: Interceptor.Chain, request: Request): RequestData {
        val data = RequestData(
            method = request.method,
            url = request.url.toString(),
            urlPath = request.url.encodedPath,
            protocol = chain.connection()?.protocol()?.toString() ?: "http/1.1",
        )

        val body = request.body
        if (body != null) {
            data.contentType = body.contentType()?.toString()
            data.contentLength = body.contentLength()

            // Capture request headers
            val headers = request.headers
            for (i in 0 until headers.size) {
                val name = headers.name(i)
                if (!name.equals("Content-Type", ignoreCase = true) &&
                    !name.equals("Content-Length", ignoreCase = true)
                ) {
                    data.headers.add(HeaderData(name, headers.value(i)))
                }
            }

            // Capture body
            if (bodyEncoded(headers)) {
                data.bodyState = BodyState.ENCODED_BODY
            } else {
                val buffer = Buffer()
                body.writeTo(buffer)

                val charset = body.contentType()?.charset(UTF8) ?: UTF8
                if (isPlaintext(buffer)) {
                    data.body = buffer.readString(charset)
                } else {
                    data.bodyState = BodyState.BINARY_BODY
                }
            }
        } else {
            data.bodyState = BodyState.NO_BODY

            // Still capture headers even without body
            val headers = request.headers
            for (i in 0 until headers.size) {
                data.headers.add(HeaderData(headers.name(i), headers.value(i)))
            }
        }

        return data
    }

    // endregion

    // region Response Processing

    private fun processResponse(response: Response): ResponseData {
        val data = ResponseData(
            code = response.code,
            message = response.message,
            url = response.request.url.toString(),
        )

        val body = response.body
        if (body != null) {
            data.contentLength = body.contentLength()

            // Capture response headers
            val headers = response.headers
            for (i in 0 until headers.size) {
                val name = headers.name(i)
                if (!name.equals("Content-Length", ignoreCase = true)) {
                    data.headers.add(HeaderData(name, headers.value(i)))
                }
            }

            if (bodyEncoded(headers)) {
                data.bodyState = BodyState.ENCODED_BODY
            } else {
                val source = body.source()
                source.request(Long.MAX_VALUE) // Buffer the entire body

                val buffer = source.buffer

                val contentType = body.contentType()
                val charset: Charset? = try {
                    contentType?.charset(UTF8)
                } catch (_: Exception) {
                    null
                }

                if (charset == null) {
                    data.bodyState = BodyState.CHARSET_MALFORMED
                    data.bodySize = buffer.size
                    return data
                }

                if (!isPlaintext(buffer)) {
                    data.bodyState = BodyState.BINARY_BODY
                    data.bodySize = buffer.size
                    return data
                }

                if (body.contentLength() != 0L) {
                    data.body = buffer.clone().readString(charset)
                }

                data.bodySize = buffer.size
            }
        } else {
            data.bodyState = BodyState.NO_BODY
        }

        return data
    }

    // endregion

    // region URL Generation

    private fun buildLogData(
        request: RequestData,
        response: ResponseData?,
        durationMs: Long,
    ): LogData? {
        if (!logDataConfig.any()) return null

        return LogData(
            request_method = if (logDataConfig.requestMethod) request.method else null,
            request_url = if (logDataConfig.requestUrl) request.url else null,
            protocol = if (logDataConfig.protocol) request.protocol else null,
            request_content_type = if (logDataConfig.requestContentType) request.contentType else null,
            request_content_length = if (logDataConfig.requestContentLength) request.contentLength else null,
            request_headers = if (logDataConfig.requestHeaders && request.headers.isNotEmpty()) request.headers else null,
            request_body_state = if (logDataConfig.requestBodyState) request.bodyState.displayName else null,
            request_failed = if (logDataConfig.requestFailedState && request.requestFailed) true else null,
            response_code = if (logDataConfig.responseCode) response?.code else null,
            response_message = if (logDataConfig.responseMessage) response?.message else null,
            response_url = if (logDataConfig.responseUrl) response?.url else null,
            response_duration_ms = if (logDataConfig.responseDuration) durationMs else null,
            response_content_length = if (logDataConfig.responseSize) response?.contentLength else null,
            response_body_size = if (logDataConfig.responseSize) response?.bodySize else null,
            response_body_state = if (logDataConfig.responseBodyState) response?.bodyState?.displayName else null,
            response_headers = if (logDataConfig.responseHeaders && response?.headers?.isNotEmpty() == true) response.headers else null,
        )
    }

    private fun logUrl(
        request: RequestData,
        response: ResponseData?,
        logData: LogData?,
    ) {
        val responseBodyEncoded = if (request.requestFailed || response == null) {
            EMPTY_RESPONSE_BODY
        } else {
            CompressionUtil.gzipBase64UrlSafe(response.body ?: "") ?: EMPTY_RESPONSE_BODY
        }

        val url = buildLogUrl(request, logData, responseBodyEncoded)

        if (logInterceptor == null || !logInterceptor.onLog(url)) {
            logger.d(LOG_TAG, "$LOG_TAG - ${request.method} ${request.urlPath} - $url")
        }
    }

    private fun buildLogUrl(
        request: RequestData,
        logData: LogData?,
        responseBodyEncoded: String,
    ): String {
        val queryParams = StringBuilder()

        if (withRequestBody && request.body != null) {
            val requestBodyEncoded = CompressionUtil.gzipBase64UrlSafe(request.body!!)
            if (!requestBodyEncoded.isNullOrEmpty()) {
                queryParams.appendQueryParam(QUERY_PARAM_REQUEST_BODY, requestBodyEncoded, queryParams.isEmpty())
            }
        }

        if (logData != null) {
            val logDataJson = json.encodeToString(logData)
            val logDataEncoded = CompressionUtil.gzipBase64UrlSafe(logDataJson)
            if (!logDataEncoded.isNullOrEmpty()) {
                queryParams.appendQueryParam(QUERY_PARAM_DATA, logDataEncoded, queryParams.isEmpty())
            }
        }

        val useInfoPath = withRequestBody || logDataConfig.any()
        val urlPath = if (useInfoPath) LOG_URL_INFO_PATH else LOG_URL_ECHO_PATH

        return "$baseUrl$LOG_URL_BASE_PATH$urlPath$responseBodyEncoded$queryParams"
    }

    private fun StringBuilder.appendQueryParam(key: String, value: String, first: Boolean) {
        append(if (first) '?' else '&')
        append(key)
        append('=')
        append(value)
    }

    // endregion

    // region Utilities

    private fun bodyEncoded(headers: Headers): Boolean {
        val contentEncoding = headers["Content-Encoding"]
        return contentEncoding != null && !contentEncoding.equals("identity", ignoreCase = true)
    }

    private fun isPlaintext(buffer: Buffer): Boolean {
        return try {
            val prefix = Buffer()
            val byteCount = if (buffer.size < 64) buffer.size else 64
            buffer.copyTo(prefix, 0, byteCount)
            for (i in 0 until 16) {
                if (prefix.exhausted()) break
                val codePoint = prefix.readUtf8CodePoint()
                if (Character.isISOControl(codePoint) && !Character.isWhitespace(codePoint)) {
                    return false
                }
            }
            true
        } catch (_: EOFException) {
            false
        }
    }

    // endregion

    // region Internal Data Classes

    private data class RequestData(
        val method: String,
        val url: String,
        val urlPath: String,
        val protocol: String,
        var contentType: String? = null,
        var contentLength: Long = -1,
        val headers: MutableList<HeaderData> = mutableListOf(),
        var body: String? = null,
        var bodyState: BodyState = BodyState.PLAIN_BODY,
        var requestFailed: Boolean = false,
    )

    private data class ResponseData(
        val code: Int,
        val message: String,
        val url: String,
        var contentLength: Long = -1,
        val headers: MutableList<HeaderData> = mutableListOf(),
        var body: String? = null,
        var bodyState: BodyState = BodyState.PLAIN_BODY,
        var bodySize: Long = 0,
    )

    // endregion

    // region Builder

    /**
     * Builder for OkLogInterceptor.
     */
    class Builder {
        private var baseUrl: String = DEFAULT_BASE_URL
        private var logInterceptor: LogInterceptor? = null
        private var logger: OkLogLogger = DefaultLogger()
        private var withRequestBody: Boolean = true

        // Log data config fields
        private var requestMethod: Boolean = true
        private var requestUrl: Boolean = true
        private var protocol: Boolean = false
        private var requestContentType: Boolean = false
        private var requestContentLength: Boolean = true
        private var requestHeaders: Boolean = false
        private var requestBodyState: Boolean = true
        private var requestFailedState: Boolean = true
        private var responseCode: Boolean = true
        private var responseMessage: Boolean = true
        private var responseUrl: Boolean = false
        private var responseDuration: Boolean = true
        private var responseSize: Boolean = true
        private var responseBodyState: Boolean = true
        private var responseHeaders: Boolean = false

        /**
         * Set the base URL for the ResponseEcho viewer.
         * Default: https://response-echo.vercel.app
         */
        fun setBaseUrl(url: String) = apply { baseUrl = url.trimEnd('/') }

        /** Set a custom log interceptor. */
        fun setLogInterceptor(interceptor: LogInterceptor) = apply { logInterceptor = interceptor }

        /** Set a custom logger. */
        fun setLogger(customLogger: OkLogLogger) = apply { logger = customLogger }

        /** Include request body in the log URL. Default: true. */
        fun withRequestBody(include: Boolean) = apply { withRequestBody = include }

        /** Include request method. Default: true. */
        fun withRequestMethod(include: Boolean) = apply { requestMethod = include }

        /** Include request URL. Default: true. */
        fun withRequestUrl(include: Boolean) = apply { requestUrl = include }

        /** Include protocol. Default: false. */
        fun withProtocol(include: Boolean) = apply { protocol = include }

        /** Include request content type. Default: false. */
        fun withRequestContentType(include: Boolean) = apply { requestContentType = include }

        /** Include request content length. Default: true. */
        fun withRequestContentLength(include: Boolean) = apply { requestContentLength = include }

        /** Include request headers. Default: false. */
        fun withRequestHeaders(include: Boolean) = apply { requestHeaders = include }

        /** Include request body state. Default: true. */
        fun withRequestBodyState(include: Boolean) = apply { requestBodyState = include }

        /** Include request failed state. Default: true. */
        fun withRequestFailedState(include: Boolean) = apply { requestFailedState = include }

        /** Include response code. Default: true. */
        fun withResponseCode(include: Boolean) = apply { responseCode = include }

        /** Include response message. Default: true. */
        fun withResponseMessage(include: Boolean) = apply { responseMessage = include }

        /** Include response URL. Default: false. */
        fun withResponseUrl(include: Boolean) = apply { responseUrl = include }

        /** Include response duration. Default: true. */
        fun withResponseDuration(include: Boolean) = apply { responseDuration = include }

        /** Include response size. Default: true. */
        fun withResponseSize(include: Boolean) = apply { responseSize = include }

        /** Include response body state. Default: true. */
        fun withResponseBodyState(include: Boolean) = apply { responseBodyState = include }

        /** Include response headers. Default: false. */
        fun withResponseHeaders(include: Boolean) = apply { responseHeaders = include }

        /** Don't include any additional log data. */
        fun withNoLogData() = apply {
            requestMethod = false; requestUrl = false; protocol = false
            requestContentType = false; requestContentLength = false; requestHeaders = false
            requestBodyState = false; requestFailedState = false
            responseCode = false; responseMessage = false; responseUrl = false
            responseDuration = false; responseSize = false; responseBodyState = false
            responseHeaders = false
        }

        /** Include all additional log data. */
        fun withAllLogData() = apply {
            requestMethod = true; requestUrl = true; protocol = true
            requestContentType = true; requestContentLength = true; requestHeaders = true
            requestBodyState = true; requestFailedState = true
            responseCode = true; responseMessage = true; responseUrl = true
            responseDuration = true; responseSize = true; responseBodyState = true
            responseHeaders = true
        }

        /** Build the OkLogInterceptor. */
        fun build(): OkLogInterceptor {
            val config = LogDataConfig(
                requestMethod = requestMethod,
                requestUrl = requestUrl,
                protocol = protocol,
                requestContentType = requestContentType,
                requestContentLength = requestContentLength,
                requestHeaders = requestHeaders,
                requestBodyState = requestBodyState,
                requestFailedState = requestFailedState,
                responseCode = responseCode,
                responseMessage = responseMessage,
                responseUrl = responseUrl,
                responseDuration = responseDuration,
                responseSize = responseSize,
                responseBodyState = responseBodyState,
                responseHeaders = responseHeaders,
            )

            return OkLogInterceptor(
                baseUrl = baseUrl,
                logInterceptor = logInterceptor,
                logger = logger,
                withRequestBody = withRequestBody,
                logDataConfig = config,
            )
        }
    }

    // endregion
}
