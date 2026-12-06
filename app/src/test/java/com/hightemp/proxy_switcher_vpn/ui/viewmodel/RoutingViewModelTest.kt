package com.hightemp.proxy_switcher_vpn.ui.viewmodel

import com.hightemp.proxy_switcher_vpn.data.local.FakeRoutingDao
import com.hightemp.proxy_switcher_vpn.data.local.ProxyDao
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.data.repository.ProxyRepository
import com.hightemp.proxy_switcher_vpn.data.repository.RoutingRepository
import com.hightemp.proxy_switcher_vpn.data.settings.SettingsRepository
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryData
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryInfo
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainListRule
import com.hightemp.proxy_switcher_vpn.vpn.routing.InstalledApp
import com.hightemp.proxy_switcher_vpn.vpn.routing.InstalledApps
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoutingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val defaultLocale = java.util.Locale.getDefault()

    @org.junit.Before
    fun englishNames() {
        java.util.Locale.setDefault(java.util.Locale.US)
    }

    @org.junit.After
    fun restoreLocale() {
        java.util.Locale.setDefault(defaultLocale)
    }

    private val routingDao = FakeRoutingDao()
    private val routing = RoutingRepository(routingDao)
    private val dataStore = FakePreferencesDataStore()
    private val apps = listOf(
        InstalledApp("org.telegram", "Telegram", isSystem = false),
        InstalledApp("com.android.chrome", "Chrome", isSystem = true),
        InstalledApp("com.example.bank", "Bank", isSystem = false),
        InstalledApp("com.google.android.gms", "Google Play services", isSystem = true)
    )
    private val proxies = listOf(ProxyEntity(id = 7, host = "second.example", port = 1080, type = ProxyType.SOCKS5, label = "Second"))

    private fun viewModel() = RoutingViewModel(
        routingRepository = routing,
        settingsRepository = SettingsRepository(dataStore),
        proxyRepository = ProxyRepository(ListProxyDao(proxies)),
        installedApps = object : InstalledApps {
            override suspend fun list(): List<InstalledApp> = apps
        },
        countryData = object : CountryData {
            override fun countries() = listOf(
                CountryInfo("DE", listOf("de")),
                CountryInfo("RU", listOf("ru", "su", "xn--p1ai"), "domains/ru.txt"),
                CountryInfo("FR", listOf("fr"))
            )
            override fun extendedDomains(country: CountryInfo): String? = null
            override fun ipRuleSetPath(country: CountryInfo): String? = null
        }
    )

    @Test
    fun appsHideSystemAppsSortRuledAppsFirstAndShowUninstalledRuledApps() = runTest {
        routing.setAppTarget("com.example.bank", RouteTarget.Direct)
        routing.setAppTarget("org.gone", RouteTarget.Block)
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()

        val rows = vm.state.value.apps
        assertEquals(listOf("com.example.bank", "org.gone", "org.telegram"), rows.map { it.packageName })
        assertEquals(RouteTarget.Direct, rows[0].target)
        assertFalse(rows[1].installed)
        assertEquals("org.gone", rows[1].label)
        assertFalse(vm.state.value.appsLoading)
    }

    @Test
    fun systemAppsCanBeShownAndRuledSystemAppsAreAlwaysVisible() = runTest {
        routing.setAppTarget("com.google.android.gms", RouteTarget.Proxy(7))
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()
        assertEquals(listOf("com.google.android.gms", "com.example.bank", "org.telegram"), vm.state.value.apps.map { it.packageName })

        vm.setShowSystemApps(true)
        advanceUntilIdle()
        assertEquals(
            listOf("com.google.android.gms", "com.example.bank", "com.android.chrome", "org.telegram"),
            vm.state.value.apps.map { it.packageName }
        )
    }

    @Test
    fun searchMatchesLabelOrPackageIgnoringCase() = runTest {
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        vm.setShowSystemApps(true)
        vm.setQuery("tele")
        advanceUntilIdle()
        assertEquals(listOf("org.telegram"), vm.state.value.apps.map { it.packageName })

        vm.setQuery("ANDROID")
        advanceUntilIdle()
        assertEquals(listOf("com.android.chrome", "com.google.android.gms"), vm.state.value.apps.map { it.packageName })
    }

    @Test
    fun changesArePersistedBeforeOnSavedRuns() = runTest {
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        var saved = 0

        vm.setAppTarget("org.telegram", RouteTarget.Proxy(7)) { saved++ }
        vm.setEnabled(true) { saved++ }
        advanceUntilIdle()

        assertEquals(2, saved)
        assertEquals(RouteTarget.Proxy(7), routing.rules(flowOf(true)).first().apps["org.telegram"])
        assertTrue(SettingsRepository(dataStore).settings.first().routingEnabled)
        assertTrue(vm.state.value.enabled)
        assertEquals(1, vm.state.value.activeRuleCount)

        vm.setAppTarget("org.telegram", null) { saved++ }
        advanceUntilIdle()
        assertEquals(3, saved)
        assertTrue(routing.rules(flowOf(true)).first().apps.isEmpty())
    }

    @Test
    fun domainListsCanBeAddedUpdatedMovedAndDeleted() = runTest {
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        var saved = 0
        vm.saveDomainList(DomainListRule(0, "Work", true, RouteTarget.Proxy(7), "corp.example")) { saved++ }
        vm.saveDomainList(DomainListRule(0, "Ads", true, RouteTarget.Block, "keyword:ads")) { saved++ }
        advanceUntilIdle()
        val (work, ads) = vm.state.value.domainLists

        vm.moveDomainList(ads.id, up = true) { saved++ }
        advanceUntilIdle()
        assertEquals(listOf("Ads", "Work"), vm.state.value.domainLists.map { it.name })

        vm.saveDomainList(work.copy(name = "Corp", enabled = false)) { saved++ }
        vm.deleteDomainList(ads.id) { saved++ }
        advanceUntilIdle()
        assertEquals(listOf(DomainListRule(work.id, "Corp", false, RouteTarget.Proxy(7), "corp.example")), vm.state.value.domainLists)
        assertEquals(5, saved)
    }

    @Test
    fun targetsOfDeletedProxiesAreFlagged() = runTest {
        routing.addDomainList("Old", RouteTarget.Proxy(42), "old.example")
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.isDeleted(RouteTarget.Proxy(42)))
        assertFalse(state.isDeleted(RouteTarget.Proxy(7)))
        assertFalse(state.isDeleted(RouteTarget.Block))
        assertEquals(1, state.rulesWithDeletedProxy)
        assertEquals(proxies, state.proxies)
    }

    @Test
    fun countriesAreNamedSortedWithPresetsFirstAndSearchable() = runTest {
        routing.setCountryPreset("RU", enabled = true, target = RouteTarget.Direct)
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()

        val rows = vm.state.value.countries
        assertEquals(listOf("RU", "FR", "DE"), rows.map { it.code })
        assertEquals("Russia", rows[0].name)
        assertEquals(RouteTarget.Direct, rows[0].target)
        assertTrue(rows[0].extendedDomains)
        assertFalse(rows[1].extendedDomains)

        vm.setCountryQuery("ger")
        advanceUntilIdle()
        assertEquals(listOf("DE"), vm.state.value.countries.map { it.code })
        vm.setCountryQuery("fr")
        advanceUntilIdle()
        assertEquals(listOf("FR"), vm.state.value.countries.map { it.code })
    }

    @Test
    fun countryTargetIsStoredAndNullRemovesThePreset() = runTest {
        val vm = viewModel()
        backgroundScope.launch { vm.state.collect {} }
        var saved = 0

        vm.setCountryTarget("DE", RouteTarget.Proxy(7)) { saved++ }
        advanceUntilIdle()
        assertEquals(RouteTarget.Proxy(7), routing.rules(flowOf(true)).first().countryPresets.single().target)
        assertTrue(routing.rules(flowOf(true)).first().countryPresets.single().enabled)

        vm.setCountryTarget("DE", null) { saved++ }
        advanceUntilIdle()
        assertTrue(routing.rules(flowOf(true)).first().countryPresets.isEmpty())
        assertEquals(2, saved)
    }

    /** Read-only proxy list; the routing screen never edits proxies. */
    private class ListProxyDao(private val items: List<ProxyEntity>) : ProxyDao {
        override fun getAllProxies(): Flow<List<ProxyEntity>> = MutableStateFlow(items)
        override suspend fun getProxyById(id: Long): ProxyEntity? = items.firstOrNull { it.id == id }
        override suspend fun insertProxy(proxy: ProxyEntity): Long = error("read-only")
        override suspend fun updateProxy(proxy: ProxyEntity) = error("read-only")
        override suspend fun deleteProxy(proxy: ProxyEntity) = error("read-only")
        override suspend fun insertProxies(proxies: List<ProxyEntity>): List<Long> = error("read-only")
        override suspend fun updateProxies(proxies: List<ProxyEntity>) = error("read-only")
    }
}
