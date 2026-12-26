package com.personalfinance.tracker.domain.util

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Compresses JSON backup payloads using standard GZIP + Base64 so large transaction histories
 * fit comfortably inside Cloud Firestore's 1 MB document limit.
 */
object BackupCompression {
    // Keep headroom below Cloud Firestore's 1,048,576-byte document limit.
    const val MAX_CLOUD_PAYLOAD_BYTES = 900_000

    fun compressToBase64(plainText: String): String {
        val rawBytes = plainText.toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { gzip ->
            gzip.write(rawBytes)
        }
        return Base64.getEncoder().encodeToString(out.toByteArray())
    }

    fun decompressFromBase64(encoded: String): String {
        val compressedBytes = Base64.getDecoder().decode(encoded)
        GZIPInputStream(ByteArrayInputStream(compressedBytes)).use { gzip ->
            return gzip.readBytes().toString(Charsets.UTF_8)
        }
    }
}
