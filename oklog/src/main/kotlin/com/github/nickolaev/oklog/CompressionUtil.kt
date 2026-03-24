package com.github.nickolaev.oklog

import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPOutputStream

/**
 * Compression utility. Gzips and Base64URL-encodes strings and byte arrays.
 * Compatible with the original OkLog's CompressionUtil.
 */
internal object CompressionUtil {

    /**
     * Compress a string with gzip and encode as Base64URL (no padding, no newlines).
     */
    fun gzipBase64UrlSafe(input: String?): String? {
        if (input.isNullOrEmpty()) return input
        return gzipBase64UrlSafe(input.toByteArray(Charsets.UTF_8))
    }

    /**
     * Compress bytes with gzip and encode as Base64URL (no padding, no newlines).
     */
    fun gzipBase64UrlSafe(bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null

        val bos = ByteArrayOutputStream(bytes.size)
        GZIPOutputStream(bos).use { gzip ->
            gzip.write(bytes)
        }

        val compressed = bos.toByteArray()
        return Base64.getUrlEncoder().withoutPadding().encodeToString(compressed)
    }
}
