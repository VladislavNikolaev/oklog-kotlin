package com.github.nickolaev.oklog

/**
 * Functional interface for custom log interception.
 * Return true to indicate the log was handled and should not be logged by OkLog's default logger.
 */
fun interface LogInterceptor {
    /**
     * Called with the generated log URL.
     * @param url the full URL pointing to the ResponseEcho viewer
     * @return true if the log was handled, false to let OkLog log it via the default logger
     */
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
 * Default logger using Java's built-in logging.
 */
internal class DefaultLogger : OkLogLogger {
    private val logger = java.util.logging.Logger.getLogger("OkLog")

    override fun d(tag: String, message: String) {
        logger.info("$tag: $message")
    }

    override fun w(tag: String, message: String) {
        logger.warning("$tag: $message")
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        logger.severe("$tag: $message")
        throwable?.let { logger.severe(it.stackTraceToString()) }
    }
}
