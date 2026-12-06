package com.hightemp.proxy_switcher_vpn.data.repository

import com.hightemp.proxy_switcher_vpn.data.local.RouteAppRuleEntity
import com.hightemp.proxy_switcher_vpn.data.local.RouteCountryPresetEntity
import com.hightemp.proxy_switcher_vpn.data.local.RouteDomainListEntity
import com.hightemp.proxy_switcher_vpn.data.local.RoutingDao
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryPresetRule
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainListRule
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingRules
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class RoutingRepository @Inject constructor(
    private val routingDao: RoutingDao
) {
    /** Stored rules; [RoutingRules.enabled] comes from [masterSwitch]. */
    fun rules(masterSwitch: Flow<Boolean>): Flow<RoutingRules> {
        return combine(
            masterSwitch,
            routingDao.appRules(),
            routingDao.domainLists(),
            routingDao.countryPresets()
        ) { enabled, apps, lists, presets ->
            RoutingRules(
                enabled = enabled,
                apps = apps.associate { it.packageName to RouteTarget.of(it.targetKind, it.targetProxyId) },
                domainLists = lists.map { it.toRule() },
                countryPresets = presets.map {
                    CountryPresetRule(it.code, it.enabled, RouteTarget.of(it.targetKind, it.targetProxyId))
                }
            )
        }
    }

    /** `null` removes the rule, so the app follows the main route. */
    suspend fun setAppTarget(packageName: String, target: RouteTarget?) {
        if (target == null) {
            routingDao.deleteAppRule(packageName)
        } else {
            routingDao.upsertAppRule(RouteAppRuleEntity(packageName, target.kind, target.proxyIdOrNull))
        }
    }

    /** Adds a list at the end and returns its id. */
    suspend fun addDomainList(name: String, target: RouteTarget, rules: String, enabled: Boolean = true): Long {
        return routingDao.insertDomainList(
            RouteDomainListEntity(
                name = name.trim(),
                enabled = enabled,
                targetKind = target.kind,
                targetProxyId = target.proxyIdOrNull,
                rules = rules,
                position = routingDao.maxDomainListPosition() + 1
            )
        )
    }

    suspend fun updateDomainList(rule: DomainListRule) {
        val current = routingDao.domainList(rule.id) ?: return
        routingDao.updateDomainList(
            current.copy(
                name = rule.name.trim(),
                enabled = rule.enabled,
                targetKind = rule.target.kind,
                targetProxyId = rule.target.proxyIdOrNull,
                rules = rule.rules
            )
        )
    }

    suspend fun deleteDomainList(id: Long) = routingDao.deleteDomainList(id)

    suspend fun reorderDomainLists(orderedIds: List<Long>) {
        routingDao.reorderDomainLists(orderedIds, routingDao.domainLists().first())
    }

    /** `null` removes the preset. */
    suspend fun setCountryPreset(code: String, enabled: Boolean, target: RouteTarget?) {
        val normalized = code.uppercase(Locale.ROOT)
        if (target == null) {
            routingDao.deleteCountryPreset(normalized)
        } else {
            routingDao.upsertCountryPreset(
                RouteCountryPresetEntity(normalized, enabled, target.kind, target.proxyIdOrNull)
            )
        }
    }

    /** Rules that point at [proxyId]; shown before the proxy is deleted. */
    suspend fun countRulesUsingProxy(proxyId: Long): Int = routingDao.countRulesUsingProxy(proxyId)

    private fun RouteDomainListEntity.toRule() = DomainListRule(
        id = id,
        name = name,
        enabled = enabled,
        target = RouteTarget.of(targetKind, targetProxyId),
        rules = rules
    )
}
