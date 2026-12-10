package com.example.myapplication.model

data class BabyProfile(
    val name: String = "Bebeğim",
    val birthDateMillis: Long = System.currentTimeMillis(),
    val gender: String = "BOY", // "BOY" (Erkek) veya "GIRL" (Kız)
    val birthWeightKg: Double = 3.3,
    val birthHeightCm: Double = 50.0,
    val birthHeadCircumferenceCm: Double = 35.0,
    val photoUri: String? = null
)

data class GrowthRecord(
    val id: Long = 0,
    val dateMillis: Long,
    val weightKg: Double,
    val heightCm: Double,
    val headCircumferenceCm: Double,
    val notes: String = ""
)

data class VaccineItem(
    val id: Long = 0,
    val code: String,
    val name: String,
    val targetMonth: Int,
    val calculatedDateMillis: Long,
    val isCompleted: Boolean = false,
    val completedDateMillis: Long? = null,
    val description: String = "",
    val isCustom: Boolean = false,
    val reminderDaysBefore: Int = 1
)

data class AppSettings(
    val dayIntervalMinutes: Int = 120,     // Gündüz besleme aralığı (2 saat)
    val nightIntervalMinutes: Int = 180,   // Gece besleme aralığı (3 saat)
    val nightStartHour: Int = 22,          // Gece başlangıcı (22:00)
    val nightStartMinute: Int = 0,
    val nightEndHour: Int = 6,             // Gece bitişi (06:00)
    val nightEndMinute: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val growthReminderDays: Int = 7,       // Haftalık gelişim hatırlatıcısı
    val customSoundPath: String? = null,   // Özel seçilmiş alarm/müzik ses dosyası
    val workMuteEnabled: Boolean = false,  // İş saatleri arasında alarm erteleme aktif mi?
    val workMuteStartHour: Int = 9,        // İş başlangıç saati (09:00)
    val workMuteEndHour: Int = 17,         // İş bitiş saati (17:00)
    val vaccineReminderDaysBefore: Int = 1 // Aşı tarihlerinden kaç gün önce hatırlatılsın? (Örn: 2 gün önce)
)
