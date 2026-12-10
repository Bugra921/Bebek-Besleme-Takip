package com.example.myapplication.ui

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.example.myapplication.R
import com.example.myapplication.data.PreferencesHelper
import com.example.myapplication.logic.FeedingScheduler
import com.google.android.material.button.MaterialButton
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FeedingFragment : Fragment() {

    private lateinit var tvNextAlarmTime: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var tvActiveIntervalInfo: TextView
    private lateinit var tvStopwatch: TextView
    private lateinit var btnStartFeeding: MaterialButton
    private lateinit var btnStopFeeding: MaterialButton
    private lateinit var btnQuickFedNow: MaterialButton
    private lateinit var btnSnooze15: MaterialButton
    private lateinit var btnSnooze30: MaterialButton
    private lateinit var btnCancelAlarm: MaterialButton
    private lateinit var btnEditSettings: ImageButton
    private lateinit var tvSettingsSummary: TextView

    private lateinit var prefs: PreferencesHelper
    private lateinit var scheduler: FeedingScheduler

    private val handler = Handler(Looper.getMainLooper())
    private var countdownRunnable: Runnable? = null

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private var selectedSoundTextView: TextView? = null
    private var tempCustomSoundPath: String? = null

    private val pickAudioLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { selectedUri ->
                val savedPath = copySoundToInternalStorage(selectedUri)
                if (savedPath != null) {
                    tempCustomSoundPath = savedPath
                    selectedSoundTextView?.text = "Mevcut Ses: Özel Ses Kopyalandı ve Hazır"
                    Toast.makeText(requireContext(), "Özel alarm sesi kaydedildi!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Ses dosyası kopyalanamadı.", Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_feeding, container, false)
        initViews(view)
        initDataAndListeners()
        startTimerLoop()
        return view
    }

    private fun initViews(v: View) {
        tvNextAlarmTime = v.findViewById(R.id.tvNextAlarmTime)
        tvCountdown = v.findViewById(R.id.tvCountdown)
        tvActiveIntervalInfo = v.findViewById(R.id.tvActiveIntervalInfo)
        tvStopwatch = v.findViewById(R.id.tvStopwatch)
        btnStartFeeding = v.findViewById(R.id.btnStartFeeding)
        btnStopFeeding = v.findViewById(R.id.btnStopFeeding)
        btnQuickFedNow = v.findViewById(R.id.btnQuickFedNow)
        btnSnooze15 = v.findViewById(R.id.btnSnooze15)
        btnSnooze30 = v.findViewById(R.id.btnSnooze30)
        btnCancelAlarm = v.findViewById(R.id.btnCancelAlarm)
        btnEditSettings = v.findViewById(R.id.btnEditSettings)
        tvSettingsSummary = v.findViewById(R.id.tvSettingsSummary)
    }

    private fun initDataAndListeners() {
        val ctx = requireContext()
        prefs = PreferencesHelper(ctx)
        scheduler = FeedingScheduler(ctx)

        btnStartFeeding.setOnClickListener {
            val now = System.currentTimeMillis()
            prefs.setActiveFeedStartTime(now)
            updateStopwatchUI()
            Toast.makeText(ctx, "Besleme başladı...", Toast.LENGTH_SHORT).show()
        }

        btnStopFeeding.setOnClickListener {
            val startTime = prefs.getActiveFeedStartTime()
            if (startTime > 0) {
                val now = System.currentTimeMillis()
                val durationMinutes = Math.max(1, ((now - startTime) / 60000).toInt())

                prefs.setActiveFeedStartTime(0L)

                val nextAlarm = scheduler.calculateNextFeedingTime(now)
                scheduler.scheduleNextAlarm(nextAlarm)

                Toast.makeText(
                    ctx,
                    "Besleme tamamlandı ($durationMinutes dk). Sonraki alarm kuruldu!",
                    Toast.LENGTH_LONG
                ).show()

                updateUI()
            }
        }

        btnQuickFedNow.setOnClickListener {
            val now = System.currentTimeMillis()
            val nextAlarm = scheduler.calculateNextFeedingTime(now)
            scheduler.scheduleNextAlarm(nextAlarm)

            Toast.makeText(ctx, "Sonraki besleme alarmı ayarlandı!", Toast.LENGTH_SHORT).show()
            updateUI()
        }

        btnSnooze15.setOnClickListener {
            scheduler.snoozeAlarm(15)
            Toast.makeText(ctx, "Alarm 15 dakika ertelendi.", Toast.LENGTH_SHORT).show()
            updateUI()
        }

        btnSnooze30.setOnClickListener {
            scheduler.snoozeAlarm(30)
            Toast.makeText(ctx, "Alarm 30 dakika ertelendi.", Toast.LENGTH_SHORT).show()
            updateUI()
        }

        btnCancelAlarm.setOnClickListener {
            scheduler.cancelAlarm()
            Toast.makeText(ctx, "Aktif alarm iptal edildi ve susturuldu.", Toast.LENGTH_SHORT).show()
            updateUI()
        }

        btnEditSettings.setOnClickListener {
            showEditSettingsDialog()
        }

        updateUI()
    }

    private fun startTimerLoop() {
        countdownRunnable = object : Runnable {
            override fun run() {
                updateCountdownUI()
                updateStopwatchUI()
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(countdownRunnable!!)
    }

    private fun updateUI() {
        updateSettingsSummary()
        updateNextAlarmUI()
        updateCountdownUI()
        updateStopwatchUI()
    }

    private fun formatIntervalMinutes(minutes: Int): String {
        val hours = minutes / 60
        val remMins = minutes % 60
        return when {
            hours > 0 && remMins > 0 -> "$hours sa $remMins dk"
            hours > 0 -> "$hours saat"
            else -> "$remMins dk"
        }
    }

    private fun updateNextAlarmUI() {
        val nextAlarm = prefs.getNextFeedingTime()
        val now = System.currentTimeMillis()

        if (nextAlarm <= now) {
            tvNextAlarmTime.text = "--:--"
            tvCountdown.text = if (nextAlarm == 0L) "Aktif Alarm Yok" else "Besleme Vakti Geldi! 🍼"
            tvActiveIntervalInfo.text = "Gündüz / Gece Modu Hazır"
            return
        }

        tvNextAlarmTime.text = timeFormat.format(Date(nextAlarm))

        val settings = prefs.getSettings()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val isNight = scheduler.isNightTime(
            cal,
            settings.nightStartHour, settings.nightStartMinute,
            settings.nightEndHour, settings.nightEndMinute
        )

        tvActiveIntervalInfo.text = if (isNight) {
            "🌙 Gece Aralığı (${formatIntervalMinutes(settings.nightIntervalMinutes)}) Uygulanıyor"
        } else {
            "☀️ Gündüz Aralığı (${formatIntervalMinutes(settings.dayIntervalMinutes)}) Uygulanıyor"
        }
    }

    private fun updateCountdownUI() {
        val nextAlarm = prefs.getNextFeedingTime()
        if (nextAlarm == 0L) {
            tvCountdown.text = "Aktif Alarm Yok"
            return
        }

        val diff = nextAlarm - System.currentTimeMillis()

        if (diff > 0) {
            val totalSec = diff / 1000
            val hours = totalSec / 3600
            val minutes = (totalSec % 3600) / 60
            val seconds = totalSec % 60
            tvCountdown.text = String.format(Locale.getDefault(), "Kalan Süre: %02d sa %02d dk %02d sn", hours, minutes, seconds)
        } else {
            tvCountdown.text = "Besleme Vakti Geldi! 🍼"
        }
    }

    private fun updateStopwatchUI() {
        val activeStart = prefs.getActiveFeedStartTime()
        if (activeStart > 0) {
            val elapsedSec = ((System.currentTimeMillis() - activeStart) / 1000).coerceAtLeast(0)
            val mins = elapsedSec / 60
            val secs = elapsedSec % 60
            tvStopwatch.text = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
            btnStartFeeding.isEnabled = false
            btnStopFeeding.isEnabled = true
        } else {
            tvStopwatch.text = "00:00"
            btnStartFeeding.isEnabled = true
            btnStopFeeding.isEnabled = false
        }
    }

    private fun updateSettingsSummary() {
        val settings = prefs.getSettings()
        var summary = "• Gündüz: ${formatIntervalMinutes(settings.dayIntervalMinutes)} (${settings.dayIntervalMinutes} dk) | " +
                "Gece: ${formatIntervalMinutes(settings.nightIntervalMinutes)} (${settings.nightIntervalMinutes} dk)\n" +
                "• Gece Dilimi: ${String.format(Locale.getDefault(), "%02d:00 - %02d:00", settings.nightStartHour, settings.nightEndHour)}"

        if (settings.workMuteEnabled) {
            summary += "\n• 💼 İş Saatleri Erteleme: ${String.format(Locale.getDefault(), "%02d:00 - %02d:00", settings.workMuteStartHour, settings.workMuteEndHour)}"
        }
        if (!settings.customSoundPath.isNullOrEmpty()) {
            summary += "\n• 🎵 Özel Alarm Zili Aktif"
        }

        tvSettingsSummary.text = summary
    }

    private fun showEditSettingsDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_edit_settings, null)
        val etDay = view.findViewById<EditText>(R.id.etDayInterval)
        val etNight = view.findViewById<EditText>(R.id.etNightInterval)
        val etStart = view.findViewById<EditText>(R.id.etNightStartHour)
        val etEnd = view.findViewById<EditText>(R.id.etNightEndHour)
        val cbWorkMute = view.findViewById<CheckBox>(R.id.cbWorkMuteEnabled)
        val etWorkStart = view.findViewById<EditText>(R.id.etWorkStartHour)
        val etWorkEnd = view.findViewById<EditText>(R.id.etWorkEndHour)
        val btnSelectSound = view.findViewById<MaterialButton>(R.id.btnSelectSoundFile)
        val btnResetSound = view.findViewById<MaterialButton>(R.id.btnResetSoundFile)
        val btnBatterySettings = view.findViewById<MaterialButton>(R.id.btnOpenBatterySettings)
        selectedSoundTextView = view.findViewById(R.id.tvCustomSoundPath)

        val current = prefs.getSettings()
        tempCustomSoundPath = current.customSoundPath

        etDay.setText(current.dayIntervalMinutes.toString())
        etNight.setText(current.nightIntervalMinutes.toString())
        etStart.setText(current.nightStartHour.toString())
        etEnd.setText(current.nightEndHour.toString())
        cbWorkMute.isChecked = current.workMuteEnabled
        etWorkStart.setText(current.workMuteStartHour.toString())
        etWorkEnd.setText(current.workMuteEndHour.toString())

        selectedSoundTextView?.text = if (!tempCustomSoundPath.isNullOrEmpty()) {
            "Mevcut Ses: Özel Müzik/Ses Kopyalandı"
        } else {
            "Mevcut Ses: Varsayılan Çalar Saat Zili"
        }

        btnSelectSound.setOnClickListener {
            pickAudioLauncher.launch("audio/*")
        }

        btnResetSound.setOnClickListener {
            tempCustomSoundPath = null
            selectedSoundTextView?.text = "Mevcut Ses: Varsayılan Çalar Saat Zili"
            Toast.makeText(requireContext(), "Varsayılan zil sesine dönüldü.", Toast.LENGTH_SHORT).show()
        }

        btnBatterySettings.setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:" + requireContext().packageName)
                }
                startActivity(intent)
            } catch (e: Exception) {
                try {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:" + requireContext().packageName)
                    }
                    startActivity(intent)
                } catch (ex: Exception) {
                    Toast.makeText(requireContext(), "Ayarlar açılamadı.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        AlertDialog.Builder(requireContext())
            .setView(view)
            .setPositiveButton("Kaydet") { _, _ ->
                val dayMins = etDay.text.toString().toIntOrNull()
                val nightMins = etNight.text.toString().toIntOrNull()
                val startH = etStart.text.toString().toIntOrNull()
                val endH = etEnd.text.toString().toIntOrNull()
                val workMute = cbWorkMute.isChecked
                val workStartH = etWorkStart.text.toString().toIntOrNull()
                val workEndH = etWorkEnd.text.toString().toIntOrNull()

                if (dayMins == null || dayMins < 5 || nightMins == null || nightMins < 5) {
                    Toast.makeText(requireContext(), "Besleme aralığı en az 5 dakika olmalıdır.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                if (startH == null || startH !in 0..23 || endH == null || endH !in 0..23) {
                    Toast.makeText(requireContext(), "Gece saatleri 0 ile 23 arasında olmalıdır.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                if (workMute && (workStartH == null || workStartH !in 0..23 || workEndH == null || workEndH !in 0..23)) {
                    Toast.makeText(requireContext(), "İş saatleri 0 ile 23 arasında olmalıdır.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }

                val updated = current.copy(
                    dayIntervalMinutes = dayMins,
                    nightIntervalMinutes = nightMins,
                    nightStartHour = startH,
                    nightEndHour = endH,
                    customSoundPath = tempCustomSoundPath,
                    workMuteEnabled = workMute,
                    workMuteStartHour = workStartH ?: current.workMuteStartHour,
                    workMuteEndHour = workEndH ?: current.workMuteEndHour
                )
                prefs.saveSettings(updated)

                // Yalnızca hâlihazırda kurulu bir besleme alarmı varsa yeni aralığa göre güncelle
                val now = System.currentTimeMillis()
                if (prefs.getNextFeedingTime() > now) {
                    val nextAlarm = scheduler.calculateNextFeedingTime(now)
                    scheduler.scheduleNextAlarm(nextAlarm)
                }

                Toast.makeText(requireContext(), "Ayarlar güncellendi!", Toast.LENGTH_SHORT).show()
                updateUI()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun copySoundToInternalStorage(uri: Uri): String? {
        return try {
            val inputStream = requireContext().contentResolver.openInputStream(uri) ?: return null
            val soundFile = File(requireContext().filesDir, "custom_alarm_sound.mp3")
            inputStream.use { input ->
                FileOutputStream(soundFile).use { output ->
                    input.copyTo(output)
                }
            }
            soundFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) {
            updateUI()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countdownRunnable?.let { handler.removeCallbacks(it) }
    }
}
