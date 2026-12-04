package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class RedactionPreviewTest {
    @Test fun previewReportsWhenRawInputWasTruncatedAndDoesNotInspectBeyondLimit() {
        val outsideSecret = "password=outside-secret"
        val raw = "password=inside-secret " +
            "A".repeat(IncidentReportFormatter.MAX_RAW_INPUT_CHARS) + outsideSecret
        val preview = SensitiveDataRedactor.preview(
            rawInput = raw,
            analysis = "ملخص",
            includeRawInput = true
        )

        assertTrue(preview.rawInputTruncated)
        assertFalse(preview.redactedText.contains("inside-secret"))
        assertFalse(preview.redactedText.contains("outside-secret"))
        assertTrue(preview.redactedText.contains("[تم اقتطاع المعالجة عند 100,000 حرف]"))
    }
}
