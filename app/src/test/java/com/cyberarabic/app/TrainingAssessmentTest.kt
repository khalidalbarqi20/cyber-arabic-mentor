package com.cyberarabic.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingAssessmentTest {
    @Test
    fun allSixDomainsHaveEightQuestions() {
        assertEquals(11, TrainingCatalog.domains.size)
        TrainingCatalog.domains.forEach { domain ->
            assertEquals("Expected eight questions for $domain", 8, TrainingAssessment.questionsFor(domain).size)
        }
    }

    @Test
    fun allLessonIdsAreUniqueAndAnswerIndexesAreValid() {
        val lessons = TrainingCatalog.lessons
        assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
        lessons.forEach { lesson ->
            assertTrue(lesson.choices.isNotEmpty())
            assertTrue(lesson.correctIndex in lesson.choices.indices)
        }
    }

    @Test
    fun perfectAnswersProduceMasteryAndPass() {
        val domain = TrainingCatalog.domains.first()
        val answers = TrainingAssessment.questionsFor(domain).associate { it.id to it.correctIndex }
        val result = TrainingAssessment.grade(domain, answers)
        assertEquals(100, result.percentage)
        assertTrue(result.passed)
        assertEquals("متقن", result.level)
        assertTrue(result.weakLessons.isEmpty())
    }

    @Test
    fun incorrectAnswersAreReturnedAsWeakTopics() {
        val domain = TrainingCatalog.domains.first()
        val answers = TrainingAssessment.questionsFor(domain).associate { it.id to (it.correctIndex + 1) % it.choices.size }
        val result = TrainingAssessment.grade(domain, answers)
        assertEquals(0, result.percentage)
        assertEquals(8, result.weakLessons.size)
        assertTrue(!result.passed)
        assertEquals("مبتدئ", result.level)
    }

    @Test
    fun eachDomainHasTwoLessonsAtEveryLevel() {
        TrainingCatalog.domains.forEach { domain ->
            TrainingCatalog.levels.forEach { level ->
                assertEquals(2, TrainingCatalog.lessons.count { it.domain == domain && it.level == level })
            }
        }
    }

    @Test
    fun sevenOfEightAnswersMeetThePassThreshold() {
        val domain = TrainingCatalog.domains.first()
        val questions = TrainingAssessment.questionsFor(domain)
        val answers = questions.mapIndexed { index, lesson ->
            lesson.id to if (index == 0) (lesson.correctIndex + 1) % lesson.choices.size else lesson.correctIndex
        }.toMap()
        val result = TrainingAssessment.grade(domain, answers)
        assertEquals(87, result.percentage)
        assertTrue(result.passed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun incompleteAssessmentCannotBeGraded() {
        val domain = TrainingCatalog.domains.first()
        TrainingAssessment.grade(domain, emptyMap())
    }
}
