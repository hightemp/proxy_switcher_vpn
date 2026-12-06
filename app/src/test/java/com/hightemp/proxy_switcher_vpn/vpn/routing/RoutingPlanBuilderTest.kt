package com.hightemp.proxy_switcher_vpn.vpn.routing

import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutingPlanBuilderTest {
    private val installed = mapOf(
        "org.telegram" to 10100,
        "com.example.games" to 10200,
        "com.example.bank" to 10300,
        OWN_PACKAGE to 10999
    )
    private val builder = RoutingPlanBuilder(
        object : AppPackages {
            override val ownPackageName = OWN_PACKAGE
            override fun uidOf(packageName: String): Int? = installed[packageName]
        },
        object : CountryData {
            private val countries = mapOf(
                "DE" to CountryInfo("DE", listOf("de")),
                "FR" to CountryInfo("FR", listOf("fr")),
                "RU" to CountryInfo("RU", listOf("ru", "su", "xn--p1ai"), "domains/ru.txt")
            )
            override fun countries(): List<CountryInfo> = countries.values.toList()
            override fun extendedDomains(country: CountryInfo): String? =
                if (country.code == "RU") "yandex.ru\nfull:gosuslugi.ru" else null
            override fun ipRuleSetPath(country: CountryInfo): String = "/files/geo/${country.code.lowercase()}.srs"
        }
    )
    private val proxies = mapOf(
        3L to proxy(3),
        7L to proxy(7),
        8L to proxy(8).copy(isEnabled = false)
    )

    @Test
    fun masterSwitchOffGivesAnEmptyPlan() = runTest {
        val result = build(rules(enabled = false))

        assertEquals(RoutingPlan.EMPTY, result.plan)
        assertEquals(RoutingPlanIssues(), result.issues)
    }

    @Test
    fun directAppsAreExcludedAndOtherAppsGetTheirUid() = runTest {
        val plan = build(rules()).plan

        assertEquals(listOf("com.example.bank"), plan.excludedPackages)
        assertEquals(
            listOf(
                AppRoute("com.example.games", listOf(10200), RouteTarget.Block),
                AppRoute("org.telegram", listOf(10100), RouteTarget.Proxy(7))
            ),
            plan.appRoutes.sortedBy { it.packageName }
        )
    }

    @Test
    fun uninstalledAndOwnAppsAreSkipped() = runTest {
        val result = build(
            rules(
                apps = mapOf(
                    "org.gone" to RouteTarget.Proxy(7),
                    "org.gone.direct" to RouteTarget.Direct,
                    OWN_PACKAGE to RouteTarget.Block
                )
            )
        )

        assertTrue(result.plan.appRoutes.isEmpty())
        assertTrue(result.plan.excludedPackages.isEmpty())
        assertEquals(listOf("org.gone", "org.gone.direct"), result.issues.uninstalledApps.sorted())
    }

    @Test
    fun onlyEnabledValidNonEmptyListsAreUsedInOrder() = runTest {
        val result = build(
            rules(
                lists = listOf(
                    DomainListRule(1, "Work", true, RouteTarget.Proxy(7), "corp.example"),
                    DomainListRule(2, "Off", false, RouteTarget.Direct, "off.example"),
                    DomainListRule(3, "Broken", true, RouteTarget.Direct, "bad_name.com"),
                    DomainListRule(4, "Empty", true, RouteTarget.Direct, "# nothing"),
                    DomainListRule(5, "RU", true, RouteTarget.Direct, "ru")
                )
            )
        )

        assertEquals(listOf("Work", "RU"), result.plan.domainRoutes.map { it.name })
        assertEquals(listOf("corp.example"), result.plan.domainRoutes.first().matchers.suffixes)
        assertEquals(listOf("Broken"), result.issues.invalidLists)
    }

    @Test
    fun usedProxiesArePlannedExceptTheMainOneAndUnusableOnesAreReported() = runTest {
        val result = build(
            rules(
                apps = mapOf("org.telegram" to RouteTarget.Proxy(7), "com.example.games" to RouteTarget.Proxy(3)),
                lists = listOf(
                    DomainListRule(1, "Disabled proxy", true, RouteTarget.Proxy(8), "a.example"),
                    DomainListRule(2, "Deleted proxy", true, RouteTarget.Proxy(42), "b.example")
                )
            ),
            mainProxyId = 3
        )

        assertEquals(setOf(7L), result.plan.proxies.keys)
        assertEquals(proxy(7), result.plan.proxies.getValue(7).proxy)
        assertEquals(setOf(8L, 42L), result.issues.unavailableProxyIds)
    }

    @Test
    fun inDirectModeEveryUsedProxyIsPlanned() = runTest {
        val result = build(
            rules(apps = mapOf("org.telegram" to RouteTarget.Proxy(3))),
            mainProxyId = null
        )

        assertEquals(setOf(3L), result.plan.proxies.keys)
    }

    @Test
    fun enabledCountryPresetsCombineTldsExtendedListAndIpRuleSet() = runTest {
        val result = build(
            rules(
                apps = emptyMap(),
                presets = listOf(
                    CountryPresetRule("DE", true, RouteTarget.Proxy(7)),
                    CountryPresetRule("FR", false, RouteTarget.Direct),
                    CountryPresetRule("RU", true, RouteTarget.Direct),
                    CountryPresetRule("ZZ", true, RouteTarget.Direct)
                )
            )
        )

        val routes = result.plan.countryRoutes
        assertEquals(listOf("DE", "RU"), routes.map { it.code })
        assertEquals(listOf("de"), routes[0].domains.suffixes)
        assertEquals("/files/geo/de.srs", routes[0].ipRuleSetPath)
        assertEquals(RouteTarget.Proxy(7), routes[0].target)
        assertEquals(listOf("ru", "su", "xn--p1ai", "yandex.ru"), routes[1].domains.suffixes)
        assertEquals(listOf("gosuslugi.ru"), routes[1].domains.domains)
        assertEquals(setOf(7L), result.plan.proxies.keys)
        assertEquals(listOf("ZZ"), result.issues.unknownCountries)
    }

    private suspend fun build(rules: RoutingRules, mainProxyId: Long? = 3) =
        builder.build(rules, mainProxyId) { id -> proxies[id] }

    private fun rules(
        enabled: Boolean = true,
        apps: Map<String, RouteTarget> = mapOf(
            "org.telegram" to RouteTarget.Proxy(7),
            "com.example.games" to RouteTarget.Block,
            "com.example.bank" to RouteTarget.Direct
        ),
        lists: List<DomainListRule> = emptyList(),
        presets: List<CountryPresetRule> = emptyList()
    ) = RoutingRules(enabled = enabled, apps = apps, domainLists = lists, countryPresets = presets)

    private fun proxy(id: Long) = ProxyEntity(id = id, host = "p$id.example", port = 1080, type = ProxyType.SOCKS5)

    private companion object {
        const val OWN_PACKAGE = "com.hightemp.proxy_switcher_vpn"
    }
}
