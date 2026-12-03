package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class SocSiemCatalogTest {
    @Test fun catalogContainsFiveModulesAndTwentyUniqueChallenges() {
        assertTrue(SocSiemCatalog.hasValidStructure())
        assertEquals(5, SocSiemCatalog.modules.size)
        assertEquals(20, SocSiemCatalog.challenges.size)
        assertEquals(20, SocSiemCatalog.challenges.map { it.id }.toSet().size)
        SocSiemCatalog.modules.forEach { module ->
            assertEquals(4, SocSiemCatalog.challenges.count { it.module == module })
        }
    }

    @Test fun everyChallengeHasValidAnswerAndUsefulFeedback() {
        SocSiemCatalog.challenges.forEach { task ->
            assertTrue(task.correctIndex in task.choices.indices)
            assertTrue(task.question.isNotBlank())
            assertTrue(task.hint.isNotBlank())
            assertTrue(task.explanation.isNotBlank())
        }
    }
}
