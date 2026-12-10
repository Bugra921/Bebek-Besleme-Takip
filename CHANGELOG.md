# Değişiklik Günlüğü (Changelog)

Bu projedeki tüm önemli değişiklikler bu dosyada belgelenmektedir.
Format [Keep a Changelog](https://keepachangelog.com/tr/1.1.0/) standardına uygundur.

## [1.0.0] - 2026-12-10

### Eklenenler
- **Besleme & Akıllı Alarm:** Gündüz/gece aralığı, canlı kronometre, erteleme (+15/+30 dk), iş saatleri erteleme, özel zil sesi seçimi ve tam ekran kilit üstü `AlarmActivity`.
- **Gelişim & Grafik:** Bebek profili, WHO / T.C. Sağlık Bakanlığı 3–97. persentil değerlendirmesi (kilo, boy, baş çevresi), 3 sekmeli özel `GrowthChartView` (0–12 ve 0–24 ay dinamik ölçek) ve geçmiş tarihli ölçüm ekleme.
- **Ulusal & Özel Aşı Takvimi:** T.C. Sağlık Bakanlığı 0–24 ay aşı şablonu, özel aşı yönetimi, doktor notları ve otomatik hatırlatıcı sistemi (`ReminderScheduler`).
- **Rutin Tarama & Doktor Randevuları:** Rutin yenidoğan/bebek taramaları, özel randevu ekleme, ultrason fotoğrafı / PDF raporu ekleme (`FileProvider`), EXIF uyumlu güvenli görsel yükleme ve otomatik hatırlatıcılar.
- **Karanlık Mod & Birim Testleri:** Açık/koyu tema uyumluluğu ve gelişim/alarm/hatırlatıcı birim testleri.
