package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class PracticalLabsTest {
    @Test fun catalogCoversFiveDomainsAndProgressiveSteps() {
        val labs = PracticalLabsCatalog.labs
        assertEquals(5, labs.size)
        assertEquals(labs.size, labs.map { it.id }.toSet().size)
        assertEquals(5, labs.map { it.domain }.toSet().size)
        labs.forEach { lab ->
            assertTrue(lab.title.isNotBlank())
            assertTrue(lab.objective.isNotBlank())
            assertTrue(lab.steps.size >= 4)
            assertEquals(lab.steps.size, lab.steps.map { it.id }.toSet().size)
            lab.steps.forEach { step ->
                assertTrue(step.choices.size >= 4)
                assertTrue(step.correctIndex in step.choices.indices)
                assertTrue(step.hints.size >= 3)
                assertTrue(step.situation.isNotBlank())
                assertTrue(step.evidence.contains("محاكاة"))
                assertTrue(step.explanation.isNotBlank())
                assertTrue(step.task.isNotBlank())
            }
        }
    }

    @Test fun everyStepHasUniqueIdAcrossWholeCatalog() {
        val ids = PracticalLabsCatalog.labs.flatMap { it.steps }.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(20, ids.size)
    }

    @Test fun allLabsAreClearlySimulatedAndNoExecutionPayloadsExist() {
        PracticalLabsCatalog.labs.flatMap { it.steps }.forEach { step ->
            assertTrue(step.evidence.contains("محاكاة"))
            assertFalse(step.evidence.contains("password=real"))
            assertFalse(step.evidence.contains("token=live"))
        }
    }
}
