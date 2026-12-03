package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class MobileSecurityCatalogTest {
    @Test fun catalogContainsFiveModulesAndTwentyUniqueChallenges() {
        assertTrue(MobileSecurityCatalog.hasValidStructure())
        assertEquals(5, MobileSecurityCatalog.modules.size)
        assertEquals(20, MobileSecurityCatalog.challenges.size)
        assertEquals(20, MobileSecurityCatalog.challenges.map { it.id }.toSet().size)
        MobileSecurityCatalog.modules.forEach { module ->
            assertEquals(4, MobileSecurityCatalog.challenges.count { it.module == module })
        }
    }

    @Test fun everyChallengeHasValidAnswerAndFeedback() {
        MobileSecurityCatalog.challenges.forEach { task ->
            assertTrue(task.correctIndex in task.choices.indices)
            assertTrue(task.question.isNotBlank())
            assertTrue(task.hint.isNotBlank())
            assertTrue(task.explanation.isNotBlank())
        }
    }
}
