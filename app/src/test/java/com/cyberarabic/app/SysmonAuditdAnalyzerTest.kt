package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class SysmonAuditdAnalyzerTest {
    @Test fun sysmonXmlSummarizesProcessAndNetworkEventsAndKeyFields() {
        val output = """
            <Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>1</EventID></System>
            <EventData><Data Name="Image">C:\Windows\System32\svchost.exe</Data><Data Name="CommandLine">svchost.exe -k netsvcs</Data><Data Name="ParentImage">C:\Windows\System32\services.exe</Data></EventData></Event>
            <Event><System><Provider Name="Microsoft-Windows-Sysmon"/><EventID>3</EventID></System>
            <EventData><Data Name="Image">C:\Windows\System32\svchost.exe</Data><Data Name="DestinationIp">203.0.113.8</Data><Data Name="DestinationPort">443</Data></EventData></Event>
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل Windows Sysmon"))
        assertTrue(result.contains("Event ID 1"))
        assertTrue(result.contains("Event ID 3"))
        assertTrue(result.contains("svchost.exe"))
        assertTrue(result.contains("203.0.113.8"))
        assertTrue(result.contains("لا يعني وحده وجود سلوك خبيث"))
    }

    @Test fun auditdOutputGroupsAuthenticationExecutionAndDeniedEvents() {
        val output = """
            type=USER_AUTH msg=audit(1700000000.001:100): pid=500 uid=0 auid=1000 addr=198.51.100.9 res=failed
            type=USER_LOGIN msg=audit(1700000001.001:101): pid=500 uid=0 auid=1000 addr=198.51.100.9 res=success
            type=EXECVE msg=audit(1700000002.001:102): argc=2 a0="id" a1="-a"
            type=SYSCALL msg=audit(1700000003.001:103): arch=c000003e syscall=59 success=no exit=-13 exe="/usr/bin/id"
            type=AVC msg=audit(1700000004.001:104): avc: denied { read } for pid=500 comm="cat"
        """.trimIndent()

        val result = SecurityLogAnalyzer.analyze(output) ?: error("Expected auditd analysis")
        assertTrue(result.contains("تحليل سجلات Linux auditd"))
        assertTrue(result.contains("USER_AUTH: 1"))
        assertTrue(result.contains("EXECVE: 1"))
        assertTrue(result.contains("SYSCALL: 1"))
        assertTrue(result.contains("AVC: 1"))
        assertTrue(result.contains("نتائج فشل/رفض ظاهرة: 2"))
        assertTrue(result.contains("198.51.100.9"))
        assertTrue(result.contains("لا يعني تلقائياً هجوماً"))
    }

    @Test fun unrelatedLogsDoNotTriggerSysmonOrAuditdAnalysis() {
        assertNull(SecurityLogAnalyzer.analyze("application started successfully"))
    }
}
