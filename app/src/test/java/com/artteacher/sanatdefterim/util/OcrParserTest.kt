package com.artteacher.sanatdefterim.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class OcrParserTest {

    @Test
    fun testParseClassListFiltersSignaturesAndExtractsStudents() {
        val sampleOcrText = """
            2026-2027 I. DÖNEM PUAN ÇİZELGESİ
            Okul / Kurum Adı : İZMİR / GAZİEMİR / GAZİEMİR NEVVAR SALİH İŞGÖREN ANADOLU LİSESİ
            Ders Yılı : 2026-2027
            Alanı / Dalı : ALANI YOK / DAL YOK
            Sınıfı / Şubesi : AL - 9. Sınıf / A Şubesi
            Dersin Adı : GÖRSEL SANATLAR/MÜZİK
            Haftalık Ders Saati : 2 Saat
            
            Sıra No Okul Numarası Adı Soyadı
            1 2708 AHMET ERDEM GÜR
            2 2709 DEMİR UĞURLU
            3 2711 MELİSA ECE GÜLTEN
            4 2713 ALİ ÖMER ZAMAN
            5 2720 HATİCE NUR MAKAS
            6 2726 ZEHRA SANEM AĞBULUT
            7 2727 TANEM ULUĞNOYAN
            8 2736 IRMAK KALELİ
            9 2738 ADA KESİN
            10 2747 ZERYA MİNA ÖZ
            11 2751 CAN SANDIK
            12 2753 ARAS EGE TALAŞ
            13 2755 BARTU DOĞANAY
            14 2757 KEREM COŞKUN
            15 2762 URAS KENAR
            16 2768 TUBA KOCABIYIK
            17 2771 AYZA AYDINLI
            18 2774 AHMET EŞREF HAKSEVER
            19 2785 AHMET ETHEM TÜRKYILMAZ
            20 2786 EYMEN FARUK SEVİL
            21 2789 ÖMER GÜLEÇ
            22 2790 EBRU DERVİŞ
            
            Toplam Öğrenci Sayısı: 22 Başarılı Öğrenci Sayısı: 0 Başarı Oranı: % 0 Ortalamalar:
            
            FATMA KIRLI
            DERS ÖĞRETMENİ
            
            LEVENT AKMAN
            MÜDÜR YARDIMCISI
            
            AHMET ALTUNHAN
            MÜDÜR
        """.trimIndent()

        val parsed = OcrParser.parseClassList(sampleOcrText)

        // Tam 22 öğrenci çıkarılmalı
        assertEquals(22, parsed.size)

        // İlk öğrenci kontrolü
        assertEquals("2708", parsed[0].studentNumber)
        assertEquals("Ahmet Erdem Gür", parsed[0].fullName)

        // Son öğrenci kontrolü
        assertEquals("2790", parsed[21].studentNumber)
        assertEquals("Ebru Derviş", parsed[21].fullName)

        // Öğretmen ve müdürlerin eklenmediğini doğrula
        val names = parsed.map { it.fullName.uppercase() }
        assertFalse(names.any { it.contains("FATMA") || it.contains("KIRLI") })
        assertFalse(names.any { it.contains("LEVENT") || it.contains("AKMAN") })
        assertFalse(names.any { it.contains("ALTUNHAN") })
        assertFalse(names.any { it.contains("ÖĞRETMEN") || it.contains("MÜDÜR") })
    }

    @Test
    fun testParseClassListWhenColumnsAreSeparatedInOcr() {
        // ML Kit bazen tüm numaraları bir blokta, tüm isimleri başka blokta okur
        val separatedText = """
            2026-2027 I. DÖNEM PUAN ÇİZELGESİ
            
            2708
            2709
            2711
            2713
            
            AHMET ERDEM GÜR
            DEMİR UĞURLU
            MELİSA ECE GÜLTEN
            ALİ ÖMER ZAMAN
            
            FATMA KIRLI DERS ÖĞRETMENİ
        """.trimIndent()

        val parsed = OcrParser.parseClassList(separatedText)
        assertEquals(4, parsed.size)
        assertEquals("2708", parsed[0].studentNumber)
        assertEquals("Ahmet Erdem Gür", parsed[0].fullName)
        assertEquals("2709", parsed[1].studentNumber)
        assertEquals("Demir Uğurlu", parsed[1].fullName)
    }
}
