package com.example.myapplication.logic

import com.example.myapplication.model.BabyProfile
import com.example.myapplication.model.GrowthRecord
import java.util.Calendar

class GrowthEvaluator {

    data class PercentileRange(
        val minWeight: Double,
        val maxWeight: Double,
        val minHeight: Double,
        val maxHeight: Double,
        val minHead: Double,
        val maxHead: Double
    )

    enum class EvaluationStatus {
        LOW, NORMAL, HIGH
    }

    data class EvaluationResult(
        val ageInMonths: Int,
        val weightStatus: EvaluationStatus,
        val heightStatus: EvaluationStatus,
        val headStatus: EvaluationStatus,
        val referenceRange: PercentileRange,
        val summaryText: String
    )

    // WHO / T.C. Sağlık Bakanlığı Kız Çocukları Standart Referans Tablosu (3. - 97. Persentil)
    private val girlsStandards = mapOf(
        0 to PercentileRange(2.4, 4.2, 45.4, 52.9, 31.7, 36.9),
        1 to PercentileRange(3.2, 5.5, 49.8, 57.6, 34.3, 39.5),
        2 to PercentileRange(3.9, 6.6, 53.0, 61.1, 36.0, 41.3),
        3 to PercentileRange(4.5, 7.5, 55.6, 64.0, 37.4, 42.7),
        4 to PercentileRange(5.0, 8.2, 57.8, 66.4, 38.5, 43.8),
        5 to PercentileRange(5.4, 8.8, 59.6, 68.5, 39.4, 44.8),
        6 to PercentileRange(5.7, 9.3, 61.2, 70.3, 40.2, 45.6),
        9 to PercentileRange(6.5, 10.5, 65.3, 75.0, 42.0, 47.3),
        12 to PercentileRange(7.0, 11.5, 68.9, 79.2, 43.1, 48.5),
        18 to PercentileRange(8.1, 13.2, 74.9, 86.5, 44.7, 50.0),
        24 to PercentileRange(9.0, 14.8, 80.0, 92.5, 45.8, 51.2)
    )

    // WHO / T.C. Sağlık Bakanlığı Erkek Çocukları Standart Referans Tablosu (3. - 97. Persentil)
    private val boysStandards = mapOf(
        0 to PercentileRange(2.5, 4.4, 46.1, 53.7, 32.1, 37.5),
        1 to PercentileRange(3.4, 5.8, 50.8, 58.6, 35.1, 40.2),
        2 to PercentileRange(4.3, 7.1, 54.4, 62.4, 37.0, 42.2),
        3 to PercentileRange(5.0, 8.0, 57.3, 65.5, 38.4, 43.6),
        4 to PercentileRange(5.6, 8.7, 59.7, 68.0, 39.5, 44.7),
        5 to PercentileRange(6.0, 9.3, 61.7, 70.1, 40.4, 45.7),
        6 to PercentileRange(6.4, 9.8, 63.3, 71.9, 41.2, 46.5),
        9 to PercentileRange(7.1, 11.0, 67.5, 76.5, 42.9, 48.2),
        12 to PercentileRange(7.7, 12.0, 71.0, 80.5, 44.0, 49.3),
        18 to PercentileRange(8.8, 13.7, 76.9, 87.7, 45.6, 50.9),
        24 to PercentileRange(9.7, 15.3, 81.7, 93.9, 46.7, 52.0)
    )

    /**
     * Bebek doğum tarihi ve ölçüm tarihine göre ay hesabı yapar.
     */
    fun calculateAgeInMonths(birthDateMillis: Long, recordDateMillis: Long): Int {
        val birthCal = Calendar.getInstance().apply { timeInMillis = birthDateMillis }
        val recCal = Calendar.getInstance().apply { timeInMillis = recordDateMillis }

        var months = (recCal.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR)) * 12 +
                (recCal.get(Calendar.MONTH) - birthCal.get(Calendar.MONTH))

        if (recCal.get(Calendar.DAY_OF_MONTH) < birthCal.get(Calendar.DAY_OF_MONTH)) {
            months--
        }
        return Math.max(0, months)
    }

    /**
     * Belirli cinsiyet ve ay için en yakın referans aralığını döndürür.
     */
    fun getReferenceRange(gender: String, ageMonths: Int): PercentileRange {
        val standardsMap = if (gender == "GIRL") girlsStandards else boysStandards
        val availableMonths = standardsMap.keys.sorted()
        val refMonth = availableMonths.minByOrNull { Math.abs(it - ageMonths) } ?: 0
        return standardsMap[refMonth]!!
    }

    /**
     * Ölçümü WHO/T.C. referans değerleri ile kıyaslar.
     */
    fun evaluate(profile: BabyProfile, record: GrowthRecord): EvaluationResult {
        val ageMonths = calculateAgeInMonths(profile.birthDateMillis, record.dateMillis)
        val range = getReferenceRange(profile.gender, ageMonths)

        val weightStatus = when {
            record.weightKg < range.minWeight -> EvaluationStatus.LOW
            record.weightKg > range.maxWeight -> EvaluationStatus.HIGH
            else -> EvaluationStatus.NORMAL
        }

        val heightStatus = when {
            record.heightCm < range.minHeight -> EvaluationStatus.LOW
            record.heightCm > range.maxHeight -> EvaluationStatus.HIGH
            else -> EvaluationStatus.NORMAL
        }

        val headStatus = when {
            record.headCircumferenceCm < range.minHead -> EvaluationStatus.LOW
            record.headCircumferenceCm > range.maxHead -> EvaluationStatus.HIGH
            else -> EvaluationStatus.NORMAL
        }

        val genderText = if (profile.gender == "GIRL") "Kız" else "Erkek"
        val weightText = when (weightStatus) {
            EvaluationStatus.LOW -> "Düşük (${range.minWeight} - ${range.maxWeight} kg olmalı)"
            EvaluationStatus.NORMAL -> "Uygun / Normal (${range.minWeight} - ${range.maxWeight} kg)"
            EvaluationStatus.HIGH -> "Yüksek (${range.minWeight} - ${range.maxWeight} kg olmalı)"
        }

        val summaryText = "$ageMonths. Ay ($genderText) Referansına Göre:\nKilo: $weightText"

        return EvaluationResult(
            ageInMonths = ageMonths,
            weightStatus = weightStatus,
            heightStatus = heightStatus,
            headStatus = headStatus,
            referenceRange = range,
            summaryText = summaryText
        )
    }
}
