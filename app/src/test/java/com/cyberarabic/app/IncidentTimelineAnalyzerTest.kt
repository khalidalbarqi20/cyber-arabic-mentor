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
        val raw = (1..(IncidentTimelineAnalyzer.MAX_EVENTS_PER_SOURCE + 5)).joinToString("\n") { event }

        val result = IncidentTimelineAnalyzer.analyze(raw) ?: error("Expected bounded timeline")
        assertTrue(result.contains("الأحداث المعروضة: 100"))
        assertEquals(IncidentTimelineAnalyzer.MAX_DISPLAYED_EVENTS, Regex("Event ID 1").findAll(result).count())
    }


    @Test fun parserCapsEventsPerSourceBeforeSortingAndDisplay() {
        val ordinary = """<Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>1</EventID></System><EventData><Data Name="UtcTime">2026-12-04 10:00:00.000</Data></EventData></Event>"""
        val beyondCap = """<Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>25</EventID></System><EventData><Data Name="UtcTime">2026-12-04 11:00:00.000</Data></EventData></Event>"""
        val raw = (1..IncidentTimelineAnalyzer.MAX_EVENTS_PER_SOURCE).joinToString("\n") { ordinary } + "\n" + beyondCap

        val result = IncidentTimelineAnalyzer.analyze(raw) ?: error("Expected capped timeline")
        assertTrue(result.contains("الأحداث المعروضة: 100"))
        assertFalse(result.contains("Event ID 25"))
    }


    @Test fun suricataAlertIncludesValidatedNetworkFlowContext() {
        val output = """{"timestamp":"2026-12-04T10:01:00.000Z","event_type":"alert","src_ip":"192.0.2.10","src_port":51514,"dest_ip":"198.51.100.20","dest_port":443,"proto":"TCP","app_proto":"tls","flow_id":123456789,"alert":{"signature":"Suspicious TLS pattern","category":"Potentially Bad Traffic","severity":2,"action":"allowed"}}""" + "\n" +
            """{"timestamp":"2026-12-04T10:02:00.000Z","event_type":"alert","src_ip":"192.0.2.10","dest_ip":"198.51.100.20","src_port":70000,"dest_port":0,"proto":"TCP","alert":{"signature":"Second alert","severity":1}}"""

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected Suricata timeline")
        assertTrue(result.contains("Suspicious TLS pattern"))
        assertTrue(result.contains("الفئة: Potentially Bad Traffic"))
        assertTrue(result.contains("الإجراء: allowed"))
        assertTrue(result.contains("البروتوكول: TCP"))
        assertTrue(result.contains("بروتوكول التطبيق: tls"))
        assertTrue(result.contains("192.0.2.10:51514"))
        assertTrue(result.contains("198.51.100.20:443"))
        assertTrue(result.contains("Flow ID: 123456789"))
        assertFalse(result.contains(":70000"))
        assertFalse(result.contains("198.51.100.20:0"))
    }

    @Test fun suricataAlertBoundsUntrustedTextFieldsAndDropsInvalidSeverity() {
        val longSignature = "X".repeat(300)
        val output = """{"timestamp":"2026-12-04T10:01:00.000Z","event_type":"alert","alert":{"signature":"$longSignature","severity":99}}""" + "\n" +
            """{"timestamp":"2026-12-04T10:02:00.000Z","event_type":"alert","alert":{"signature":"Second alert","severity":1}}"""

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected Suricata timeline")
        assertTrue(result.contains("Second alert"))
        assertFalse(result.contains("severity 99"))
        assertFalse(result.contains("X".repeat(181)))
    }


    @Test fun suricataDnsHttpAndTlsEventsJoinTimelineWithoutExposingFullHttpUrl() {
        val output = listOf(
            """{"timestamp":"2026-12-04T10:01:00.000Z","event_type":"dns","src_ip":"192.0.2.10","dest_ip":"192.0.2.53","proto":"UDP","dns":{"rrname":"updates.example.test","rrtype":"A","rcode":"NOERROR"}}""",
            """{"timestamp":"2026-12-04T10:02:00.000Z","event_type":"http","src_ip":"192.0.2.10","dest_ip":"198.51.100.20","dest_port":80,"proto":"TCP","app_proto":"http","http":{"hostname":"portal.example.test","url":"/login?token=do-not-print","http_method":"GET","status":200}}""",
            """{"timestamp":"2026-12-04T10:03:00.000Z","event_type":"tls","src_ip":"192.0.2.10","dest_ip":"198.51.100.30","dest_port":443,"proto":"TCP","app_proto":"tls","tls":{"sni":"secure.example.test","version":"TLS 1.3"}}"""
        ).joinToString("\n")

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected Suricata protocol timeline")
        assertTrue(result.contains("استعلام DNS"))
        assertTrue(result.contains("updates.example.test"))
        assertTrue(result.contains("نوع السجل: A"))
        assertTrue(result.contains("رمز الاستجابة: NOERROR"))
        assertTrue(result.contains("طلب HTTP"))
        assertTrue(result.contains("portal.example.test"))
        assertTrue(result.contains("الطريقة: GET"))
        assertTrue(result.contains("الحالة: 200"))
        assertTrue(result.contains("جلسة TLS"))
        assertTrue(result.contains("secure.example.test"))
        assertTrue(result.contains("الإصدار: TLS 1.3"))
        assertFalse(result.contains("do-not-print"))
    }

    @Test fun suricataProtocolEventFieldsAreBoundedAndUnknownEventTypesIgnored() {
        val longDomain = "d".repeat(300) + ".example"
        val output = listOf(
            """{"timestamp":"2026-12-04T10:01:00.000Z","event_type":"dns","dns":{"rrname":"$longDomain","rrtype":"A"}}""",
            """{"timestamp":"2026-12-04T10:02:00.000Z","event_type":"flow","flow":{"pkts_toserver":10}}""",
            """{"timestamp":"2026-12-04T10:03:00.000Z","event_type":"tls","tls":{"sni":"valid.example","version":"TLS 1.3"}}"""
        ).joinToString("\n")

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected supported protocol events")
        assertTrue(result.contains("valid.example"))
        assertFalse(result.contains("d".repeat(254)))
        assertFalse(result.contains("flow"))
    }

    @Test fun suricataFlowEventsAddBoundedTrafficCountersAndState() {
        val output = listOf(
            """{"timestamp":"2026-12-04T10:04:00.000Z","event_type":"flow","src_ip":"192.0.2.10","src_port":51514,"dest_ip":"198.51.100.20","dest_port":443,"proto":"TCP","app_proto":"tls","flow_id":987654321,"flow":{"state":"established","reason":"timeout","pkts_toserver":12,"pkts_toclient":18,"bytes_toserver":2048,"bytes_toclient":8192}}""",
            """{"timestamp":"2026-12-04T10:05:00.000Z","event_type":"alert","alert":{"signature":"Follow-up alert","severity":2}}"""
        ).joinToString("\n")

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected Suricata flow timeline")
        assertTrue(result.contains("تدفق شبكة"))
        assertTrue(result.contains("الحالة: established"))
        assertTrue(result.contains("سبب الإنهاء: timeout"))
        assertTrue(result.contains("حزم إلى الخادم: 12"))
        assertTrue(result.contains("حزم إلى العميل: 18"))
        assertTrue(result.contains("بايتات إلى الخادم: 2048"))
        assertTrue(result.contains("بايتات إلى العميل: 8192"))
        assertTrue(result.contains("Flow ID: 987654321"))
        assertTrue(result.contains("192.0.2.10:51514"))
        assertTrue(result.contains("198.51.100.20:443"))
    }

    @Test fun suricataFlowCountersRejectNegativeAndOverflowValues() {
        val output = listOf(
            """{"timestamp":"2026-12-04T10:04:00.000Z","event_type":"flow","flow":{"pkts_toserver":-1,"pkts_toclient":999999999999999999999999,"bytes_toserver":"not-a-number","bytes_toclient":0}}""",
            """{"timestamp":"2026-12-04T10:05:00.000Z","event_type":"tls","tls":{"sni":"valid.example","version":"TLS 1.3"}}"""
        ).joinToString("\n")

        val result = IncidentTimelineAnalyzer.analyze(output) ?: error("Expected bounded Suricata flow timeline")
        assertTrue(result.contains("بايتات إلى العميل: 0"))
        assertFalse(result.contains("حزم إلى الخادم: -1"))
        assertFalse(result.contains("999999999999999999999999"))
        assertFalse(result.contains("بايتات إلى الخادم:"))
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
