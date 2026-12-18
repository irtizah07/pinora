package com.example.data.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import androidx.exifinterface.media.ExifInterface
import com.example.data.model.LocationSnapshot
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ExtractedExifData(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val capturedAtMillis: Long? = null,
    val widthPx: Int = 0,
    val heightPx: Int = 0
)

object ExifHelper {

    fun writeMetadata(
        file: File,
        location: LocationSnapshot?,
        capturedAtMillis: Long,
        timeZoneId: String = TimeZone.getDefault().id
    ): Boolean {
        return runCatching {
            val exif = ExifInterface(file.absolutePath)
            val tz = runCatching { TimeZone.getTimeZone(timeZoneId) }.getOrDefault(TimeZone.getDefault())
            val dateFmt = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).apply {
                timeZone = tz
            }
            val formattedDate = dateFmt.format(Date(capturedAtMillis))
            exif.setAttribute(ExifInterface.TAG_DATETIME, formattedDate)
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, formattedDate)
            exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, formattedDate)
            exif.setAttribute(ExifInterface.TAG_SOFTWARE, "PINORA Android")

            if (location != null) {
                val androidLoc = Location("pinora").apply {
                    latitude = location.latitude
                    longitude = location.longitude
                    if (location.altitudeMeters != null) {
                        altitude = location.altitudeMeters
                    }
                    if (location.accuracyMeters != null) {
                        accuracy = location.accuracyMeters
                    }
                }
                exif.setGpsInfo(androidLoc)
            }
            exif.saveAttributes()
            true
        }.getOrDefault(false)
    }

    fun readMetadata(file: File): ExtractedExifData {
        return runCatching {
            val exif = ExifInterface(file.absolutePath)
            val latLong = exif.latLong
            val alt = exif.getAltitude(Double.NaN).takeUnless { it.isNaN() }
            val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
            val parsedMillis = dateStr?.let {
                runCatching {
                    SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(it)?.time
                }.getOrNull()
            }
            val width = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
            val height = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
            ExtractedExifData(
                latitude = latLong?.getOrNull(0),
                longitude = latLong?.getOrNull(1),
                altitudeMeters = alt,
                capturedAtMillis = parsedMillis,
                widthPx = width,
                heightPx = height
            )
        }.getOrDefault(ExtractedExifData())
    }

    fun readOrientedDimensions(file: File): Pair<Int, Int> {
        if (!file.exists()) return 0 to 0
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val w = bounds.outWidth
        val h = bounds.outHeight
        if (w <= 0 || h <= 0) return 0 to 0
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_TRANSPOSE,
            ExifInterface.ORIENTATION_TRANSVERSE -> h to w
            else -> w to h
        }
    }

    fun decodeOrientedBitmap(file: File, maxDimensionPx: Int = 2048): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (
            bounds.outWidth / sampleSize > maxDimensionPx ||
            bounds.outHeight / sampleSize > maxDimensionPx
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return raw
        }

        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated != raw) raw.recycle()
        return rotated
    }
}
