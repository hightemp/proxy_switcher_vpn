package com.hightemp.proxy_switcher_vpn.vpn.singbox

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.vpn.engine.LibboxSetup
import com.hightemp.proxy_switcher_vpn.vpn.routing.AppRoute
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainRoute
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainRuleParser
import com.hightemp.proxy_switcher_vpn.vpn.routing.PlannedProxy
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingPlan
import com.hightemp.proxy_switcher_vpn.vpn.tun.TunConfig
import io.nekohasekai.libbox.Libbox
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** libbox builds (but does not start) every generated routing config: outbound and DNS tags must resolve. */
@RunWith(AndroidJUnit4::class)
class RoutingConfigCheckTest {
    private val main = ProxyEntity(id = 3, host = "proxy.example", port = 1080, type = ProxyType.SOCKS5, username = "u", password = "p")
    private val plan = RoutingPlan(
        appRoutes = listOf(
            AppRoute("org.telegram", listOf(10100), RouteTarget.Proxy(7)),
            AppRoute("com.example.games", listOf(10200), RouteTarget.Block),
            AppRoute("org.example.main", listOf(10300), RouteTarget.Proxy(3))
        ),
        excludedPackages = listOf("com.example.bank"),
        domainRoutes = listOf(
            route("ru\nfull:gosuslugi.ru\nпример.рф", RouteTarget.Direct),
            route("keyword:corp\nregexp:^git\\d+\\.corp\\.net$", RouteTarget.Proxy(8)),
            route("ads.example", RouteTarget.Block),
            route("deleted.example", RouteTarget.Proxy(99))
        ),
        proxies = mapOf(
            7L to PlannedProxy(ProxyEntity(id = 7, host = "second.example", port = 8443, type = ProxyType.HTTPS, username = "a", password = "b")),
            8L to PlannedProxy(
                ProxyEntity(
                    id = 8, host = "198.51.100.8", port = 22, type = ProxyType.SSH, username = "me", password = "x",
                    hostKey = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIKOtmF5LpO2uO7Pu1qnxExCw4REOVUUuofaBmJUB0Tpm"
                )
            )
        )
    )

    @Before
    fun setUp() {
        LibboxSetup.ensureInitialized(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @Test
    fun proxyModeWithAllRuleKindsIsAcceptedByLibbox() {
        Libbox.checkConfig(SingBoxConfigGenerator().generate(main, routingPlan = plan).json)
    }

    @Test
    fun directModeWithRulesAndLanBypassIsAcceptedByLibbox() {
        val generator = SingBoxConfigGenerator(tunConfig = TunConfig.mvpDefault(bypassLocalNetworks = true))
        Libbox.checkConfig(generator.generateDirect(plan).json)
    }

    /** Real presets from the bundled data, incl. the large CN list and IDN TLDs. */
    @Test
    fun countryPresetsFromBundledDataAreAcceptedByLibbox() = kotlinx.coroutines.test.runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val builder = com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingPlanBuilder(
            com.hightemp.proxy_switcher_vpn.vpn.routing.AndroidAppPackages(context),
            com.hightemp.proxy_switcher_vpn.vpn.routing.AndroidCountryData(context)
        )
        val rules = com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingRules(
            enabled = true,
            countryPresets = listOf("RU", "CN", "IR", "DE", "US").map { code ->
                com.hightemp.proxy_switcher_vpn.vpn.routing.CountryPresetRule(code, true, RouteTarget.Direct)
            }
        )
        val countryPlan = builder.build(rules, mainProxyId = 3) { null }.plan

        org.junit.Assert.assertEquals(5, countryPlan.countryRoutes.count { it.ipRuleSetPath != null })
        Libbox.checkConfig(SingBoxConfigGenerator().generate(main, routingPlan = plan.copy(countryRoutes = countryPlan.countryRoutes)).json)
    }

    @Test
    fun configsWithoutRulesAreStillAccepted() {
        Libbox.checkConfig(SingBoxConfigGenerator().generate(main).json)
        Libbox.checkConfig(SingBoxConfigGenerator().generateDirect().json)
    }

    /**
     * Guards against a no-op check and confirms why the parser filters RE2:
     * libbox compiles `domain_regex` while building the config, so a lookahead
     * fails. (Outbound/DNS tag references are only resolved at start; the unit
     * test `SingBoxRoutingConfigTest` checks them.)
     */
    @Test
    fun libboxRejectsARegexRe2CannotCompile() {
        val broken = SingBoxConfigGenerator().generate(main, routingPlan = plan).json
            .replace("^git\\\\d+\\\\.corp\\\\.net$", "^git(?=x)")
        assertTrue(broken.contains("(?=x)"))
        assertTrue(runCatching { Libbox.checkConfig(broken) }.isFailure)
    }

    private fun route(text: String, target: RouteTarget) = DomainRoute(text, DomainRuleParser.parse(text), target)
}
