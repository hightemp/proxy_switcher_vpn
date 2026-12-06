package com.hightemp.proxy_switcher_vpn.vpn.diagnostics

import com.hightemp.proxy_switcher_vpn.R
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.i18n.UserText
import com.hightemp.proxy_switcher_vpn.i18n.english
import com.hightemp.proxy_switcher_vpn.service.VpnRuntimeSnapshot
import com.hightemp.proxy_switcher_vpn.service.VpnServiceStatus
import com.hightemp.proxy_switcher_vpn.vpn.engine.VpnEngineCounters
import com.hightemp.proxy_switcher_vpn.vpn.routing.VpnRouteSelection
import com.hightemp.proxy_switcher_vpn.vpn.stats.VpnStats
import com.hightemp.proxy_switcher_vpn.vpn.udp.UdpPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import com.hightemp.proxy_switcher_vpn.vpn.routing.AppRoute
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingPlan
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnDiagnosticsTest {
    @Test
    fun defaultDiagnosticsExposeUdpPolicyAndCounters() {
        val diagnostics = VpnDiagnostics(
            udpPolicy = UdpPolicy.mvpDefault(),
            counters = VpnEngineCounters(blockedUdp = 2, bypassedUdp = 0)
        )

        assertEquals("blocked", diagnostics.udp443Status)
        assertEquals("blocked", diagnostics.nonDnsUdpStatus)
        assertEquals(2L, diagnostics.counters.blockedUdp)
        assertEquals(0L, diagnostics.counters.bypassedUdp)
    }

    @Test
    fun diagnosticsFromStatsMarksAvailableStats() {
        val diagnostics = VpnDiagnostics.fromStats(
            stats = VpnStats(
                bytesIn = 10L,
                bytesOut = 20L,
                activeConnections = 2,
                trafficStatsAvailable = true,
                activeConnectionsAvailable = true
            )
        )

        assertEquals("available", diagnostics.trafficStatsStatus)
        assertEquals("available", diagnostics.activeConnectionStatsStatus)
        assertEquals(10L, diagnostics.counters.bytesIn)
        assertEquals(2, diagnostics.counters.activeConnections)
    }

    @Test
    fun diagnosticsFromStatsDocumentsUnsupportedExactStats() {
        val diagnostics = VpnDiagnostics.fromStats(stats = VpnStats())

        assertEquals("not_supported", diagnostics.trafficStatsStatus)
        assertEquals("not_supported", diagnostics.activeConnectionStatsStatus)
    }

    @Test
    fun diagnosticsRepositoryEmitsFlowWithMaskedConfigPreview() = runTest {
        val repository = VpnDiagnosticsRepository()
        val proxy = ProxyEntity(
            id = 7L,
            host = "proxy.example",
            port = 8443,
            type = ProxyType.HTTPS,
            username = "diagnostic-user",
            password = "diagnostic-secret",
            label = "Primary"
        )

        val diagnostics = repository.diagnostics(
            permissionStatus = MutableStateFlow(VpnPermissionDiagnosticStatus.GRANTED),
            runtimeState = MutableStateFlow(
                VpnRuntimeSnapshot(
                    status = VpnServiceStatus.RUNNING,
                    isForegroundServiceActive = true
                )
            ),
            selectedRoute = MutableStateFlow(VpnRouteSelection.Proxy(proxy)),
            stats = MutableStateFlow(
                VpnStats(
                    bytesIn = 12L,
                    bytesOut = 34L,
                    blockedUdp = 1L
                )
            )
        ).first()

        val preview = diagnostics.maskedConfigPreview
        assertNotNull(preview)
        assertFalse(preview!!.contains("diagnostic-user"))
        assertFalse(preview.contains("diagnostic-secret"))
        assertTrue(preview.contains("***"))
        assertEquals(UserText.raw("granted"), diagnostics.vpnPermission.value)
        assertEquals(UserText.raw("running"), diagnostics.foregroundService.value)
        assertEquals(UserText.of(R.string.diag_singbox), diagnostics.singBoxCore.label)
        assertEquals(UserText.raw("libbox_running"), diagnostics.singBoxCore.value)
        assertEquals(UserText.raw("unsupported_disabled"), diagnostics.ipv6.value)
        assertEquals(UserText.raw("proxy_safe_doh_private_dns_blocked"), diagnostics.dns.value)
        assertEquals(UserText.raw("Primary:8443 (HTTPS)"), diagnostics.selectedProxy.value)
        assertEquals(12L, diagnostics.counters.bytesIn)
        assertEquals(1L, diagnostics.counters.blockedUdp)
    }

    @Test
    fun diagnosticsRepositoryDoesNotPutCredentialsInSelectedProxySummary() {
        val repository = VpnDiagnosticsRepository()
        val diagnostics = repository.buildDiagnostics(
            permission = VpnPermissionDiagnosticStatus.UNKNOWN,
            runtime = VpnRuntimeSnapshot(),
            routeSelection = VpnRouteSelection.Proxy(
                ProxyEntity(
                id = 1L,
                host = "proxy.example",
                port = 1080,
                type = ProxyType.SOCKS5,
                username = "user",
                password = "secret"
                )
            ),
            stats = VpnStats()
        )

        assertEquals(UserText.raw("proxy.example:1080 (SOCKS5)"), diagnostics.selectedProxy.value)
    }

    @Test
    fun diagnosticsShowRoutingRuleStateAndPreviewIncludesTheRules() {
        val repository = VpnDiagnosticsRepository()
        val plan = RoutingPlan(
            appRoutes = listOf(AppRoute("org.telegram", listOf(10100), RouteTarget.Block)),
            excludedPackages = listOf("com.example.bank")
        )
        val build = { rules: RoutingRules, routingPlan: RoutingPlan ->
            repository.buildDiagnostics(
                permission = VpnPermissionDiagnosticStatus.GRANTED,
                runtime = VpnRuntimeSnapshot(),
                routeSelection = VpnRouteSelection.Direct,
                stats = VpnStats(),
                routing = RoutingDiagnosticsInput(rules, routingPlan)
            )
        }

        val off = build(RoutingRules(enabled = false, apps = mapOf("org.telegram" to RouteTarget.Block)), RoutingPlan.EMPTY)
        assertEquals(UserText.of(R.string.diag_routing_off), off.routingRules.value)
        assertFalse(off.maskedConfigPreview!!.contains("user_id"))

        val on = build(
            RoutingRules(
                enabled = true,
                apps = mapOf("org.telegram" to RouteTarget.Block, "com.example.bank" to RouteTarget.Direct)
            ),
            plan
        )
        assertEquals(UserText.of(R.string.diag_routing_active, 2), on.routingRules.value)
        assertTrue(on.maskedConfigPreview!!.contains("\"user_id\":[10100]"))
        assertTrue(on.maskedConfigPreview!!.contains("exclude_package"))
        assertTrue(
            on.exportFields().contains(
                UserText.of(R.string.diag_routing).english() to UserText.of(R.string.diag_routing_active, 2).english()
            )
        )
    }

    /** A country list of thousands of domains must not reach the screen (or memory) in full. */
    @Test
    fun largeConfigPreviewIsTruncatedAndNotRegeneratedForEveryStatsTick() {
        val repository = VpnDiagnosticsRepository()
        val bigList = (1..6000).joinToString("\n") { "site$it.example" }
        val plan = RoutingPlan(
            countryRoutes = listOf(
                com.hightemp.proxy_switcher_vpn.vpn.routing.CountryRoute(
                    "CN",
                    com.hightemp.proxy_switcher_vpn.vpn.routing.DomainRuleParser.parse(bigList, maxRules = Int.MAX_VALUE),
                    null,
                    RouteTarget.Direct
                )
            )
        )
        val build = { stats: VpnStats ->
            repository.buildDiagnostics(
                permission = VpnPermissionDiagnosticStatus.GRANTED,
                runtime = VpnRuntimeSnapshot(),
                routeSelection = VpnRouteSelection.Direct,
                stats = stats,
                routing = RoutingDiagnosticsInput(RoutingRules(enabled = true), plan)
            )
        }

        val first = build(VpnStats(bytesIn = 1))
        val preview = first.maskedConfigPreview!!
        assertTrue(preview.length <= VpnDiagnosticsRepository.PREVIEW_LIMIT + 200)
        assertTrue(preview.contains("site1.example"))
        assertFalse(preview.contains("site6000.example"))
        assertTrue(preview.contains("truncated"))
        // Same route and rules, new counters: the preview is reused, not rebuilt.
        assertTrue(preview === build(VpnStats(bytesIn = 2)).maskedConfigPreview)
    }

    @Test
    fun diagnosticsShowLocalNetworksBypassInIpv4RowAndPreview() {
        val repository = VpnDiagnosticsRepository()
        val build = { bypass: Boolean ->
            repository.buildDiagnostics(
                permission = VpnPermissionDiagnosticStatus.GRANTED,
                runtime = VpnRuntimeSnapshot(),
                routeSelection = VpnRouteSelection.Direct,
                stats = VpnStats(),
                bypassLocalNetworks = bypass
            )
        }

        val bypassing = build(true)
        assertEquals(UserText.raw("enabled_local_networks_bypass_vpn"), bypassing.ipv4Route.value)
        assertTrue(bypassing.maskedConfigPreview!!.contains("8.0.0.0/7"))
        val tunneled = build(false)
        assertEquals(UserText.raw("enabled"), tunneled.ipv4Route.value)
        assertTrue(tunneled.maskedConfigPreview!!.contains("0.0.0.0/1"))
    }

    @Test
    fun diagnosticsRepositoryBuildsDirectConfigPreview() {
        val repository = VpnDiagnosticsRepository()
        val diagnostics = repository.buildDiagnostics(
            permission = VpnPermissionDiagnosticStatus.GRANTED,
            runtime = VpnRuntimeSnapshot(),
            routeSelection = VpnRouteSelection.Direct,
            stats = VpnStats()
        )

        assertEquals(UserText.of(R.string.route_direct), diagnostics.selectedProxy.value)
        assertTrue(diagnostics.maskedConfigPreview.orEmpty().contains("\"type\":\"direct\""))
    }
}
