package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class NetworkOutputAnalyzerTest {
    @Test fun nslookupOutputShowsResolverNameAndAnswerAddress() {
        val output = """
            Server: 192.168.1.1
            Address: 192.168.1.1#53

            Non-authoritative answer:
            Name: example.com
            Address: 93.184.216.34
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل استعلام DNS"))
        assertTrue(result.contains("192.168.1.1"))
        assertTrue(result.contains("example.com A/AAAA 93.184.216.34"))
    }

    @Test fun digNxdomainIsExplainedWithoutClaimingTheSiteIsDown() {
        val output = """
            ;; ->>HEADER<<- opcode: QUERY, status: NXDOMAIN, id: 1234
            ;; SERVER: 1.1.1.1#53
            ;; ANSWER SECTION:
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("NXDOMAIN"))
        assertTrue(result.contains("لا يثبت وحده أن الموقع متوقف"))
    }

    @Test fun tracerouteTimeoutsAreNotTreatedAsProofOfBrokenRoute() {
        val output = """
            traceroute to example.com (93.184.216.34), 3 hops max
            1  192.168.1.1  1.0 ms  1.1 ms  1.2 ms
            2  * * *
            3  10.0.0.1  8.0 ms  8.1 ms  8.2 ms
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل مسار Traceroute"))
        assertTrue(result.contains("القفزات الظاهرة: 3"))
        assertTrue(result.contains("بها مهلة/لا استجابة: 1"))
        assertTrue(result.contains("لا تثبت انقطاع المسار"))
    }

    @Test fun windowsIpconfigSummarizesAddressGatewayDnsAndDhcp() {
        val output = """
            Wireless LAN adapter Wi-Fi:
               DHCP Enabled. . . . . . . . . . . : Yes
               IPv4 Address. . . . . . . . . . . : 192.168.1.25
               Subnet Mask . . . . . . . . . . . : 255.255.255.0
               Default Gateway . . . . . . . . . : 192.168.1.1
               DNS Servers . . . . . . . . . . . : 192.168.1.1
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل إعدادات ipconfig"))
        assertTrue(result.contains("192.168.1.25"))
        assertTrue(result.contains("255.255.255.0"))
        assertTrue(result.contains("192.168.1.1"))
        assertTrue(result.contains("DHCP: مفعّل"))
    }

    @Test fun windowsNetstatDistinguishesLoopbackAndAllInterfaceListeners() {
        val output = """
            Proto  Local Address          Foreign Address        State           PID
            TCP    127.0.0.1:8080         0.0.0.0:0              LISTENING       1234
            TCP    0.0.0.0:445            0.0.0.0:0              LISTENING       4
            TCP    192.168.1.25:51515    93.184.216.34:443      ESTABLISHED     4567
        """.trimIndent()

        val result = ResultAnalyzer.analyze(output)
        assertTrue(result.contains("تحليل netstat -ano"))
        assertTrue(result.contains("LISTENING: 2"))
        assertTrue(result.contains("محلي على loopback"))
        assertTrue(result.contains("مرتبط بكل الواجهات المحلية"))
        assertTrue(result.contains("PID 4"))
    }
}
