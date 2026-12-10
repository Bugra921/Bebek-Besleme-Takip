package com.example.myapplication.receiver

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.logic.FeedingScheduler
import com.example.myapplication.ui.AlarmActivity

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_FEED_ALARM = "com.example.myapplication.ACTION_FEED_ALARM"
        const val ACTION_SNOOZE_15 = "com.example.myapplication.ACTION_SNOOZE_15"
        const val ACTION_MARK_FED = "com.example.myapplication.ACTION_MARK_FED"
        const val ACTION_DISMISS_ALARM_ACTIVITY = "com.example.myapplication.ACTION_DISMISS_ALARM_ACTIVITY"
        const val ACTION_VACCINE_REMINDER = "com.example.myapplication.ACTION_VACCINE_REMINDER"
        const val ACTION_APPOINTMENT_REMINDER = "com.example.myapplication.ACTION_APPOINTMENT_REMINDER"

        const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
        const val EXTRA_REMINDER_MESSAGE = "extra_reminder_message"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_TARGET_TAB = "extra_target_tab"

        const val CHANNEL_ID = "baby_feeding_alarm_channel"
        const val REMINDER_CHANNEL_ID = "baby_reminders_channel"
        const val NOTIFICATION_ID = 2001
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val scheduler = FeedingScheduler(context)

        when (action) {
            ACTION_FEED_ALARM -> {
                val alarmActivityIntent = Intent(context, AlarmActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                try {
                    context.startActivity(alarmActivityIntent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                showFeedingNotification(context, alarmActivityIntent)
            }
            ACTION_SNOOZE_15 -> {
                dismissNotification(context)
                notifyAlarmActivityDismiss(context)
                scheduler.snoozeAlarm(15)
            }
            ACTION_MARK_FED -> {
                dismissNotification(context)
                notifyAlarmActivityDismiss(context)
                val now = System.currentTimeMillis()
                val nextTime = scheduler.calculateNextFeedingTime(now)
                scheduler.scheduleNextAlarm(nextTime)
            }
            ACTION_VACCINE_REMINDER, ACTION_APPOINTMENT_REMINDER -> {
                val title = intent.getStringExtra(EXTRA_REMINDER_TITLE) ?: "Bebek Sağlık Hatırlatıcısı"
                val message = intent.getStringExtra(EXTRA_REMINDER_MESSAGE) ?: return
                val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 3001)
                val targetTab = intent.getIntExtra(EXTRA_TARGET_TAB, 0)
                showReminderNotification(context, notifId, title, message, targetTab)
            }
        }
    }

    private fun notifyAlarmActivityDismiss(context: Context) {
        val dismissIntent = Intent(ACTION_DISMISS_ALARM_ACTIVITY).apply {
            setPackage(context.packageName)
        }
        context.sendBroadcast(dismissIntent)
    }

    @SuppressLint("MissingPermission")
    private fun showFeedingNotification(context: Context, alarmIntent: Intent) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        createNotificationChannel(notificationManager)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            100,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fedIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_MARK_FED
        }
        val fedPendingIntent = PendingIntent.getBroadcast(
            context, 1, fedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE_15
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context, 2, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("🍼 BEBEK BESLEME VAKTİ!")
            .setContentText("Besleme vakti geldi! Dokunarak veya ekrandan beslemeyi başlatın.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            .addAction(0, "✅ Besledim", fedPendingIntent)
            .addAction(0, "⏱️ 15 Dk Ertele", snoozePendingIntent)

        notificationManager.notify(NOTIFICATION_ID, builder.build())
    }

    @SuppressLint("MissingPermission")
    private fun showReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        targetTab: Int
    ) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        createReminderChannel(notificationManager)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TARGET_TAB, targetTab)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .setDefaults(NotificationCompat.DEFAULT_ALL)

        notificationManager.notify(notificationId, builder.build())
    }

    private fun createNotificationChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Bebek Besleme Çalar Saat Alarmları"
            val descriptionText = "Bebek besleme vakti geldiğinde çalan yüksek sesli tam ekran alarmlar."
            val importance = NotificationManager.IMPORTANCE_HIGH

            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), audioAttributes)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createReminderChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Aşı ve Randevu Hatırlatıcıları"
            val descriptionText = "Yaklaşan bebek aşıları ve doktor randevuları için önceden uyarı bildirimleri."
            val importance = NotificationManager.IMPORTANCE_HIGH

            val channel = NotificationChannel(REMINDER_CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun dismissNotification(context: Context) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)
    }
}
