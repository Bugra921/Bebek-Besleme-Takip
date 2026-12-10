package com.example.myapplication

import com.example.myapplication.logic.FeedingScheduler
import com.example.myapplication.logic.GrowthEvaluator
import com.example.myapplication.logic.ReminderScheduler
import com.example.myapplication.model.AppSettings
import com.example.myapplication.model.BabyProfile
import com.example.myapplication.model.GrowthRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class GrowthAndSchedulerTest {

    @Test
    fun testAgeCalculation() {
        val evaluator = GrowthEvaluator()
        val birthCal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val recordCal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 1, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val ageMonths = evaluator.calculateAgeInMonths(birthCal.timeInMillis, recordCal.timeInMillis)
        assertEquals(2, ageMonths)
    }

    @Test
    fun testGrowthEvaluationForBoyAt1Month() {
        val evaluator = GrowthEvaluator()
        val birthCal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 9, 0, 0)
        }
        val recordCal = Calendar.getInstance().apply {
            set(2026, Calendar.FEBRUARY, 1, 9, 0, 0)
        }

        val profile = BabyProfile(
            name = "Ali",
            birthDateMillis = birthCal.timeInMillis,
            gender = "BOY",
            birthWeightKg = 3.3,
            birthHeightCm = 50.0
        )

        val normalRecord = GrowthRecord(
            dateMillis = recordCal.timeInMillis,
            weightKg = 4.5,
            heightCm = 54.0,
            headCircumferenceCm = 37.0
        )

        val result = evaluator.evaluate(profile, normalRecord)
        assertEquals(GrowthEvaluator.EvaluationStatus.NORMAL, result.weightStatus)
        assertEquals(GrowthEvaluator.EvaluationStatus.NORMAL, result.heightStatus)
        assertEquals(GrowthEvaluator.EvaluationStatus.NORMAL, result.headStatus)
    }

    @Test
    fun testFeedingSchedulerDayAndNightIntervals() {
        val settings = AppSettings(
            dayIntervalMinutes = 120,
            nightIntervalMinutes = 180,
            nightStartHour = 22,
            nightEndHour = 6,
            workMuteEnabled = false
        )

        // Daytime feeding at 14:00 -> +120 mins = 16:00
        val dayFeed = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextDayMillis = FeedingScheduler.computeNextFeedingTime(dayFeed.timeInMillis, settings)
        val nextDayCal = Calendar.getInstance().apply { timeInMillis = nextDayMillis }
        assertEquals(16, nextDayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, nextDayCal.get(Calendar.MINUTE))

        // Nighttime feeding at 23:00 -> +180 mins = 02:00 next day
        val nightFeed = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 23, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextNightMillis = FeedingScheduler.computeNextFeedingTime(nightFeed.timeInMillis, settings)
        val nextNightCal = Calendar.getInstance().apply { timeInMillis = nextNightMillis }
        assertEquals(2, nextNightCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(11, nextNightCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun testFeedingSchedulerWorkMuteDeferral() {
        val settings = AppSettings(
            dayIntervalMinutes = 120,
            nightIntervalMinutes = 180,
            nightStartHour = 22,
            nightEndHour = 6,
            workMuteEnabled = true,
            workMuteStartHour = 9,
            workMuteEndHour = 17
        )

        // Feed at 08:30 -> +2h = 10:30 (inside 09:00..17:00) -> deferred to 17:00
        val feedCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 8, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextMillis = FeedingScheduler.computeNextFeedingTime(feedCal.timeInMillis, settings)
        val nextCal = Calendar.getInstance().apply { timeInMillis = nextMillis }
        assertEquals(17, nextCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, nextCal.get(Calendar.MINUTE))
    }

    @Test
    fun testReminderTriggerCalculation() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 1, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Target is June 10, 2 days before -> June 8 at 09:00
        val targetFuture = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 10, 15, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val trigger = ReminderScheduler.calculateReminderTriggerMillis(targetFuture, 2, now)
        assertNotNull(trigger)
        val nonNullTrigger = trigger!!
        val trigCal = Calendar.getInstance().apply { timeInMillis = nonNullTrigger }
        assertEquals(Calendar.JUNE, trigCal.get(Calendar.MONTH))
        assertEquals(8, trigCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, trigCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(2, ReminderScheduler.daysBetweenDates(nonNullTrigger, targetFuture))

        // Target is June 2, 3 days before (May 30) is in past, fallback to target day June 2 at 09:00
        val targetTomorrow = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 2, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val fallbackTrigger = ReminderScheduler.calculateReminderTriggerMillis(targetTomorrow, 3, now)
        assertNotNull(fallbackTrigger)
        val nonNullFallback = fallbackTrigger!!
        val fbCal = Calendar.getInstance().apply { timeInMillis = nonNullFallback }
        assertEquals(2, fbCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, fbCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, ReminderScheduler.daysBetweenDates(nonNullFallback, targetTomorrow))

        // Target is May 20 (past) -> null
        val targetPast = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 20, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertNull(ReminderScheduler.calculateReminderTriggerMillis(targetPast, 1, now))
    }
}
