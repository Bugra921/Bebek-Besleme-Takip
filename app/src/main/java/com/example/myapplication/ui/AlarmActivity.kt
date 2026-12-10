package com.example.myapplication.ui

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.myapplication.R
import com.example.myapplication.data.PreferencesHelper
import com.example.myapplication.logic.FeedingScheduler
import com.example.myapplication.receiver.AlarmReceiver
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    private lateinit var tvAlarmClock: TextView
    private lateinit var btnAlarmMarkFed: MaterialButton
    private lateinit var btnAlarmSnooze15: MaterialButton
    private lateinit var btnAlarmSilence: MaterialButton

    private lateinit var scheduler: FeedingScheduler
    private lateinit var prefs: PreferencesHelper

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmReceiver.ACTION_DISMISS_ALARM_ACTIVITY) {
                stopAlarmSoundAndVibration()
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wakeScreenAndShowOverLock()
        setContentView(R.layout.activity_alarm)

        scheduler = FeedingScheduler(this)
        prefs = PreferencesHelper(this)

        ContextCompat.registerReceiver(
            this,
            dismissReceiver,
            IntentFilter(AlarmReceiver.ACTION_DISMISS_ALARM_ACTIVITY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        initViews()
        startAlarmSoundAndVibration()
    }

    private fun wakeScreenAndShowOverLock() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun initViews() {
        tvAlarmClock = findViewById(R.id.tvAlarmClock)
        btnAlarmMarkFed = findViewById(R.id.btnAlarmMarkFed)
        btnAlarmSnooze15 = findViewById(R.id.btnAlarmSnooze15)
        btnAlarmSilence = findViewById(R.id.btnAlarmSilence)

        tvAlarmClock.text = timeFormat.format(Date())

        btnAlarmMarkFed.setOnClickListener {
            stopAlarmSoundAndVibration()
            dismissAlarmNotification()
            val now = System.currentTimeMillis()
            val nextTime = scheduler.calculateNextFeedingTime(now)
            scheduler.scheduleNextAlarm(nextTime)

            Toast.makeText(this, "Sonraki besleme alarmı kuruldu! 🍼", Toast.LENGTH_LONG).show()
            finish()
        }

        btnAlarmSnooze15.setOnClickListener {
            stopAlarmSoundAndVibration()
            dismissAlarmNotification()
            scheduler.snoozeAlarm(15)
            Toast.makeText(this, "Alarm 15 dakika ertelendi.", Toast.LENGTH_SHORT).show()
            finish()
        }

        btnAlarmSilence.setOnClickListener {
            stopAlarmSoundAndVibration()
            dismissAlarmNotification()
            scheduler.cancelAlarm()
            Toast.makeText(this, "Alarm susturuldu ve iptal edildi.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun dismissAlarmNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(AlarmReceiver.NOTIFICATION_ID)
    }

    private fun startAlarmSoundAndVibration() {
        val settings = prefs.getSettings()
        val customPath = settings.customSoundPath

        if (settings.soundEnabled) {
            if (!customPath.isNullOrEmpty()) {
                try {
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .build()
                        )
                        setDataSource(applicationContext, Uri.parse(customPath))
                        isLooping = true
                        prepare()
                        start()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    playDefaultRingtone()
                }
            } else {
                playDefaultRingtone()
            }
        }

        if (settings.vibrationEnabled) {
            try {
                @Suppress("DEPRECATION")
                vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
                val pattern = longArrayOf(0, 800, 400, 800, 400)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun playDefaultRingtone() {
        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(applicationContext, alarmUri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone?.isLooping = true
            }
            ringtone?.play()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAlarmSoundAndVibration() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null

            ringtone?.stop()
            vibrator?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(dismissReceiver)
        } catch (_: Exception) {
        }
        stopAlarmSoundAndVibration()
    }
}
