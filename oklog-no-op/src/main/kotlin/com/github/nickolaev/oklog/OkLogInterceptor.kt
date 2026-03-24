package com.github.nickolaev.oklog

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Functional interface for custom log interception.
 * Return true to indicate the log was handled and should not be logged by OkLog's default logger.
 */
fun interface LogInterceptor {
    fun onLog(url: String): Boolean
}

/**
 * Interface for custom logging implementations.
 */
interface OkLogLogger {
    fun d(tag: String, message: String)
    fun w(tag: String, message: String)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

/**
 * No-op OkLog interceptor for release builds.
 */
class OkLogInterceptor private constructor() : Interceptor {

    companion object {
        @JvmStatic
        fun builder(): Builder = Builder()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        // Just proceed, do nothing in no-op
        return chain.proceed(chain.request())
    }

    class Builder {
        fun setBaseUrl(url: String) = this
        fun setLogInterceptor(interceptor: LogInterceptor) = this
        fun setLogger(customLogger: OkLogLogger) = this
        fun withRequestBody(include: Boolean) = this
        fun withRequestMethod(include: Boolean) = this
        fun withRequestUrl(include: Boolean) = this
        fun withProtocol(include: Boolean) = this
        fun withRequestContentType(include: Boolean) = this
        fun withRequestContentLength(include: Boolean) = this
        fun withRequestHeaders(include: Boolean) = this
        fun withRequestBodyState(include: Boolean) = this
        fun withRequestFailedState(include: Boolean) = this
        fun withResponseCode(include: Boolean) = this
        fun withResponseMessage(include: Boolean) = this
        fun withResponseUrl(include: Boolean) = this
        fun withResponseDuration(include: Boolean) = this
        fun withResponseSize(include: Boolean) = this
        fun withResponseBodyState(include: Boolean) = this
        fun withResponseHeaders(include: Boolean) = this
        fun withNoLogData() = this
        fun withAllLogData() = this

        fun build(): OkLogInterceptor = OkLogInterceptor()
    }
}
