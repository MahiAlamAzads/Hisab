package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

object ProfilePictureHelper {
    const val MAX_AVATAR_BYTES = 60 * 1024 // 60 KB strict Firestore cap
    const val MAX_DIMENSION_PX = 256
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"

    /**
     * Reads an image selected via the zero-permission Android Photo Picker [uri],
     * center-crops to a square, scales down safely, and compresses JPEG below [MAX_AVATAR_BYTES].
     */
    fun compressUriToDataUri(context: Context, uri: Uri): Result<String> = runCatching {
        val cr = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: error("Unable to open selected image")

        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) error("Selected file is not a valid image")

        var inSample = 1
        while (rawW / (inSample * 2) >= MAX_DIMENSION_PX && rawH / (inSample * 2) >= MAX_DIMENSION_PX) {
            inSample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
        val decoded = cr.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Failed to decode selected image")

        val dataUri = compressBitmapToDataUri(decoded)
        if (!decoded.isRecycled) decoded.recycle()
        dataUri
    }

    fun compressBitmapToDataUri(source: Bitmap): String {
        val size = minOf(source.width, source.height).coerceAtLeast(1)
        val x = ((source.width - size) / 2).coerceAtLeast(0)
        val y = ((source.height - size) / 2).coerceAtLeast(0)
        val squared = Bitmap.createBitmap(source, x, y, size, size)

        var targetDim = minOf(size, MAX_DIMENSION_PX).coerceAtLeast(96)
        var encodedBytes = ByteArray(0)

        for (pass in 0 until 4) {
            val scaled = if (squared.width != targetDim || squared.height != targetDim) {
                Bitmap.createScaledBitmap(squared, targetDim, targetDim, true)
            } else {
                squared
            }
            var quality = 82
            while (quality >= 34) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                encodedBytes = out.toByteArray()
                if (encodedBytes.size <= MAX_AVATAR_BYTES) break
                quality -= 10
            }
            if (scaled !== squared && !scaled.isRecycled) {
                scaled.recycle()
            }
            if (encodedBytes.size <= MAX_AVATAR_BYTES) break
            targetDim = (targetDim * 3) / 4
        }

        if (squared !== source && !squared.isRecycled) {
            squared.recycle()
        }

        require(encodedBytes.isNotEmpty() && encodedBytes.size <= MAX_AVATAR_BYTES) {
            "Compressed avatar exceeds 60 KB limit (${encodedBytes.size} bytes)"
        }
        return DATA_URI_PREFIX + Base64.encodeToString(encodedBytes, Base64.NO_WRAP)
    }

    fun decodeDataUriBitmap(dataUri: String?): Bitmap? {
        if (dataUri.isNullOrBlank() || !dataUri.startsWith("data:image/")) return null
        val commaIdx = dataUri.indexOf(',')
        if (commaIdx <= 0 || commaIdx >= dataUri.lastIndex) return null
        return runCatching {
            val b64 = dataUri.substring(commaIdx + 1)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun estimatedByteSize(dataUri: String?): Int {
        if (dataUri.isNullOrBlank()) return 0
        val idx = dataUri.indexOf(',')
        if (idx < 0) return 0
        val payloadLen = dataUri.length - idx - 1
        return (payloadLen * 3) / 4
    }

    fun initialsFor(name: String?): String {
        val parts = name?.trim()?.split(Regex("\\s+"))?.filter { it.isNotBlank() }.orEmpty()
        return when {
            parts.isEmpty() -> "H"
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }
}
