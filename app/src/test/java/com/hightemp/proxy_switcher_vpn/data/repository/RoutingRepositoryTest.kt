package com.hightemp.proxy_switcher_vpn.data.repository

import com.hightemp.proxy_switcher_vpn.data.local.RouteAppRuleEntity
import com.hightemp.proxy_switcher_vpn.data.local.RouteCountryPresetEntity
import com.hightemp.proxy_switcher_vpn.data.local.RouteDomainListEntity
import com.hightemp.proxy_switcher_vpn.data.local.RouteTargetKind
import com.hightemp.proxy_switcher_vpn.data.local.RoutingDao
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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

    private suspend fun rules() = repository.rules(flowOf(true)).first()
}

/** In-memory DAO; the SQL itself is covered by the instrumented `RoutingMigrationTest`. */
private class FakeRoutingDao : RoutingDao {
    val apps = MutableStateFlow(emptyList<RouteAppRuleEntity>())
    val lists = MutableStateFlow(emptyList<RouteDomainListEntity>())
    val presets = MutableStateFlow(emptyList<RouteCountryPresetEntity>())
    private var nextId = 1L

    override fun appRules(): Flow<List<RouteAppRuleEntity>> = apps.map { list -> list.sortedBy { it.packageName } }

    override suspend fun upsertAppRule(rule: RouteAppRuleEntity) {
        apps.value = apps.value.filterNot { it.packageName == rule.packageName } + rule
    }

    override suspend fun deleteAppRule(packageName: String) {
        apps.value = apps.value.filterNot { it.packageName == packageName }
    }

    override fun domainLists(): Flow<List<RouteDomainListEntity>> =
        lists.map { list -> list.sortedWith(compareBy({ it.position }, { it.id })) }

    override suspend fun domainList(id: Long) = lists.value.firstOrNull { it.id == id }

    override suspend fun maxDomainListPosition() = lists.value.maxOfOrNull { it.position } ?: -1

    override suspend fun insertDomainList(list: RouteDomainListEntity): Long {
        val id = nextId++
        lists.value = lists.value + list.copy(id = id)
        return id
    }

    override suspend fun updateDomainList(list: RouteDomainListEntity) = updateDomainLists(listOf(list))

    override suspend fun updateDomainLists(lists: List<RouteDomainListEntity>) {
        val byId = lists.associateBy { it.id }
        this.lists.value = this.lists.value.map { byId[it.id] ?: it }
    }

    override suspend fun deleteDomainList(id: Long) {
        lists.value = lists.value.filterNot { it.id == id }
    }

    override fun countryPresets(): Flow<List<RouteCountryPresetEntity>> = presets.map { list -> list.sortedBy { it.code } }

    override suspend fun upsertCountryPreset(preset: RouteCountryPresetEntity) {
        presets.value = presets.value.filterNot { it.code == preset.code } + preset
    }

    override suspend fun deleteCountryPreset(code: String) {
        presets.value = presets.value.filterNot { it.code == code }
    }

    override suspend fun countRulesUsingProxy(proxyId: Long): Int = error("covered by the instrumented test")
}
