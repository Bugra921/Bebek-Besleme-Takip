package com.example.myapplication.logic

import android.content.Context
import com.example.myapplication.data.DatabaseHelper
import com.example.myapplication.model.VaccineItem
import java.util.Calendar

class VaccineScheduler(private val context: Context) {

    private val db = DatabaseHelper(context)

    /**
     * T.C. Sağlık Bakanlığı Ulusal Aşı Takvimi Liste Şablonu
     */
    private val vaccineDefinitions = listOf(
        VaccineDef("HEPB_1", "Hepatit B (1. Doz)", 0, "Doğumda yapılan ilk Hepatit B aşısıdır."),
        VaccineDef("HEPB_2", "Hepatit B (2. Doz)", 1, "1. ayın sonunda yapılan Hepatit B aşısı."),
        VaccineDef("BCG", "BCG (Verem Aşısı)", 2, "2. ayın sonunda yapılan verem aşısı."),
        VaccineDef("DABT_1", "Beşli Karma (DaBT-İPA-Hib 1)", 2, "2. ayın sonunda yapılan difteri, tetanos, boğmaca, felç, hib karma aşısı."),
        VaccineDef("KPA_1", "KPA (Pnömokok 1)", 2, "2. ayın sonunda yapılan zatürre/pnömokok aşısı."),
        VaccineDef("DABT_2", "Beşli Karma (DaBT-İPA-Hib 2)", 4, "4. ayın sonunda yapılan 2. doz karma aşı."),
        VaccineDef("KPA_2", "KPA (Pnömokok 2)", 4, "4. ayın sonunda yapılan 2. doz pnömokok aşısı."),
        VaccineDef("HEPB_3", "Hepatit B (3. Doz)", 6, "6. ayın sonunda yapılan 3. doz Hepatit B aşısı."),
        VaccineDef("DABT_3", "Beşli Karma (DaBT-İPA-Hib 3)", 6, "6. ayın sonunda yapılan 3. doz karma aşı."),
        VaccineDef("KPA_3", "KPA (Pnömokok 3)", 6, "6. ayın sonunda yapılan 3. doz pnömokok aşısı."),
        VaccineDef("OPA_1", "OPA (Çocuk Felci 1)", 6, "6. ayın sonunda ağızdan verilen çocuk felci aşısı."),
        VaccineDef("KKK_1", "KKK (Kızamık-Kızamıkçık-Kabakulak)", 12, "12. ayın sonunda yapılan KKK aşısı."),
        VaccineDef("SUCICEGI", "Suçiçeği Aşısı", 12, "12. ayın sonunda yapılan suçiçeği aşısı."),
        VaccineDef("KPA_PEK", "KPA (Pnömokok Pekiştirme)", 12, "12. ayın sonunda yapılan pnömokok pekiştirme aşısı."),
        VaccineDef("DABT_PEK", "Beşli Karma (Pekiştirme)", 18, "18. ayın sonunda yapılan karma pekiştirme aşısı."),
        VaccineDef("OPA_2", "OPA (Çocuk Felci 2)", 18, "18. ayın sonunda ağızdan verilen 2. doz çocuk felci aşısı."),
        VaccineDef("HEPA_1", "Hepatit A (1. Doz)", 18, "18. ayın sonunda yapılan Hepatit A aşısı."),
        VaccineDef("HEPA_2", "Hepatit A (2. Doz)", 24, "24. ayın sonunda yapılan Hepatit A aşısı.")
    )

    private data class VaccineDef(
        val code: String,
        val name: String,
        val targetMonth: Int,
        val description: String
    )

    /**
     * Bebeğin doğum tarihine göre ulusal aşı listesi ile özel aşıları birleştirip tarih sıralı döndürür.
     */
    fun getVaccineList(birthDateMillis: Long): List<VaccineItem> {
        val statusMap = db.getVaccineStatusMap()

        val nationalList = vaccineDefinitions.map { def ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = birthDateMillis
                add(Calendar.MONTH, def.targetMonth)
            }
            val targetDateMillis = cal.timeInMillis

            val status = statusMap[def.code]
            val isCompleted = status?.isCompleted ?: false
            val completedDate = status?.completedDateMillis
            val customNote = status?.customNote

            VaccineItem(
                code = def.code,
                name = def.name,
                targetMonth = def.targetMonth,
                calculatedDateMillis = targetDateMillis,
                isCompleted = isCompleted,
                completedDateMillis = completedDate,
                description = if (!customNote.isNullOrBlank()) customNote else def.description,
                isCustom = false
            )
        }

        val customList = db.getAllCustomVaccines()

        return (nationalList + customList).sortedBy { it.calculatedDateMillis }
    }

    /**
     * Aşı tamamlanma durumunu günceller.
     */
    fun setVaccineStatus(item: VaccineItem, isCompleted: Boolean, dateMillis: Long?) {
        if (item.isCustom) {
            db.setCustomVaccineCompleted(item.id, isCompleted, dateMillis)
        } else {
            db.setVaccineCompleted(item.code, isCompleted, dateMillis)
        }
    }

    /**
     * Kullanıcının girdiği özel aşıyı ekler.
     */
    fun addCustomVaccine(item: VaccineItem): Long {
        return db.insertCustomVaccine(item)
    }

    /**
     * Aşı açıklamasını / doktora notunu günceller (Hem özel hem T.C. aşıları için).
     */
    fun updateVaccineNote(item: VaccineItem, newNote: String) {
        if (item.isCustom) {
            db.updateCustomVaccineDescription(item.id, newNote)
        } else {
            db.setNationalVaccineDescription(item.code, newNote)
        }
    }

    /**
     * Özel aşıyı siler.
     */
    fun deleteCustomVaccine(id: Long): Int {
        return db.deleteCustomVaccine(id)
    }
}
