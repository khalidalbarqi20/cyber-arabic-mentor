package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class SecurityLogAnalyzerTest {
    @Test fun windowsSecurityEventsAreCountedAndFlaggedForContextualReview() {
        val output = """
            Event ID: 4625
            Source Network Address: 203.0.113.5
            Event ID: 4625
            Event ID: 4624
            Event ID: 1102
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل Windows Security Event Logs"))
        assertTrue(result.contains("Event ID 4625"))
        assertTrue(result.contains("محاولة تسجيل دخول فاشلة: 2"))
        assertTrue(result.contains("مسح سجل تدقيق الأمان: 1"))
        assertTrue(result.contains("203.0.113.5"))
        assertTrue(result.contains("لا يكفي منفرداً لإثبات اختراق"))
    }

    @Test fun linuxSshAndSudoLogsAreSummarizedWithoutAssumingCompromise() {
        val output = """
            Dec 04 10:00:01 host sshd[100]: Failed password for invalid user admin from 198.51.100.7 port 22 ssh2
            Dec 04 10:00:03 host sshd[100]: Failed password for root from 198.51.100.7 port 22 ssh2
            Dec 04 10:01:01 host sshd[101]: Accepted publickey for operator from 192.0.2.10 port 22 ssh2
            Dec 04 10:02:01 host sudo: operator : TTY=pts/0 ; COMMAND=/usr/bin/apt update
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل سجلات المصادقة في Linux"))
        assertTrue(result.contains("الفاشلة/المرفوضة: 2"))
        assertTrue(result.contains("المقبولة: 1"))
        assertTrue(result.contains("أسطر sudo: 1"))
        assertTrue(result.contains("198.51.100.7"))
        assertTrue(result.contains("اربط التوقيت والحساب والمصدر"))
    }

    @Test fun suricataEveAlertsAreGroupedBySeverityAndSignature() {
        val output = """
            {"timestamp":"2026-12-04T10:00:00Z","event_type":"alert","src_ip":"10.0.0.2","dest_ip":"198.51.100.5","dest_port":443,"proto":"TCP","alert":{"signature":"ET SCAN Possible Scan","severity":2}}
            {"timestamp":"2026-12-04T10:00:01Z","event_type":"alert","src_ip":"10.0.0.3","dest_ip":"198.51.100.5","dest_port":443,"proto":"TCP","alert":{"signature":"Suspicious TLS Pattern","severity":1}}
        """.trimIndent()

        val result = SecurityLogAnalyzer.analyze(output) ?: error("Expected Suricata analysis")
        assertTrue(result.contains("تحليل تنبيهات Suricata EVE"))
        assertTrue(result.contains("عدد التنبيهات: 2"))
        assertTrue(result.contains("عالية (1): 1"))
        assertTrue(result.contains("متوسطة (2): 1"))
        assertTrue(result.contains("ET SCAN Possible Scan"))
        assertTrue(result.contains("لا يثبت وحده نجاح اختراق"))
    }

    @Test fun unrelatedTextDoesNotTriggerSecurityLogParser() {
        assertNull(SecurityLogAnalyzer.analyze("ordinary application status=ready"))
    }
}
