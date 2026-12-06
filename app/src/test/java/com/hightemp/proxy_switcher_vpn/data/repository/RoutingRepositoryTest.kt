package com.hightemp.proxy_switcher_vpn.data.repository

import com.hightemp.proxy_switcher_vpn.data.local.RouteAppRuleEntity
import com.hightemp.proxy_switcher_vpn.data.local.RouteTargetKind
import com.hightemp.proxy_switcher_vpn.data.local.FakeRoutingDao
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.utils.ProxyRef
import com.hightemp.proxy_switcher_vpn.utils.TransferTarget
import com.hightemp.proxy_switcher_vpn.utils.TransferredCountry
import com.hightemp.proxy_switcher_vpn.utils.TransferredDomainList
import com.hightemp.proxy_switcher_vpn.utils.TransferredRouting
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryPresetRule
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RoutingRepositoryTest {
    private val dao = FakeRoutingDao()
    private val repository = RoutingRepository(dao)

    @Test
    fun appTargetIsStoredAndNullRemovesTheRule() = runTest {
        repository.setAppTarget("org.example", RouteTarget.Proxy(3))
        assertEquals(RouteAppRuleEntity("org.example", RouteTargetKind.PROXY, 3), dao.apps.value.single())

        repository.setAppTarget("org.example", RouteTarget.Block)
        assertEquals(RouteTargetKind.BLOCK, dao.apps.value.single().targetKind)
        assertNull(dao.apps.value.single().targetProxyId)

        repository.setAppTarget("org.example", null)
        assertEquals(emptyList<RouteAppRuleEntity>(), dao.apps.value)
    }

    @Test
    fun domainListsAppendInOrderAndCanBeReordered() = runTest {
        val first = repository.addDomainList("  First ", RouteTarget.Direct, "a.com")
        val second = repository.addDomainList("Second", RouteTarget.Block, "b.com")
        val third = repository.addDomainList("Third", RouteTarget.Proxy(1), "c.com")

        assertEquals(listOf("First", "Second", "Third"), rules().domainLists.map { it.name })

        repository.reorderDomainLists(listOf(third, first, second))
        assertEquals(listOf("Third", "First", "Second"), rules().domainLists.map { it.name })
    }

    @Test
    fun updateKeepsPositionAndChangesTargetAndText() = runTest {
        val id = repository.addDomainList("List", RouteTarget.Direct, "a.com")
        val stored = rules().domainLists.single()

        repository.updateDomainList(stored.copy(enabled = false, target = RouteTarget.Proxy(9), rules = "b.com"))

        val updated = rules().domainLists.single()
        assertEquals(id, updated.id)
        assertFalse(updated.enabled)
        assertEquals(RouteTarget.Proxy(9), updated.target)
        assertEquals("b.com", updated.rules)
        assertEquals(0, dao.lists.value.single().position)
    }

    @Test
    fun countryCodesAreUpperCasedAndNullRemovesThePreset() = runTest {
        repository.setCountryPreset("ru", enabled = true, target = RouteTarget.Direct)
        assertEquals("RU", rules().countryPresets.single().code)

        repository.setCountryPreset("RU", enabled = true, target = null)
        assertEquals(0, rules().countryPresets.size)
    }

    @Test
    fun masterSwitchComesFromSettings() = runTest {
        repository.setAppTarget("org.example", RouteTarget.Direct)

        assertFalse(repository.rules(flowOf(false)).first().enabled)
        assertEquals(1, repository.rules(flowOf(true)).first().activeRuleCount)
    }

    @Test
    fun importReplaceClearsOldRulesAndResolvesProxyReferences() = runTest {
        repository.setAppTarget("org.old", RouteTarget.Block)
        repository.addDomainList("Old", RouteTarget.Direct, "old.example")
        repository.setCountryPreset("DE", true, RouteTarget.Direct)
        val proxies = listOf(ProxyEntity(id = 7, host = "Second.example", port = 1080, type = ProxyType.SOCKS5, username = "u"))
        val ref = ProxyRef(ProxyType.SOCKS5, "second.example", 1080, "u")

        val unmatched = repository.importRules(
            TransferredRouting(
                enabled = true,
                bypassLocalNetworks = true,
                apps = mapOf("org.telegram" to TransferTarget.Proxy(ref), "org.gone" to TransferTarget.Proxy(null)),
                domainLists = listOf(TransferredDomainList("Work", true, TransferTarget.Proxy(ref.copy(port = 9)), "corp.example")),
                countries = listOf(TransferredCountry("RU", false, TransferTarget.Direct))
            ),
            replace = true,
            proxies = proxies
        )

        val rules = rules()
        assertEquals(2, unmatched)
        assertEquals(mapOf("org.telegram" to RouteTarget.Proxy(7), "org.gone" to RouteTarget.Block), rules.apps)
        assertEquals(listOf("Work"), rules.domainLists.map { it.name })
        assertEquals(RouteTarget.Block, rules.domainLists.single().target)
        assertEquals(listOf(CountryPresetRule("RU", false, RouteTarget.Direct)), rules.countryPresets)
    }

    @Test
    fun importMergeOverridesByPackageListNameAndCountryAndKeepsTheRest() = runTest {
        repository.setAppTarget("org.keep", RouteTarget.Block)
        repository.setAppTarget("org.telegram", RouteTarget.Direct)
        repository.addDomainList("Keep", RouteTarget.Direct, "keep.example")
        repository.addDomainList("Work", RouteTarget.Direct, "old.example")
        repository.setCountryPreset("DE", true, RouteTarget.Direct)

        val unmatched = repository.importRules(
            TransferredRouting(
                enabled = false,
                bypassLocalNetworks = true,
                apps = mapOf("org.telegram" to TransferTarget.Block),
                domainLists = listOf(
                    TransferredDomainList("Work", false, TransferTarget.Block, "new.example"),
                    TransferredDomainList("Ads", true, TransferTarget.Block, "keyword:ads")
                ),
                countries = listOf(TransferredCountry("DE", true, TransferTarget.Block))
            ),
            replace = false,
            proxies = emptyList()
        )

        val rules = rules()
        assertEquals(0, unmatched)
        assertEquals(mapOf("org.keep" to RouteTarget.Block, "org.telegram" to RouteTarget.Block), rules.apps)
        assertEquals(listOf("Keep", "Work", "Ads"), rules.domainLists.map { it.name })
        assertEquals("new.example", rules.domainLists.single { it.name == "Work" }.rules)
        assertFalse(rules.domainLists.single { it.name == "Work" }.enabled)
        assertEquals(RouteTarget.Block, rules.countryPresets.single().target)
    }

    private suspend fun rules() = repository.rules(flowOf(true)).first()
}
