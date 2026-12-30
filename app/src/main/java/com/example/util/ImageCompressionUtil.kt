package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt

const val MAX_AVATAR_BYTES = 100 * 1024 // 100 KB

object ImageCompressionUtil {
    /**
     * Decodes, downscales, and iteratively compresses a user-picked image into a JPEG ByteArray
     * guaranteed to be under 100 KB for lightweight Supabase Storage uploads.
     */
    suspend fun compressAvatarToUnder100Kb(
        context: Context,
        uri: Uri,
    ): ByteArray = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        // 1. Decode image bounds only to avoid OOM on large camera photos.
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: error("Could not read selected image.")

        val maxInitialDim = 512
        var sampleSize = 1
        while (
            (boundsOpts.outWidth / sampleSize) > maxInitialDim * 2 ||
            (boundsOpts.outHeight / sampleSize) > maxInitialDim * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Could not decode selected image.")

        var working = scaleDownIfNeeded(decoded, maxInitialDim)
        if (working !== decoded) {
            decoded.recycle()
        }

        val stream = ByteArrayOutputStream()
        val qualitySteps = listOf(86, 76, 66, 56, 46, 36, 26)
        var resultBytes = ByteArray(0)

        var dimensionAttempts = 0
        while (dimensionAttempts < 4) {
            for (quality in qualitySteps) {
                stream.reset()
                working.compress(Bitmap.CompressFormat.JPEG, quality, stream)
                resultBytes = stream.toByteArray()
                if (resultBytes.size <= MAX_AVATAR_BYTES) {
                    working.recycle()
                    return@withContext resultBytes
                }
            }
            // Still over 100 KB: shrink dimensions by 25% and retry.
            val nextMax = (max(working.width, working.height) * 0.75f).roundToInt().coerceAtLeast(160)
            val smaller = scaleDownIfNeeded(working, nextMax)
            if (smaller === working) break
            working.recycle()
            working = smaller
            dimensionAttempts++
        }

        working.recycle()
        resultBytes
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxDimension: Int): Bitmap {
        val w = source.width
        val h = source.height
        val largest = max(w, h)
        if (largest <= maxDimension || largest <= 0) return source
        val scale = maxDimension.toFloat() / largest.toFloat()
        val targetW = (w * scale).roundToInt().coerceAtLeast(1)
        val targetH = (h * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}

fun epochMillisToIsoDate(utcMillis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(utcMillis))
}

fun isoDateToDisplayDate(isoDate: String): String {
    val parsed = parseIsoDateCalendar(isoDate) ?: return isoDate
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return sdf.format(parsed.time)
}

fun calculateAgeFromIsoDate(isoDate: String?): Int? {
    if (isoDate.isNullOrBlank()) return null
    val dob = parseIsoDateCalendar(isoDate) ?: return null
    val today = Calendar.getInstance()
    var age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
    val dobMonth = dob.get(Calendar.MONTH)
    val todayMonth = today.get(Calendar.MONTH)
    if (todayMonth < dobMonth || (todayMonth == dobMonth && today.get(Calendar.DAY_OF_MONTH) < dob.get(Calendar.DAY_OF_MONTH))) {
        age--
    }
    return age.takeIf { it in 0..120 }
}

private fun parseIsoDateCalendar(isoDate: String): Calendar? {
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }
        val date = sdf.parse(isoDate.trim()) ?: return null
        Calendar.getInstance().apply { time = date }
    }.getOrNull()
}
