package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class TermuxIntegrationTest {
    @Test fun exactAllowlistedCommandsBecomeFixedExecutableAndArguments() {
        val spec = TermuxCommandPolicy.prepare("  ip   addr show  ")
        assertNotNull(spec)
        assertEquals("ip addr show", spec!!.displayCommand)
        assertEquals("/data/data/com.termux/files/usr/bin/ip", spec.executablePath)
        assertArrayEquals(arrayOf("addr", "show"), spec.arguments)
    }

    @Test fun localPingIsRestrictedToLoopbackAndTwoPackets() {
        val spec = TermuxCommandPolicy.prepare("ping -c 2 127.0.0.1")
        assertNotNull(spec)
        assertArrayEquals(arrayOf("-c", "2", "127.0.0.1"), spec!!.arguments)
        assertNull(TermuxCommandPolicy.prepare("ping -c 4 192.168.1.1"))
    }

    @Test fun shellSyntaxAndExtraArgumentsAreNeverAccepted() {
        listOf(
            "ls; whoami",\n            "ls\\nwhoami",
            "ls && id",
            "ls /sdcard",
            "ls $(whoami)",
            "sudo id",
            "rm -rf test",
            "nmap -sV 127.0.0.1",
            "ip link set wlan0 down",
            "curl https://example.test"
        ).forEach { assertNull("Should reject: $it", TermuxCommandPolicy.prepare(it)) }
    }

    @Test fun commandNamesCannotOverrideFixedExecutablePaths() {
        assertNull(TermuxCommandPolicy.prepare("/tmp/ls -la"))
        assertNull(TermuxCommandPolicy.prepare("./pwd"))
    }

    @Test fun resultParserPreservesOutputExitCodeAndServiceErrors() {
        val result = TermuxResultParser.parseFields(
            stdout = "interface: lo",
            stderr = "warning",
            exitCode = 2,
            errorCode = 5,
            errorMessage = "service failed"
        )
        assertEquals("interface: lo", result.stdout)
        assertEquals("warning", result.stderr)
        assertEquals(2, result.exitCode)
        assertEquals(5, result.errorCode)
        assertTrue(result.toDisplayText().contains("رمز الخروج: 2"))
        assertTrue(result.toDisplayText().contains("service failed"))
    }

    @Test fun resultParserFormatsSuccessfulOutput() {
        val result = TermuxResultParser.parseFields("hello", "", 0, -1, "")
        assertTrue(result.toDisplayText().contains("hello"))
        assertTrue(result.toDisplayText().contains("رمز الخروج: 0"))
        assertFalse(result.toDisplayText().contains("رمز خطأ خدمة Termux"))
    }
}
