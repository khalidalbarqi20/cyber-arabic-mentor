package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class SensitiveDataRedactorTest {
    @Test fun masksIpv4EmailAndMacAddresses() {
        val result = SensitiveDataRedactor.redact(
            "src=192.168.1.25 user=analyst@example.com mac=AA:BB:CC:DD:EE:FF"
        )
        assertFalse(result.text.contains("192.168.1.25"))
        assertFalse(result.text.contains("analyst@example.com"))
        assertFalse(result.text.contains("AA:BB:CC:DD:EE:FF"))
        assertEquals(3, result.redactionCount)
        assertTrue(result.categories.contains("عناوين IPv4"))
    }

    @Test fun masksBearerAndPasswordValuesWithoutRemovingFieldNames() {
        val result = SensitiveDataRedactor.redact(
            """Authorization: Bearer abc.def.ghi password="my-secret" api_key=sk_test_123"""
        )
        assertFalse(result.text.contains("abc.def.ghi"))
        assertFalse(result.text.contains("my-secret"))
        assertFalse(result.text.contains("sk_test_123"))
        assertTrue(result.text.contains("Authorization: Bearer [REDACTED]"))
        assertTrue(result.text.contains("password="))
    }

    @Test fun masksCommonProviderTokensAndUrlCredentials() {
        val result = SensitiveDataRedactor.redact(
            "ghp_123456789012345678901234 https://admin:secret@example.test/path AKIA1234567890ABCDEF"
        )
        assertFalse(result.text.contains("ghp_123456789012345678901234"))
        assertFalse(result.text.contains("admin:secret"))
        assertFalse(result.text.contains("AKIA1234567890ABCDEF"))
    }

    @Test fun leavesOrdinaryDiagnosticTextReadable() {
        val source = "TCP 443 is open; request returned HTTP 200."
        val result = SensitiveDataRedactor.redact(source)
        assertEquals(source, result.text)
        assertEquals(0, result.redactionCount)
    }
}
