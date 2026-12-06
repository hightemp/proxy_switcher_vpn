package com.hightemp.proxy_switcher_vpn.vpn.routing

import com.hightemp.proxy_switcher_vpn.data.local.RouteTargetKind

/** Where a routing rule sends matching traffic. */
sealed interface RouteTarget {
    data object Direct : RouteTarget

    data object Block : RouteTarget

    /** [proxyId] may point to a deleted proxy; such a rule blocks (fail-closed). */
    data class Proxy(val proxyId: Long) : RouteTarget

    val kind: RouteTargetKind
        get() = when (this) {
            Direct -> RouteTargetKind.DIRECT
            Block -> RouteTargetKind.BLOCK
            is Proxy -> RouteTargetKind.PROXY
        }

    val proxyIdOrNull: Long?
        get() = (this as? Proxy)?.proxyId

    companion object {
        /** A PROXY row without an id cannot route anywhere, so it blocks. */
        fun of(kind: RouteTargetKind, proxyId: Long?): RouteTarget = when (kind) {
            RouteTargetKind.DIRECT -> Direct
            RouteTargetKind.BLOCK -> Block
            RouteTargetKind.PROXY -> proxyId?.let(::Proxy) ?: Block
        }
    }
}

data class DomainListRule(
    val id: Long,
    val name: String,
    val enabled: Boolean,
    val target: RouteTarget,
    val rules: String
)

data class CountryPresetRule(
    val code: String,
    val enabled: Boolean,
    val target: RouteTarget
)

/** All stored routing rules plus the master switch, in evaluation order. */
data class RoutingRules(
    val enabled: Boolean = false,
    val apps: Map<String, RouteTarget> = emptyMap(),
    val domainLists: List<DomainListRule> = emptyList(),
    val countryPresets: List<CountryPresetRule> = emptyList()
) {
    /** Rules that take part in routing: master switch on, list/preset enabled. */
    val activeRuleCount: Int
        get() = if (!enabled) {
            0
        } else {
            apps.size + domainLists.count { it.enabled } + countryPresets.count { it.enabled }
        }

    /** Proxy ids referenced by active rules (may include deleted proxies). */
    val usedProxyIds: Set<Long>
        get() {
            if (!enabled) return emptySet()
            return buildSet {
                apps.values.forEach { target -> target.proxyIdOrNull?.let(::add) }
                domainLists.filter { it.enabled }.forEach { list -> list.target.proxyIdOrNull?.let(::add) }
                countryPresets.filter { it.enabled }.forEach { preset -> preset.target.proxyIdOrNull?.let(::add) }
            }
        }
}
