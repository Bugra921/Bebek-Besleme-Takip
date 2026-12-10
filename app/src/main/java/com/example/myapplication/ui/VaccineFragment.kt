package com.example.myapplication.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.adapter.VaccineAdapter
import com.example.myapplication.data.PreferencesHelper
import com.example.myapplication.logic.ReminderScheduler
import com.example.myapplication.logic.VaccineScheduler
import com.example.myapplication.model.VaccineItem
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class VaccineFragment : Fragment() {

    private lateinit var rvVaccines: RecyclerView
    private lateinit var tvVaccineHeaderSub: TextView
    private lateinit var btnAddCustomVaccine: MaterialButton
    private lateinit var btnVaccineReminderSettings: MaterialButton
    private lateinit var scheduler: VaccineScheduler
    private lateinit var reminderScheduler: ReminderScheduler
    private lateinit var prefs: PreferencesHelper
    private lateinit var adapter: VaccineAdapter

    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr"))

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_vaccine, container, false)
        rvVaccines = view.findViewById(R.id.rvVaccines)
        tvVaccineHeaderSub = view.findViewById(R.id.tvVaccineHeaderSub)
        btnAddCustomVaccine = view.findViewById(R.id.btnAddCustomVaccine)
        btnVaccineReminderSettings = view.findViewById(R.id.btnVaccineReminderSettings)

        initData()
        return view
    }

    private fun initData() {
        val ctx = requireContext()
        scheduler = VaccineScheduler(ctx)
        reminderScheduler = ReminderScheduler(ctx)
        prefs = PreferencesHelper(ctx)

        rvVaccines.layoutManager = LinearLayoutManager(ctx)

        btnAddCustomVaccine.setOnClickListener {
            showAddCustomVaccineDialog()
        }

        btnVaccineReminderSettings.setOnClickListener {
            showReminderSettingsDialog()
        }

        loadVaccines()
    }

    private fun loadVaccines() {
        val profile = prefs.getBabyProfile()
        val vaccineList = scheduler.getVaccineList(profile.birthDateMillis)
        val settings = prefs.getSettings()

        val reminderText = if (settings.vaccineReminderDaysBefore == 0) {
            "aşı günü 09:00"
        } else {
            "${settings.vaccineReminderDaysBefore} gün önce (09:00)"
        }
        tvVaccineHeaderSub.text = "Aşı tarihleri otomatik hesaplanır. Hatırlatıcı: $reminderText."

        adapter = VaccineAdapter(vaccineList, { item, isChecked ->
            val date = if (isChecked) System.currentTimeMillis() else null
            scheduler.setVaccineStatus(item, isChecked, date)
            reminderScheduler.rescheduleAllReminders()
            val msg = if (isChecked) "${item.name} aşısı yapıldı olarak işaretlendi." else "${item.name} güncellendi."
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
            loadVaccines()
        }, { itemToDelete ->
            if (itemToDelete.isCustom) {
                AlertDialog.Builder(requireContext())
                    .setTitle("Özel Aşıyı Sil")
                    .setMessage("'${itemToDelete.name}' özel aşı kaydını silmek istediğinize emin misiniz?")
                    .setPositiveButton("Sil") { _, _ ->
                        scheduler.deleteCustomVaccine(itemToDelete.id)
                        reminderScheduler.rescheduleAllReminders()
                        Toast.makeText(requireContext(), "${itemToDelete.name} silindi.", Toast.LENGTH_SHORT).show()
                        loadVaccines()
                    }
                    .setNegativeButton("İptal", null)
                    .show()
            } else {
                AlertDialog.Builder(requireContext())
                    .setTitle("⚠️ Yasal Sağlık Uyarısı")
                    .setMessage("T.C. Sağlık Bakanlığı Ulusal Aşı Takvimi aşıları yasal çocuk sağlığı protokolleri gereği silinemez veya resmi periyotları değiştirilemez. Aşı tarihleriniz bebeğinizin doğum tarihine göre resmi protokole uygun hesaplanmıştır.")
                    .setPositiveButton("Anlaşıldı", null)
                    .show()
            }
        }, { itemToEdit ->
            showEditVaccineNoteDialog(itemToEdit)
        })
        rvVaccines.adapter = adapter
    }

    private fun showEditVaccineNoteDialog(item: VaccineItem) {
        val etNote = EditText(requireContext()).apply {
            setText(item.description)
            hint = "Doktora sorulacak sorular / notlar..."
            setPadding(40, 40, 40, 40)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("✏️ Aşı Notunu Düzenle")
            .setMessage("'${item.name}' için doktora sorulacak soruları veya ek notları yazın:")
            .setView(etNote)
            .setPositiveButton("Kaydet") { _, _ ->
                val newNote = etNote.text.toString()
                scheduler.updateVaccineNote(item, newNote)
                Toast.makeText(requireContext(), "Not kaydedildi! 📝", Toast.LENGTH_SHORT).show()
                loadVaccines()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showReminderSettingsDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_vaccine_reminder_settings, null)
        val etDays = view.findViewById<EditText>(R.id.etVaccineReminderDays)

        val currentSettings = prefs.getSettings()
        etDays.setText(currentSettings.vaccineReminderDaysBefore.toString())

        AlertDialog.Builder(requireContext())
            .setView(view)
            .setPositiveButton("Kaydet") { _, _ ->
                val days = etDays.text.toString().toIntOrNull()
                if (days == null || days !in 0..30) {
                    Toast.makeText(requireContext(), "Lütfen 0 ile 30 arasında bir gün sayısı girin.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val updatedSettings = currentSettings.copy(vaccineReminderDaysBefore = days)
                prefs.saveSettings(updatedSettings)
                reminderScheduler.rescheduleAllReminders()

                val msg = if (days == 0) {
                    "Aşı ve randevu günlerinde sabah 09:00'da hatırlatıcı kuruldu! 🔔"
                } else {
                    "Bütün aşı ve randevular için $days gün önceden (09:00) hatırlatıcı kuruldu! 🔔"
                }
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()

                loadVaccines()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showAddCustomVaccineDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_custom_vaccine, null)
        val etName = view.findViewById<EditText>(R.id.etCustomVaccineName)
        val btnSelectDate = view.findViewById<MaterialButton>(R.id.btnSelectCustomVaccineDate)
        val etDesc = view.findViewById<EditText>(R.id.etCustomVaccineDesc)

        var selectedTargetMillis = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 30)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        btnSelectDate.text = "Tarih Seç: ${dateFormat.format(Date(selectedTargetMillis))}"

        btnSelectDate.setOnClickListener {
            val cal = Calendar.getInstance().apply { timeInMillis = selectedTargetMillis }
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val selCal = Calendar.getInstance().apply {
                        set(year, month, dayOfMonth, 9, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    selectedTargetMillis = selCal.timeInMillis
                    btnSelectDate.text = "Tarih Seç: ${dateFormat.format(Date(selectedTargetMillis))}"
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        AlertDialog.Builder(requireContext())
            .setView(view)
            .setPositiveButton("Ekle") { _, _ ->
                val name = etName.text.toString()
                val desc = etDesc.text.toString()

                if (name.isBlank()) {
                    Toast.makeText(requireContext(), "Lütfen aşı adını girin.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val customItem = VaccineItem(
                    code = "CUSTOM_${System.currentTimeMillis()}",
                    name = name,
                    targetMonth = 0,
                    calculatedDateMillis = selectedTargetMillis,
                    isCompleted = false,
                    description = if (desc.isBlank()) "Özel Aşı" else desc,
                    isCustom = true,
                    reminderDaysBefore = prefs.getSettings().vaccineReminderDaysBefore
                )

                scheduler.addCustomVaccine(customItem)
                reminderScheduler.rescheduleAllReminders()
                Toast.makeText(requireContext(), "$name özel aşı olarak eklendi ve hatırlatıcısı kuruldu!", Toast.LENGTH_SHORT).show()
                loadVaccines()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) {
            loadVaccines()
        }
    }
}
