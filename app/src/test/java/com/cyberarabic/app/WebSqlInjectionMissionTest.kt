package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class WebSqlInjectionMissionTest {
    private fun engine() = MissionEngine.fromJson("""{"schemaVersion":1,"id":"web-sqli-001","title":"Web SQLi test","description":"fixture","hints":[{"discover":"baseline","analyze":"inject","exploit":"prove","remediate":"fix","verify":"verify","report":"report","complete":"done"}],"world":{"files":{"/home/analyst/README.txt":"web","/var/www/shop/query-mode.txt":"unsafe"}},"triggers":[{"command":"curl","path":"/products","contains":"id=1","fromPhase":"DISCOVER","setFlag":"normal_request_sent","nextPhase":"ANALYZE"},{"command":"curl","path":"/products","contains":"OR","fromPhase":"ANALYZE","setFlag":"injection_observed","nextPhase":"EXPLOIT"}],"actions":{"simulate-sqli":{"requiresPhase":"EXPLOIT","requiresFlags":["normal_request_sent","injection_observed"],"setFlags":["sqli_confirmed"],"nextPhase":"REMEDIATE","output":"SQLi proven"},"fix-query":{"requiresPhase":"REMEDIATE","requiresFlags":["sqli_confirmed"],"fileUpdates":{"/var/www/shop/query-mode.txt":"safe"},"setFlags":["query_fixed"],"nextPhase":"VERIFY","output":"fixed"},"verify":{"requiresPhase":"VERIFY","requiresFlags":["query_fixed"],"verify":{"file":"/var/www/shop/query-mode.txt","mustNotContain":"unsafe","requiresFlag":"query_fixed"},"setFlags":["verified"],"nextPhase":"REPORT","output":"verified"},"report":{"requiresPhase":"REPORT","requiresFlags":["verified"],"nextPhase":"COMPLETE","output":"report complete"}}}""")

    @Test fun baselineInjectionRemediationAndVerificationWorkEndToEnd() {
        val e = engine()
        val baseline = e.execute("curl http://shop.training/products?id=1")
        assertTrue(baseline.output.contains("Notebook"))
        assertEquals(MissionPhase.ANALYZE, e.currentPhase)
        val injected = e.execute("curl http://shop.training/products?id=1%20OR%201=1")
        assertTrue(injected.output.contains("Hidden Admin Item"))
        assertEquals(MissionPhase.EXPLOIT, e.currentPhase)
        assertTrue(e.execute("lab simulate-sqli").output.contains("SQLi proven"))
        assertEquals(MissionPhase.REMEDIATE, e.currentPhase)
        e.execute("lab fix-query")
        assertEquals(MissionPhase.VERIFY, e.currentPhase)
        val retest = e.execute("curl http://shop.training/products?id=1%20OR%201=1")
        assertTrue(retest.output.contains("Notebook"))
        assertFalse(retest.output.contains("Hidden Admin Item"))
        assertTrue(e.execute("lab verify").output.contains("verified"))
        assertEquals(MissionPhase.REPORT, e.currentPhase)
        e.execute("lab report")
        assertTrue(e.isComplete)
    }

    @Test fun curlCannotReachExternalHosts() {
        val e = engine()
        assertTrue(e.execute("curl https://example.com").output.contains("لم يتم فتح أي اتصال"))
        assertEquals(MissionPhase.DISCOVER, e.currentPhase)
    }

    @Test fun cannotFixBeforeProvingInjection() {
        val e = engine()
        assertTrue(e.execute("lab fix-query").output.contains("أثبت"))
        assertEquals(MissionPhase.DISCOVER, e.currentPhase)
    }
}