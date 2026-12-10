package com.example.myapplication.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.myapplication.data.PreferencesHelper
import com.example.myapplication.logic.FeedingScheduler
import com.example.myapplication.logic.ReminderScheduler

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = PreferencesHelper(context)
            val nextTime = prefs.getNextFeedingTime()
            if (nextTime > System.currentTimeMillis()) {
                val scheduler = FeedingScheduler(context)
                scheduler.scheduleNextAlarm(nextTime)
            }
            // Aşı ve randevu hatırlatıcılarını cihaz açılışında yeniden kur
            ReminderScheduler(context).rescheduleAllReminders()
        }
    }
}
