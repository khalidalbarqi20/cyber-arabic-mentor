package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class MissionEngineTest {
    private val fixture = """{
      "id":"linux-files-001","title":"Test mission","description":"Fixture",
      "hints":[{"discover":"list files","analyze":"grep","exploit":"simulate","remediate":"fix","verify":"verify","report":"report","complete":"done"}],
      "world":{"files":{
        "/home/analyst/README.txt":"hello",
        "/home/analyst/project/.env":"DEMO_API_KEY=ACTIVE-DEMO",
        "/home/analyst/project/.env.bak":"DEMO_API_KEY=ACTIVE-DEMO"
      }},
      "triggers":[
        {"command":"ls","path":"/home/analyst","fromPhase":"DISCOVER","setFlag":"project_entered","nextPhase":"ANALYZE"},
        {"command":"grep","path":"/home/analyst/project","contains":"DEMO_API_KEY","fromPhase":"ANALYZE","setFlag":"dummy_key_found","evidence":"found"},
        {"command":"cat","path":"/home/analyst/project/.env.bak","fromPhase":"ANALYZE","setFlag":"backup_read","evidence":"backup","nextPhase":"EXPLOIT"}
      ],
      "actions":{
        "simulate-leak":{"requiresPhase":"EXPLOIT","requiresFlags":["dummy_key_found","backup_read"],"setFlags":["exposure_simulated"],"nextPhase":"REMEDIATE","output":"simulated"},
        "rotate-demo-key":{"requiresPhase":"REMEDIATE","requiresFlags":["exposure_simulated"],"fileUpdates":{"/home/analyst/project/.env.bak":"clean"},"setFlags":["key_rotated"],"nextPhase":"VERIFY","output":"fixed"},
        "verify":{"requiresPhase":"VERIFY","requiresFlags":["key_rotated"],"verify":{"file":"/home/analyst/project/.env.bak","mustNotContain":"DEMO_API_KEY=","requiresFlag":"key_rotated"},"setFlags":["verified"],"nextPhase":"REPORT","output":"verified"},
        "report":{"requiresPhase":"REPORT","requiresFlags":["verified"],"nextPhase":"COMPLETE","output":"report"}
      }
    }"""
    private fun engine() = MissionEngine.fromJson(fixture)

    @Test fun firstMissionRequiresDiscoveryAnalysisRemediationAndVerification() {
        val e = engine()
        assertEquals(MissionPhase.DISCOVER, e.currentPhase)
        assertTrue(e.execute("ls -la").output.contains("project"))
        assertEquals(MissionPhase.ANALYZE, e.currentPhase)
        assertTrue(e.execute("grep -R DEMO_API_KEY project").output.contains(".env.bak"))
        assertEquals(MissionPhase.ANALYZE, e.currentPhase)
        e.execute("cat project/.env.bak")
        assertEquals(MissionPhase.EXPLOIT, e.currentPhase)
        assertTrue(e.execute("lab simulate-leak").output.contains("simulated"))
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
        e.execute("cat project/.env.bak")
        e.execute("lab simulate-leak")
        e.execute("lab rotate-demo-key")
        val saved = e.saveState()
        val restored = MissionEngine.restore(saved, fixture)
        assertEquals(MissionPhase.VERIFY, restored.currentPhase)
        assertTrue(restored.execute("cat project/.env.bak").output.contains("أزيل"))
        assertTrue(restored.execute("lab verify").output.contains("نجح التحقق"))
    }
}
