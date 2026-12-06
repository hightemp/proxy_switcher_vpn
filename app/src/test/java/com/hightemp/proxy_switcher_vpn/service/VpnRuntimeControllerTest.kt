package com.hightemp.proxy_switcher_vpn.service

import com.hightemp.proxy_switcher_vpn.R
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.i18n.UserText
import com.hightemp.proxy_switcher_vpn.proxy.ProxyNetworkResolver
import com.hightemp.proxy_switcher_vpn.proxy.ProxyReachabilityTester
import com.hightemp.proxy_switcher_vpn.proxy.ProxySocketTarget
import com.hightemp.proxy_switcher_vpn.proxy.ProxyTestResult
import com.hightemp.proxy_switcher_vpn.utils.AppLogger
import com.hightemp.proxy_switcher_vpn.vpn.engine.FakeVpnEngine
import com.hightemp.proxy_switcher_vpn.vpn.engine.VpnEngineStatus
import com.hightemp.proxy_switcher_vpn.vpn.routing.AppRoute
import com.hightemp.proxy_switcher_vpn.vpn.routing.PlannedProxy
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingPlan
import com.hightemp.proxy_switcher_vpn.vpn.routing.VpnRouteSelection
import java.net.InetAddress
import java.net.InetSocketAddress
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VpnRuntimeControllerTest {
    @Before
    fun setUp() {
        AppLogger.clear()
    }

    @After
    fun tearDown() {
        AppLogger.clear()
    }

    @Test
    fun proxyProbeFailureStopsEngineFailClosedAndLogsFailure() = runTest {
        val engine = FakeVpnEngine()
        val controller = VpnRuntimeController(
            engine = engine,
            proxyTester = FakeReachabilityTester(
                ProxyTestResult(
                    success = false,
                    message = UserText.raw("Could not connect to proxy.")
                )
            ),
            proxyNetworkResolver = FakeProxyNetworkResolver()
        )

        val result = controller.start(proxyRoute())

        assertTrue(result is VpnRuntimeControllerResult.Failure)
        assertEquals(VpnEngineStatus.STOPPED, engine.state.value.status)
        assertEquals(
            UserText.of(R.string.error_upstream_failed, UserText.raw("Could not connect to proxy.")),
            (result as VpnRuntimeControllerResult.Failure).message
        )
        val logText = AppLogger.logs.value.joinToString(separator = "\n") { it.message }
        assertTrue(logText.contains("VPN stopped fail-closed"))
        assertTrue(logText.contains("Could not connect to proxy."))
        assertFalse(logText.contains("user-1"))
        assertFalse(logText.contains("secret-password"))
    }

    @Test
    fun permanentProbeFailureIsMarkedSoRetriesStop() = runTest {
        val message = UserText.of(R.string.ssh_error_host_key_changed)
        val transient = VpnRuntimeController(
            engine = FakeVpnEngine(),
            proxyTester = FakeReachabilityTester(ProxyTestResult(success = false, message = UserText.raw("timeout"))),
            proxyNetworkResolver = FakeProxyNetworkResolver()
        )
        val permanent = VpnRuntimeController(
            engine = FakeVpnEngine(),
            proxyTester = FakeReachabilityTester(ProxyTestResult(success = false, message = message, permanent = true)),
            proxyNetworkResolver = FakeProxyNetworkResolver()
        )

        val transientResult = transient.start(proxyRoute(), stopEngineOnFailure = false)
        val permanentResult = permanent.start(proxyRoute(), stopEngineOnFailure = false)

        assertEquals(false, (transientResult as VpnRuntimeControllerResult.Failure).permanent)
        assertEquals(true, (permanentResult as VpnRuntimeControllerResult.Failure).permanent)
        assertEquals(UserText.of(R.string.error_upstream_failed, message), permanentResult.message)
    }

    @Test
    fun proxyProbeFailureCanBeReportedWithoutStoppingEngineDuringReconnect() = runTest {
        val engine = FakeVpnEngine()
        val controller = VpnRuntimeController(
            engine = engine,
            proxyTester = FakeReachabilityTester(
                ProxyTestResult(
                    success = false,
                    message = UserText.raw("Could not connect to proxy.")
                )
            ),
            proxyNetworkResolver = FakeProxyNetworkResolver()
        )

        val result = controller.start(
            routeSelection = proxyRoute(),
            stopEngineOnFailure = false
        )

        assertTrue(result is VpnRuntimeControllerResult.Failure)
        assertEquals(0, engine.stopCalls)
        val logText = AppLogger.logs.value.joinToString(separator = "\n") { it.message }
        assertTrue(logText.contains("VPN start/reconnect attempt failed"))
        assertFalse(logText.contains("VPN stopped fail-closed"))
        assertFalse(logText.contains("secret-password"))
    }

    @Test
    fun engineStartFailureStopsEngineFailClosedAndLogsFailure() = runTest {
        val engine = FakeVpnEngine()
        engine.failNextStart("Upstream proxy refused connection.")
        val controller = VpnRuntimeController(
            engine = engine,
            proxyTester = FakeReachabilityTester(
                ProxyTestResult(success = true, message = UserText.raw("Proxy test succeeded."))
            ),
            proxyNetworkResolver = FakeProxyNetworkResolver()
        )

        val result = controller.start(proxyRoute())

        assertTrue(result is VpnRuntimeControllerResult.Failure)
        assertEquals(VpnEngineStatus.STOPPED, engine.state.value.status)
        assertEquals(
            UserText.raw("Upstream proxy refused connection."),
            (result as VpnRuntimeControllerResult.Failure).message
        )
        val logText = AppLogger.logs.value.joinToString(separator = "\n") { it.message }
        assertTrue(logText.contains("VPN stopped fail-closed"))
        assertTrue(logText.contains("Upstream proxy refused connection."))
        assertFalse(logText.contains("user-1"))
        assertFalse(logText.contains("secret-password"))
    }

    @Test
    fun startUsesResolvedProxyEndpointInGeneratedConfig() = runTest {
        val engine = FakeVpnEngine()
        val resolver = FakeProxyNetworkResolver(throwsOnResolve = true)
        val controller = VpnRuntimeController(
            engine = engine,
            proxyTester = FakeReachabilityTester(
                ProxyTestResult(
                    success = true,
                    message = UserText.raw("Proxy test succeeded."),
                    resolvedProxyHost = "203.0.113.10"
                )
            ),
            proxyNetworkResolver = resolver
        )

        val result = controller.start(proxyRoute(type = ProxyType.HTTPS))

        assertEquals(VpnRuntimeControllerResult.Success, result)
        val generatedConfig = engine.lastStartRequest?.generatedConfig.orEmpty()
        assertTrue(generatedConfig.contains("\"server\":\"203.0.113.10\""))
        assertTrue(generatedConfig.contains("\"server_name\":\"proxy.example\""))
        assertFalse(generatedConfig.contains("\"domain_resolver\""))
        assertFalse(generatedConfig.contains("\"type\":\"local\""))
        assertEquals(0, resolver.resolveCalls)
    }

    @Test
    fun proxyBootstrapResolutionFailureStopsEngineFailClosed() = runTest {
        val engine = FakeVpnEngine()
        val controller = VpnRuntimeController(
            engine = engine,
            proxyTester = FakeReachabilityTester(
                ProxyTestResult(success = true, message = UserText.raw("Proxy test succeeded."))
            ),
            proxyNetworkResolver = FakeProxyNetworkResolver(throwsOnResolve = true)
        )

        val result = controller.start(proxyRoute())

        assertTrue(result is VpnRuntimeControllerResult.Failure)
        assertEquals(VpnEngineStatus.STOPPED, engine.state.value.status)
        assertEquals(
            UserText.of(R.string.error_upstream_failed, UserText.of(R.string.error_proxy_bootstrap)),
            (result as VpnRuntimeControllerResult.Failure).message
        )
        assertEquals(null, engine.lastStartRequest)
    }

    @Test
    fun directStartSkipsProxyProbeAndUsesDirectConfig() = runTest {
        val engine = FakeVpnEngine()
        val tester = FakeReachabilityTester(
            ProxyTestResult(success = false, message = UserText.raw("Proxy probe should not run."))
        )
        val controller = VpnRuntimeController(
            engine = engine,
            proxyTester = tester,
            proxyNetworkResolver = FakeProxyNetworkResolver(throwsOnResolve = true)
        )

        val result = controller.start(VpnRouteSelection.Direct)

        assertEquals(VpnRuntimeControllerResult.Success, result)
        val generatedConfig = engine.lastStartRequest?.generatedConfig.orEmpty()
        assertTrue(generatedConfig.contains("\"type\":\"direct\""))
        assertFalse(generatedConfig.contains("\"detour\":\"proxy\""))
        assertEquals(0, tester.calls)
    }

    @Test
    fun routingPlanIsAppliedAndSecondaryProxiesUseTheirResolvedEndpoints() = runTest {
        val engine = FakeVpnEngine()
        val tester = PerProxyTester(
            mapOf(
                9L to ProxyTestResult(success = true, message = UserText.raw("ok"), resolvedProxyHost = "203.0.113.10"),
                7L to ProxyTestResult(success = true, message = UserText.raw("ok"), resolvedProxyHost = "203.0.113.77")
            )
        )
        val controller = VpnRuntimeController(engine, tester, FakeProxyNetworkResolver(throwsOnResolve = true))

        val result = controller.start(proxyRoute(), routingPlan = routingPlan())

        assertEquals(VpnRuntimeControllerResult.Success, result)
        assertEquals(setOf(9L, 7L), tester.testedIds.toSet())
        assertEquals(emptyList<String>(), controller.unavailableRoutingProxies)
        val config = engine.lastStartRequest?.generatedConfig.orEmpty()
        assertTrue(config.contains("\"user_id\":[10100]"))
        assertTrue(config.contains("\"tag\":\"proxy-7\""))
        assertTrue(config.contains("\"server\":\"203.0.113.77\""))
        assertTrue(config.contains("\"exclude_package\":[\"com.example.bank\"]"))
    }

    @Test
    fun unreachableSecondaryProxyOnlyWarnsAndItsRulesStayFailClosed() = runTest {
        val engine = FakeVpnEngine()
        val tester = PerProxyTester(
            mapOf(
                9L to ProxyTestResult(success = true, message = UserText.raw("ok"), resolvedProxyHost = "203.0.113.10"),
                7L to ProxyTestResult(success = false, message = UserText.raw("Connection refused."))
            )
        )
        val controller = VpnRuntimeController(engine, tester, FakeProxyNetworkResolver(throwsOnResolve = true))

        val result = controller.start(proxyRoute(), routingPlan = routingPlan())

        assertEquals(VpnRuntimeControllerResult.Success, result)
        val config = engine.lastStartRequest?.generatedConfig.orEmpty()
        // The rules still point at proxy-7 (dialed by host name), never at direct or the main proxy.
        assertTrue(config.contains("\"outbound\":\"proxy-7\""))
        assertTrue(config.contains("\"server\":\"second.example\""))
        val logText = AppLogger.logs.value.joinToString(separator = "\n") { it.message }
        assertTrue(logText.contains("Second (1 rule) is unavailable"))
        assertEquals(listOf("Second"), controller.unavailableRoutingProxies)
        assertTrue(logText.contains("Connection refused."))
        assertFalse(logText.contains("second-secret"))
    }

    @Test
    fun directModeAlsoChecksProxiesUsedByRules() = runTest {
        val engine = FakeVpnEngine()
        val tester = PerProxyTester(
            mapOf(7L to ProxyTestResult(success = true, message = UserText.raw("ok"), resolvedProxyHost = "203.0.113.77"))
        )
        val controller = VpnRuntimeController(engine, tester, FakeProxyNetworkResolver(throwsOnResolve = true))

        val result = controller.start(VpnRouteSelection.Direct, routingPlan = routingPlan())

        assertEquals(VpnRuntimeControllerResult.Success, result)
        assertEquals(listOf(7L), tester.testedIds)
        assertTrue(engine.lastStartRequest?.generatedConfig.orEmpty().contains("\"server\":\"203.0.113.77\""))
    }

    private fun routingPlan() = RoutingPlan(
        appRoutes = listOf(AppRoute("org.telegram", listOf(10100), RouteTarget.Proxy(7))),
        excludedPackages = listOf("com.example.bank"),
        proxies = mapOf(
            7L to PlannedProxy(
                ProxyEntity(
                    id = 7L, host = "second.example", port = 8080, type = ProxyType.HTTP,
                    username = "u2", password = "second-secret", label = "Second"
                )
            )
        )
    )

    private class PerProxyTester(private val results: Map<Long, ProxyTestResult>) : ProxyReachabilityTester {
        val testedIds = mutableListOf<Long>()

        override suspend fun test(
            proxy: ProxyEntity,
            targetHost: String,
            targetPort: Int,
            timeoutMillis: Int
        ): ProxyTestResult {
            synchronized(testedIds) { testedIds += proxy.id }
            return results.getValue(proxy.id)
        }
    }

    private fun proxy(): ProxyEntity {
        return proxy(type = ProxyType.SOCKS5)
    }

    private fun proxyRoute(type: ProxyType = ProxyType.SOCKS5): VpnRouteSelection {
        return VpnRouteSelection.Proxy(proxy(type = type))
    }

    private fun proxy(type: ProxyType): ProxyEntity {
        return ProxyEntity(
            id = 9L,
            host = "proxy.example",
            port = 1080,
            type = type,
            username = "user-1",
            password = "secret-password",
            label = "Primary"
        )
    }

    private class FakeReachabilityTester(
        private val result: ProxyTestResult
    ) : ProxyReachabilityTester {
        var calls = 0
            private set

        override suspend fun test(
            proxy: ProxyEntity,
            targetHost: String,
            targetPort: Int,
            timeoutMillis: Int
        ): ProxyTestResult {
            calls += 1
            return result
        }
    }

    private class FakeProxyNetworkResolver(
        private val resolvedHost: String = "198.51.100.10",
        private val throwsOnResolve: Boolean = false
    ) : ProxyNetworkResolver {
        var resolveCalls = 0
            private set
        var lastPreferNonVpnNetwork = true
            private set

        override fun resolve(
            host: String,
            port: Int,
            preferNonVpnNetwork: Boolean
        ): ProxySocketTarget {
            resolveCalls += 1
            lastPreferNonVpnNetwork = preferNonVpnNetwork
            if (throwsOnResolve) {
                error("Resolution failed.")
            }
            return ProxySocketTarget(
                socketAddress = InetSocketAddress(
                    InetAddress.getByName(resolvedHost),
                    port
                )
            )
        }
    }
}
