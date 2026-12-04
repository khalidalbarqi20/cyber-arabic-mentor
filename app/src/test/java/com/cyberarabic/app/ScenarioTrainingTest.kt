package com.cyberarabic.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioTrainingTest {
    @Test
    fun fourDomainsHaveTwoScenariosAtEveryLevel() {
        assertEquals(4, ScenarioTrainingCatalog.domains.size)
        ScenarioTrainingCatalog.domains.forEach { domain ->
            ScenarioTrainingCatalog.levels.forEach { level ->
                assertEquals(2, ScenarioTrainingCatalog.challenges.count { it.domain == domain && it.level == level })
            }
        }
    }

    @Test
    fun scenarioIdsAreUniqueAndAnswersAreValid() {
        val scenarios = ScenarioTrainingCatalog.challenges
        assertEquals(scenarios.size, scenarios.map { it.id }.toSet().size)
        scenarios.forEach { scenario ->
            assertTrue(scenario.choices.size >= 3)
            assertTrue(scenario.correctIndex in scenario.choices.indices)
            assertTrue(scenario.hints.size >= 3)
            assertTrue(scenario.hints.all { it.isNotBlank() })
            assertTrue(scenario.explanation.isNotBlank())
            assertTrue(scenario.practicalTask.isNotBlank())
        }
    }

    @Test
    fun catalogContainsThirtyTwoScenariosWithThreeProgressiveHints() {
        assertEquals(32, ScenarioTrainingCatalog.challenges.size)
    }

    @Test
    fun everyScenarioIsScopedToAnAvailableDomainAndLevel() {
        ScenarioTrainingCatalog.challenges.forEach {
            assertTrue(it.domain in ScenarioTrainingCatalog.domains)
            assertTrue(it.level in ScenarioTrainingCatalog.levels)
            assertNotEquals("", it.scenario)
        }
    }
}
