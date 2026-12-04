package com.cyberarabic.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CyberRangeCatalogTest {
    @Test
    fun missionHasSixUniqueGuidedSteps() {
        assertEquals(6, CyberRangeCatalog.missionIds.size)
        assertEquals(CyberRangeCatalog.missionIds.size, CyberRangeCatalog.missionIds.toSet().size)
    }

    @Test
    fun everyMissionCommandIsInTheExactTermuxAllowlist() {
        assertTrue(
            CyberRangeCatalog.missionCommands.all { command ->
                TermuxCommandPolicy.allowedCommands().contains(command)
            }
        )
    }
}
