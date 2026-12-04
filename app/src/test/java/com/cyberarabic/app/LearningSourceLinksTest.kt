package com.cyberarabic.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningSourceLinksTest {
    @Test
    fun linkRulesBoundKeysIdsAndTotalCount() {
        assertTrue(LearningSourceLinkRules.isValidTargetKey("lesson:basics"))
        assertFalse(LearningSourceLinkRules.isValidTargetKey(" ".repeat(2)))
        assertFalse(LearningSourceLinkRules.isValidTargetKey("x".repeat(257)))
        assertFalse(LearningSourceLinkRules.isValidTargetKey("lesson:\ninvalid"))
        assertFalse(LearningSourceLinkRules.isValidTargetKey(" lesson:basics "))
        assertTrue(LearningSourceLinkRules.isValidSourceId("source-1"))
        assertFalse(LearningSourceLinkRules.isValidSourceId("x".repeat(101)))
        assertFalse(LearningSourceLinkRules.isValidSourceId("source\nid"))
        assertTrue(LearningSourceLinkRules.isWithinLimit(20000))
        assertFalse(LearningSourceLinkRules.isWithinLimit(20001))
        assertFalse(LearningSourceLinkRules.isWithinLimit(-1))
    }

    @Test
    fun targetsCoverLessonsLabStepsAndPathwaysWithoutDuplicateKeys() {
        val targets = LearningSourceLinksStore.targets()
        val keys = targets.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(targets.any { it.key == "lesson:${TrainingCatalog.lessons.first().id}" })
        assertTrue(targets.any { it.key == "path:${LearningPathwayCatalog.pathways.first().id}" })
        PracticalLabsCatalog.labs.forEach { lab ->
            lab.steps.forEach { step ->
                assertTrue("Missing target for ${step.id}", targets.any { it.key == "labstep:${step.id}" })
            }
        }
        TrainingCatalog.lessons.forEach { lesson ->
            assertTrue("Missing target for ${lesson.id}", targets.any { it.key == "lesson:${lesson.id}" })
        }
        LearningPathwayCatalog.pathways.forEach { path ->
            assertTrue("Missing target for ${path.id}", targets.any { it.key == "path:${path.id}" })
        }
    }
}
