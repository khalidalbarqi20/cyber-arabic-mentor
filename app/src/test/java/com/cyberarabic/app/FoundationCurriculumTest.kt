package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class FoundationCurriculumTest {
    @Test fun fiveFoundationDomainsContainFortyUniqueLessons() {
        val expected = listOf(
            "أساسيات الحاسب والأنظمة",
            "بروتوكولات الشبكات",
            "التشفير وإدارة المفاتيح",
            "البرمجة الآمنة",
            "قواعد البيانات"
        )
        assertEquals(5, expected.size)
        assertEquals(40, FoundationCurriculum.lessons.size)
        assertEquals(40, FoundationCurriculum.lessons.map { it.id }.toSet().size)
        expected.forEach { domain ->
            val lessons = FoundationCurriculum.lessons.filter { it.domain == domain }
            assertEquals("Expected eight lessons for $domain", 8, lessons.size)
            TrainingCatalog.levels.forEach { level ->
                assertEquals("Expected two lessons for $domain / $level", 2, lessons.count { it.level == level })
            }
        }
    }

    @Test fun allFoundationLessonsHaveCompleteTeachingStructure() {
        FoundationCurriculum.lessons.forEach { lesson ->
            assertTrue(lesson.title.isNotBlank())
            assertTrue(lesson.objective.isNotBlank())
            assertTrue(lesson.scenario.isNotBlank())
            assertTrue(lesson.question.isNotBlank())
            assertEquals(4, lesson.choices.size)
            assertTrue(lesson.correctIndex in lesson.choices.indices)
            assertTrue(lesson.hint.isNotBlank())
            assertTrue(lesson.explanation.length >= 80)
            assertTrue(lesson.challenge.isNotBlank())
        }
    }

    @Test fun foundationLessonIdsDoNotCollideWithExistingCurriculum() {
        val oldIds = (TrainingCatalog.lessons - FoundationCurriculum.lessons.toSet()).map { it.id }
        val foundationIds = FoundationCurriculum.lessons.map { it.id }
        assertEquals(FoundationCurriculum.lessons.size, foundationIds.toSet().size)
        assertTrue(oldIds.intersect(foundationIds.toSet()).isEmpty())
    }
}
