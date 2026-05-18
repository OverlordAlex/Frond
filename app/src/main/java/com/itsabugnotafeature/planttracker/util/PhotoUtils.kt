package com.itsabugnotafeature.planttracker.util

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

fun String.titleCase(): String =
    split("\\s+".toRegex()).joinToString(" ") { word ->
        word.lowercase().replaceFirstChar { it.titlecase() }
    }

fun copyPhotoToInternalStorage(context: Context, sourceUri: Uri): String? {
    return try {
        val fileName = "photo_${System.currentTimeMillis()}_${sourceUri.hashCode()}.jpg"
        val photosDir = File(context.filesDir, "photos")
        photosDir.mkdirs()
        val destFile = File(photosDir, fileName)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        destFile.absolutePath
    } catch (e: Exception) {
        null
    }
}

fun extractExifDateTaken(context: Context, sourceUri: Uri): Long? {
    return try {
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            val exif = ExifInterface(input)
            val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
            dateStr?.let {
                val format = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                format.parse(it)?.time
            }
        }
    } catch (_: Exception) {
        null
    }
}

fun extractExifDateFromFile(path: String): Long? {
    return try {
        val exif = ExifInterface(path)
        val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
        dateStr?.let {
            val format = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
            format.parse(it)?.time
        }
    } catch (_: Exception) {
        null
    }
}
