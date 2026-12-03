package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class DigitalForensicsCatalogTest {
    @Test fun catalogContainsFiveModulesAndTwentyUniqueChallenges() {
        assertTrue(DigitalForensicsCatalog.hasValidStructure())
        assertEquals(5, DigitalForensicsCatalog.modules.size)
        assertEquals(20, DigitalForensicsCatalog.challenges.size)
        assertEquals(20, DigitalForensicsCatalog.challenges.map { it.id }.toSet().size)
        DigitalForensicsCatalog.modules.forEach { module ->
            assertEquals(4, DigitalForensicsCatalog.challenges.count { it.module == module })
        }
    }

    @Test fun allChallengesHaveValidChoicesAndEvidenceFocusedFeedback() {
        DigitalForensicsCatalog.challenges.forEach { task ->
            assertTrue(task.correctIndex in task.choices.indices)
            assertTrue(task.question.isNotBlank())
            assertTrue(task.hint.isNotBlank())
            assertTrue(task.explanation.isNotBlank())
        }
    }
}
