package com.example.myapplication.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.adapter.AppointmentAdapter
import com.example.myapplication.data.PreferencesHelper
import com.example.myapplication.logic.AppointmentScheduler
import com.example.myapplication.logic.ImageUtils
import com.example.myapplication.logic.ReminderScheduler
import com.example.myapplication.model.AppointmentItem
import com.google.android.material.button.MaterialButton
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AppointmentFragment : Fragment() {

    private lateinit var rvAppointments: RecyclerView
    private lateinit var tvAppHeaderSub: TextView
    private lateinit var btnAddCustomAppointment: MaterialButton
    private lateinit var btnAppointmentReminderSettings: MaterialButton

    private lateinit var scheduler: AppointmentScheduler
    private lateinit var reminderScheduler: ReminderScheduler
    private lateinit var prefs: PreferencesHelper
    private lateinit var adapter: AppointmentAdapter

    private var activeAppointmentForAttachment: AppointmentItem? = null
    private var tempAttachmentPath: String? = null
    private var tvDialogAttachmentStatus: TextView? = null

    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr"))

    private val pickAttachmentLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { selectedUri ->
                val savedPath = copyAttachmentToInternalStorage(selectedUri)
                if (savedPath != null) {
                    val activeItem = activeAppointmentForAttachment
                    if (activeItem != null) {
                        deleteInternalFileIfOwned(activeItem.attachmentPath)
                        scheduler.setAppointmentStatus(activeItem, activeItem.isCompleted, activeItem.completedDateMillis, savedPath)
                        activeAppointmentForAttachment = null
                        loadAppointments()
                    } else {
                        deleteInternalFileIfOwned(tempAttachmentPath)
                        tempAttachmentPath = savedPath
                        tvDialogAttachmentStatus?.text = "Ekli Dosya: Yüklendi ✅"
                    }
                    Toast.makeText(requireContext(), "Ultrason / PDF raporu kopyalandı!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Dosya kopyalanamadı.", Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_appointment, container, false)
        rvAppointments = view.findViewById(R.id.rvAppointments)
        tvAppHeaderSub = view.findViewById(R.id.tvAppHeaderSub)
        btnAddCustomAppointment = view.findViewById(R.id.btnAddCustomAppointment)
        btnAppointmentReminderSettings = view.findViewById(R.id.btnAppointmentReminderSettings)

        initData()
        return view
    }

    private fun initData() {
        val ctx = requireContext()
        scheduler = AppointmentScheduler(ctx)
        reminderScheduler = ReminderScheduler(ctx)
        prefs = PreferencesHelper(ctx)

        rvAppointments.layoutManager = LinearLayoutManager(ctx)

        btnAddCustomAppointment.setOnClickListener {
            showAddCustomAppointmentDialog()
        }

        btnAppointmentReminderSettings.setOnClickListener {
            showReminderSettingsDialog()
        }

        loadAppointments()
    }

    private fun loadAppointments() {
        val profile = prefs.getBabyProfile()
        val appList = scheduler.getAppointmentList(profile.birthDateMillis)
        val settings = prefs.getSettings()

        val reminderText = if (settings.vaccineReminderDaysBefore == 0) {
            "randevu günü 09:00"
        } else {
            "${settings.vaccineReminderDaysBefore} gün önce (09:00)"
        }
        tvAppHeaderSub.text = "T.C. Sağlık Bakanlığı bebek taramaları. Hatırlatıcı: $reminderText."

        adapter = AppointmentAdapter(
            appList,
            onAppointmentCheckChanged = { item, isChecked ->
                val date = if (isChecked) System.currentTimeMillis() else null
                scheduler.setAppointmentStatus(item, isChecked, date, item.attachmentPath)
                reminderScheduler.rescheduleAllReminders()
                val msg = if (isChecked) "${item.name} randevusu tamamlandı olarak işaretlendi." else "${item.name} güncellendi."
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                loadAppointments()
            },
            onDeleteAppointmentClick = { itemToDelete ->
                if (itemToDelete.isCustom) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Özel Randevuyu Sil")
                        .setMessage("'${itemToDelete.name}' randevu kaydını silmek istediğinize emin misiniz?")
                        .setPositiveButton("Sil") { _, _ ->
                            deleteInternalFileIfOwned(itemToDelete.attachmentPath)
                            scheduler.deleteCustomAppointment(itemToDelete.id)
                            reminderScheduler.rescheduleAllReminders()
                            Toast.makeText(requireContext(), "${itemToDelete.name} silindi.", Toast.LENGTH_SHORT).show()
                            loadAppointments()
                        }
                        .setNegativeButton("İptal", null)
                        .show()
                } else {
                    AlertDialog.Builder(requireContext())
                        .setTitle("⚠️ T.C. Rutin Tarama Bilgisi")
                        .setMessage("T.C. Sağlık Bakanlığı standart bebek tarama randevuları resmi bebek sağlığı takip protokolü gereği silinemez. Randevu tarihleri bebeğinizin doğum tarihine göre hesaplanmıştır.")
                        .setPositiveButton("Anlaşıldı", null)
                        .show()
                }
            },
            onEditAppointmentNoteClick = { itemToEdit ->
                showEditAppointmentNoteDialog(itemToEdit)
            },
            onViewAttachmentClick = { item ->
                viewAttachmentFile(item)
            },
            onAddAttachmentClick = { item ->
                activeAppointmentForAttachment = item
                pickAttachmentLauncher.launch("*/*")
            }
        )
        rvAppointments.adapter = adapter
    }

    private fun deleteInternalFileIfOwned(path: String?) {
        if (path.isNullOrEmpty()) return
        try {
            val file = File(path)
            val filesDirPath = requireContext().filesDir.canonicalPath
            if (file.exists() && file.canonicalPath.startsWith(filesDirPath)) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showEditAppointmentNoteDialog(item: AppointmentItem) {
        val etNote = EditText(requireContext()).apply {
            setText(item.description)
            hint = "Doktora sorulacak sorular / notlar..."
            setPadding(40, 40, 40, 40)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("✏️ Randevu Notunu Düzenle")
            .setMessage("'${item.name}' için doktora sorulacak soruları veya ek notları yazın:")
            .setView(etNote)
            .setPositiveButton("Kaydet") { _, _ ->
                val newNote = etNote.text.toString()
                scheduler.updateAppointmentNote(item, newNote)
                Toast.makeText(requireContext(), "Not kaydedildi! 📝", Toast.LENGTH_SHORT).show()
                loadAppointments()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun viewAttachmentFile(item: AppointmentItem) {
        val filePath = item.attachmentPath ?: return
        val file = File(filePath)

        if (!file.exists()) {
            Toast.makeText(requireContext(), "Dosya bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }

        val isPdf = file.name.endsWith(".pdf", ignoreCase = true)

        if (isPdf) {
            launchExternalPdfViewer(file)
        } else {
            val bitmap = ImageUtils.decodeSampledBitmap(file.absolutePath, 1600)
            if (bitmap != null) {
                val imageView = ImageView(requireContext()).apply {
                    setImageBitmap(bitmap)
                    adjustViewBounds = true
                }

                AlertDialog.Builder(requireContext())
                    .setTitle("📸 Ekli Ultrason Fotoğrafı")
                    .setView(imageView)
                    .setPositiveButton("Kapat", null)
                    .show()
            } else {
                launchExternalPdfViewer(file)
            }
        }
    }

    private fun launchExternalPdfViewer(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                clipData = ClipData.newRawUri("PDF", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(intent, "PDF Raporunu Aç").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "PDF dosyası açılamadı. Cihazınızda PDF okuyucu bir uygulama yüklü olmalıdır.", Toast.LENGTH_LONG).show()
        }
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
                    "Randevu ve aşı günlerinde sabah 09:00'da hatırlatıcı kuruldu! 🔔"
                } else {
                    "Bütün randevu ve aşılar için $days gün önceden (09:00) hatırlatıcı kuruldu! 🔔"
                }
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()

                loadAppointments()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showAddCustomAppointmentDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_custom_appointment, null)
        val etName = view.findViewById<EditText>(R.id.etCustomAppName)
        val btnSelectDate = view.findViewById<MaterialButton>(R.id.btnSelectCustomAppDate)
        val etDesc = view.findViewById<EditText>(R.id.etCustomAppDesc)
        val btnPickAttachment = view.findViewById<MaterialButton>(R.id.btnPickAttachment)
        tvDialogAttachmentStatus = view.findViewById(R.id.tvAttachmentStatus)

        tempAttachmentPath = null
        activeAppointmentForAttachment = null

        var selectedTargetMillis = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 14)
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

        btnPickAttachment.setOnClickListener {
            pickAttachmentLauncher.launch("*/*")
        }

        AlertDialog.Builder(requireContext())
            .setView(view)
            .setPositiveButton("Ekle") { _, _ ->
                val name = etName.text.toString()
                val desc = etDesc.text.toString()

                if (name.isBlank()) {
                    Toast.makeText(requireContext(), "Lütfen randevu adını girin.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val customItem = AppointmentItem(
                    code = "APP_CUSTOM_${System.currentTimeMillis()}",
                    name = name,
                    targetMonth = 0,
                    calculatedDateMillis = selectedTargetMillis,
                    isCompleted = false,
                    description = if (desc.isBlank()) "Özel Doktor Randevusu" else desc,
                    isCustom = true,
                    attachmentPath = tempAttachmentPath
                )

                scheduler.addCustomAppointment(customItem)
                reminderScheduler.rescheduleAllReminders()
                Toast.makeText(requireContext(), "$name randevu olarak eklendi ve hatırlatıcısı kuruldu!", Toast.LENGTH_SHORT).show()
                loadAppointments()
            }
            .setNegativeButton("İptal") { _, _ ->
                deleteInternalFileIfOwned(tempAttachmentPath)
                tempAttachmentPath = null
            }
            .show()
    }

    private fun copyAttachmentToInternalStorage(uri: Uri): String? {
        return try {
            val resolver = requireContext().contentResolver
            val mimeType = resolver.getType(uri)
            val isPdf = mimeType?.contains("pdf", ignoreCase = true) == true ||
                    uri.toString().contains("pdf", ignoreCase = true)

            val extension = if (isPdf) ".pdf" else {
                val extFromType = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                if (!extFromType.isNullOrEmpty()) ".$extFromType" else ".jpg"
            }

            val inputStream = resolver.openInputStream(uri) ?: return null
            val fileName = "attachment_${System.currentTimeMillis()}$extension"
            val file = File(requireContext().filesDir, fileName)
            inputStream.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }

            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) {
            loadAppointments()
        }
    }
}
