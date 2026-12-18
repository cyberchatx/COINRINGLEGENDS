package com.example.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CameraFileHelper {
    private const val PHOTOS_DIR = "camera_photos"
    private const val MAX_FILE_AGE_MS = 24L * 60L * 60L * 1000L

    fun createImageUri(context: Context): Uri {
        val directory = File(context.cacheDir, PHOTOS_DIR).apply {
            if (!exists()) mkdirs()
        }
        cleanupOldFiles(directory)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val imageFile = File(directory, "coinring_$stamp.jpg")
        val authority = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, authority, imageFile)
    }

    private fun cleanupOldFiles(directory: File) {
        val cutoff = System.currentTimeMillis() - MAX_FILE_AGE_MS
        directory.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }
}
