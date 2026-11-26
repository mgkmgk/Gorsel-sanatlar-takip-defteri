package com.artteacher.sanatdefterim.util

import android.graphics.Rect
import com.google.mlkit.vision.text.Text
import kotlin.math.abs

data class ParsedStudent(
    val studentNumber: String,
    val fullName: String,
    val isSelected: Boolean = true
)

object OcrParser {

    private val EXCLUDED_KEYWORDS = listOf(
        "ÖĞRETMEN", "OGRETMEN", "MÜDÜR", "MUDUR", "YARDIMCI", "YARDIMCISI",
        "İMZA", "IMZA", "FATMA", "LEVENT", "ALTUNHAN",
        "TOPLAM", "BAŞARILI", "BASARILI", "ORTALAMA", "ORTALAMALAR",
        "PUAN", "ÇİZELGE", "ÇİZELGESİ", "CIZELGESI", "DÖNEM", "DONEM",
        "DERS YILI", "ALANI", "DALI", "ŞUBE", "ŞUBESİ", "SUBESI", "DERSİN ADI", "HAFTALIK",
        "SAATİ", "SAATI", "YAZILI", "PERFORMANS", "UYGULAMA", "PROJE", "MUAF",
        "KURUM", "OKUL", "LİSESİ", "LISESI", "ORTAOKULU", "İLKOKULU",
        "T.C", "MİLLİ", "MILLI", "EĞİTİM", "EGITIM", "BAKANLIĞI", "BAKANLIGI",
        "SIRA NO", "OKUL NUMARASI", "ADI SOYADI", "ÖĞRENCİNİN", "OGRENCININ"
    )

    /**
     * Google ML Kit Text nesnesini (Spatial / Geometrik BoundingBox kullanarak) analiz eder.
     * Tablo formatında numaralar ve isimler ayrı sütun blokları halinde okunsa bile,
     * aynı dikey satırdaki (Y koordinatındaki) numarayı ve ismi kusursuz birleştirir.
     */
    fun parseVisionText(visionText: Text): List<ParsedStudent> {
        val allLines = visionText.textBlocks.flatMap { it.lines }
        
        // Eğer BoundingBox mevcutsa mekânsal satır birleştirme yap
        val linesWithBounds = allLines.filter { it.boundingBox != null }
        if (linesWithBounds.isNotEmpty()) {
            val spatialResult = parseWithSpatialBounds(linesWithBounds)
            if (spatialResult.isNotEmpty()) {
                return spatialResult
            }
        }

        // BoundingBox yoksa veya boşsa metin tabanlı akıllı ayrıştırıcıyı çalıştır
        return parseClassList(visionText.text)
    }

    private data class LineFragment(
        val text: String,
        val rect: Rect
    )

    private fun parseWithSpatialBounds(lines: List<Text.Line>): List<ParsedStudent> {
        // İdareci / başlık satırlarını önceden ele
        val validFragments = lines.mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            val txt = line.text.trim()
            if (txt.isBlank() || isExcludedText(txt)) null else LineFragment(txt, box)
        }

        // Satırları dikey Y koordinatlarına göre grupla
        val rows = mutableListOf<MutableList<LineFragment>>()
        val sortedByY = validFragments.sortedBy { it.rect.top }

        for (fragment in sortedByY) {
            val matchingRow = rows.find { row ->
                val avgTop = row.map { it.rect.top }.average()
                val avgHeight = row.map { it.rect.height() }.average().coerceAtLeast(15.0)
                abs(fragment.rect.top - avgTop) <= (avgHeight * 0.7)
            }

            if (matchingRow != null) {
                matchingRow.add(fragment)
            } else {
                rows.add(mutableListOf(fragment))
            }
        }

        val result = mutableListOf<ParsedStudent>()

        for (row in rows) {
            // Soldan sağa sırala
            val sortedRow = row.sortedBy { it.rect.left }
            val fullRowText = sortedRow.joinToString(" ") { it.text }

            if (isExcludedText(fullRowText)) continue

            // 1. Önce doğrudan tek satır regex'i dene
            val directMatch = extractFromSingleLine(fullRowText)
            if (directMatch != null) {
                result.add(directMatch)
                continue
            }

            // 2. Satırdaki parçalardan okul numarasını ve ismi bul
            // Parçalardan 2-5 basamaklı olanı numara, geri kalan harf grubunu isim yap
            var detectedNo = ""
            val nameParts = mutableListOf<String>()

            for (part in sortedRow) {
                val t = part.text.trim()
                val numMatch = Regex("""^(?:(\d{1,3})[\s\.\-]+)?(\d{2,6})$""").find(t)
                if (numMatch != null && detectedNo.isBlank()) {
                    detectedNo = numMatch.groupValues[2]
                } else if (!isExcludedText(t)) {
                    val clean = cleanName(t)
                    if (clean.isNotBlank()) {
                        nameParts.add(clean)
                    }
                }
            }

            val fullName = nameParts.joinToString(" ").trim()
            if (fullName.isNotBlank() && isValidStudentName(fullName)) {
                result.add(ParsedStudent(studentNumber = detectedNo, fullName = fullName))
            }
        }

