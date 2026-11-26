package com.artteacher.sanatdefterim.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object CameraHelper {

    /**
     * Kamera ile çekilecek fotoğraf için FileProvider üzerinden geçici bir URI oluşturur.
     * Dosyanın fiziksel olarak diskte önceden oluşturulmasını garanti eder.
     */
    fun createTempImageUri(context: Context): Uri {
        val tempDir = File(context.cacheDir, "camera_temp").apply {
            if (!exists()) mkdirs()
        }
        val tempFile = File.createTempFile("capture_", ".jpg", tempDir)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }
}
