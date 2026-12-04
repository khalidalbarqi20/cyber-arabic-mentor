package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class ResultAnalyzerStructuredTest {
    @Test fun rejectsOversizedDiagnosticInputBeforeParsing() {
        val result = ResultAnalyzer.analyze("x".repeat(IncidentTimelineAnalyzer.MAX_INPUT_CHARS + 1))
        assertTrue(result.contains("1,000,000"))
        assertTrue(result.contains("قسّم السجل"))
    }

    @Test fun nmapOutputSummarizesPortStatesWithoutCallingOpenPortsVulnerable() {
        val output = """
            Nmap scan report for 192.168.1.10
            PORT     STATE     SERVICE VERSION
            22/tcp   open      ssh     OpenSSH 9.0
            80/tcp   closed    http
            443/tcp  filtered  https
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل مخرجات Nmap"))
        assertTrue(result.contains("مفتوحة: 1"))
        assertTrue(result.contains("مغلقة: 1"))
        assertTrue(result.contains("مفلترة/غير محسومة: 1"))
        assertTrue(result.contains("المنفذ المفتوح وحده لا يثبت وجود ثغرة"))
    }

    @Test fun pingOutputReportsPacketLossAndRoundTripTimes() {
        val output = """
            4 packets transmitted, 3 received, 25% packet loss, time 3003ms
            rtt min/avg/max/mdev = 2.100/10.500/30.000/4.200 ms
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل نتيجة Ping"))
        assertTrue(result.contains("25.0%"))
        assertTrue(result.contains("10.500"))
        assertTrue(result.contains("لا يوجد حد واحد يصلح"))
    }

    @Test fun zeroPingResponsesAreNotInterpretedAsProofThatHostIsDown() {
        val result = ResultAnalyzer.analyze("4 packets transmitted, 0 received, 100% packet loss")
        assertTrue(result.contains("لم تصل أي استجابة"))
        assertTrue(result.contains("لا يثبت أن الجهاز متوقف"))
    }

    @Test fun ipAddressOutputAssociatesAddressesWithInterfacesAndDefaultRoute() {
        val output = """
            1: lo: <LOOPBACK,UP> mtu 65536 state UNKNOWN
                inet 127.0.0.1/8 scope host lo
            2: wlan0: <BROADCAST,MULTICAST,UP> mtu 1500 state UP
                inet 192.168.1.20/24 brd 192.168.1.255 scope global wlan0
            default via 192.168.1.1 dev wlan0 proto dhcp
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل عناوين وواجهات IP"))
        assertTrue(result.contains("wlan0 (UP)"))
        assertTrue(result.contains("192.168.1.20/24"))
        assertTrue(result.contains("192.168.1.1"))
    }

    @Test fun httpStatusCodesAreClassifiedByProtocolClass() {
        val output = """
            HTTP/2 200 OK
            HTTP/1.1 404 Not Found
            HTTP/1.1 503 Service Unavailable
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل استجابة HTTP"))
        assertTrue(result.contains("نجاح على مستوى HTTP"))
        assertTrue(result.contains("مشكلة في الطلب أو الصلاحية أو المورد"))
        assertTrue(result.contains("خطأ من جهة الخادم"))
    }

    @Test fun listeningSocketsDistinguishLoopbackFromAllLocalInterfaces() {
        val output = """
            Netid State  Recv-Q Send-Q Local Address:Port Peer Address:Port
            tcp   LISTEN 0      128    127.0.0.1:8080    0.0.0.0:*
            tcp   LISTEN 0      128    0.0.0.0:22        0.0.0.0:*
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل مقابس الاستماع"))
        assertTrue(result.contains("محلي على loopback"))
        assertTrue(result.contains("مرتبط بكل الواجهات المحلية"))
        assertTrue(result.contains("لا يثبت وحده أن المنفذ قابل للوصول من الإنترنت"))
    }

    @Test fun unknownTextStillReturnsConservativeFallback() {
        val result = ResultAnalyzer.analyze("custom application output: state=green")
        assertTrue(result.contains("لم أتعرف على نمط خطأ معروف"))
        assertTrue(result.contains("لا يعني أن النتيجة سليمة"))
    }
}
