package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class CapstoneCatalogTest {
    @Test fun catalogHasSixDistinctProjectsAndThirtyUniqueTasks() {
        assertTrue(CapstoneCatalog.hasValidStructure())
        assertEquals(6, CapstoneCatalog.projects.size)
        val tasks = CapstoneCatalog.projects.flatMap { it.tasks }
        assertEquals(30, tasks.size)
        assertEquals(tasks.size, tasks.map { it.id }.toSet().size)
        assertEquals(CapstoneCatalog.projects.size, CapstoneCatalog.projects.map { it.id }.toSet().size)
    }

    @Test fun everyTaskHasValidAnswerAndCompleteFeedback() {
        CapstoneCatalog.projects.forEach { project ->
            project.tasks.forEach { task ->
                assertTrue(project.title.isNotBlank())
                assertTrue(task.correctIndex in task.choices.indices)
                assertTrue(task.choices.size >= 2)
                assertTrue(task.hint.isNotBlank())
                assertTrue(task.explanation.isNotBlank())
                assertTrue(task.deliverable.isNotBlank())
            }
        }
    }
}
