package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class LearningPathwayTest {
    @Test fun pathwaysCoverEveryExistingAcademyDomain() {
        val paths = LearningPathwayCatalog.pathways
        assertEquals(paths.size, paths.map { it.id }.toSet().size)
        assertEquals(TrainingCatalog.domains.toSet(), paths.map { it.domain }.toSet())
        paths.forEach { path ->
            val lessons = TrainingCatalog.lessons.filter { it.domain == path.domain }
            assertEquals(8, lessons.size)
            assertEquals(TrainingCatalog.levels.toSet(), lessons.map { it.level }.toSet())
            assertTrue(path.title.isNotBlank())
            assertTrue(path.objective.isNotBlank())
        }
    }

    @Test fun prerequisitesReferToExistingLessonsAndNotToSamePath() {
        val paths = LearningPathwayCatalog.pathways
        val lessonById = TrainingCatalog.lessons.associateBy { it.id }
        paths.forEach { path ->
            path.prerequisiteLessonIds.forEach { prerequisiteId ->
                val prerequisite = lessonById[prerequisiteId]
                assertNotNull("Unknown prerequisite: $prerequisiteId", prerequisite)
                assertNotEquals("A path cannot require its own lessons", path.domain, prerequisite?.domain)
            }
        }
    }

    @Test fun prerequisiteGraphHasNoCycles() {
        val paths = LearningPathwayCatalog.pathways
        val lessonToPath = paths.flatMap { path ->
            TrainingCatalog.lessons.filter { it.domain == path.domain }.map { it.id to path.id }
        }.toMap()
        val byId = paths.associateBy { it.id }
        val visiting = mutableSetOf<String>()
        val visited = mutableSetOf<String>()

        fun visit(pathId: String) {
            if (pathId in visited) return
            assertFalse("Circular prerequisite at $pathId", pathId in visiting)
            visiting.add(pathId)
            val path = byId.getValue(pathId)
            path.prerequisiteLessonIds.mapNotNull { lessonToPath[it] }.distinct().forEach(::visit)
            visiting.remove(pathId)
            visited.add(pathId)
        }

        paths.forEach { visit(it.id) }
    }
}
