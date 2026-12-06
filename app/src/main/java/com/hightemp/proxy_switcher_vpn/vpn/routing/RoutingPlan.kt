package com.hightemp.proxy_switcher_vpn.vpn.routing

import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.vpn.singbox.SingBoxProxyEndpoint

/** An app rule with the app's UIDs resolved for this start. */
data class AppRoute(
    val packageName: String,
    val uids: List<Int>,
    val target: RouteTarget
)

/** A usable, non-empty domain list. */
data class DomainRoute(
    val name: String,
    val matchers: ParsedDomainList,
    val target: RouteTarget
)

/**
 * An enabled country preset: its national TLDs and extended list as domain
 * matchers (these also steer DNS), and its IPv4 rule-set (route rules only).
 */
data class CountryRoute(
    val code: String,
    val domains: ParsedDomainList,
    /** Absolute path of the binary rule-set, or null when it is unavailable. */
    val ipRuleSetPath: String?,
    val target: RouteTarget
)

/** A proxy used by rules, with the endpoint sing-box should dial. */
data class PlannedProxy(
    val proxy: ProxyEntity,
    val endpoint: SingBoxProxyEndpoint = SingBoxProxyEndpoint.fromProxy(proxy)
)

/**
 * Routing rules resolved for one VPN start, with no Android calls left.
 * Built by the runtime from [RoutingRules]; consumed by the config generator.
 * A [RouteTarget.Proxy] whose id is not in [proxies] (deleted or unusable)
 * is generated as reject.
 */
data class RoutingPlan(
    /** Apps routed to a proxy or blocked; Direct apps are in [excludedPackages]. */
    val appRoutes: List<AppRoute> = emptyList(),
    /** Apps kept out of the VPN entirely. */
    val excludedPackages: List<String> = emptyList(),
    val domainRoutes: List<DomainRoute> = emptyList(),
    val countryRoutes: List<CountryRoute> = emptyList(),
    val proxies: Map<Long, PlannedProxy> = emptyMap()
) {
    val isEmpty: Boolean
        get() = appRoutes.isEmpty() && excludedPackages.isEmpty() && domainRoutes.isEmpty() && countryRoutes.isEmpty()

    companion object {
        val EMPTY = RoutingPlan()
    }
}
