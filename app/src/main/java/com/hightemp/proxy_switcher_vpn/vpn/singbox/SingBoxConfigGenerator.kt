package com.hightemp.proxy_switcher_vpn.vpn.singbox

import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.proxy.SshKeys
import com.hightemp.proxy_switcher_vpn.vpn.dns.DnsMode
import com.hightemp.proxy_switcher_vpn.vpn.dns.DnsTransport
import com.hightemp.proxy_switcher_vpn.vpn.routing.ParsedDomainList
import com.hightemp.proxy_switcher_vpn.vpn.routing.PlannedProxy
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingPlan
import com.hightemp.proxy_switcher_vpn.vpn.tun.TunConfig
import com.hightemp.proxy_switcher_vpn.vpn.udp.UdpPolicy

data class GeneratedSingBoxConfig(
    val json: String,
    val maskedPreview: String,
    val udpPolicy: UdpPolicy
)

data class SingBoxProxyEndpoint(
    val server: String,
    val tlsServerName: String? = null,
    val domainResolver: String? = null
) {
    companion object {
        fun fromProxy(selectedProxy: ProxyEntity): SingBoxProxyEndpoint {
            val trimmedHost = selectedProxy.host.trim()
            return SingBoxProxyEndpoint(
                server = trimmedHost,
                domainResolver = if (trimmedHost.isNumericAddressLiteral()) {
                    null
                } else {
                    DEFAULT_PROXY_HOST_BOOTSTRAP_DNS_TAG
                }
            )
        }

        fun resolved(
            selectedProxy: ProxyEntity,
            resolvedServer: String
        ): SingBoxProxyEndpoint {
            val trimmedHost = selectedProxy.host.trim()
            val trimmedServer = resolvedServer.trim()
            return SingBoxProxyEndpoint(
                server = trimmedServer,
                tlsServerName = trimmedHost.takeIf {
                    selectedProxy.type == ProxyType.HTTPS &&
                        trimmedServer != trimmedHost &&
                        !trimmedHost.isNumericAddressLiteral()
                },
                domainResolver = null
            )
        }
    }
}

