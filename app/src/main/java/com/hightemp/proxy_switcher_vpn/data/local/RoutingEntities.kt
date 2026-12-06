package com.hightemp.proxy_switcher_vpn.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Where a routing rule sends matching traffic. PROXY uses `targetProxyId`. */
enum class RouteTargetKind {
    DIRECT,
    PROXY,
    BLOCK
}

/**
 * Per-app rule. Apps without a row follow the main route. `targetProxyId` is
 * not a foreign key: when the proxy is deleted the id stays and the rule
 * blocks traffic until the user picks another target.
 */
@Entity(tableName = "route_app_rules")
data class RouteAppRuleEntity(
    @PrimaryKey val packageName: String,
    val targetKind: RouteTargetKind,
    val targetProxyId: Long? = null
)

/** Named domain list; [rules] is the raw text parsed by the domain rule parser. */
@Entity(tableName = "route_domain_lists")
data class RouteDomainListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val enabled: Boolean = true,
    val targetKind: RouteTargetKind,
    val targetProxyId: Long? = null,
    val rules: String = "",
    /** Display and evaluation order; lower first. */
    val position: Int = 0
)

/** Country preset keyed by ISO 3166-1 alpha-2 code (upper case). */
@Entity(tableName = "route_country_presets")
data class RouteCountryPresetEntity(
    @PrimaryKey val code: String,
    val enabled: Boolean = true,
    val targetKind: RouteTargetKind,
    val targetProxyId: Long? = null
)
