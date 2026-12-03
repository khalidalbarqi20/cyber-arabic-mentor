package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class WindowsAdCatalogTest {
    @Test fun catalogContainsFiveModulesAndTwentyUniqueChallenges() {
        assertTrue(WindowsAdCatalog.hasValidStructure())
        assertEquals(5, WindowsAdCatalog.modules.size)
        assertEquals(20, WindowsAdCatalog.challenges.size)
        assertEquals(20, WindowsAdCatalog.challenges.map { it.id }.toSet().size)
        WindowsAdCatalog.modules.forEach { module ->
            assertEquals(4, WindowsAdCatalog.challenges.count { it.module == module })
        }
    }

    @Test fun everyChallengeHasValidAnswerAndExplanation() {
        WindowsAdCatalog.challenges.forEach { task ->
            assertTrue(task.correctIndex in task.choices.indices)
            assertTrue(task.question.isNotBlank())
            assertTrue(task.hint.isNotBlank())
            assertTrue(task.explanation.isNotBlank())
        }
    }
}
