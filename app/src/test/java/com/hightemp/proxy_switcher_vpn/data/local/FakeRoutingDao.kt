package com.hightemp.proxy_switcher_vpn.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [RoutingDao]; the real SQL is covered by the instrumented `RoutingMigrationTest`. */
class FakeRoutingDao : RoutingDao {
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

    override suspend fun clearAppRules() {
        apps.value = emptyList()
    }

    override suspend fun clearDomainLists() {
        lists.value = emptyList()
    }

    override suspend fun clearCountryPresets() {
        presets.value = emptyList()
    }

    override suspend fun countRulesUsingProxy(proxyId: Long): Int =
        apps.value.count { it.targetProxyId == proxyId && it.targetKind == RouteTargetKind.PROXY } +
            lists.value.count { it.targetProxyId == proxyId && it.targetKind == RouteTargetKind.PROXY } +
            presets.value.count { it.targetProxyId == proxyId && it.targetKind == RouteTargetKind.PROXY }
}
