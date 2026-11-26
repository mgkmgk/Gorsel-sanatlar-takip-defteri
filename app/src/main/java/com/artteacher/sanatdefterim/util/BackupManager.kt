package com.artteacher.sanatdefterim.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.artteacher.sanatdefterim.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupManager {

    /**
     * Tüm veritabanını, öğrenci çalışmalarını ve vesikalık fotoğrafları
     * tek bir .zip dosyası haline getirir.
     */
    suspend fun createBackupZip(context: Context, database: AppDatabase): File? = withContext(Dispatchers.IO) {
        try {
            // 1. SQLite WAL günlüğündeki tüm verileri ana veritabanı dosyasına yaz (flush)
            try {
                val db = database.openHelper.writableDatabase
                val cursor = db.query("PRAGMA wal_checkpoint(FULL)")
                cursor.moveToFirst()
                cursor.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
            val backupsDir = File(context.cacheDir, "backups").apply {
                if (!exists()) mkdirs()
            }
            val zipFile = File(backupsDir, "GorselSanatlar_Yedek_$timeStamp.zip")
            if (zipFile.exists()) zipFile.delete()

            val dbFile = context.getDatabasePath("sanat_defterim.db")
            val artworksDir = File(context.filesDir, "artworks")
            val avatarsDir = File(context.filesDir, "avatars")

            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                // Veritabanını ekle
                if (dbFile.exists()) {
                    addFileToZip(zos, dbFile, "database/sanat_defterim.db")
                }

                // Öğrenci çalışmaları fotoğraflarını ekle
                if (artworksDir.exists() && artworksDir.isDirectory) {
                    artworksDir.listFiles()?.forEach { file ->
                        if (file.isFile) {
                            addFileToZip(zos, file, "artworks/${file.name}")
                        }
                    }
                }

                // Öğrenci vesikalık fotoğraflarını ekle
                if (avatarsDir.exists() && avatarsDir.isDirectory) {
                    avatarsDir.listFiles()?.forEach { file ->
                        if (file.isFile) {
                            addFileToZip(zos, file, "avatars/${file.name}")
                        }
                    }
                }
            }

            zipFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Oluşturulan yedek zip dosyasını Android Paylaşım penceresiyle
     * Google Drive, WhatsApp, E-posta vb. uygulamalara gönderir.
     */
    fun shareBackupZip(context: Context, zipFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            zipFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Görsel Sanatlar - Yedek Dosyası")
            putExtra(Intent.EXTRA_TEXT, "Görsel Sanatlar uygulaması sınıf listeleri, notlar ve çalışmalar yedeği.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Yedeği Kaydet / Paylaş (Drive, WhatsApp, vb.)")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /**
     * Seçilen bir yedek zip dosyasını açar ve veritabanı ile fotoğrafları
     * uygulamanın içine geri yükler.
     */
    suspend fun restoreBackupZip(context: Context, zipUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val tempExtractDir = File(context.cacheDir, "restore_temp_${System.currentTimeMillis()}").apply {
            if (!exists()) mkdirs()
        }

        try {
            // 1. Zip dosyasını geçici klasöre aç
            context.contentResolver.openInputStream(zipUri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry: ZipEntry? = zis.nextEntry
                    while (entry != null) {
                        val file = File(tempExtractDir, entry.name)
                        if (entry.isDirectory) {
                            file.mkdirs()
                        } else {
                            file.parentFile?.mkdirs()
                            FileOutputStream(file).use { output ->
                                zis.copyTo(output)
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            // 2. Veritabanının çıkarıldığını kontrol et
            val extractedDb = File(tempExtractDir, "database/sanat_defterim.db")
            if (!extractedDb.exists()) {
                return@withContext false
            }

            // 3. Veritabanı bağlantısını güvenli kapat ve üzerine yaz
            try {
                AppDatabase.getDatabase(context).close()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val targetDbFile = context.getDatabasePath("sanat_defterim.db")
            targetDbFile.parentFile?.mkdirs()

            // Eski wal ve shm dosyalarını sil
            File(targetDbFile.path + "-wal").delete()
            File(targetDbFile.path + "-shm").delete()

            // Yeni veritabanı dosyasını kopyala
            extractedDb.copyTo(targetDbFile, overwrite = true)

            // 4. Fotoğrafları kopyala
            val extractedArtworks = File(tempExtractDir, "artworks")
            val targetArtworks = File(context.filesDir, "artworks").apply { if (!exists()) mkdirs() }
            if (extractedArtworks.exists() && extractedArtworks.isDirectory) {
                extractedArtworks.listFiles()?.forEach { file ->
                    file.copyTo(File(targetArtworks, file.name), overwrite = true)
                }
            }

            val extractedAvatars = File(tempExtractDir, "avatars")
            val targetAvatars = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
            if (extractedAvatars.exists() && extractedAvatars.isDirectory) {
                extractedAvatars.listFiles()?.forEach { file ->
                    file.copyTo(File(targetAvatars, file.name), overwrite = true)
                }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            // Geçici açma klasörünü temizle
            tempExtractDir.deleteRecursively()
        }
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryPath: String) {
        FileInputStream(file).use { fis ->
            val zipEntry = ZipEntry(entryPath)
            zos.putNextEntry(zipEntry)
            fis.copyTo(zos)
            zos.closeEntry()
        }
    }
}
