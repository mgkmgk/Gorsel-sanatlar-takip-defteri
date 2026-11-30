package com.artteacher.sanatdefterim.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.artteacher.sanatdefterim.data.local.entity.StudentEntity
import java.text.SimpleDateFormat
import java.util.*

object PrintHelper {

    /**
     * Sınıf listesini resmi e-Okul / ders çizelgesi formatında sistem yazdırma
     * servisine (Print Spooler) gönderir. Öğretmen doğrudan kablosuz yazıcıya
     * gönderebilir veya tek tıkla "PDF Olarak Kaydet" seçeneğini kullanabilir.
     */
    fun printClassList(
        context: Context,
        className: String,
        academicYear: String,
        students: List<StudentEntity>
    ) {
        val currentDate = SimpleDateFormat("dd.MM.yyyy", Locale("tr")).format(Date())
        val sortedStudents = students.sortedWith(
            compareBy<StudentEntity> { 
                it.studentNumber.toIntOrNull() ?: Int.MAX_VALUE 
            }.thenBy { it.fullName }
        )

        val html = buildString {
            append("<!DOCTYPE html><html><head><meta charset='utf-8'>")
            append("<style>")
            append("body { font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif; margin: 20px; color: #1a1a1a; }")
            append(".header { text-align: center; margin-bottom: 20px; border-bottom: 2px solid #333; padding-bottom: 10px; }")
            append(".title { font-size: 20px; font-weight: bold; letter-spacing: 1px; }")
            append(".subtitle { font-size: 13px; color: #444; margin-top: 4px; }")
            append(".meta-table { width: 100%; margin-bottom: 12px; font-size: 13px; }")
            append(".meta-table td { padding: 4px 6px; }")
            append("table.data-table { width: 100%; border-collapse: collapse; margin-top: 10px; }")
            append("table.data-table th, table.data-table td { border: 1px solid #444; padding: 7px 8px; font-size: 12px; }")
            append("table.data-table th { background-color: #f2f2f2; text-align: center; font-weight: bold; }")
            append(".center { text-align: center; }")
            append(".left { text-align: left; }")
            append(".footer { margin-top: 40px; width: 100%; display: flex; justify-content: flex-end; }")
            append(".sign-box { text-align: center; font-size: 13px; width: 220px; float: right; }")
            append("@media print { @page { size: A4 portrait; margin: 15mm; } }")
            append("</style></head><body>")

            // Başlık
            append("<div class='header'>")
            append("<div class='title'>GÖRSEL SANATLAR DERSİ SINIF LİSTESİ</div>")
            append("<div class='subtitle'>$academicYear Eğitim - Öğretim Yılı</div>")
            append("</div>")

            // Bilgi Çizelgesi
            append("<table class='meta-table'>")
            append("<tr>")
            append("<td><strong>Sınıf / Şube:</strong> $className</td>")
            append("<td><strong>Ders Öğretmeni:</strong> Görsel Sanatlar Öğretmeni</td>")
            append("<td style='text-align: right;'><strong>Tarih:</strong> $currentDate</td>")
            append("</tr>")
            append("<tr>")
            append("<td><strong>Toplam Öğrenci:</strong> ${students.size}</td>")
            append("<td><strong>Ders:</strong> Görsel Sanatlar</td>")
            append("<td></td>")
            append("</tr>")
            append("</table>")

            // Öğrenci Tablosu
            append("<table class='data-table'>")
            append("<thead><tr>")
            append("<th style='width: 35px;'>Sıra</th>")
            append("<th style='width: 75px;'>Okul No</th>")
            append("<th>Öğrenci Adı Soyadı</th>")
            append("<th style='width: 90px;'>1. Çalışma</th>")
            append("<th style='width: 90px;'>2. Çalışma</th>")
            append("<th style='width: 110px;'>Ders İçi Notu / İmza</th>")
            append("</tr></thead><tbody>")

            sortedStudents.forEachIndexed { index, student ->
                append("<tr>")
                append("<td class='center'>${index + 1}</td>")
                append("<td class='center'>${student.studentNumber.ifBlank { "-" }}</td>")
                append("<td class='left'><strong>${student.fullName}</strong></td>")
                append("<td></td>") // 1. Çalışma boş not alanı
                append("<td></td>") // 2. Çalışma boş not alanı
                append("<td></td>") // Not/İmza boş alanı
                append("</tr>")
            }

            append("</tbody></table>")

            // Öğretmen İmzası
            append("<div class='footer'>")
            append("<div class='sign-box'>")
            append("<br><br>")
            append("<strong>Ders Öğretmeni</strong><br>")
            append("Görsel Sanatlar Öğretmeni")
            append("</div>")
            append("</div>")

            append("</body></html>")
        }

        // WebView ile Android PrintManager üzerinden yazdırma
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val printAdapter = webView.createPrintDocumentAdapter("Sinif_Listesi_${className}")
                    val printAttributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setResolution(PrintAttributes.Resolution("id", "print", 300, 300))
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()

                    printManager.print(
                        "Görsel Sanatlar - $className Listesi",
                        printAdapter,
                        printAttributes
                    )
                }
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
    }
}
