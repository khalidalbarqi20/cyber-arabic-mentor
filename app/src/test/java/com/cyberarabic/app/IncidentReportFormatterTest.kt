package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class IncidentReportFormatterTest {

    @Test fun integrityFooterIsIncludedByDefault() {
        val report = IncidentReportFormatter.format("log", "analysis", false, 0L)
        assertTrue(report.contains("## بصمة سلامة المحتوى (SHA-256)"))
        assertTrue(IncidentReportIntegrity.verify(report))
    }

    @Test fun integrityFooterCanBeOmittedExplicitly() {
        val report = IncidentReportFormatter.format(
            rawInput = "log",
            analysis = "analysis",
            includeRawInput = false,
            generatedAtMillis = 0L,
            includeIntegrityFooter = false
        )
        assertFalse(report.contains("## بصمة سلامة المحتوى (SHA-256)"))
        assertFalse(IncidentReportIntegrity.verify(report))
    }

    @Test fun rawInputIsExcludedByDefault() {
        val raw = "password=do-not-export"
        val report = IncidentReportFormatter.format(raw, "نتيجة التحليل", false, 0L)

        assertTrue(report.contains("نتيجة التحليل"))
        assertFalse(report.contains(raw))
        assertTrue(report.contains("لم يُضمّن النص الأصلي"))
        assertTrue(report.contains("1970-01-01 00:00:00 UTC"))
    }

    @Test fun rawInputCanBeIncludedWithSafeMarkdownFence() {
        val tick = 96.toChar().toString()
        val raw = "line one\n" + tick.repeat(3) + "text\nsecret-like sample\n" + tick.repeat(3)
        val report = IncidentReportFormatter.format(raw, "تحليل محلي", true, 0L)

        assertTrue(report.contains(raw))
        assertTrue(report.contains(tick.repeat(4)))
        assertTrue(report.contains("راجع التقرير قبل مشاركته"))
    }


    @Test fun redactedExportMasksRawInputAndAnalysis() {
        val raw = "password=top-secret from 192.168.1.20 analyst@example.com"
        val analysis = "اتصال من 192.168.1.20"
        val report = IncidentReportFormatter.format(
            rawInput = raw,
            analysis = analysis,
            includeRawInput = true,
            generatedAtMillis = 0L,
            redactSensitive = true
        )

        assertFalse(report.contains("top-secret"))
        assertFalse(report.contains("192.168.1.20"))
        assertFalse(report.contains("analyst@example.com"))
        assertTrue(report.contains("[REDACTED]"))
        assertTrue(report.contains("إخفاء آلي محلي"))
        assertTrue(report.contains("راجع التقرير يدوياً"))
    }

    @Test fun redactionCanBeDisabledExplicitly() {
        val raw = "password=top-secret"
        val report = IncidentReportFormatter.format(
            rawInput = raw,
            analysis = "نتيجة",
            includeRawInput = true,
            generatedAtMillis = 0L,
            redactSensitive = false
        )
        assertTrue(report.contains("top-secret"))
        assertTrue(report.contains("لم يُفعّل الإخفاء الآلي"))
    }

    @Test fun includedRawInputIsBoundedToOneHundredThousandCharacters() {
        val raw = "A".repeat(IncidentReportFormatter.MAX_RAW_INPUT_CHARS + 1)
        val report = IncidentReportFormatter.format(raw, "نتيجة", true, 0L)

        assertTrue(report.contains("تم اقتطاع النص الأصلي عند 100000 حرف"))
        assertFalse(report.contains(raw))
    }
}