        return result.distinctBy {
            if (it.studentNumber.isNotBlank()) it.studentNumber else it.fullName.lowercase()
        }
    }

    /**
     * Düz metin (raw string) üzerinden analiz eden algoritma.
     * Tablodaki okul numarası ve ismi bulur; ayrıca ayrı bloklar halinde
     * listelenmiş numaraları ve isimleri 1-e-1 eşleştirir.
     */
    fun parseClassList(rawText: String): List<ParsedStudent> {
        val result = mutableListOf<ParsedStudent>()
        val rawLines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }

        val contentLines = mutableListOf<String>()
        for (line in rawLines) {
            val upper = line.uppercase()
            if (upper.contains("TOPLAM ÖĞRENCİ") || upper.contains("TOPLAM OGRENCI") ||
                upper.contains("DERS ÖĞRETMENİ") || upper.contains("MÜDÜR YARDIMCISI") || upper.contains("MÜDÜRÜ")
            ) {
                break
            }
            contentLines.add(line)
        }

        // Adım 1: Satır bazlı doğrudan eşleşmeleri topla
        var i = 0
        while (i < contentLines.size) {
            val line = contentLines[i]
            if (isExcludedText(line)) {
                i++
                continue
            }

            val singleMatch = extractFromSingleLine(line)
            if (singleMatch != null) {
                result.add(singleMatch)
                i++
                continue
            }

            if (i + 1 < contentLines.size) {
                val nextLine = contentLines[i + 1]
                val paired = tryPairLines(line, nextLine)
                if (paired != null) {
                    result.add(paired)
                    i += 2
                    continue
                }
            }
            i++
        }

        // Adım 2: Eğer OCR numaralar sütununu ayrı, isimler sütununu ayrı blok olarak okumuşsa:
        // Örn: [2708, 2709, 2711...] ve [Ahmet Erdem Gür, Demir Uğurlu...]
        if (result.isEmpty() || result.any { it.studentNumber.isBlank() }) {
            val standaloneNumbers = mutableListOf<String>()
            val standaloneNames = mutableListOf<String>()

            for (line in contentLines) {
                if (isExcludedText(line)) continue

                val numOnly = Regex("""^(?:(\d{1,3})[\s\.\-]+)?(\d{2,6})$""").find(line)
                if (numOnly != null) {
                    standaloneNumbers.add(numOnly.groupValues[2])
                    continue
                }

                val clean = cleanName(line)
                if (isValidStudentName(clean)) {
                    standaloneNames.add(clean)
                }
            }

            // Eğer eşit veya yakın sayıda numara ve isim bloğu bulunduysa eşleştir
            if (standaloneNumbers.isNotEmpty() && standaloneNames.isNotEmpty()) {
                val pairedList = mutableListOf<ParsedStudent>()
                val count = minOf(standaloneNumbers.size, standaloneNames.size)
                for (idx in 0 until count) {
                    pairedList.add(
                        ParsedStudent(
                            studentNumber = standaloneNumbers[idx],
                            fullName = standaloneNames[idx]
                        )
                    )
                }
                if (pairedList.size >= result.size) {
                    return pairedList
                }
            }
        }

        return result.distinctBy {
            if (it.studentNumber.isNotBlank()) it.studentNumber else it.fullName.lowercase()
        }
    }

    private fun isExcludedText(text: String): Boolean {
        val upper = text.uppercase()
        if (upper.length < 3) return true
        return EXCLUDED_KEYWORDS.any { upper.contains(it) }
    }

    private fun extractFromSingleLine(line: String): ParsedStudent? {
        // "1 2708 AHMET ERDEM GÜR" veya "2708 AHMET ERDEM GÜR" veya "1. 2708 - AHMET ERDEM GÜR"
        val pattern = Regex("""^(?:(\d{1,3})[\s\.\-]+)?(\d{2,6})[\s\:\.\-]+([a-zA-ZçÇğĞıİöÖşŞüÜ\s]{3,})$""")
        val match = pattern.find(line)

        if (match != null) {
            val studentNo = match.groupValues[2].trim()
            val rawName = match.groupValues[3].trim()

            if (!isExcludedText(rawName)) {
                val clean = cleanName(rawName)
                if (isValidStudentName(clean)) {
                    return ParsedStudent(studentNumber = studentNo, fullName = clean)
                }
            }
        }
        return null
    }

    private fun tryPairLines(line1: String, line2: String): ParsedStudent? {
        val numberPattern = Regex("""^(?:(\d{1,3})[\s\.\-]+)?(\d{2,6})$""")
        val matchNumber = numberPattern.find(line1.trim())

        if (matchNumber != null) {
            val studentNo = matchNumber.groupValues[2].trim()
            if (!isExcludedText(line2)) {
                val clean = cleanName(line2)
                if (isValidStudentName(clean)) {
                    return ParsedStudent(studentNumber = studentNo, fullName = clean)
                }
            }
        }
        return null
    }

    private fun cleanName(raw: String): String {
        return raw.replace(Regex("""[^a-zA-ZçÇğĞıİöÖşŞüÜ\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
    }

    private fun isValidStudentName(name: String): Boolean {
        val words = name.split(" ").filter { it.length >= 2 }
        return words.size in 2..5
    }
}
