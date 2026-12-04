package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class IncidentReportRedactionBoundaryTest {
    @Test fun oversizedRawInputIsBoundedBeforeRedaction() {
        val secretAfterLimit = "password=must-not-be-processed"
        val raw = "A".repeat(IncidentReportFormatter.MAX_RAW_INPUT_CHARS) + secretAfterLimit
        val report = IncidentReportFormatter.format(
            rawInput = raw,
            analysis = "ملخص",
            includeRawInput = true,
            generatedAtMillis = 0L,
            redactSensitive = true
        )

        assertTrue(report.contains("تم اقتطاع النص الأصلي عند 100000 حرف"))
        assertFalse(report.contains(secretAfterLimit))
        assertTrue(report.contains("إخفاء محلي: 0 عنصر/عناصر"))
    }
}
