package com.artteacher.sanatdefterim.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PdfHelper {

    /**
     * Seçilen bir PDF dosyasının sayfalarını yüksek çözünürlüklü Bitmap listesine dönüştürür.
     * Böylece ML Kit OCR tüm sayfalardaki metinleri rahatça okuyabilir.
     */
    suspend fun renderPdfToBitmaps(context: Context, pdfUri: Uri): List<Bitmap> = withContext(Dispatchers.IO) {
        val bitmaps = mutableListOf<Bitmap>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null

        try {
            pfd = context.contentResolver.openFileDescriptor(pdfUri, "r")
            if (pfd != null) {
                renderer = PdfRenderer(pfd)
                val pageCount = renderer.pageCount

                for (pageIndex in 0 until pageCount) {
                    val page = renderer.openPage(pageIndex)
                    
                    // OCR netliği için sayfayı 2 kat çözünürlükte çiziyoruz (keskin metinler)
                    val scale = 2
                    val width = page.width * scale
                    val height = page.height * scale

                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE) // Arka planı beyaz yap

                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmaps.add(bitmap)
                    page.close()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            renderer?.close()
            pfd?.close()
        }

        bitmaps
    }
}
