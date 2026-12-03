package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class AdvancedNetworkLabsTest {
    @Test fun catalogContainsFiveModulesAndTwentyUniqueChallenges() {
        assertTrue(AdvancedNetworkCatalog.hasValidStructure())
        assertEquals(5, AdvancedNetworkCatalog.modules.size)
        assertEquals(20, AdvancedNetworkCatalog.challenges.size)
        assertEquals(20, AdvancedNetworkCatalog.challenges.map { it.id }.toSet().size)
    }

    @Test fun calculatesCommonIpv4SubnetsCorrectly() {
        val first = SubnetCalculator.calculate("192.168.10.34/27")
        assertNotNull(first)
        assertEquals("192.168.10.32", first?.network)
        assertEquals("192.168.10.63", first?.broadcast)
        assertEquals("192.168.10.33", first?.firstHost)
        assertEquals("192.168.10.62", first?.lastHost)
        assertEquals(30L, first?.usableHosts)

        val second = SubnetCalculator.calculate("10.0.5.200/26")
        assertEquals("10.0.5.192", second?.network)
        assertEquals("10.0.5.255", second?.broadcast)
        assertEquals(62L, second?.usableHosts)

        val third = SubnetCalculator.calculate("172.16.8.0/23")
        assertEquals("172.16.8.0", third?.network)
        assertEquals("172.16.9.255", third?.broadcast)
        assertEquals(510L, third?.usableHosts)

        val pointToPoint = SubnetCalculator.calculate("10.0.0.0/31")
        assertEquals(0L, pointToPoint?.usableHosts)
        assertNull(pointToPoint?.firstHost)
    }

    @Test fun rejectsInvalidIpv4AndPrefixValues() {
        assertNull(SubnetCalculator.calculate("192.168.1.256/24"))
        assertNull(SubnetCalculator.calculate("192.168.1.1/33"))
        assertNull(SubnetCalculator.calculate("192.168.1/24"))
        assertNull(SubnetCalculator.calculate("not-an-ip"))
    }
}
