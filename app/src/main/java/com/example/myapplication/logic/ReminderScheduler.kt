package com.example.myapplication.logic

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.myapplication.data.PreferencesHelper
import com.example.myapplication.receiver.AlarmReceiver
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ReminderScheduler(private val context: Context) {

    private val prefs = PreferencesHelper(context)
    private val vaccineScheduler = VaccineScheduler(context)
    private val appointmentScheduler = AppointmentScheduler(context)
    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr"))

    /**
     * Tüm bekleyen (tamamlanmamış) aşı ve randevular için hatırlatıcı alarmlarını günceller.
     * Önceki/silinmiş/tamamlanmış tüm hatırlatıcıları iptal eder.
     */
    @SuppressLint("ScheduleExactAlarm")
    fun rescheduleAllReminders() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // 1. Önceki kurulu tüm hatırlatıcıları iptal et
        cancelAllScheduledReminders(alarmManager)

        val profile = prefs.getBabyProfile()
        val settings = prefs.getSettings()
        val daysBefore = settings.vaccineReminderDaysBefore.coerceAtLeast(0)
        val now = System.currentTimeMillis()
        val newKeys = mutableSetOf<String>()

        // 2. Bekleyen aşılar için hatırlatıcı kur
        val pendingVaccines = vaccineScheduler.getVaccineList(profile.birthDateMillis)
            .filter { !it.isCompleted }

        for (vaccine in pendingVaccines) {
            val triggerMillis = calculateReminderTriggerMillis(
                targetDateMillis = vaccine.calculatedDateMillis,
                daysBefore = daysBefore,
                nowMillis = now
            ) ?: continue

            val reqCode = requestCodeFor(REMINDER_VAC_BASE, vaccine.code)
            val dateStr = dateFormat.format(Date(vaccine.calculatedDateMillis))
            val remainingDays = daysBetweenDates(triggerMillis, vaccine.calculatedDateMillis)
            val message = when {
                remainingDays <= 0 -> "${vaccine.name} aşısı bugün ($dateStr)."
                remainingDays == 1 -> "${vaccine.name} aşısına 1 gün kaldı ($dateStr)."
                else -> "${vaccine.name} aşısına $remainingDays gün kaldı ($dateStr)."
            }

            scheduleReminderAlarm(
                alarmManager = alarmManager,
                action = AlarmReceiver.ACTION_VACCINE_REMINDER,
                requestCode = reqCode,
                triggerMillis = triggerMillis,
                title = "💉 Aşı Hatırlatıcısı",
                message = message,
                targetTab = TAB_VACCINE
            )
            newKeys.add("$PREFIX_VAC:$reqCode")
        }

        // 3. Bekleyen randevular için hatırlatıcı kur
        val pendingAppointments = appointmentScheduler.getAppointmentList(profile.birthDateMillis)
            .filter { !it.isCompleted }

        for (app in pendingAppointments) {
            val triggerMillis = calculateReminderTriggerMillis(
                targetDateMillis = app.calculatedDateMillis,
                daysBefore = daysBefore,
                nowMillis = now
            ) ?: continue

            val reqCode = requestCodeFor(REMINDER_APP_BASE, app.code)
            val dateStr = dateFormat.format(Date(app.calculatedDateMillis))
            val remainingDays = daysBetweenDates(triggerMillis, app.calculatedDateMillis)
            val message = when {
                remainingDays <= 0 -> "${app.name} randevusu bugün ($dateStr)."
                remainingDays == 1 -> "${app.name} randevusuna 1 gün kaldı ($dateStr)."
                else -> "${app.name} randevusuna $remainingDays gün kaldı ($dateStr)."
            }

            scheduleReminderAlarm(
                alarmManager = alarmManager,
                action = AlarmReceiver.ACTION_APPOINTMENT_REMINDER,
                requestCode = reqCode,
                triggerMillis = triggerMillis,
                title = "🏥 Randevu Hatırlatıcısı",
                message = message,
                targetTab = TAB_APPOINTMENT
            )
            newKeys.add("$PREFIX_APP:$reqCode")
        }

        prefs.setScheduledReminderKeys(newKeys)
    }

    private fun cancelAllScheduledReminders(alarmManager: AlarmManager) {
        val oldKeys = prefs.getScheduledReminderKeys()
        for (key in oldKeys) {
            val parts = key.split(":")
            if (parts.size != 2) continue
            val prefix = parts[0]
            val reqCode = parts[1].toIntOrNull() ?: continue
            val action = when (prefix) {
                PREFIX_VAC -> AlarmReceiver.ACTION_VACCINE_REMINDER
                PREFIX_APP -> AlarmReceiver.ACTION_APPOINTMENT_REMINDER
                else -> continue
            }

            val intent = Intent(context, AlarmReceiver::class.java).apply {
                this.action = action
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleReminderAlarm(
        alarmManager: AlarmManager,
        action: String,
        requestCode: Int,
        triggerMillis: Long,
        title: String,
        message: String,
        targetTab: Int
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmReceiver.EXTRA_REMINDER_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_REMINDER_MESSAGE, message)
            putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(AlarmReceiver.EXTRA_TARGET_TAB, targetTab)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    companion object {
        private const val REMINDER_VAC_BASE = 10000
        private const val REMINDER_APP_BASE = 50000
        private const val PREFIX_VAC = "VAC"
        private const val PREFIX_APP = "APP"
        const val REMINDER_HOUR = 9
        const val TAB_VACCINE = 2
        const val TAB_APPOINTMENT = 3

        fun requestCodeFor(base: Int, code: String): Int {
            return base + (code.hashCode() and 0x7FFF)
        }

        /**
         * Hedef tarihten [daysBefore] gün önceki sabah 09:00 zamanını döndürür.
         * Eğer [daysBefore] gün önceki zaman geçmişse ama hedef günün sabah 09:00'u hâlâ gelecekteyse,
         * hatırlatmayı kaçırmamak için hedef günün 09:00'una kurar.
         * Hedef gün de geçmişse null döndürür.
         */
        fun calculateReminderTriggerMillis(
            targetDateMillis: Long,
            daysBefore: Int,
            nowMillis: Long
        ): Long? {
            val safeDays = daysBefore.coerceAtLeast(0)
            val targetMorning = Calendar.getInstance().apply {
                timeInMillis = targetDateMillis
                set(Calendar.HOUR_OF_DAY, REMINDER_HOUR)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val reminderCal = (targetMorning.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -safeDays)
            }

            return when {
                reminderCal.timeInMillis > nowMillis -> reminderCal.timeInMillis
                targetMorning.timeInMillis > nowMillis -> targetMorning.timeInMillis
                else -> null
            }
        }

        fun daysBetweenDates(startMillis: Long, endMillis: Long): Int {
            val startCal = Calendar.getInstance().apply {
                timeInMillis = startMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply {
                timeInMillis = endMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val diffMillis = endCal.timeInMillis - startCal.timeInMillis
            return Math.round(diffMillis.toDouble() / (24L * 60 * 60 * 1000)).toInt().coerceAtLeast(0)
        }
    }
}
