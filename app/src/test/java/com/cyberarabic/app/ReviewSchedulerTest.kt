package com.cyberarabic.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewSchedulerTest {
    @Test
    fun correctAnswersIncreaseIntervalsProgressively() {
        assertEquals(1, ReviewScheduler.intervalDaysForStreak(1))
        assertEquals(3, ReviewScheduler.intervalDaysForStreak(2))
        assertEquals(7, ReviewScheduler.intervalDaysForStreak(3))
        assertEquals(14, ReviewScheduler.intervalDaysForStreak(4))
        assertEquals(30, ReviewScheduler.intervalDaysForStreak(5))
        assertEquals(30, ReviewScheduler.intervalDaysForStreak(12))
    }

    @Test
    fun wrongAnswerResetsStreakAndSchedulesShortRetry() {
        val now = 1_800_000_000_000L
        val previous = ReviewSchedule(streak = 3, intervalDays = 7, dueAtMillis = now, attempts = 4)
        val next = ReviewScheduler.next(previous, correct = false, nowMillis = now)
        assertEquals(0, next.streak)
        assertEquals(0, next.intervalDays)
        assertEquals(now + ReviewScheduler.WRONG_RETRY_MILLIS, next.dueAtMillis)
        assertEquals(5, next.attempts)
    }

    @Test
    fun correctAnswerIncrementsStreakAndUsesExpectedDueDate() {
        val now = 1_800_000_000_000L
        val previous = ReviewSchedule(streak = 1, intervalDays = 1, dueAtMillis = now, attempts = 2)
        val next = ReviewScheduler.next(previous, correct = true, nowMillis = now)
        assertEquals(2, next.streak)
        assertEquals(3, next.intervalDays)
        assertEquals(now + 3L * 24 * 60 * 60 * 1000, next.dueAtMillis)
        assertEquals(3, next.attempts)
    }

    @Test
    fun firstWrongAnswerIsScheduledForRetry() {
        val next = ReviewScheduler.next(null, correct = false, nowMillis = 1000L)
        assertEquals(0, next.streak)
        assertTrue(next.dueAtMillis > 1000L)
        assertEquals(1, next.attempts)
    }
}
