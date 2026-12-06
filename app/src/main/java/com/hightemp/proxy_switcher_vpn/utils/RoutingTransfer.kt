package com.hightemp.proxy_switcher_vpn.utils

import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingRules
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Routing rules and the LAN option to export next to the proxies. */
data class RoutingExport(
    val rules: RoutingRules,
    val bypassLocalNetworks: Boolean
)

/** A proxy referenced by its identity, not by its database id. */
data class ProxyRef(
    val type: ProxyType,
    val host: String,
    val port: Int,
    val username: String?
) {
    fun matches(proxy: ProxyEntity): Boolean =
        proxy.type == type && proxy.host.equals(host, ignoreCase = true) && proxy.port == port &&
            proxy.username.orEmpty() == username.orEmpty()

    companion object {
        fun of(proxy: ProxyEntity) = ProxyRef(proxy.type, proxy.host, proxy.port, proxy.username)
    }
}

sealed interface TransferTarget {
    data object Direct : TransferTarget

    data object Block : TransferTarget

    /** [ref] is null when the proxy was already deleted when exporting. */
    data class Proxy(val ref: ProxyRef?) : TransferTarget
}

data class TransferredDomainList(
    val name: String,
    val enabled: Boolean,
    val target: TransferTarget,
    val rules: String
)

data class TransferredCountry(
    val code: String,
    val enabled: Boolean,
    val target: TransferTarget
)

data class TransferredRouting(
    val enabled: Boolean,
    val bypassLocalNetworks: Boolean,
    val apps: Map<String, TransferTarget>,
    val domainLists: List<TransferredDomainList>,
    val countries: List<TransferredCountry>
)

/** JSON form of the `routing` section; contains no secrets. */
internal object RoutingTransferJson {
    fun encode(export: RoutingExport, proxies: List<ProxyEntity>): JsonObject {
        val byId = proxies.associateBy { it.id }
        fun JsonObjectBuilder.target(target: RouteTarget) {
            put(
                "target",
                buildJsonObject {
                    when (target) {
                        RouteTarget.Direct -> put("kind", "DIRECT")
                        RouteTarget.Block -> put("kind", "BLOCK")
                        is RouteTarget.Proxy -> {
                            put("kind", "PROXY")
                            byId[target.proxyId]?.let { proxy ->
                                put(
                                    "proxy",
                                    buildJsonObject {
                                        put("type", proxy.type.name)
                                        put("host", proxy.host)
                                        put("port", proxy.port)
                                        proxy.username?.let { put("username", it) }
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
        val rules = export.rules
        return buildJsonObject {
            put("enabled", rules.enabled)
            put("bypassLocalNetworks", export.bypassLocalNetworks)
            put("apps", buildJsonArray {
                rules.apps.toSortedMap().forEach { (packageName, target) ->
                    add(buildJsonObject { put("package", packageName); target(target) })
                }
            })
            put("domainLists", buildJsonArray {
                rules.domainLists.forEach { list ->
                    add(buildJsonObject {
                        put("name", list.name)
                        put("enabled", list.enabled)
                        target(list.target)
                        put("rules", list.rules)
                    })
                }
            })
            put("countries", buildJsonArray {
                rules.countryPresets.forEach { preset ->
                    add(buildJsonObject {
                        put("code", preset.code)
                        put("enabled", preset.enabled)
                        target(preset.target)
                    })
                }
            })
        }
    }

    fun decode(element: JsonElement): TransferredRouting {
        val root = element.jsonObject
        fun JsonObject.bool(key: String, default: Boolean) = this[key]?.jsonPrimitive?.booleanOrNull ?: default
        fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.content
        fun JsonObject.target(): TransferTarget {
            val target = getValue("target").jsonObject
            return when (target.string("kind")) {
                "DIRECT" -> TransferTarget.Direct
                "PROXY" -> TransferTarget.Proxy(
                    target["proxy"]?.jsonObject?.let { proxy ->
                        ProxyRef(
                            type = ProxyType.valueOf(proxy.string("type")!!),
                            host = proxy.string("host")!!,
                            port = proxy["port"]!!.jsonPrimitive.intOrNull!!,
                            username = proxy.string("username")
                        )
                    }
                )
                else -> TransferTarget.Block
            }
        }
        fun section(key: String) = root[key]?.jsonArray.orEmpty().map { it.jsonObject }
        return TransferredRouting(
            enabled = root.bool("enabled", false),
            bypassLocalNetworks = root.bool("bypassLocalNetworks", true),
            apps = section("apps").associate { it.string("package")!! to it.target() },
            domainLists = section("domainLists").map {
                TransferredDomainList(it.string("name")!!, it.bool("enabled", true), it.target(), it.string("rules").orEmpty())
            },
            countries = section("countries").map {
                TransferredCountry(it.string("code")!!.uppercase(), it.bool("enabled", true), it.target())
            }
        )
    }
}
