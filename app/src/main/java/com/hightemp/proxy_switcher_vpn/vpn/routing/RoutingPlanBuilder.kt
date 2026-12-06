package com.hightemp.proxy_switcher_vpn.vpn.routing

import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import javax.inject.Inject

/** Installed apps as seen by the VPN (primary user). */
interface AppPackages {
    val ownPackageName: String

    /** UID of an installed app, or null when it is not installed. */
    fun uidOf(packageName: String): Int?
}

/** Rules that could not be applied on this start; they never widen routing. */
data class RoutingPlanIssues(
    val uninstalledApps: List<String> = emptyList(),
    /** Names of enabled domain lists with syntax errors; they are skipped. */
    val invalidLists: List<String> = emptyList(),
    /** Proxies that rules point to but that are deleted or disabled; their rules block. */
    val unavailableProxyIds: Set<Long> = emptySet()
)

data class RoutingPlanResult(
    val plan: RoutingPlan,
    val issues: RoutingPlanIssues = RoutingPlanIssues()
)

/**
 * Turns stored [RoutingRules] into a [RoutingPlan] for one VPN start.
 * Country presets are added by TASK-240.
 */
class RoutingPlanBuilder @Inject constructor(
    private val appPackages: AppPackages
) {
    /**
     * [mainProxyId] is the proxy of the main route (null in Direct mode); it
     * is already an outbound, so it is not planned again.
     */
    suspend fun build(
        rules: RoutingRules,
        mainProxyId: Long?,
        findProxy: suspend (Long) -> ProxyEntity?
    ): RoutingPlanResult {
        if (!rules.enabled) return RoutingPlanResult(RoutingPlan.EMPTY)

        val uninstalled = mutableListOf<String>()
        val excluded = mutableListOf<String>()
        val appRoutes = mutableListOf<AppRoute>()
        rules.apps.toSortedMap().forEach { (packageName, target) ->
            if (packageName == appPackages.ownPackageName) return@forEach
            val uid = appPackages.uidOf(packageName)
            when {
                uid == null -> uninstalled += packageName
                target == RouteTarget.Direct -> excluded += packageName
                else -> appRoutes += AppRoute(packageName, listOf(uid), target)
            }
        }

        val invalidLists = mutableListOf<String>()
        val domainRoutes = rules.domainLists
            .filter { it.enabled }
            .mapNotNull { list ->
                val parsed = DomainRuleParser.parse(list.rules)
                when {
                    !parsed.isUsable -> {
                        invalidLists += list.name
                        null
                    }
                    parsed.isEmpty -> null
                    else -> DomainRoute(list.name, parsed, list.target)
                }
            }

        val usedProxyIds = (appRoutes.map { it.target } + domainRoutes.map { it.target })
            .mapNotNull { it.proxyIdOrNull }
            .filter { it != mainProxyId }
            .toSortedSet()
        val proxies = LinkedHashMap<Long, PlannedProxy>()
        val unavailable = mutableSetOf<Long>()
        usedProxyIds.forEach { id ->
            val proxy = findProxy(id)?.takeIf { it.isEnabled }
            if (proxy == null) unavailable += id else proxies[id] = PlannedProxy(proxy)
        }

        return RoutingPlanResult(
            plan = RoutingPlan(
                appRoutes = appRoutes,
                excludedPackages = excluded,
                domainRoutes = domainRoutes,
                proxies = proxies
            ),
            issues = RoutingPlanIssues(
                uninstalledApps = uninstalled,
                invalidLists = invalidLists,
                unavailableProxyIds = unavailable
            )
        )
    }
}
