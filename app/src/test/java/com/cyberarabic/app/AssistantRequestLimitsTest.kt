package com.cyberarabic.app

import java.io.ByteArrayInputStream
import org.junit.Assert.*
import org.junit.Test

class AssistantRequestLimitsTest {
    @Test fun acceptsContextWithinPerMessageAndTotalLimits() {
        assertNull(AssistantRequestLimits.validateMessages(listOf("a".repeat(12_000), "b".repeat(12_000))))
        assertNull(AssistantRequestLimits.validateMessages(emptyList()))
    }

    @Test fun rejectsOversizedIndividualMessageAndConversationContext() {
        assertNotNull(AssistantRequestLimits.validateMessages(listOf("x".repeat(12_001))))
        assertNotNull(AssistantRequestLimits.validateMessages(List(5) { "x".repeat(10_000) }))
    }

    @Test fun readsUtf8ResponseWithinConfiguredByteLimit() {
        val value = "استجابة عربية"
        assertEquals(value, AssistantRequestLimits.readBoundedUtf8(ByteArrayInputStream(value.toByteArray(Charsets.UTF_8))))
    }

    @Test fun rejectsResponseLargerThanConfiguredByteLimit() {
        val input = ByteArrayInputStream(ByteArray(11))
        val error = runCatching { AssistantRequestLimits.readBoundedUtf8(input, 10) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
