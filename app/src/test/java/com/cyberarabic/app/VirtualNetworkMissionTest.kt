package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class VirtualNetworkMissionTest {
    private val fixture = """{
      "id":"network-recon-test","title":"Network test","description":"isolated fixture",
      "hints":[{"discover":"scan","analyze":"analyze","exploit":"prove","remediate":"fix","verify":"verify","report":"report","complete":"done"}],
      "world":{"files":{},"network":{
        "interfaces":["eth0: 10.10.10.25/24"],
        "nodes":[{"ip":"10.10.10.10","hostname":"target.training","ports":[
          {"port":22,"state":"open","service":"ssh"},
          {"port":2323,"state":"open","service":"telnet-alt"}
        ]}]
      }},
      "networkTriggers":[{"target":"10.10.10.10","fromPhase":"DISCOVER","setFlag":"target_scanned","evidence":"scan","nextPhase":"ANALYZE"}],
      "actions":{
        "simulate-risk":{"requiresPhase":"ANALYZE","requiresFlags":["target_scanned"],"setFlags":["risk_simulated"],"nextPhase":"REMEDIATE","output":"risk"},
        "harden-service":{"requiresPhase":"REMEDIATE","requiresFlags":["risk_simulated"],"networkUpdates":[{"ip":"10.10.10.10","removePort":2323}],"setFlags":["hardened"],"nextPhase":"VERIFY","output":"fixed"},
        "verify":{"requiresPhase":"VERIFY","requiresFlags":["hardened"],"verifyNetwork":{"ip":"10.10.10.10","portMustBeClosed":2323},"setFlags":["verified"],"nextPhase":"REPORT","output":"verified"},
        "report":{"requiresPhase":"REPORT","requiresFlags":["verified"],"nextPhase":"COMPLETE","output":"report"}
      }
    }"""
    private fun engine() = MissionEngine.fromJson(fixture)

    @Test fun scanIsRestrictedToDeclaredVirtualHostsAndAdvancesOnlyOnMatchingTarget() {
        val e = engine()
        assertTrue(e.execute("ip").output.contains("10.10.10.25"))
        assertTrue(e.execute("nmap -sV 192.0.2.99").output.contains("لا يوجد ضمن نطاق"))
        assertEquals(MissionPhase.DISCOVER, e.currentPhase)
        val result = e.execute("nmap -sV 10.10.10.10")
        assertTrue(result.output.contains("2323/tcp"))
        assertTrue(result.output.contains("simulated"))
        assertEquals(MissionPhase.ANALYZE, e.currentPhase)
    }

    @Test fun remediationChangesOnlyVirtualNetworkAndVerificationChecksTheChange() {
        val e = engine()
        e.execute("nmap -sV 10.10.10.10")
        assertTrue(e.execute("lab simulate-risk").output.contains("risk"))
        assertTrue(e.execute("lab harden-service").output.contains("fixed"))
        val saved = e.saveState()
        val restored = MissionEngine.restore(saved, fixture)
        assertFalse(restored.execute("nmap -sV 10.10.10.10").output.contains("2323/tcp"))
        assertTrue(restored.execute("lab verify").output.contains("verified"))
        assertTrue(restored.execute("lab report").completed)
    }

    @Test fun networkCommandsNeverCallRealNetworkOrAcceptShellChains() {
        val e = engine()
        assertTrue(e.execute("nmap -sV 10.10.10.10; whoami").output.contains("رُفض"))
        assertTrue(e.execute("ping 8.8.8.8").output.contains("غير معروف"))
        assertTrue(e.execute("nmap -sV 8.8.8.8").output.contains("لا يوجد ضمن نطاق"))
    }
}