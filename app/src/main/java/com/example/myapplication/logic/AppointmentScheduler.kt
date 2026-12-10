package com.example.myapplication.logic

import android.content.Context
import com.example.myapplication.data.DatabaseHelper
import com.example.myapplication.model.AppointmentItem
import java.util.Calendar

class AppointmentScheduler(private val context: Context) {

    private val db = DatabaseHelper(context)

    /**
     * T.C. Sağlık Bakanlığı Standart Bebek Rutin Muayene ve Tarama Şablonu
     */
    private val routineDefinitions = listOf(
        AppointmentDef("APP_NTP", "Topuk Kanı (NTP) Testi", 0, "Doğumda alınan fenilketonüri, hipotiroidi biyokimya tarama testi."),
        AppointmentDef("APP_HEARING", "Yenidoğan İşitme Taraması", 1, "İlk 1 ay içinde yapılan otomatik işitme beyinsapı tarama testi."),
        AppointmentDef("APP_ROP", "Göz ROP Muayenesi", 1, "Göz dibi ve Görme retinası muayenesi."),
        AppointmentDef("APP_HIP", "Kalça Çıkığı Ultrason Taraması", 2, "Gelişimsel Kalça Çıkığı (GKÇ) ultrasonografi taraması."),
        AppointmentDef("APP_HEM", "6. Ay Rutin Hekim & Anemi Taraması", 6, "6. ay rutin hekim kontrolü ve kan/anemi taraması."),
        AppointmentDef("APP_VISION", "9. Ay Görme Taraması & Muayene", 9, "9. ay hekim kontrolü, kırma kusuru ve şaşılık göz taraması."),
        AppointmentDef("APP_1YEAR", "12. Ay Rutin Hekim Kontrolü", 12, "1 yaş genel pediatrik hekim muayenesi.")
    )

    private data class AppointmentDef(
        val code: String,
        val name: String,
        val targetMonth: Int,
        val description: String
    )

    /**
     * Bebeğin doğum tarihine göre rutin randevuları ve özel randevuları döndürür.
     */
    fun getAppointmentList(birthDateMillis: Long): List<AppointmentItem> {
        val statusMap = db.getAppointmentStatusMap()

        val nationalList = routineDefinitions.map { def ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = birthDateMillis
                add(Calendar.MONTH, def.targetMonth)
            }
            val targetDateMillis = cal.timeInMillis

            val status = statusMap[def.code]
            val isCompleted = status?.isCompleted ?: false
            val completedDate = status?.completedDateMillis
            val attachment = status?.attachmentPath
            val customNote = status?.customNote

            AppointmentItem(
                code = def.code,
                name = def.name,
                targetMonth = def.targetMonth,
                calculatedDateMillis = targetDateMillis,
                isCompleted = isCompleted,
                completedDateMillis = completedDate,
                description = if (!customNote.isNullOrBlank()) customNote else def.description,
                isCustom = false,
                attachmentPath = attachment
            )
        }

        val customList = db.getAllCustomAppointments()

        return (nationalList + customList).sortedBy { it.calculatedDateMillis }
    }

    fun setAppointmentStatus(item: AppointmentItem, isCompleted: Boolean, dateMillis: Long?, attachmentPath: String?) {
        if (item.isCustom) {
            db.setCustomAppointmentCompleted(item.id, isCompleted, dateMillis, attachmentPath)
        } else {
            db.setAppointmentCompleted(item.code, isCompleted, dateMillis, attachmentPath)
        }
    }

    fun addCustomAppointment(item: AppointmentItem): Long {
        return db.insertCustomAppointment(item)
    }

    fun updateAppointmentNote(item: AppointmentItem, newNote: String) {
        if (item.isCustom) {
            db.updateCustomAppointmentDescription(item.id, newNote)
        } else {
            db.setNationalAppointmentDescription(item.code, newNote)
        }
    }

    fun deleteCustomAppointment(id: Long): Int {
        return db.deleteCustomAppointment(id)
    }
}
