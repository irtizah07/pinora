package com.example.data.media

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.data.model.PhotoRecord
import com.example.data.model.formatCoordinatesFull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoStorageManager(private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, "photos").apply { mkdirs() }

    private val watermarkedDir: File
        get() = File(context.filesDir, "watermarked").apply { mkdirs() }

    fun createCaptureFile(): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(photosDir, "PINORA_$stamp.jpg")
    }

    fun createWatermarkedFile(prefix: String = "PINORA_STAMP"): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(watermarkedDir, "${prefix}_$stamp.jpg")
    }

    suspend fun copyImportedPhoto(sourceUri: Uri): File? = withContext(Dispatchers.IO) {
        val dest = createCaptureFile()
        runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest
        }.getOrNull()
    }

    suspend fun saveToGallery(sourceFile: File, displayName: String? = null): Uri? =
        withContext(Dispatchers.IO) {
            if (!sourceFile.exists()) return@withContext null
            val name = displayName ?: "PINORA_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PINORA")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null

            val copied = runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IllegalStateException("Unable to open gallery output stream")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                true
            }.getOrDefault(false)

            if (!copied) {
                runCatching { resolver.delete(uri, null, null) }
                return@withContext null
            }
            uri
        }

    fun getShareableUri(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun sharePhoto(
        file: File,
        placeLabel: String?,
        latitude: Double?,
        longitude: Double?,
        dateLabel: String?
    ) {
        if (!file.exists()) {
            Toast.makeText(context, "Photo file not available", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = runCatching { getShareableUri(file) }.getOrNull() ?: return
        val caption = buildString {
            append("Captured with PINORA")
            if (!placeLabel.isNullOrBlank()) append("\nLocation: $placeLabel")
            if (latitude != null && longitude != null) {
                append("\nCoordinates: ${formatCoordinatesFull(latitude, longitude)}")
                append("\nhttps://maps.google.com/?q=$latitude,$longitude")
            }
            if (!dateLabel.isNullOrBlank()) append("\nCaptured: $dateLabel")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share photo via")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
            .onFailure { Toast.makeText(context, "No app available to share photo", Toast.LENGTH_SHORT).show() }
    }

    fun shareRecord(record: PhotoRecord, preferWatermarked: Boolean = false) {
        val path = if (preferWatermarked && !record.watermarkedPath.isNullOrBlank()) {
            record.watermarkedPath
        } else {
            record.originalPath
        }
        sharePhoto(
            file = File(path),
            placeLabel = record.displayPlace,
            latitude = record.latitude,
            longitude = record.longitude,
            dateLabel = record.formattedDateTime
        )
    }

    fun copyCoordinates(latitude: Double, longitude: Double) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = formatCoordinatesFull(latitude, longitude)
        clipboard.setPrimaryClip(ClipData.newPlainText("PINORA Coordinates", text))
        Toast.makeText(context, "Coordinates copied", Toast.LENGTH_SHORT).show()
    }

    fun openInMaps(latitude: Double, longitude: Double, label: String?) {
        val encodedLabel = Uri.encode(label ?: "PINORA Photo")
        val geoUri = "geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)".toUri()
        val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                "https://maps.google.com/?q=$latitude,$longitude".toUri()
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(webIntent) }
                .onFailure { Toast.makeText(context, "No map app found", Toast.LENGTH_SHORT).show() }
        }
    }

    suspend fun openSavedPhoto(galleryUriString: String?, fallbackFile: File) {
        val uri = galleryUriString?.let { it.toUri() }
            ?: runCatching { getShareableUri(fallbackFile) }.getOrNull()
            ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/jpeg")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    suspend fun computeStorageBytes(): Long = withContext(Dispatchers.IO) {
        val originals = photosDir.listFiles()?.sumOf { it.length() } ?: 0L
        val stamped = watermarkedDir.listFiles()?.sumOf { it.length() } ?: 0L
        originals + stamped
    }

    suspend fun deleteFilesForPhoto(record: PhotoRecord) = withContext(Dispatchers.IO) {
        runCatching { File(record.originalPath).delete() }
        record.watermarkedPath?.let { runCatching { File(it).delete() } }
    }
}
