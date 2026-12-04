package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class MissionEngineTest {
    private fun engine() = MissionEngine.fromJson(
        javaClass.classLoader!!.getResource("missions/linux-files-001.json")!!.readText()
    )

    @Test fun firstMissionRequiresDiscoveryAnalysisRemediationAndVerification() {
        val e = engine()
        assertEquals(MissionPhase.DISCOVER, e.currentPhase)
        assertTrue(e.execute("ls -la").output.contains("README.txt"))
        assertEquals(MissionPhase.ANALYZE, e.currentPhase)
        assertTrue(e.execute("grep -R DEMO_API_KEY project").output.contains(".env.bak"))
        assertEquals(MissionPhase.EXPLOIT, e.currentPhase)
        assertTrue(e.execute("lab simulate-leak").output.contains("محاكاة"))
        assertEquals(MissionPhase.REMEDIATE, e.currentPhase)
        assertTrue(e.execute("lab rotate-demo-key").output.contains("تم الإصلاح"))
        assertEquals(MissionPhase.VERIFY, e.currentPhase)
        assertTrue(e.execute("lab verify").output.contains("نجح التحقق"))
        assertEquals(MissionPhase.REPORT, e.currentPhase)
        assertTrue(e.execute("lab report").completed)
        assertEquals(MissionPhase.COMPLETE, e.currentPhase)
    }

    @Test fun simulatedWorldNeverRunsUnknownCommandsOrShellSyntax() {
        val e = engine()
        assertTrue(e.execute("rm -rf /").output.contains("غير معروف"))
        assertTrue(e.execute("pwd; whoami").output.contains("رُفض"))
        assertTrue(e.execute("curl https://example.com").output.contains("غير معروف"))
    }

    @Test fun remediationChangesVirtualFileAndStateCanBeRestored() {
        val e = engine()
        e.execute("ls -la")
        e.execute("grep -R DEMO_API_KEY project")
        e.execute("lab simulate-leak")
        e.execute("lab rotate-demo-key")
        val saved = e.saveState()
        val restored = MissionEngine.restore(saved, javaClass.classLoader!!.getResource("missions/linux-files-001.json")!!.readText())
        assertEquals(MissionPhase.VERIFY, restored.currentPhase)
        assertTrue(restored.execute("cat project/.env.bak").output.contains("أزيل"))
        assertTrue(restored.execute("lab verify").output.contains("نجح التحقق"))
    }
}
