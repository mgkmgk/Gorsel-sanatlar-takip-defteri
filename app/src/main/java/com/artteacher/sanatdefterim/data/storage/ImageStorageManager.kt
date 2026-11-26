package com.artteacher.sanatdefterim.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max

class ImageStorageManager(private val context: Context) {

    private val artworksDir: File by lazy {
        File(context.filesDir, "artworks").apply {
            if (!exists()) mkdirs()
        }
    }

    private val avatarsDir: File by lazy {
        File(context.filesDir, "avatars").apply {
            if (!exists()) mkdirs()
        }
    }

    /**
     * Sıkıştırılmış ve optimize edilmiş öğrenci çalışması fotoğrafını yerel hafızaya kaydeder.
     * En uzun kenarı max 1600px olacak şekilde ölçeklendirir, %80 JPEG kalitesiyle kaydeder.
     */
    suspend fun saveOptimizedArtworkImage(sourceUri: Uri, studentId: Long): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "artwork_${studentId}_${System.currentTimeMillis()}.jpg"
            val targetFile = File(artworksDir, fileName)

            val sampledBitmap = decodeSampledBitmapFromUri(sourceUri, maxDimension = 1600) ?: return@withContext null
            val rotatedBitmap = rotateBitmapIfRequired(sourceUri, sampledBitmap)

            FileOutputStream(targetFile).use { out ->
                rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }

            if (rotatedBitmap != sampledBitmap) {
                sampledBitmap.recycle()
            }
            rotatedBitmap.recycle()

            targetFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Öğrenci vesikalık / profil fotoğrafını kare veya optimize boyutta kaydeder (max 512px).
     */
    suspend fun saveOptimizedAvatarImage(sourceUri: Uri, studentId: Long): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "avatar_${studentId}_${System.currentTimeMillis()}.jpg"
            val targetFile = File(avatarsDir, fileName)

            val sampledBitmap = decodeSampledBitmapFromUri(sourceUri, maxDimension = 512) ?: return@withContext null
            val rotatedBitmap = rotateBitmapIfRequired(sourceUri, sampledBitmap)

            FileOutputStream(targetFile).use { out ->
                rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }

            if (rotatedBitmap != sampledBitmap) {
                sampledBitmap.recycle()
            }
            rotatedBitmap.recycle()

            targetFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun deleteFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            val file = File(path)
            if (file.exists()) file.delete() else false
        } catch (e: Exception) {
            false
        }
    }

    private fun decodeSampledBitmapFromUri(uri: Uri, maxDimension: Int): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }

        val originalWidth = options.outWidth
        val originalHeight = options.outHeight
        if (originalWidth <= 0 || originalHeight <= 0) return null

        var inSampleSize = 1
        val largest = max(originalWidth, originalHeight)
        if (largest > maxDimension) {
            inSampleSize = Math.round(largest.toFloat() / maxDimension.toFloat())
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
        }

        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    }

    private fun rotateBitmapIfRequired(uri: Uri, bitmap: Bitmap): Bitmap {
        var inputStream: InputStream? = null
        try {
            inputStream = context.contentResolver.openInputStream(uri) ?: return bitmap
            val exif = ExifInterface(inputStream)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                else -> return bitmap
            }

            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: Exception) {
            return bitmap
        } finally {
            inputStream?.close()
        }
    }
}
