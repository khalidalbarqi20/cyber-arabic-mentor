package com.cyberarabic.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AssistantHistoryLimitsTest {
    @Test fun keepsOnlyMostRecentHundredMessages() {
        val messages = (1..125).toList()
        val retained = AssistantHistoryLimits.retainRecent(messages)
        assertEquals(100, retained.size)
        assertEquals(26, retained.first())
        assertEquals(125, retained.last())
    }

    @Test fun preservesShortHistoriesWithoutReordering() {
        val messages = listOf("user", "assistant", "user")
        assertEquals(messages, AssistantHistoryLimits.retainRecent(messages))
    }
}
