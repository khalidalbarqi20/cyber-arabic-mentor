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


    @Test fun sysmonUtcTimeEventsJoinTimelineWithProcessAndNetworkContext() {
        val output = """
            <Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>1</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:00:00.000</Data><Data Name="Image">C:\\Windows\\System32\\cmd.exe</Data><Data Name="ParentImage">C:\\Windows\\explorer.exe</Data></EventData></Event>
            <Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>3</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:01:00.000</Data><Data Name="DestinationIp">203.0.113.25</Data></EventData></Event>
        """.trimIndent()

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected Sysmon timeline")
        assertTrue(result.contains("Sysmon"))
        assertTrue(result.contains("Event ID 1 (إنشاء عملية)"))
        assertTrue(result.contains("Event ID 3 (اتصال شبكة)"))
        assertTrue(result.contains("cmd.exe"))
        assertTrue(result.contains("explorer.exe"))
        assertTrue(result.contains("203.0.113.25"))
        assertTrue(result.contains("الأحداث المرتبة زمنياً: 2"))
    }


    @Test fun invalidSysmonSystemTimeFallsBackToValidUtcTime() {
        val output = """
            <Event><System><Provider Name="Microsoft-Windows-Sysmon"/><TimeCreated SystemTime="not-a-time"/><EventID>1</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:00:00.000</Data></EventData></Event>
            <Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>3</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:01:00.000</Data></EventData></Event>
        """.trimIndent()

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected fallback to UtcTime")
        assertTrue(result.contains("الأحداث المعروضة: 2"))
        assertTrue(result.contains("إنشاء عملية"))
        assertTrue(result.contains("اتصال شبكة"))
    }

    @Test fun oversizedInputIsTruncatedBeforeTimelineParsing() {
        val first = """<Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>1</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:00:00.000</Data></EventData></Event>"""
        val second = """<Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>3</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:01:00.000</Data></EventData></Event>"""
        val afterLimit = """<Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>25</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:02:00.000</Data></EventData></Event>"""
        val raw = first + second + "X".repeat(IncidentTimelineAnalyzer.MAX_INPUT_CHARS) + afterLimit

        val result = IncidentTimelineAnalyzer.analyze(raw) ?: error("Expected timeline from bounded prefix")
        assertTrue(result.contains("تم اقتطاع الإدخال بعد 1,000,000 حرف"))
        assertFalse(result.contains("Event ID 25"))
    }

    @Test fun timelineOutputNeverDisplaysMoreThanConfiguredEventLimit() {
        val event = """<Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>1</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:00:00.000</Data></EventData></Event>"""
        val raw = (1..(IncidentTimelineAnalyzer.MAX_EVENTS_PER_SOURCE + 5)).joinToString("\\n") { event }

        val result = IncidentTimelineAnalyzer.analyze(raw) ?: error("Expected bounded timeline")
        assertTrue(result.contains("الأحداث المعروضة: 100"))
        assertEquals(IncidentTimelineAnalyzer.MAX_DISPLAYED_EVENTS, Regex("Event ID 1").findAll(result).count())
    }


    @Test fun parserCapsEventsPerSourceBeforeSortingAndDisplay() {
        val ordinary = """<Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>1</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:00:00.000</Data></EventData></Event>"""
        val beyondCap = """<Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>25</EventID></System><EventData><Data Name="UtcTime">2026-12-04 11:00:00.000</Data></EventData></Event>"""
        val raw = (1..IncidentTimelineAnalyzer.MAX_EVENTS_PER_SOURCE).joinToString("\\n") { ordinary } + "\\n" + beyondCap

        val result = IncidentTimelineAnalyzer.analyze(raw) ?: error("Expected capped timeline")
        assertTrue(result.contains("الأحداث المعروضة: 100"))
        assertFalse(result.contains("Event ID 25"))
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
