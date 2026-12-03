package com.cyberarabic.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressCalculatorTest {
    @Test
    fun aggregatesLearningAssessmentsAndReviewsAcrossAllDomains() {
        val lessons = TrainingCatalog.lessons
        val completed = lessons.take(12).map { it.id }.toSet()
        val firstDomain = TrainingCatalog.domains.first()
        val assessments = mapOf(
            firstDomain to DashboardAssessment(
                attempts = 2,
                bestPercent = 100,
                lastPercent = 87,
                level = "متقدم",
                weakTitles = listOf("موضوع أ", "موضوع ب")
            )
        )
        val due = lessons.take(3).map { it.id }.toSet()

        val result = ProgressCalculator.calculate(
            lessons = lessons,
            domains = TrainingCatalog.domains,
            completedIds = completed,
            assessments = assessments,
            dueLessonIds = due
        )

        assertEquals(lessons.size, result.totalLessons)
        assertEquals(12, result.completedLessons)
        assertEquals(12 * 100 / lessons.size, result.completionPercent)
        assertEquals(11, result.totalDomains)
        assertEquals(1, result.assessedDomains)
        assertEquals(1, result.passedDomains)
        assertEquals(2, result.assessmentAttempts)
        assertEquals(3, result.dueReviews)
        assertEquals(2, result.weakTopicCount)
        assertEquals(11, result.domains.size)
        assertTrue(result.domains.first().assessment != null)
    }

    @Test
    fun emptyProgressIsSafeAndDoesNotDivideByZero() {
        val result = ProgressCalculator.calculate(
            lessons = emptyList(),
            domains = emptyList(),
            completedIds = emptySet(),
            assessments = emptyMap(),
            dueLessonIds = emptySet()
        )
        assertEquals(0, result.completionPercent)
        assertEquals(0, result.completedLessons)
        assertEquals(0, result.totalLessons)
    }

    @Test
    fun lastAssessmentDeterminesPassedDomainCount() {
        val domain = TrainingCatalog.domains.first()
        val result = ProgressCalculator.calculate(
            lessons = TrainingCatalog.lessons,
            domains = TrainingCatalog.domains,
            completedIds = emptySet(),
            assessments = mapOf(
                domain to DashboardAssessment(2, 100, 75, "متوسط", emptyList())
            ),
            dueLessonIds = emptySet()
        )
        assertEquals(0, result.passedDomains)
    }
}
