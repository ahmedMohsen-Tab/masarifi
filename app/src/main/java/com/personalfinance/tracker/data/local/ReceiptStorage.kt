package com.personalfinance.tracker.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Private offline receipt image storage inside the app's internal files/receipts folder.
 */
object ReceiptStorage {
    private const val RECEIPTS_DIR = "receipts"
    private const val MAX_STORED_DIMENSION = 1280
    private const val JPEG_QUALITY = 85

    private fun receiptsDir(context: Context): File {
        return File(context.applicationContext.filesDir, RECEIPTS_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun createCameraCaptureTarget(context: Context): Pair<File, Uri> {
        val file = File(receiptsDir(context), "receipt_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Pair(file, uri)
    }

    fun saveFromUri(context: Context, sourceUri: Uri): String? {
        val resolver = context.applicationContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return null

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_STORED_DIMENSION)
        }
        val bitmap = resolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: return null

        val destFile = File(receiptsDir(context), "receipt_${UUID.randomUUID()}.jpg")
        return try {
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            bitmap.recycle()
            destFile.absolutePath
        } catch (_: Exception) {
            bitmap.recycle()
            destFile.delete()
            null
        }
    }

    fun finalizeCameraFile(file: File): String? {
        if (!file.exists() || file.length() <= 0L) {
            file.delete()
            return null
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            file.delete()
            return null
        }
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_STORED_DIMENSION)
        if (sample > 1) {
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val scaled = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            if (scaled != null) {
                try {
                    FileOutputStream(file).use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    }
                } finally {
                    scaled.recycle()
                }
            }
        }
        return file.absolutePath
    }

    fun decodeBitmap(path: String?, maxDimension: Int = 1024): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    }

    fun deleteQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == RECEIPTS_DIR) {
                file.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors.
        }
    }

    /**
     * Deletes unreferenced receipt files from internal storage.
     * By default skips files modified within the last 5 minutes so active drafts or Undo
     * snackbars are never broken.
     */
    fun cleanupOrphanedFiles(
        context: Context,
        referencedPaths: Set<String>,
        minAgeMillis: Long = 5 * 60 * 1000L
    ): Int {
        val dir = File(context.applicationContext.filesDir, RECEIPTS_DIR)
        if (!dir.isDirectory) return 0
        val cutoff = System.currentTimeMillis() - minAgeMillis
        var deleted = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile &&
                file.absolutePath !in referencedPaths &&
                file.lastModified() <= cutoff
            ) {
                if (file.delete()) deleted++
            }
        }
        return deleted
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var longest = maxOf(width, height)
        while (longest / 2 >= maxDim) {
            sample *= 2
            longest /= 2
        }
        return sample
    }
}
