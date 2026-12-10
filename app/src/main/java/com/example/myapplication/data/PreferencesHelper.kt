package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import com.example.myapplication.model.AppSettings
import com.example.myapplication.model.BabyProfile
import java.util.Calendar

class PreferencesHelper(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("baby_app_prefs", Context.MODE_PRIVATE)

    fun getSettings(): AppSettings {
        return AppSettings(
            dayIntervalMinutes = prefs.getInt("day_interval", 120),
            nightIntervalMinutes = prefs.getInt("night_interval", 180),
            nightStartHour = prefs.getInt("night_start_hour", 22),
            nightStartMinute = prefs.getInt("night_start_minute", 0),
            nightEndHour = prefs.getInt("night_end_hour", 6),
            nightEndMinute = prefs.getInt("night_end_minute", 0),
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            vibrationEnabled = prefs.getBoolean("vibration_enabled", true),
            growthReminderDays = prefs.getInt("growth_reminder_days", 7),
            customSoundPath = prefs.getString("custom_sound_path", null),
            workMuteEnabled = prefs.getBoolean("work_mute_enabled", false),
            workMuteStartHour = prefs.getInt("work_mute_start_hour", 9),
            workMuteEndHour = prefs.getInt("work_mute_end_hour", 17),
            vaccineReminderDaysBefore = prefs.getInt("vac_reminder_days", 1)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().apply {
            putInt("day_interval", settings.dayIntervalMinutes)
            putInt("night_interval", settings.nightIntervalMinutes)
            putInt("night_start_hour", settings.nightStartHour)
            putInt("night_start_minute", settings.nightStartMinute)
            putInt("night_end_hour", settings.nightEndHour)
            putInt("night_end_minute", settings.nightEndMinute)
            putBoolean("sound_enabled", settings.soundEnabled)
            putBoolean("vibration_enabled", settings.vibrationEnabled)
            putInt("growth_reminder_days", settings.growthReminderDays)
            putString("custom_sound_path", settings.customSoundPath)
            putBoolean("work_mute_enabled", settings.workMuteEnabled)
            putInt("work_mute_start_hour", settings.workMuteStartHour)
            putInt("work_mute_end_hour", settings.workMuteEndHour)
            putInt("vac_reminder_days", settings.vaccineReminderDaysBefore)
            apply()
        }
    }

    fun getBabyProfile(): BabyProfile {
        val defaultBirth = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1) // Varsayılan 1 aylık bebek
        }.timeInMillis

        return BabyProfile(
            name = prefs.getString("baby_name", "Bebeğim") ?: "Bebeğim",
            birthDateMillis = prefs.getLong("baby_birth_date", defaultBirth),
            gender = prefs.getString("baby_gender", "BOY") ?: "BOY",
            birthWeightKg = prefs.getFloat("baby_birth_weight", 3.3f).toDouble(),
            birthHeightCm = prefs.getFloat("baby_birth_height", 50.0f).toDouble(),
            birthHeadCircumferenceCm = prefs.getFloat("baby_birth_head", 35.0f).toDouble(),
            photoUri = prefs.getString("baby_photo_uri", null)
        )
    }

    fun saveBabyProfile(profile: BabyProfile) {
        prefs.edit().apply {
            putString("baby_name", profile.name)
            putLong("baby_birth_date", profile.birthDateMillis)
            putString("baby_gender", profile.gender)
            putFloat("baby_birth_weight", profile.birthWeightKg.toFloat())
            putFloat("baby_birth_height", profile.birthHeightCm.toFloat())
            putFloat("baby_birth_head", profile.birthHeadCircumferenceCm.toFloat())
            putString("baby_photo_uri", profile.photoUri)
            apply()
        }
    }

    fun getNextFeedingTime(): Long {
        return prefs.getLong("next_feeding_time", 0L)
    }

    fun setNextFeedingTime(timeMillis: Long) {
        prefs.edit().putLong("next_feeding_time", timeMillis).apply()
    }

    fun getActiveFeedStartTime(): Long {
        return prefs.getLong("active_feed_start_time", 0L)
    }

    fun setActiveFeedStartTime(timeMillis: Long) {
        prefs.edit().putLong("active_feed_start_time", timeMillis).apply()
    }

    fun isProfileConfigured(): Boolean {
        return prefs.contains("baby_name")
    }

    fun getScheduledReminderKeys(): Set<String> {
        return prefs.getStringSet("scheduled_reminder_keys", emptySet())?.toSet() ?: emptySet()
    }

    fun setScheduledReminderKeys(keys: Set<String>) {
        prefs.edit().putStringSet("scheduled_reminder_keys", keys).apply()
    }
}
