package com.cyberarabic.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningSourceLinksTest {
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
