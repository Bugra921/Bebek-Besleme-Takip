package com.example.myapplication.logic

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.myapplication.MainActivity
import com.example.myapplication.data.PreferencesHelper
import com.example.myapplication.model.AppSettings
import com.example.myapplication.receiver.AlarmReceiver
import java.util.Calendar

class FeedingScheduler(private val context: Context) {

    private val prefs = PreferencesHelper(context)

    /**
     * Besleme bittiğinde veya kaydedildiğinde sonraki alarm zamanını hesaplar.
     * @param feedEndTimeMillis Beslenmenin bittiği an (milisaniye cinsinden)
     * @return Sonraki alarm zamanı (milisaniye cinsinden)
     */
    fun calculateNextFeedingTime(feedEndTimeMillis: Long): Long {
        return computeNextFeedingTime(feedEndTimeMillis, prefs.getSettings())
    }

    /**
     * Verilen zamanın Gece Saat Diliminde olup olmadığını kontrol eder.
     */
    fun isNightTime(
        cal: Calendar,
        startHour: Int, startMin: Int,
        endHour: Int, endMin: Int
    ): Boolean {
        return isNightTimeStatic(cal, startHour, startMin, endHour, endMin)
    }

    /**
     * AlarmManager.setAlarmClock() ile cihazda çalar saat seviyesinde kesin alarm kurar.
     * Uygulama arka plandan / görev yöneticisinden kapatılsa bile %100 çalar!
     */
    @SuppressLint("ScheduleExactAlarm")
    fun scheduleNextAlarm(timeMillis: Long) {
        prefs.setNextFeedingTime(timeMillis)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FEED_ALARM
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java)
        val showPendingIntent = PendingIntent.getActivity(
            context,
            0,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
        } else {
            val alarmClockInfo = AlarmManager.AlarmClockInfo(timeMillis, showPendingIntent)
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
        }
    }

    /**
     * Alarmı belirli bir dakika kadar erteler.
     */
    fun snoozeAlarm(extraMinutes: Int): Long {
        val nextTime = System.currentTimeMillis() + (extraMinutes * 60 * 1000L)
        scheduleNextAlarm(nextTime)
        return nextTime
    }

    /**
     * Kurulu olan aktif alarmı tamamen iptal eder / susturur.
     */
    fun cancelAlarm() {
        prefs.setNextFeedingTime(0L)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FEED_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    companion object {
        const val ALARM_REQ_CODE = 1001

        fun computeNextFeedingTime(feedEndTimeMillis: Long, settings: AppSettings): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = feedEndTimeMillis
            }

            val isNight = isNightTimeStatic(
                cal,
                settings.nightStartHour, settings.nightStartMinute,
                settings.nightEndHour, settings.nightEndMinute
            )

            val intervalMinutes = if (isNight) {
                settings.nightIntervalMinutes
            } else {
                settings.dayIntervalMinutes
            }.coerceAtLeast(1)

            cal.add(Calendar.MINUTE, intervalMinutes)

            // İş / Sessiz Saatler kontrolü
            if (settings.workMuteEnabled && settings.workMuteStartHour != settings.workMuteEndHour) {
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val isWorkTime = if (settings.workMuteStartHour < settings.workMuteEndHour) {
                    hour in settings.workMuteStartHour until settings.workMuteEndHour
                } else {
                    hour >= settings.workMuteStartHour || hour < settings.workMuteEndHour
                }

                if (isWorkTime) {
                    cal.set(Calendar.HOUR_OF_DAY, settings.workMuteEndHour)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    if (cal.timeInMillis <= feedEndTimeMillis) {
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
            }

            return cal.timeInMillis
        }

        fun isNightTimeStatic(
            cal: Calendar,
            startHour: Int, startMin: Int,
            endHour: Int, endMin: Int
        ): Boolean {
            val currentMinutesFromMidnight = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val startMinutesFromMidnight = startHour * 60 + startMin
            val endMinutesFromMidnight = endHour * 60 + endMin

            return if (startMinutesFromMidnight <= endMinutesFromMidnight) {
                currentMinutesFromMidnight in startMinutesFromMidnight until endMinutesFromMidnight
            } else {
                currentMinutesFromMidnight >= startMinutesFromMidnight || currentMinutesFromMidnight < endMinutesFromMidnight
            }
        }
    }
}
