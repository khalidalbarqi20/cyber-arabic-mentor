package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class IncidentTimelineAnalyzerTest {
    @Test fun mixedWindowsSuricataAndAuditdLogsProduceOrderedTimeline() {
        val output = """
            <Event><System><Provider Name="Microsoft-Windows-Security-Auditing"/><TimeCreated SystemTime="2026-12-04T10:00:00.0000000Z"/><EventID>4625</EventID></System><EventData><Data Name="IpAddress">203.0.113.9</Data></EventData></Event>
            {"timestamp":"2026-12-04T10:01:00.000000+0000","event_type":"alert","src_ip":"203.0.113.9","dest_ip":"192.0.2.20","alert":{"signature":"Test signature","severity":2}}
            type=USER_AUTH msg=audit(1796378520.000:100): pid=500 uid=0 addr=203.0.113.9 res=failed
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("خط زمني محلي للأحداث الأمنية"))
        assertTrue(result.contains("Windows"))
        assertTrue(result.contains("Suricata"))
        assertTrue(result.contains("Linux auditd"))
        assertTrue(result.contains("Event ID 4625"))
        assertTrue(result.contains("Test signature"))
        assertTrue(result.contains("serial 100"))
        assertTrue(result.contains("203.0.113.9"))
        assertTrue(result.contains("مؤشرات مشتركة ظهرت في أكثر من سجل"))
        assertTrue(result.contains("لا يثبت أنها جزء من حادث واحد"))
    }

    @Test fun singleTimestampedEventFallsBackToItsSpecificAnalyzer() {
        val output = """
            <Event><System><Provider Name="Microsoft-Windows-Security-Auditing"/><TimeCreated SystemTime="2026-12-04T10:00:00.000Z"/><EventID>4625</EventID></System></Event>
        """.trimIndent()

        assertNull(IncidentTimelineAnalyzer.analyze(output))
        assertTrue(ResultAnalyzer.analyze(output).contains("Windows Security Event Logs"))
    }

    @Test fun auditdSerialRecordsAreGroupedAsOneEvent() {
        val output = """
            type=USER_AUTH msg=audit(1796378520.000:100): pid=500 res=failed
            type=SYSCALL msg=audit(1796378520.000:100): pid=500 success=no
            type=USER_LOGIN msg=audit(1796378580.000:101): pid=500 res=success
        """.trimIndent()

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected grouped auditd timeline")
        assertTrue(result.contains("الأحداث المرتبة زمنياً: 2"))
        assertTrue(result.contains("serial 100"))
        assertTrue(result.contains("USER_AUTH/SYSCALL"))
    }
}
