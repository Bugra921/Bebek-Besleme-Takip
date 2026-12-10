package com.example.myapplication.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.adapter.GrowthAdapter
import com.example.myapplication.data.DatabaseHelper
import com.example.myapplication.data.PreferencesHelper
import com.example.myapplication.logic.GrowthEvaluator
import com.example.myapplication.logic.ImageUtils
import com.example.myapplication.logic.ReminderScheduler
import com.example.myapplication.model.BabyProfile
import com.example.myapplication.model.GrowthRecord
import com.google.android.material.button.MaterialButton
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class GrowthFragment : Fragment() {

    private lateinit var tvBabyName: TextView
    private lateinit var tvBabyDetails: TextView
    private lateinit var btnEditBabyProfile: MaterialButton
    private lateinit var btnAddGrowthRecord: MaterialButton
    private lateinit var rvGrowthRecords: RecyclerView
    private lateinit var ivBabyAvatar: ImageView
    private lateinit var tvAvatarPlaceholder: TextView
    private lateinit var flAvatarContainer: FrameLayout
    private lateinit var btnChangePhoto: TextView
    private lateinit var growthChartView: GrowthChartView
    private lateinit var btnChartWeight: MaterialButton
    private lateinit var btnChartHeight: MaterialButton
    private lateinit var btnChartHead: MaterialButton

    private lateinit var prefs: PreferencesHelper
    private lateinit var db: DatabaseHelper
    private lateinit var adapter: GrowthAdapter
    private val evaluator = GrowthEvaluator()

    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr"))

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { saveAndApplyAvatar(it) }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_growth, container, false)
        initViews(view)
        initDataAndListeners()
        return view
    }

    private fun initViews(v: View) {
        tvBabyName = v.findViewById(R.id.tvBabyName)
        tvBabyDetails = v.findViewById(R.id.tvBabyDetails)
        btnEditBabyProfile = v.findViewById(R.id.btnEditBabyProfile)
        btnAddGrowthRecord = v.findViewById(R.id.btnAddGrowthRecord)
        rvGrowthRecords = v.findViewById(R.id.rvGrowthRecords)
        ivBabyAvatar = v.findViewById(R.id.ivBabyAvatar)
        tvAvatarPlaceholder = v.findViewById(R.id.tvAvatarPlaceholder)
        flAvatarContainer = v.findViewById(R.id.flAvatarContainer)
        btnChangePhoto = v.findViewById(R.id.btnChangePhoto)
        growthChartView = v.findViewById(R.id.growthChartView)
        btnChartWeight = v.findViewById(R.id.btnChartWeight)
        btnChartHeight = v.findViewById(R.id.btnChartHeight)
        btnChartHead = v.findViewById(R.id.btnChartHead)
    }

    private fun initDataAndListeners() {
        val ctx = requireContext()
        prefs = PreferencesHelper(ctx)
        db = DatabaseHelper(ctx)

        rvGrowthRecords.layoutManager = LinearLayoutManager(ctx)
        rvGrowthRecords.isNestedScrollingEnabled = false

        btnEditBabyProfile.setOnClickListener {
            showEditProfileDialog()
        }

        btnAddGrowthRecord.setOnClickListener {
            showAddGrowthDialog()
        }

        val openGallery = View.OnClickListener {
            pickImageLauncher.launch("image/*")
        }

        flAvatarContainer.setOnClickListener(openGallery)
        btnChangePhoto.setOnClickListener(openGallery)

        btnChartWeight.setOnClickListener {
            updateChartButtonStyles(GrowthChartView.ChartMode.WEIGHT)
        }

        btnChartHeight.setOnClickListener {
            updateChartButtonStyles(GrowthChartView.ChartMode.HEIGHT)
        }

        btnChartHead.setOnClickListener {
            updateChartButtonStyles(GrowthChartView.ChartMode.HEAD)
        }

        updateChartButtonStyles(GrowthChartView.ChartMode.WEIGHT)
        loadProfileAndData()
    }

    private fun updateChartButtonStyles(mode: GrowthChartView.ChartMode) {
        growthChartView.currentMode = mode

        val activeColor = ContextCompat.getColor(requireContext(), R.color.primary)

        btnChartWeight.backgroundTintList = ColorStateList.valueOf(if (mode == GrowthChartView.ChartMode.WEIGHT) activeColor else Color.TRANSPARENT)
        btnChartWeight.setTextColor(if (mode == GrowthChartView.ChartMode.WEIGHT) Color.WHITE else activeColor)

        btnChartHeight.backgroundTintList = ColorStateList.valueOf(if (mode == GrowthChartView.ChartMode.HEIGHT) activeColor else Color.TRANSPARENT)
        btnChartHeight.setTextColor(if (mode == GrowthChartView.ChartMode.HEIGHT) Color.WHITE else activeColor)

        btnChartHead.backgroundTintList = ColorStateList.valueOf(if (mode == GrowthChartView.ChartMode.HEAD) activeColor else Color.TRANSPARENT)
        btnChartHead.setTextColor(if (mode == GrowthChartView.ChartMode.HEAD) Color.WHITE else activeColor)
    }

    private fun loadProfileAndData() {
        val profile = prefs.getBabyProfile()
        tvBabyName.text = profile.name

        val ageMonths = evaluator.calculateAgeInMonths(profile.birthDateMillis, System.currentTimeMillis())
        val genderText = if (profile.gender == "GIRL") "Kız 👧" else "Erkek 👦"
        val birthDateStr = dateFormat.format(Date(profile.birthDateMillis))

        tvBabyDetails.text = "Cinsiyet: $genderText | Doğum: $birthDateStr ($ageMonths. Ayında)\n" +
                "Doğum Kilosu: ${profile.birthWeightKg} kg | Doğum Boyu: ${profile.birthHeightCm} cm"

        // Load Avatar Photo if exists (downsampled & EXIF-rotated)
        val photoPath = profile.photoUri
        if (!photoPath.isNullOrEmpty() && File(photoPath).exists()) {
            val bitmap = ImageUtils.decodeSampledBitmap(photoPath, 512)
            if (bitmap != null) {
                ivBabyAvatar.setImageBitmap(bitmap)
                tvAvatarPlaceholder.visibility = View.GONE
            } else {
                tvAvatarPlaceholder.visibility = View.VISIBLE
            }
        } else {
            tvAvatarPlaceholder.visibility = View.VISIBLE
        }

        val records = db.getAllGrowthRecords()
        growthChartView.setData(profile, records)

        adapter = GrowthAdapter(records, profile) { recordToDelete ->
            db.deleteGrowthRecord(recordToDelete.id)
            Toast.makeText(requireContext(), "Ölçüm silindi.", Toast.LENGTH_SHORT).show()
            loadProfileAndData()
        }
        rvGrowthRecords.adapter = adapter
    }

    private fun saveAndApplyAvatar(uri: Uri) {
        try {
            val inputStream = requireContext().contentResolver.openInputStream(uri) ?: return
            val avatarFile = File(requireContext().filesDir, "baby_avatar.jpg")
            inputStream.use { input ->
                FileOutputStream(avatarFile).use { output ->
                    input.copyTo(output)
                }
            }

            val currentProfile = prefs.getBabyProfile()
            val updatedProfile = currentProfile.copy(photoUri = avatarFile.absolutePath)
            prefs.saveBabyProfile(updatedProfile)

            Toast.makeText(requireContext(), "Bebek fotoğrafı yüklendi! 👶✨", Toast.LENGTH_SHORT).show()
            loadProfileAndData()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Fotoğraf yüklenemedi.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showEditProfileDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_edit_profile, null)
        val etName = view.findViewById<EditText>(R.id.etBabyName)
        val rbBoy = view.findViewById<RadioButton>(R.id.rbBoy)
        val rbGirl = view.findViewById<RadioButton>(R.id.rbGirl)
        val btnBirthDate = view.findViewById<MaterialButton>(R.id.btnSelectBirthDate)
        val etWeight = view.findViewById<EditText>(R.id.etBirthWeight)
        val etHeight = view.findViewById<EditText>(R.id.etBirthHeight)

        val currentProfile = prefs.getBabyProfile()
        etName.setText(currentProfile.name)
        if (currentProfile.gender == "GIRL") rbGirl.isChecked = true else rbBoy.isChecked = true
        etWeight.setText(currentProfile.birthWeightKg.toString())
        etHeight.setText(currentProfile.birthHeightCm.toString())

        var selectedBirthMillis = currentProfile.birthDateMillis
        btnBirthDate.text = "Doğum Tarihi: ${dateFormat.format(Date(selectedBirthMillis))}"

        btnBirthDate.setOnClickListener {
            val cal = Calendar.getInstance().apply { timeInMillis = selectedBirthMillis }
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val selCal = Calendar.getInstance().apply {
                        set(year, month, dayOfMonth, 9, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    selectedBirthMillis = selCal.timeInMillis
                    btnBirthDate.text = "Doğum Tarihi: ${dateFormat.format(Date(selectedBirthMillis))}"
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        AlertDialog.Builder(requireContext())
            .setView(view)
            .setPositiveButton("Kaydet") { _, _ ->
                val name = etName.text.toString().ifBlank { "Bebeğim" }
                val gender = if (rbGirl.isChecked) "GIRL" else "BOY"
                val weight = etWeight.text.toString().toDoubleOrNull() ?: 3.3
                val height = etHeight.text.toString().toDoubleOrNull() ?: 50.0

                val updatedProfile = currentProfile.copy(
                    name = name,
                    birthDateMillis = selectedBirthMillis,
                    gender = gender,
                    birthWeightKg = weight,
                    birthHeightCm = height
                )
                prefs.saveBabyProfile(updatedProfile)
                ReminderScheduler(requireContext()).rescheduleAllReminders()
                Toast.makeText(requireContext(), "Profil ve hatırlatıcılar güncellendi!", Toast.LENGTH_SHORT).show()
                loadProfileAndData()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showAddGrowthDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_growth, null)
        val btnSelectDate = view.findViewById<MaterialButton>(R.id.btnSelectGrowthDate)
        val etWeight = view.findViewById<EditText>(R.id.etGrowthWeight)
        val etHeight = view.findViewById<EditText>(R.id.etGrowthHeight)
        val etHead = view.findViewById<EditText>(R.id.etGrowthHead)
        val etNotes = view.findViewById<EditText>(R.id.etGrowthNotes)

        var selectedDateMillis = System.currentTimeMillis()
        btnSelectDate.text = "📅 Ölçüm Tarihi: ${dateFormat.format(Date(selectedDateMillis))}"

        btnSelectDate.setOnClickListener {
            val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val selCal = Calendar.getInstance().apply {
                        set(year, month, dayOfMonth, 9, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    selectedDateMillis = selCal.timeInMillis
                    btnSelectDate.text = "📅 Ölçüm Tarihi: ${dateFormat.format(Date(selectedDateMillis))}"
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        AlertDialog.Builder(requireContext())
            .setView(view)
            .setPositiveButton("Kaydet") { _, _ ->
                val weight = etWeight.text.toString().toDoubleOrNull()
                val height = etHeight.text.toString().toDoubleOrNull()
                val head = etHead.text.toString().toDoubleOrNull()
                val notes = etNotes.text.toString()

                if (weight == null || weight <= 0.0 || height == null || height <= 0.0) {
                    Toast.makeText(requireContext(), "Lütfen geçerli kilo ve boy değerleri girin.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val record = GrowthRecord(
                    dateMillis = selectedDateMillis,
                    weightKg = weight,
                    heightCm = height,
                    headCircumferenceCm = if (head != null && head > 0.0) head else 0.0,
                    notes = notes
                )
                db.insertGrowthRecord(record)
                Toast.makeText(requireContext(), "Ölçüm eklendi!", Toast.LENGTH_SHORT).show()
                loadProfileAndData()
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}
