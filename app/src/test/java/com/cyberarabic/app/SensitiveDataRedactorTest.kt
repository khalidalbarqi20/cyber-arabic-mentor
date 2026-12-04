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

    @Test fun masksQuotedSecretValuesContainingSpaces() {
        val result = SensitiveDataRedactor.redact(
            """{"password": "two words secret", "api_key": "multi word key", token='quoted token value'}"""
        )
        assertFalse(result.text.contains("two words secret"))
        assertFalse(result.text.contains("multi word key"))
        assertFalse(result.text.contains("quoted token value"))
        assertEquals(3, result.categoryCounts["كلمات مرور ومفاتيح"])
    }

    @Test fun masksCommonProviderTokensAndUrlCredentials() {
        val result = SensitiveDataRedactor.redact(
            "ghp_123456789012345678901234 https://admin:secret@example.test/path AKIA1234567890ABCDEF"
        )
        assertFalse(result.text.contains("ghp_123456789012345678901234"))
        assertFalse(result.text.contains("admin:secret"))
        assertFalse(result.text.contains("AKIA1234567890ABCDEF"))
    }


    @Test fun redactionResultReportsCountsByCategory() {
        val result = SensitiveDataRedactor.redact(
            "ip=10.0.0.1 email=person@example.com password=secret"
        )
        assertEquals(3, result.redactionCount)
        assertEquals(1, result.categoryCounts["عناوين IPv4"])
        assertEquals(1, result.categoryCounts["عناوين بريد"])
        assertEquals(1, result.categoryCounts["كلمات مرور ومفاتيح"])
    }

    @Test fun previewContainsOnlyRedactedContentAndReportsCategories() {
        val preview = SensitiveDataRedactor.preview(
            rawInput = "password=private-value from 192.168.10.20",
            analysis = "اتصال من 192.168.10.20",
            includeRawInput = true
        )
        assertFalse(preview.redactedText.contains("private-value"))
        assertFalse(preview.redactedText.contains("192.168.10.20"))
        assertTrue(preview.redactedText.contains("[REDACTED]"))
        assertTrue(preview.redactionCount >= 2)
        assertTrue(preview.categoryCounts.containsKey("كلمات مرور ومفاتيح"))
    }

    @Test fun previewOmitsRawInputWhenNotSelected() {
        val preview = SensitiveDataRedactor.preview(
            rawInput = "password=private-value",
            analysis = "تحليل محلي",
            includeRawInput = false
        )
        assertFalse(preview.redactedText.contains("private-value"))
        assertTrue(preview.redactedText.contains("لم يتم تضمين النص الأصلي"))
        assertEquals(0, preview.redactionCount)
    }


    @Test fun previewReservesSpaceForRawExcerptEvenWhenAnalysisIsLong() {
        val preview = SensitiveDataRedactor.preview(
            rawInput = "password=raw-secret",
            analysis = "تحليل طويل ".repeat(200),
            includeRawInput = true
        )
        assertTrue(preview.redactedText.contains("النص الأصلي بعد الإخفاء"))
        assertFalse(preview.redactedText.contains("raw-secret"))
        assertTrue(preview.redactedText.contains("[REDACTED]"))
        assertTrue(preview.redactedText.length < 1600)
    }


    @Test fun masksJwtTokensWithoutMaskingAdjacentLabels() {
        val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTYifQ.signatureValue123"
        val result = SensitiveDataRedactor.redact("Authorization: $jwt")
        assertFalse(result.text.contains(jwt))
        assertTrue(result.text.contains("Authorization"))
        assertTrue(result.categories.contains("رموز JWT"))
    }

    @Test fun masksPemPrivateKeyBlocksAcrossMultipleLines() {
        val pem = "-----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASC\n-----END PRIVATE KEY-----"
        val result = SensitiveDataRedactor.redact("key:\n$pem\nend")
        assertFalse(result.text.contains("MIIEvQIBADANBgkqhkiG9w0BAQEFAASC"))
        assertTrue(result.text.contains("[REDACTED]"))
        assertTrue(result.categories.contains("مفاتيح تشفير خاصة"))
    }

    @Test fun masksCompressedAndFullIpv6Addresses() {
        val compressed = "2001:db8::1"
        val loopback = "::1"
        val full = "2001:0db8:0000:0000:0000:ff00:0042:8329"
        val result = SensitiveDataRedactor.redact("src=$compressed host=$loopback dst=$full")
        assertFalse(result.text.contains(compressed))
        assertFalse(result.text.contains(loopback))
        assertFalse(result.text.contains(full))
        assertEquals(3, result.categoryCounts["عناوين IPv6"])
    }


    @Test fun doesNotMisclassifyMacAddressAsIpv6() {
        val result = SensitiveDataRedactor.redact("mac=AA:BB:CC:DD:EE:FF")
        assertEquals(1, result.categoryCounts["عناوين MAC"])
        assertFalse(result.categoryCounts.containsKey("عناوين IPv6"))
    }

    @Test fun leavesOrdinaryDiagnosticTextReadable() {
        val source = "TCP 443 is open; request returned HTTP 200."
        val result = SensitiveDataRedactor.redact(source)
        assertEquals(source, result.text)
        assertEquals(0, result.redactionCount)
    }
}
