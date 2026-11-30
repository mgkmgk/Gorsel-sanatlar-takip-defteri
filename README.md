# 🎨 Görsel Sanatlar - Öğretmen & Portfolyo Asistanı

Görsel Sanatlar ve Resim Öğretmenleri için özel olarak tasarlanmış, **%100 çevrimdışı (offline-first)**, KVKK uyumlu, modern ve pratik bir Android uygulaması.

[![Download APK](https://img.shields.io/badge/Download-APK%20v1.0.0-amber?style=for-the-badge&logo=android&logoColor=white)](https://github.com/mgkmgk/Gorsel-sanatlar-takip-defteri/releases/download/v1.0.0/SanatDefterim-v1.0.0.apk)
[![Release](https://img.shields.io/github/v/release/mgkmgk/Gorsel-sanatlar-takip-defteri?style=for-the-badge&color=green)](https://github.com/mgkmgk/Gorsel-sanatlar-takip-defteri/releases/latest)

> 📱 **Doğrudan Yükleme:** Android cihazınızda test etmek için [v1.0.0 Kararlı APK İndir](https://github.com/mgkmgk/Gorsel-sanatlar-takip-defteri/releases/download/v1.0.0/SanatDefterim-v1.0.0.apk) bağlantısını kullanabilirsiniz.

---


---

## 🌟 Öne Çıkan Özellikler

### 1. 📄 e-Okul ve Basılı Listelerden Otomatik Öğrenci Aktarımı (OCR)
- **Çoklu Format Desteği:** İster basılı sınıf listesinin fotoğrafını çekin, ister galeriden seçin, isterseniz doğrudan **e-Okul PDF** dosyasını yükleyin.
- **Tamamen Çevrimdışı (Bundled ML Kit):** İnternet bağlantısı veya Google Play indirmesi beklemez; uçak modunda bile çalışır.
- **Akıllı Tablo Ayrıştırıcı:** e-Okul çizelgelerindeki okul numaralarını ve öğrenci ad-soyadlarını otomatik olarak eşleştirir; alt kısımdaki müdür/öğretmen imzalarını akıllıca filtreler.
- **Seçim & Doğrulama Ekranı:** Sadece kendi öğrencilerinizi onay kutularıyla seçebilir, hatalı okunan isim veya numaraları anında düzeltebilirsiniz.

### 2. 🖼️ Öğrenci Sanat Portfolyosu (Çalışma Arşivi)
- Her öğrencinin yaptığı resmi veya çalışmayı anında arşivleyin.
- **Fotoğraf İsteğe Bağlıdır:** İster kamerayla resmini çekin, ister galeriden seçin, isterseniz sadece başlık ve teknik belirterek fotoğrafsız kaydedin.
- **Düzenleme & Güncelleme:** Kayıtlı çalışmalara dokunarak başlık, teknik etiketi (`#Karakalem`, `#Sulu Boya`, `#Ebru`, `#Akrilik` vb.), fotoğraf ve öğretmen değerlendirmesini dilediğiniz zaman güncelleyin.
- **Akıllı Sıkıştırma (Storage Shield):** Fotoğraflar kalite kaybı yaşanmadan otomatik olarak max 1600px ve WebP/JPEG formatına sıkıştırılır; telefon hafızasını doldurmaz.

### 3. 📝 Öğretmen Gözlem Notları
- Öğrenci bazında tarihli serbest not girişi.
- Hızlı etiketler: `#Genel`, `#Malzeme`, `#Yetenekli`, `#Derse Katılım`, `#Veli Görüşmesi`.
- Notlara dokunarak metin ve etiketleri kolayca düzenleme imkanı.

### 4. 🖨️ Resmi A4 Sınıf Listesi Yazdırma & PDF Dışa Aktarma
- Sınıf listesini resmi okul formatında tek dokunuşla Wi-Fi/ağ yazıcısından yazdırın.
- Yazıcı yoksa tek tıkla **"PDF Olarak Kaydet"** seçeneği ile listeyi indirip WhatsApp veya e-postayla paylaşın.
- Tabloda ders esnasında not vermek için boş değerlendirme kutucukları ve öğretmen imzası yer alır.

### 5. 💾 Tek Tıkla Yedekleme & Geri Yükleme (.zip)
- Veritabanı ve **tüm öğrenci fotoğraflarını** tek bir `.zip` dosyası olarak paketler.
- Google Drive, WhatsApp, E-posta veya cihaz hafızasına kolayca gönderin.
- Telefon ⇄ Tablet arasında veri aktarmak için tek tuşla geri yükleyin.

### 6. ✨ Sanatsal Açılış & Özel Tasarım
- **Fatma KIRLI** öğretmen imzalı, akıcı animasyonlu sanatsal intro (açılış ekranı).
- Özel tasarlanmış palet ve fırça temalı Android uygulama simgesi (App Icon).

---

## 🛠️ Teknoloji Yığını (Tech Stack)

- **Dil:** Kotlin
- **Kullanıcı Arayüzü:** Jetpack Compose + Material 3
- **Veritabanı:** Room (SQLite) + Coroutines Flow
- **Metin Tanıma (OCR):** Google ML Kit Text Recognition (Bundled Latin Script - 16.0.1)
- **Görsel Yükleme:** Coil Compose
- **Yazdırma:** Android PrintManager + WebKit
- **Kamera & Depolama:** FileProvider + ActivityResultContracts

---

## 🚀 Projeyi Çalıştırma

1. Projeyi klonlayın veya indirin.
2. **Android Studio** ile açın (`File -> Open`).
3. Gradle senkronizasyonunun tamamlanmasını bekleyin.
4. Fiziksel bir Android cihaz veya emülatör seçip **Run (Yeşil Oynat Tuşu)**'na basın.
