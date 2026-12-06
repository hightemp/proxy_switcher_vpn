package com.hightemp.proxy_switcher_vpn.vpn.routing

import com.hightemp.proxy_switcher_vpn.data.local.RouteTargetKind
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutingRulesTest {
    @Test
    fun targetRoundTripsThroughStoredKindAndId() {
        listOf(RouteTarget.Direct, RouteTarget.Block, RouteTarget.Proxy(5)).forEach { target ->
            assertEquals(target, RouteTarget.of(target.kind, target.proxyIdOrNull))
        }
    }

    @Test
    fun proxyTargetWithoutIdBlocks() {
        assertEquals(RouteTarget.Block, RouteTarget.of(RouteTargetKind.PROXY, null))
        assertEquals(RouteTarget.Direct, RouteTarget.of(RouteTargetKind.DIRECT, 9))
    }

    @Test
    fun masterSwitchOffMeansNoActiveRulesAndNoUsedProxies() {
        val rules = sampleRules(enabled = false)

        assertEquals(0, rules.activeRuleCount)
        assertEquals(emptySet<Long>(), rules.usedProxyIds)
    }

    @Test
    fun activeRulesSkipDisabledListsAndPresets() {
        val rules = sampleRules(enabled = true)

        assertEquals(2 + 1 + 1, rules.activeRuleCount)
        assertEquals(setOf(1L, 2L, 4L), rules.usedProxyIds)
    }

    private fun sampleRules(enabled: Boolean) = RoutingRules(
        enabled = enabled,
        apps = mapOf("a" to RouteTarget.Proxy(1), "b" to RouteTarget.Direct),
        domainLists = listOf(
            DomainListRule(1, "on", true, RouteTarget.Proxy(2), "x.com"),
            DomainListRule(2, "off", false, RouteTarget.Proxy(3), "y.com")
        ),
        countryPresets = listOf(
            CountryPresetRule("RU", true, RouteTarget.Proxy(4)),
            CountryPresetRule("DE", false, RouteTarget.Proxy(5))
        )
    )
}
