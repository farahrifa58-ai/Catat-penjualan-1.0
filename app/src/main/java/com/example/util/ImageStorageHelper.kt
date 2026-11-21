package com.example.util

import android.content.Context
import android.net.Uri
import com.example.R
import java.io.File
import java.io.FileOutputStream

object ImageStorageHelper {
    const val SAMPLE_PHOTO_RISOL_MAYO = "drawable://risol_mayo"
    const val SAMPLE_PHOTO_BURGER_MINI = "drawable://burger_mini"
    const val SAMPLE_PHOTO_DONAT_COKELAT = "drawable://donat_cokelat"
    const val SAMPLE_PHOTO_PASTEL_AYAM = "drawable://pastel_ayam"
    const val SAMPLE_PHOTO_LEMPER_AYAM = "drawable://lemper_ayam"

    /**
     * Resolves a stored photoUri (either bundled drawable:// key or local file path)
     * into a Coil-compatible image model, or null if not available.
     */
    fun resolvePhotoModel(photoUri: String?): Any? {
        if (photoUri.isNullOrBlank()) return null
        return when (photoUri) {
            SAMPLE_PHOTO_RISOL_MAYO -> R.drawable.img_food_risol_mayo_1795229602876
            SAMPLE_PHOTO_BURGER_MINI -> R.drawable.img_food_burger_mini_1795229602993
            SAMPLE_PHOTO_DONAT_COKELAT -> R.drawable.img_food_donat_cokelat_1795229603543
            SAMPLE_PHOTO_PASTEL_AYAM -> R.drawable.img_food_pastel_ayam_1795229603714
            SAMPLE_PHOTO_LEMPER_AYAM -> R.drawable.img_food_lemper_ayam_1795229603004
            else -> {
                val file = File(photoUri)
                if (file.exists()) file else null
            }
        }
    }

    /**
     * Copies a selected media Uri to app internal storage so it is permanently accessible
     * and safe across app restarts without requiring runtime storage permissions.
     */
    fun saveImageLocally(context: Context, sourceUri: Uri, prefix: String): String? {
        return try {
            val contentResolver = context.contentResolver
            val imagesDir = File(context.filesDir, "images").apply {
                if (!exists()) mkdirs()
            }
            val destinationFile = File(imagesDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            contentResolver.openInputStream(sourceUri)?.use { inputStream ->
                FileOutputStream(destinationFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            destinationFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
