package com.hightemp.proxy_switcher_vpn.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.repository.ProxyRepository
import com.hightemp.proxy_switcher_vpn.data.repository.RoutingRepository
import com.hightemp.proxy_switcher_vpn.data.settings.SettingsRepository
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryData
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryInfo
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainListRule
import com.hightemp.proxy_switcher_vpn.vpn.routing.InstalledApp
import com.hightemp.proxy_switcher_vpn.vpn.routing.InstalledApps
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One row of the app list; [installed] is false for a stored rule of a removed app. */
data class RoutingAppRow(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val installed: Boolean,
    /** Null: the app follows the main route. */
    val target: RouteTarget?
)

/** One country of the Countries tab; [target] null means no preset. */
data class RoutingCountryRow(
    val code: String,
    val name: String,
    val target: RouteTarget?,
    /** RU, IR, CN: besides national TLDs, a curated list of the country's sites. */
    val extendedDomains: Boolean
)

data class RoutingUiState(
    val enabled: Boolean = false,
    val apps: List<RoutingAppRow> = emptyList(),
    val appsLoading: Boolean = true,
    val query: String = "",
    val showSystemApps: Boolean = false,
    val domainLists: List<DomainListRule> = emptyList(),
    val countries: List<RoutingCountryRow> = emptyList(),
    val countryQuery: String = "",
    val proxies: List<ProxyEntity> = emptyList(),
    val activeRuleCount: Int = 0,
    /** Stored rules whose proxy no longer exists; they block traffic. */
    val rulesWithDeletedProxy: Int = 0
) {
    fun isDeleted(target: RouteTarget?): Boolean =
        target is RouteTarget.Proxy && proxies.none { it.id == target.proxyId }
}

/**
 * Routing screen state and actions. Every action persists first and then
 * calls `onSaved`, which re-applies the route of a running VPN.
 */
@HiltViewModel
class RoutingViewModel @Inject constructor(
    private val routingRepository: RoutingRepository,
    private val settingsRepository: SettingsRepository,
    proxyRepository: ProxyRepository,
    private val installedApps: InstalledApps,
    private val countryData: CountryData
) : ViewModel() {
    private val installed = MutableStateFlow<List<InstalledApp>?>(null)
    private val query = MutableStateFlow("")
    private val showSystemApps = MutableStateFlow(false)
    private val countryQuery = MutableStateFlow("")
    private val storedRules = routingRepository.rules(flowOf(true))
    private val enabled = settingsRepository.settings.map { it.routingEnabled }

    private data class Filter(val query: String, val showSystem: Boolean, val countryQuery: String)

    val state: StateFlow<RoutingUiState> = combine(
        combine(enabled, storedRules, ::Pair),
        proxyRepository.getAllProxies(),
        installed,
        combine(query, showSystemApps, countryQuery, ::Filter)
    ) { (isEnabled, rules), proxies, apps, filter ->
        val proxyIds = proxies.map { it.id }.toSet()
        val allTargets = rules.apps.values + rules.domainLists.map { it.target } + rules.countryPresets.map { it.target }
        RoutingUiState(
            enabled = isEnabled,
            apps = appRows(apps.orEmpty(), rules.apps, filter),
            appsLoading = apps == null,
            query = filter.query,
            showSystemApps = filter.showSystem,
            domainLists = rules.domainLists,
            countries = countryRows(rules.countryPresets.associate { it.code to it.target }, filter.countryQuery),
            countryQuery = filter.countryQuery,
            proxies = proxies,
            activeRuleCount = rules.copy(enabled = isEnabled).activeRuleCount,
            rulesWithDeletedProxy = allTargets.count { target ->
                target is RouteTarget.Proxy && target.proxyId !in proxyIds
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoutingUiState())

    init {
        viewModelScope.launch {
            installed.value = runCatching { installedApps.list() }.getOrDefault(emptyList())
        }
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun setShowSystemApps(show: Boolean) {
        showSystemApps.value = show
    }

    fun setCountryQuery(value: String) {
        countryQuery.value = value
    }

    /** `null` removes the preset. */
    fun setCountryTarget(code: String, target: RouteTarget?, onSaved: () -> Unit) = persist(onSaved) {
        routingRepository.setCountryPreset(code, enabled = true, target = target)
    }

    fun setEnabled(enabled: Boolean, onSaved: () -> Unit) = persist(onSaved) {
        settingsRepository.setRoutingEnabled(enabled)
    }

    /** `null` removes the rule. */
    fun setAppTarget(packageName: String, target: RouteTarget?, onSaved: () -> Unit) = persist(onSaved) {
        routingRepository.setAppTarget(packageName, target)
    }

    /** `id == 0` adds a new list at the end. */
    fun saveDomainList(rule: DomainListRule, onSaved: () -> Unit) = persist(onSaved) {
        if (rule.id == 0L) {
            routingRepository.addDomainList(rule.name, rule.target, rule.rules, rule.enabled)
        } else {
            routingRepository.updateDomainList(rule)
        }
    }

    fun deleteDomainList(id: Long, onSaved: () -> Unit) = persist(onSaved) {
        routingRepository.deleteDomainList(id)
    }

    fun moveDomainList(id: Long, up: Boolean, onSaved: () -> Unit) = persist(onSaved) {
        val ids = storedRules.first().domainLists.map { it.id }.toMutableList()
        val index = ids.indexOf(id)
        val other = if (up) index - 1 else index + 1
        if (index >= 0 && other in ids.indices) {
            ids[index] = ids[other].also { ids[other] = ids[index] }
            routingRepository.reorderDomainLists(ids)
        }
    }

    private fun persist(onSaved: () -> Unit, block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
            onSaved()
        }
    }

    private val countryNames: List<Pair<CountryInfo, String>> by lazy {
        val locale = Locale.getDefault()
        countryData.countries().map { info ->
            info to Locale("", info.code).getDisplayCountry(locale).ifBlank { info.code }
        }
    }

    private fun countryRows(presets: Map<String, RouteTarget>, query: String): List<RoutingCountryRow> {
        val needle = query.trim().lowercase(Locale.ROOT)
        return countryNames
            .map { (info, name) -> RoutingCountryRow(info.code, name, presets[info.code], info.domainsFile != null) }
            .filter { row ->
                needle.isEmpty() || row.name.lowercase().contains(needle) || row.code.lowercase(Locale.ROOT) == needle
            }
            .sortedWith(compareBy<RoutingCountryRow>({ it.target == null }, { it.name.lowercase() }))
    }

    private fun appRows(
        apps: List<InstalledApp>,
        rules: Map<String, RouteTarget>,
        filter: Filter
    ): List<RoutingAppRow> {
        val installedRows = apps.map { app ->
            RoutingAppRow(app.packageName, app.label, app.isSystem, installed = true, target = rules[app.packageName])
        }
        val installedNames = apps.map { it.packageName }.toSet()
        val removedRows = rules.filterKeys { it !in installedNames }.map { (packageName, target) ->
            RoutingAppRow(packageName, packageName, isSystem = false, installed = false, target = target)
        }
        val needle = filter.query.trim().lowercase(Locale.ROOT)
        return (installedRows + removedRows)
            .filter { row -> filter.showSystem || !row.isSystem || row.target != null }
            .filter { row ->
                needle.isEmpty() ||
                    row.label.lowercase(Locale.ROOT).contains(needle) ||
                    row.packageName.lowercase(Locale.ROOT).contains(needle)
            }
            .sortedWith(compareBy<RoutingAppRow>({ it.target == null }, { it.label.lowercase(Locale.ROOT) }))
    }
}

