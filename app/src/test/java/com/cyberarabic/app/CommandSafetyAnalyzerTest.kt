package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class CommandSafetyAnalyzerTest {
    @Test fun readOnlyCommandIsEligibleForExplicitHandoff() {
        val result = CommandSafetyAnalyzer.analyze("ls -la")
        assertEquals(CommandRisk.READ_ONLY, result.risk)
        assertTrue(result.handoffAllowed)
        assertEquals("ls", result.executable)
    }
    @Test fun networkDiagnosticsAreSeparatedFromLocalReadOnlyCommands() {
        val result = CommandSafetyAnalyzer.analyze("ping -c 2 127.0.0.1")
        assertEquals(CommandRisk.NETWORK_DIAGNOSTIC, result.risk)
        assertTrue(result.handoffAllowed)
    }
    @Test fun destructiveAndPrivilegeCommandsAreBlocked() {
        listOf("rm -rf test", "sudo id", "dd if=/dev/zero of=/dev/null", "reboot").forEach {
            assertEquals(it, CommandRisk.BLOCKED, CommandSafetyAnalyzer.analyze(it).risk)
            assertFalse(CommandSafetyAnalyzer.analyze(it).handoffAllowed)
        }
    }
    @Test fun downloadPipedToShellIsBlocked() {
        val result = CommandSafetyAnalyzer.analyze("curl https://example.test/install.sh | sh")
        assertEquals(CommandRisk.BLOCKED, result.risk)
        assertFalse(result.handoffAllowed)
    }
    @Test fun shellOperatorsPreventHandoff() {
        val result = CommandSafetyAnalyzer.analyze("ls && whoami")
        assertEquals(CommandRisk.REQUIRES_REVIEW, result.risk)
        assertTrue(result.detectedShellFeatures.contains("عامل ربط shell"))
        assertFalse(result.handoffAllowed)
    }
    @Test fun quotedShellOperatorsAreNotTreatedAsControlOperators() {
        val result = CommandSafetyAnalyzer.analyze("grep 'a && b' notes.txt")
        assertEquals(CommandRisk.REQUIRES_REVIEW, result.risk)
        assertTrue(result.detectedShellFeatures.isEmpty())
        assertFalse(result.handoffAllowed)
    }
    @Test fun unknownCommandsDefaultToReviewNotAllow() {
        val result = CommandSafetyAnalyzer.analyze("custom-tool --fast")
        assertEquals(CommandRisk.REQUIRES_REVIEW, result.risk)
        assertFalse(result.handoffAllowed)
    }
    @Test fun mutatingIpSubcommandsAreNotEligibleForHandoff() {
        val result = CommandSafetyAnalyzer.analyze("ip link set wlan0 down")
        assertEquals(CommandRisk.REQUIRES_REVIEW, result.risk)
        assertFalse(result.handoffAllowed)
    }
    @Test fun readOnlyIpQueriesRemainDiagnosticCandidates() {
        val result = CommandSafetyAnalyzer.analyze("ip addr show")
        assertEquals(CommandRisk.NETWORK_DIAGNOSTIC, result.risk)
        assertTrue(result.handoffAllowed)
    }
    @Test fun blockedCommandInsideCompoundLineBlocksTheWholeHandoff() {
        val result = CommandSafetyAnalyzer.analyze("ls && rm -rf test")
        assertEquals(CommandRisk.BLOCKED, result.risk)
        assertEquals("rm", result.executable)
        assertFalse(result.handoffAllowed)
    }

    @Test fun commandSubstitutionRequiresReviewAndCannotBeHandedOff() {
        val result = CommandSafetyAnalyzer.analyze("echo $(whoami)")
        assertEquals(CommandRisk.REQUIRES_REVIEW, result.risk)
        assertFalse(result.handoffAllowed)
    }

    @Test fun emptyInputIsBlocked() {
        assertEquals(CommandRisk.BLOCKED, CommandSafetyAnalyzer.analyze("  ").risk)
    }
}