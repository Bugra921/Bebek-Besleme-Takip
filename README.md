# 🍼 Bebek Besleme ve Takip (Android)

[![Android CI](https://github.com/Bugra921/Bebek-Besleme-Takip/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Bugra921/Bebek-Besleme-Takip/actions/workflows/android-ci.yml)
[![Android API](https://img.shields.io/badge/Android-API%2024%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Material 3](https://img.shields.io/badge/UI-Material%203-6750A4)](https://m3.material.io/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

Ebeveynlerin bebeklerinin **besleme saatlerini**, **boy/kilo/baş çevresi gelişimini**, **T.C. Sağlık Bakanlığı Ulusal Aşı Takvimi'ni** ve **rutin doktor tarama randevularını** tamamen çevrimdışı (offline) ve gizlilik odaklı olarak takip edebilmesi için geliştirilmiş native Android uygulaması.

---

## ✨ Özellikler

### 1. 🍼 Besleme Zamanlayıcısı & Akıllı Alarm
- **Gündüz / Gece Besleme Aralıkları:** Gündüz ve gece saat dilimleri için ayrı besleme periyotları (ör. gündüz 2 saat, gece 3 saat).
- **Canlı Kronometre & Hızlı Aksiyonlar:** Besleme başlat/bitir, "Şimdi Besledim", `+15 Dk` / `+30 Dk` erteleme ve alarm iptal etme.
- **Tam Ekran Kilit Üstü Çalar Saat:** `AlarmManager.setAlarmClock` ve tam ekran `AlarmActivity` desteği.
- **İş / Sessiz Saatler Erteleme:** Belirlenen saat aralığında çalacak alarmları otomatik erteleme.
- **Özel Alarm Sesi:** Cihazdan seçilen ses/müzik dosyasını uygulama belleğine kopyalayarak alarm zili olarak kullanma.
- **Yeniden Başlatma Dayanıklılığı:** Cihaz kapanıp açıldığında (`BOOT_COMPLETED`) kurulu alarmları ve hatırlatıcıları otomatik geri yükler.

### 2. 📈 Bebek Profili & DSÖ Referanslı Gelişim Takibi
- Bebek profili yönetimi (isim, cinsiyet, doğum tarihi, doğum kilosu/boyu ve EXIF uyumlu profil fotoğrafı).
- **WHO / T.C. Sağlık Bakanlığı 3–97. Persentil Değerlendirmesi:** Her ölçüm için kilo, boy ve baş çevresi referans durumu (Düşük / Normal / Yüksek).
- **3 Sekmeli Özel Gelişim Grafiği (`GrowthChartView`):** Harici grafik kütüphanesi olmadan `Canvas` ile çizilen **Kilo**, **Boy** ve **Baş Çevresi** grafikleri (0–12 ay ve 12+ ay için otomatik 0–24 ay ölçeklendirme).
- Geçmiş tarihli ölçüm ekleme desteği.

### 3. 💉 T.C. Sağlık Bakanlığı & Özel Aşı Takvimi
- Doğum tarihine göre otomatik hesaplanan **0–24 ay Ulusal Aşı Takvimi** (18 doz).
- Özel aşı ekleme, silme, yapıldı işaretleme ve doktora sorulacak notları kaydetme.
- **Otomatik Hatırlatıcı Bildirimleri:** Aşı tarihinden belirlenen gün kadar önce sabah `09:00`'da hatırlatma bildirimi.

### 4. 🏥 Rutin Tarama & Doktor Randevuları
- Doğum tarihine göre hesaplanan rutin tarama takvimi (Topuk Kanı, İşitme Taraması, ROP, Kalça USG, 6./9./12. ay kontrolleri) + özel doktor randevuları.
- **Ultrason & PDF Rapor Ekleme:** Randevulara fotoğraf veya PDF raporu ekleme, uygulama içi görsel önizleme ve `FileProvider` ile güvenli PDF açma.
- Yaklaşan randevular için otomatik hatırlatıcı bildirimi ve bildirime dokununca doğrudan ilgili sekmeye yönlendirme.

### 5. 🌙 Karanlık Mod & Çevrimdışı Gizlilik
- Material 3 açık/koyu tema uyumluluğu.
- Hiçbir sunucuya veri gönderilmez; tüm veriler yalnızca kullanıcının cihazında (SQLite + `SharedPreferences`) saklanır.

---

## 📸 Ekran Görüntüleri

| Besleme & Alarm | Gelişim & Grafik | Aşı Takvimi | Randevular |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/1.jpeg" width="200" alt="Besleme ve Alarm Ekranı" /> | <img src="docs/screenshots/2.jpeg" width="200" alt="Gelişim ve DSÖ Grafiği" /> | <img src="docs/screenshots/3.jpeg" width="200" alt="Aşı Takvimi" /> | <img src="docs/screenshots/4.jpeg" width="200" alt="Doktor Randevuları" /> |

---

## 🏗️ Proje Mimarisi

```text
app/src/main/java/com/example/myapplication/
├── MainActivity.kt               # ViewPager2 + BottomNavigationView ana kapsayıcı
├── model/
│   ├── Models.kt                 # BabyProfile, GrowthRecord, VaccineItem, AppSettings
│   └── AppointmentItem.kt        # Randevu veri modeli
├── data/
│   ├── DatabaseHelper.kt         # Yerel SQLite veritabanı (gelişim, aşı, randevu tabloları)
│   └── PreferencesHelper.kt      # Profil, ayarlar ve zamanlanmış hatırlatıcı anahtarları
├── logic/
│   ├── FeedingScheduler.kt       # Gündüz/gece besleme ve AlarmManager yönetimi
│   ├── ReminderScheduler.kt      # Aşı & randevu hatırlatıcı zamanlayıcısı
│   ├── GrowthEvaluator.kt        # WHO / T.C. 3–97. persentil değerlendirme motoru
│   ├── VaccineScheduler.kt       # Ulusal & özel aşı listesi hesaplayıcısı
│   ├── AppointmentScheduler.kt   # Rutin tarama & özel randevu hesaplayıcısı
│   └── ImageUtils.kt             # OOM korumalı ölçekleme + EXIF yönlendirme yardımcısı
├── receiver/
│   ├── AlarmReceiver.kt          # Besleme alarmı ve aşı/randevu hatırlatıcı bildirimleri
│   └── BootReceiver.kt           # Cihaz açılışında alarmları/hatırlatıcıları yeniden kurma
├── ui/
│   ├── FeedingFragment.kt        # Besleme geri sayımı, kronometre ve ayarlar
│   ├── GrowthFragment.kt         # Profil, ölçüm ekleme ve gelişim listesi
│   ├── GrowthChartView.kt        # Özel Canvas tabanlı DSÖ persentil grafiği
│   ├── VaccineFragment.kt        # Aşı takvimi ekranı
│   ├── AppointmentFragment.kt    # Randevular ve ultrason/PDF ekleri
│   └── AlarmActivity.kt          # Kilit ekranı üstü tam ekran çalar saat ekranı
└── adapter/
    ├── GrowthAdapter.kt
    ├── VaccineAdapter.kt
    └── AppointmentAdapter.kt
```

---

## 🛠️ Teknoloji Yığını

- **Dil:** Kotlin
- **Android SDK:** `minSdk = 24` (Android 7.0), `targetSdk = 36`, `compileSdk = 36.1`
- **Build Sistemi:** Gradle 9.5 (Kotlin DSL + Version Catalog `libs.versions.toml`), AGP `9.3.2`
- **Arayüz:** XML Layouts, Material Components (`Material 3`), `ViewPager2`, `RecyclerView`, Custom `Canvas` View
- **Veri Katmanı:** Android `SQLiteOpenHelper`, `SharedPreferences`, `FileProvider`
- **Test:** JUnit 4

---

## 🚀 Kurulum ve Derleme

### Gereksinimler
- Android Studio (güncel sürüm, JDK 17/21)
- Android SDK Platform 36

### Adımlar
1. Depoyu klonlayın:
   ```bash
   git clone https://github.com/Bugra921/Bebek-Besleme-Takip.git
   cd Bebek-Besleme-Takip
   ```
2. Projeyi **Android Studio** ile açın ve Gradle senkronizasyonunun tamamlanmasını bekleyin.
3. Terminal üzerinden derlemek ve testleri çalıştırmak için:
   ```bash
   # Birim testlerini çalıştır
   ./gradlew testDebugUnitTest

   # Debug APK oluştur
   ./gradlew assembleDebug
   ```
   Oluşan APK dosyası `app/build/outputs/apk/debug/app-debug.apk` konumunda üretilir.

---

## 🔐 İzinler

| İzin | Kullanım Amacı |
| :--- | :--- |
| `POST_NOTIFICATIONS` | Android 13+ cihazlarda besleme, aşı ve randevu bildirimlerini göstermek. |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Besleme alarmlarının ve hatırlatıcıların tam vaktinde çalışması. |
| `USE_FULL_SCREEN_INTENT` | Besleme vakti geldiğinde kilit ekranında tam ekran alarm açmak. |
| `RECEIVE_BOOT_COMPLETED` | Telefon yeniden başlatıldığında aktif alarm ve hatırlatıcıları geri yüklemek. |
| `VIBRATE` & `WAKE_LOCK` | Alarm anında ekranı uyandırmak ve titreşim vermek. |

---

## ⚠️ Tıbbi Sorumluluk Reddi

Bu uygulama yalnızca ebeveynlere günlük takip ve hatırlatma kolaylığı sağlamak amacıyla geliştirilmiştir. Aşı tarihleri, rutin taramalar ve DSÖ persentil referansları bilgilendirme amaçlıdır; **tıbbi tanı veya doktor tavsiyesi yerine geçmez**. Bebeğinizin sağlığı ve aşı/beslenme planı için her zaman çocuk doktorunuza veya Aile Sağlığı Merkezinize danışınız.

---

## 🤝 Katkıda Bulunma

Katkılarınız memnuniyetle karşılanır! Ayrıntılar için [CONTRIBUTING.md](CONTRIBUTING.md) dosyasına göz atabilirsiniz.

## 📄 Lisans

Bu proje [MIT Lisansı](LICENSE) altında lisanslanmıştır.
