package com.hightemp.proxy_switcher_vpn.vpn.tun

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TunConfigTest {
    @Test
    fun mvpDefaultCapturesIpv4SplitDefaultRoutes() {
        val config = TunConfig.mvpDefault()

        assertEquals(TunAddress("172.19.0.1", 30), config.ipv4Address)
        assertEquals(
            listOf(
                TunRoute("0.0.0.0", 1),
                TunRoute("128.0.0.0", 1)
            ),
            config.ipv4Routes
        )
        assertEquals(DnsRouteStrategy.PROXY_SAFE, config.dnsRouteStrategy)
        assertEquals(listOf("172.19.0.2"), config.dnsServerAddresses)
    }

    @Test
    fun localNetworksBypassRoutesCoverExactlyTheNonLocalIpv4Space() {
        val routes = TunConfig.mvpDefault(bypassLocalNetworks = true).ipv4Routes
        val local = TunConfig.LOCAL_NETWORK_ROUTES

        // Routes are disjoint, sorted and, together with the local ranges, sum to 2^32.
        val starts = routes.map { Ipv4Cidr.parse(it.destination) }
        assertEquals(starts.sorted(), starts)
        routes.zipWithNext().forEach { (a, b) ->
            assertTrue(Ipv4Cidr.parse(a.destination) + (1L shl (32 - a.prefixLength)) <= Ipv4Cidr.parse(b.destination))
        }
        val covered = (routes + local).sumOf { 1L shl (32 - it.prefixLength) }
        assertEquals(1L shl 32, covered)
        routes.forEach { route ->
            assertEquals(0L, Ipv4Cidr.parse(route.destination) % (1L shl (32 - route.prefixLength)))
        }

        listOf("10.1.2.3", "172.16.0.1", "172.31.255.255", "192.168.1.1", "169.254.1.1", "224.0.0.251",
            "239.255.255.250", "255.255.255.255").forEach { address ->
            assertFalse(address, Ipv4Cidr.contains(routes, address))
        }
        listOf("0.0.0.1", "8.8.8.8", "100.64.0.1", "172.15.255.255", "172.32.0.0", "192.169.0.1",
            "203.0.113.10", "255.255.255.254", "1.1.1.1").forEach { address ->
            assertTrue(address, Ipv4Cidr.contains(routes, address))
        }
        assertEquals(67, routes.size)
    }

    @Test
    fun localNetworksBypassKeepsTunAddressAndDnsOnTheInterfaceRoute() {
        val config = TunConfig.mvpDefault(bypassLocalNetworks = true)

        // 172.19.0.0/30 is inside 172.16.0.0/12; Android adds the interface route for it.
        assertEquals(TunAddress("172.19.0.1", 30), config.ipv4Address)
        assertEquals(listOf("172.19.0.2"), config.dnsServerAddresses)
        assertFalse(Ipv4Cidr.contains(config.ipv4Routes, "172.19.0.2"))
    }

    @Test
    fun complementOfNothingIsTheWholeSpace() {
        assertEquals(listOf(TunRoute("0.0.0.0", 0)), Ipv4Cidr.complement(emptyList()))
    }

    @Test
    fun mvpDefaultKeepsIpv6UnsupportedAndDisabled() {
        val config = TunConfig.mvpDefault()

        assertTrue(config.isIpv4Only)
        assertEquals(Ipv6Mode.UNSUPPORTED_DISABLED, config.ipv6Mode)
        assertTrue(config.ipv6Routes.isEmpty())
    }

    @Test
    fun tunSessionTransitionsArePureStateChanges() {
        val configured = TunSession(config = TunConfig.mvpDefault())

        val established = configured.markEstablished(
            fileDescriptor = 12,
            nowMillis = 1000L
        )
        assertEquals(TunSessionStatus.ESTABLISHED, established.status)
        assertEquals(12, established.fileDescriptor)
        assertEquals(1000L, established.establishedAtMillis)
        assertNull(established.lastError)

        val closed = established.markClosed()
        assertEquals(TunSessionStatus.CLOSED, closed.status)
        assertNull(closed.fileDescriptor)
        assertNull(closed.lastError)
    }

    @Test
    fun tunSessionCanRepresentSetupError() {
        val session = TunSession(config = TunConfig.mvpDefault())
            .markError("TUN establish returned null.")

        assertEquals(TunSessionStatus.ERROR, session.status)
        assertEquals("TUN establish returned null.", session.lastError)
        assertNull(session.fileDescriptor)
    }
}