class SingBoxConfigGenerator(
    private val serializer: SingBoxConfigSerializer = SingBoxConfigSerializer(),
    private val tunConfig: TunConfig = TunConfig.mvpDefault(),
    private val dnsMode: DnsMode = DnsMode.proxySafeDoh(DEFAULT_PROXY_OUTBOUND_TAG),
    private val udpPolicy: UdpPolicy = UdpPolicy.mvpDefault()
) {
    fun generate(
        selectedProxy: ProxyEntity,
        proxyEndpoint: SingBoxProxyEndpoint = SingBoxProxyEndpoint.fromProxy(selectedProxy),
        routingPlan: RoutingPlan = RoutingPlan.EMPTY
    ): GeneratedSingBoxConfig {
        require(selectedProxy.host.isNotBlank()) { "Proxy host must not be blank." }
        require(proxyEndpoint.server.isNotBlank()) { "Proxy endpoint server must not be blank." }
        require(selectedProxy.port in 1..65535) { "Proxy port must be between 1 and 65535." }
        require(tunConfig.isIpv4Only) { "MVP sing-box config supports IPv4-only TUN settings." }
        require(dnsMode.isProxySafe) { "MVP DNS must use a proxy-safe route." }
        require(dnsMode.transport == DnsTransport.DNS_OVER_HTTPS) {
            "MVP sing-box config currently supports DNS over HTTPS."
        }
        require(udpPolicy.blocksUdp443) { "MVP UDP policy must block UDP/443." }

        val routing = resolveRouting(
            plan = routingPlan,
            finalOutboundTag = DEFAULT_PROXY_OUTBOUND_TAG,
            mainProxyId = selectedProxy.id
        )
        val config = buildConfig(
            dnsMode = dnsMode,
            includeProxyHostBootstrap = proxyEndpoint.domainResolver != null || routing.needsProxyHostBootstrap,
            outbounds = listOf(selectedProxy.toOutbound(proxyEndpoint, DEFAULT_PROXY_OUTBOUND_TAG)),
            finalOutboundTag = DEFAULT_PROXY_OUTBOUND_TAG,
            autoDetectInterface = !proxyEndpoint.server.isLoopbackAddressLiteral(),
            routing = routing
        )

        return GeneratedSingBoxConfig(
            json = serializer.serialize(config),
            maskedPreview = serializer.serialize(config, maskSecrets = true),
            udpPolicy = udpPolicy
        )
    }

    fun generateDirect(routingPlan: RoutingPlan = RoutingPlan.EMPTY): GeneratedSingBoxConfig {
        require(tunConfig.isIpv4Only) { "MVP sing-box config supports IPv4-only TUN settings." }
        require(udpPolicy.blocksUdp443) { "MVP UDP policy must block UDP/443." }

        val directDnsMode = DnsMode.directDoh()
        require(directDnsMode.isProxySafe) {
            "Direct VPN mode DNS must use an explicit routed detour."
        }

        val routing = resolveRouting(
            plan = routingPlan,
            finalOutboundTag = DEFAULT_DIRECT_OUTBOUND_TAG,
            mainProxyId = null
        )
        val config = buildConfig(
            dnsMode = directDnsMode,
            includeProxyHostBootstrap = routing.needsProxyHostBootstrap,
            outbounds = listOf(SingBoxDirectOutbound()),
            finalOutboundTag = DEFAULT_DIRECT_OUTBOUND_TAG,
            autoDetectInterface = true,
            routing = routing
        )

        return GeneratedSingBoxConfig(
            json = serializer.serialize(config),
            maskedPreview = serializer.serialize(config, maskSecrets = true),
            udpPolicy = udpPolicy
        )
    }

    private fun buildConfig(
        dnsMode: DnsMode,
        includeProxyHostBootstrap: Boolean,
        outbounds: List<SingBoxOutbound>,
        finalOutboundTag: String,
        autoDetectInterface: Boolean,
        routing: ResolvedRouting
    ): SingBoxConfig {
        val dns = dnsMode.toDnsConfig(includeProxyHostBootstrap = includeProxyHostBootstrap)
        return SingBoxConfig(
            dns = dns.copy(
                servers = dns.servers + routing.dnsServers,
                rules = routing.dnsRules
            ),
            inbounds = listOf(tunConfig.toTunInbound().copy(excludePackages = routing.excludedPackages)),
            outbounds = outbounds + routing.outbounds,
            route = SingBoxRouteConfig(
                finalTag = finalOutboundTag,
                autoDetectInterface = autoDetectInterface,
                // Safety rules first: user rules never re-enable QUIC or private DNS.
                rules = listOf(
                    SingBoxSniffRouteRule(),
                    SingBoxDnsHijackRouteRule(),
                    tunConfig.toPrivateDnsRejectRule()
                ) + udpPolicy.toRouteRules() + routing.routeRules,
                ruleSets = routing.ruleSets
            )
        )
    }

    /** Outbounds, route rules and DNS pieces produced by the user's routing rules. */
    private data class ResolvedRouting(
        val outbounds: List<SingBoxOutbound> = emptyList(),
        val routeRules: List<SingBoxRouteRule> = emptyList(),
        val dnsServers: List<SingBoxDnsServer> = emptyList(),
        val dnsRules: List<SingBoxDnsRule> = emptyList(),
        val excludedPackages: List<String> = emptyList(),
        val needsProxyHostBootstrap: Boolean = false,
        val ruleSets: List<SingBoxLocalRuleSet> = emptyList()
    )

    /**
     * Order: apps (`user_id`) → domain lists, after the safety rules. A target
     * that cannot be reached (Block, deleted or unusable proxy) becomes reject;
     * nothing ever falls back to Direct or to the main proxy.
     */
    private fun resolveRouting(
        plan: RoutingPlan,
        finalOutboundTag: String,
        mainProxyId: Long?
    ): ResolvedRouting {
        if (plan.isEmpty) return ResolvedRouting()

        val proxyOutbounds = LinkedHashMap<Long, Pair<SingBoxOutbound, SingBoxProxyEndpoint>>()
        val unusableProxyIds = mutableSetOf<Long>()
        var needsDirectOutbound = false

        fun outboundTag(target: RouteTarget): String? = when (target) {
            RouteTarget.Block -> null
            RouteTarget.Direct -> {
                if (finalOutboundTag != DEFAULT_DIRECT_OUTBOUND_TAG) needsDirectOutbound = true
                DEFAULT_DIRECT_OUTBOUND_TAG
            }
            is RouteTarget.Proxy -> {
                val id = target.proxyId
                when {
                    id == mainProxyId -> DEFAULT_PROXY_OUTBOUND_TAG
                    id in proxyOutbounds -> proxyOutboundTag(id)
                    id in unusableProxyIds -> null
                    else -> {
                        val planned = plan.proxies[id]
                        val outbound = planned?.toOutboundOrNull(proxyOutboundTag(id))
                        if (planned == null || outbound == null) {
                            unusableProxyIds += id
                            null
                        } else {
                            proxyOutbounds[id] = outbound to planned.endpoint
                            proxyOutboundTag(id)
                        }
                    }
                }
            }
        }

        val appRules = plan.appRoutes
            .filter { it.uids.isNotEmpty() }
            .groupBy { outboundTag(it.target) }
            .map { (tag, routes) ->
                SingBoxUserRouteRule(userIds = routes.flatMap { it.uids }.distinct().sorted(), outbound = tag)
            }

        val dnsServers = LinkedHashMap<String, SingBoxDnsServer>()
        val dnsRules = mutableListOf<SingBoxDnsRule>()
        fun domainRule(matchers: ParsedDomainList, target: RouteTarget): SingBoxRouteRule {
            val tag = outboundTag(target)
            val match = matchers.toDomainMatch()
            val server = when (tag) {
                null -> null
                finalOutboundTag -> DEFAULT_DNS_SERVER_TAG
                else -> "$DEFAULT_DNS_SERVER_TAG-$tag".also { serverTag ->
                    dnsServers.getOrPut(serverTag) { routedDnsServer(serverTag, tag) }
                }
            }
            dnsRules += SingBoxDnsRule(match = match, server = server)
            return SingBoxUserRouteRule(match = match, outbound = tag)
        }

        val domainRules = plan.domainRoutes
            .filter { it.matchers.isUsable && !it.matchers.isEmpty }
            .map { route -> domainRule(route.matchers, route.target) }
        // Country domains (with DNS) first, then country IP ranges (route only).
        val countryDomainRules = plan.countryRoutes
            .filter { it.domains.isUsable && !it.domains.isEmpty }
            .map { route -> domainRule(route.domains, route.target) }
        val countryIpRoutes = plan.countryRoutes.filter { it.ipRuleSetPath != null }
        val ruleSets = countryIpRoutes.map { route ->
            SingBoxLocalRuleSet(tag = countryRuleSetTag(route.code), path = route.ipRuleSetPath!!)
        }
        val countryIpRules = countryIpRoutes.map { route ->
            SingBoxRuleSetRouteRule(ruleSetTag = countryRuleSetTag(route.code), outbound = outboundTag(route.target))
        }

        return ResolvedRouting(
            outbounds = buildList {
                if (needsDirectOutbound) add(SingBoxDirectOutbound())
                addAll(proxyOutbounds.values.map { it.first })
            },
            routeRules = appRules + domainRules + countryDomainRules + countryIpRules,
            dnsServers = dnsServers.values.toList(),
            dnsRules = dnsRules,
            excludedPackages = plan.excludedPackages.distinct().sorted(),
            needsProxyHostBootstrap = proxyOutbounds.values.any { it.second.domainResolver != null },
            ruleSets = ruleSets
        )
    }

    /** DoH like the main server, sent through [outboundTag] (directly for Direct). */
    private fun routedDnsServer(tag: String, outboundTag: String): SingBoxDnsServer {
        val base = DnsMode.proxySafeDoh(outboundTag)
        return SingBoxHttpsDnsServer(
            tag = tag,
            server = base.server,
            serverPort = base.serverPort,
            path = base.path,
            detour = outboundTag.takeUnless { it == DEFAULT_DIRECT_OUTBOUND_TAG }
        )
    }

    /** Null when the proxy cannot be used (bad port, SSH without a confirmed key): its rules block. */
    private fun PlannedProxy.toOutboundOrNull(tag: String): SingBoxOutbound? {
        if (proxy.host.isBlank() || endpoint.server.isBlank() || proxy.port !in 1..65535) return null
        return runCatching { proxy.toOutbound(endpoint, tag) }.getOrNull()
    }

    private fun ParsedDomainList.toDomainMatch() = SingBoxDomainMatch(
        domains = domains,
        suffixes = suffixes,
        keywords = keywords,
        regexes = regexes
    )

    private fun ProxyEntity.toOutbound(endpoint: SingBoxProxyEndpoint, tag: String): SingBoxOutbound {
        return when (type) {
            ProxyType.SOCKS5 -> SingBoxSocksOutbound(
                tag = tag,
                server = endpoint.server,
                serverPort = port,
                domainResolver = endpoint.domainResolver,
                username = username,
                password = password
            )
            ProxyType.HTTP -> SingBoxHttpOutbound(
                tag = tag,
                server = endpoint.server,
                serverPort = port,
                domainResolver = endpoint.domainResolver,
                username = username,
                password = password
            )
            ProxyType.SSH -> {
                val confirmedKey = hostKey?.let(SshKeys::parseHostKey)
                requireNotNull(confirmedKey) { "SSH proxy needs a confirmed server key." }
                SingBoxSshOutbound(
                    tag = tag,
                    server = endpoint.server,
                    serverPort = port,
                    user = username,
                    password = password,
                    privateKey = SshKeys.normalizePrivateKey(privateKey),
                    privateKeyPassphrase = privateKeyPassphrase,
                    hostKey = listOf(confirmedKey.toOpenSsh()),
                    hostKeyAlgorithms = confirmedKey.algorithms,
                    domainResolver = endpoint.domainResolver
                )
            }
            ProxyType.HTTPS -> SingBoxHttpOutbound(
                tag = tag,
                server = endpoint.server,
                serverPort = port,
                username = username,
                password = password,
                domainResolver = endpoint.domainResolver,
                tls = SingBoxTlsConfig(
                    enabled = true,
                    serverName = endpoint.tlsServerName
                )
            )
        }
    }

    private fun TunConfig.toTunInbound(): SingBoxTunInbound {
        return SingBoxTunInbound(
            address = listOf("${ipv4Address.address}/${ipv4Address.prefixLength}"),
            mtu = mtu,
            dnsAddress = dnsServerAddresses,
            routeAddress = ipv4Routes.map { "${it.destination}/${it.prefixLength}" }
        )
    }

    private fun DnsMode.toDnsConfig(includeProxyHostBootstrap: Boolean): SingBoxDnsConfig {
        val servers = buildList {
            add(
                SingBoxHttpsDnsServer(
                    server = server,
                    serverPort = serverPort,
                    path = path,
                    detour = detourOutboundTag
                )
            )
            if (includeProxyHostBootstrap) {
                add(SingBoxLocalDnsServer())
            }
        }
        return SingBoxDnsConfig(
            servers = servers
        )
    }

    private fun UdpPolicy.toRouteRules(): List<SingBoxRouteRule> {
        if (!blocksUdp443) return emptyList()
        return listOf(
            SingBoxRejectRouteRule(
                network = "udp",
                port = UdpPolicy.UDP_443_PORT,
                method = "drop"
            )
        )
    }

    private fun TunConfig.toPrivateDnsRejectRule(): SingBoxRouteRule {
        return SingBoxRejectRouteRule(
            network = "tcp",
            port = ANDROID_PRIVATE_DNS_PORT,
            ipCidrs = dnsServerAddresses.map { "$it/32" },
            method = "default"
        )
    }

    private companion object {
        const val ANDROID_PRIVATE_DNS_PORT = 853
    }
}

/** Tag of a country's IP rule-set. */
fun countryRuleSetTag(code: String): String = "geoip-${code.lowercase()}"

/** Outbound tag of a proxy used by routing rules. */
fun proxyOutboundTag(proxyId: Long): String = "$DEFAULT_PROXY_OUTBOUND_TAG-$proxyId"

private fun String.isNumericAddressLiteral(): Boolean {
    val value = trim()
    return IPV4_LITERAL.matches(value) || ':' in value
}

private fun String.isLoopbackAddressLiteral(): Boolean {
    val value = trim().lowercase()
    return value == "localhost" ||
        value == "::1" ||
        value == "0:0:0:0:0:0:0:1" ||
        value.startsWith("127.")
}

private val IPV4_LITERAL = Regex("""\d{1,3}(\.\d{1,3}){3}""")
