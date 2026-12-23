package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val MAX_QR_DIMENSION = 480
private const val MAX_QR_BASE64_LENGTH = 360_000

suspend fun encodeQrImageUriToBase64(
    context: Context,
    uri: Uri
): Result<String> = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected image."))

        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxSide <= 0) {
            return@withContext Result.failure(IllegalStateException("Selected file is not a valid image."))
        }

        var sampleSize = 1
        while (maxSide / sampleSize > MAX_QR_DIMENSION * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext Result.failure(IllegalStateException("Could not decode image."))

        val scaled = scaleDownBitmap(decoded, MAX_QR_DIMENSION)
        val qualities = listOf(82, 72, 62, 50, 40)
        var encoded = ""
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            val candidate = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (candidate.length <= MAX_QR_BASE64_LENGTH) {
                encoded = candidate
                break
            }
        }
        if (scaled != decoded) decoded.recycle()
        scaled.recycle()

        if (encoded.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Image is too large even after compression. Try a cropped QR screenshot."))
        }
        Result.success(encoded)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun scaleDownBitmap(source: Bitmap, maxDim: Int): Bitmap {
    val w = source.width
    val h = source.height
    if (w <= maxDim && h <= maxDim) return source
    val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
    val targetW = (w * ratio).toInt().coerceAtLeast(1)
    val targetH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, targetW, targetH, true)
}
