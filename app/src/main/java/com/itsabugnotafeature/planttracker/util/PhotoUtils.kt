package com.itsabugnotafeature.planttracker.util

import android.content.Context
import android.net.Uri
import java.io.File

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
