package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class AdvancedAcademyTest {
    @Test fun vulnerabilityCatalogCoversMajorDomains() {
        val items = AdvancedAcademyCatalog.vulnerabilities
        assertTrue(items.size >= 18)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertEquals(AdvancedAcademyCatalog.areas.toSet(), items.map { it.area }.toSet())
        items.forEach {
            assertTrue(it.definition.isNotBlank())
            assertTrue(it.safeLab.isNotBlank())
            assertTrue(it.remediation.isNotBlank())
            assertTrue(it.verification.isNotBlank())
        }
    }

    @Test fun professionalTechniquesAreActionableAndUnique() {
        val items = AdvancedAcademyCatalog.techniques
        assertTrue(items.size >= 8)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        items.forEach {
            assertTrue(it.workflow.lines().size >= 4)
            assertTrue(it.insight.isNotBlank())
            assertTrue(it.pitfall.isNotBlank())
        }
    }

    @Test fun incidentPuzzlesHaveProgressiveHintsAndSafeWalkthroughs() {
        val items = AdvancedAcademyCatalog.puzzles
        assertTrue(items.size >= 6)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        items.forEach {
            assertTrue(it.choices.size >= 4)
            assertTrue(it.correctIndex in it.choices.indices)
            assertTrue(it.hints.size >= 3)
            assertTrue(it.walkthrough.joinToString("\n").lines().size >= 4)
            assertTrue(it.defensiveLesson.isNotBlank())
            assertTrue(it.simulatedEvidence.contains("محاكاة"))
        }
    }
}
