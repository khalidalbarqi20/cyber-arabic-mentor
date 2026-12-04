package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class IncidentReportIntegrityTest {
    @Test fun appendedSha256FooterVerifiesOriginalContent() {
        val body = "# Incident report\n\nResult: no confirmed incident.\n"
        val report = IncidentReportIntegrity.appendSha256Footer(body)
        assertTrue(report.contains("SHA-256: "))
        assertTrue(IncidentReportIntegrity.verify(report))
    }

    @Test fun verificationFailsWhenReportBodyChanges() {
        val report = IncidentReportIntegrity.appendSha256Footer("Evidence count: 3\n")
        val altered = report.replace("Evidence count: 3", "Evidence count: 4")
        assertFalse(IncidentReportIntegrity.verify(altered))
    }

    @Test fun verificationFailsWhenDigestIsMissingOrMalformed() {
        assertFalse(IncidentReportIntegrity.verify("No integrity footer"))
        val report = IncidentReportIntegrity.appendSha256Footer("body")
        val malformed = report.replace(Regex("""SHA-256: [a-f0-9]{64}"""), "SHA-256: invalid")
        assertFalse(IncidentReportIntegrity.verify(malformed))
    }
}
