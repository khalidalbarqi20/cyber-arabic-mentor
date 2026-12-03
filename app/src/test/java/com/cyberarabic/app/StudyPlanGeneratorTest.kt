package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class StudyPlanGeneratorTest {
    @Test fun prioritizesWeakAndDueLessonsBeforeNewContent() {
        val units = listOf(
            StudyUnit("lesson-new", "درس جديد", "شبكات", "درس", false),
            StudyUnit("challenge-new", "تحدٍ جديد", "Wi-Fi", "تحدي", false),
            StudyUnit("lesson-due", "مراجعة مستحقة", "ويب", "درس", true),
            StudyUnit("lesson-weak", "نقطة ضعف", "Linux", "درس", true)
        )
        val plan = StudyPlanGenerator.generate(
            units = units,
            weakIds = setOf("lesson-weak"),
            dueIds = setOf("lesson-due"),
            dailyMinutes = 30,
            daysPerWeek = 3,
            weeks = 2,
            nowMillis = 1234L
        )
        val orderedIds = plan.days.flatMap { it.items }.map { it.id }
        assertEquals(listOf("lesson-weak", "lesson-due", "lesson-new", "challenge-new"), orderedIds)
        assertEquals(2, plan.days.first().items.size)
        assertEquals(2, plan.dailyMinutes / 15)
        assertEquals(1234L, plan.createdAtMillis)
    }

    @Test fun respectsAvailableTimeSlotsAndDoesNotDuplicateUnits() {
        val units = (1..30).map { StudyUnit("u$it", "Unit $it", "Domain", "درس", false) }
        val plan = StudyPlanGenerator.generate(units, emptySet(), emptySet(), 15, 3, 2)
        assertEquals(6, plan.days.sumOf { it.items.size })
        assertEquals(6, plan.days.flatMap { it.items }.map { it.id }.toSet().size)
        assertTrue(plan.days.all { it.items.size <= 1 })
    }

    @Test fun completedContentIsSkippedUnlessItNeedsReview() {
        val units = listOf(
            StudyUnit("done", "مكتمل", "شبكات", "درس", true),
            StudyUnit("due", "مراجعة", "ويب", "درس", true)
        )
        val plan = StudyPlanGenerator.generate(units, emptySet(), setOf("due"), 15, 3, 1)
        assertEquals(listOf("due"), plan.days.flatMap { it.items }.map { it.id })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidDailyMinutes() {
        StudyPlanGenerator.generate(emptyList(), emptySet(), emptySet(), 20, 5, 4)
    }
}
