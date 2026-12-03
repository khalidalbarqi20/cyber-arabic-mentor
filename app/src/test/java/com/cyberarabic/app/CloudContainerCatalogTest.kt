package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class CloudContainerCatalogTest {
    @Test fun catalogContainsFiveModulesAndTwentyUniqueChallenges() {
        assertTrue(CloudContainerCatalog.hasValidStructure())
        assertEquals(5, CloudContainerCatalog.modules.size)
        assertEquals(20, CloudContainerCatalog.challenges.size)
        assertEquals(20, CloudContainerCatalog.challenges.map { it.id }.toSet().size)
        CloudContainerCatalog.modules.forEach { module ->
            assertEquals(4, CloudContainerCatalog.challenges.count { it.module == module })
        }
    }

    @Test fun everyChallengeHasValidAnswerAndFeedback() {
        CloudContainerCatalog.challenges.forEach { task ->
            assertTrue(task.correctIndex in task.choices.indices)
            assertTrue(task.question.isNotBlank())
            assertTrue(task.hint.isNotBlank())
            assertTrue(task.explanation.isNotBlank())
        }
    }
}
