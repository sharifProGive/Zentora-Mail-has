package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AvatarImageUtil {

    private const val MAX_DATA_URI_BYTES = 45_000
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"
    private const val MAX_DECODE_STRING_LENGTH = 120_000

    /**
     * Scales, center-crops, and compresses a picked image URI into a JPEG Base64 data URI
     * guaranteed to stay strictly under 45KB.
     */
    suspend fun encodeUriToBase64DataUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sampleSize = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sampleSize > 768) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext null

                val square = centerCropSquare(rawBitmap)
                if (square !== rawBitmap) rawBitmap.recycle()

                val targetSizes = listOf(240, 192, 144, 112)
                val qualities = listOf(82, 70, 58, 45, 34, 24)

                for (dim in targetSizes) {
                    val scaled = if (square.width > dim) {
                        Bitmap.createScaledBitmap(square, dim, dim, true)
                    } else {
                        square
                    }
                    try {
                        for (quality in qualities) {
                            val out = ByteArrayOutputStream()
                            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                            val jpegBytes = out.toByteArray()
                            val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
                            val dataUri = "$DATA_URI_PREFIX$encoded"
                            if (dataUri.length <= MAX_DATA_URI_BYTES) {
                                return@withContext dataUri
                            }
                        }
                    } finally {
                        if (scaled !== square) scaled.recycle()
                    }
                }
                square.recycle()
                null
            } catch (_: Exception) {
                null
            }
        }

    fun decodeBase64Avatar(dataUri: String?): ImageBitmap? {
        if (dataUri.isNullOrBlank() || dataUri.length > MAX_DECODE_STRING_LENGTH) return null
        val trimmed = dataUri.trim()
        val commaIndex = trimmed.indexOf(",")
        val base64Payload = if (commaIndex > 0) {
            val header = trimmed.substring(0, commaIndex).lowercase(Locale.US)
            if (!header.startsWith("data:image/") || !header.contains(";base64")) {
                return null
            }
            trimmed.substring(commaIndex + 1)
        } else {
            trimmed
        }

        return try {
            val bytes = Base64.decode(base64Payload, Base64.DEFAULT)
            if (bytes.isEmpty()) return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun centerCropSquare(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        return if (x == 0 && y == 0 && source.width == source.height) {
            source
        } else {
            Bitmap.createBitmap(source, x, y, side, side)
        }
    }

    fun formatUtcMillisToIsoDate(utcMillis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(utcMillis))
    }

    fun parseIsoDateToUtcMillis(dobIso: String): Long? {
        if (!DOB_REGEX.matches(dobIso.trim())) return null
        return try {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            formatter.parse(dobIso.trim())?.time
        } catch (_: Exception) {
            null
        }
    }

    fun isAtLeast13YearsOld(dobIso: String): Boolean {
        val trimmed = dobIso.trim()
        if (!DOB_REGEX.matches(trimmed)) return false
        val parts = trimmed.split("-")
        val year = parts[0].toIntOrNull() ?: return false
        val month = parts[1].toIntOrNull() ?: return false
        val day = parts[2].toIntOrNull() ?: return false
        if (year < 1900 || month !in 1..12 || day !in 1..31) return false

        val dobCal = Calendar.getInstance().apply {
            isLenient = false
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        try {
            dobCal.timeInMillis
        } catch (_: Exception) {
            return false
        }

        val today = Calendar.getInstance()
        if (dobCal.after(today)) return false

        var age = today.get(Calendar.YEAR) - dobCal.get(Calendar.YEAR)
        val currentMonth = today.get(Calendar.MONTH)
        val dobMonth = dobCal.get(Calendar.MONTH)
        if (currentMonth < dobMonth ||
            (currentMonth == dobMonth && today.get(Calendar.DAY_OF_MONTH) < dobCal.get(Calendar.DAY_OF_MONTH))
        ) {
            age--
        }
        return age >= 13
    }

    private val DOB_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
}
