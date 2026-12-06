package com.hightemp.proxy_switcher_vpn.vpn.tun

data class TunAddress(
    val address: String,
    val prefixLength: Int
)

data class TunRoute(
    val destination: String,
    val prefixLength: Int
)

enum class DnsRouteStrategy {
    PROXY_SAFE,
    DIRECT_UNSUPPORTED
}

enum class Ipv6Mode {
    UNSUPPORTED_DISABLED
}

data class TunConfig(
    val sessionName: String,
    val mtu: Int,
    val ipv4Address: TunAddress,
    val ipv4Routes: List<TunRoute>,
    val dnsServerAddresses: List<String>,
    val dnsRouteStrategy: DnsRouteStrategy,
    val ipv6Mode: Ipv6Mode,
    val ipv6Routes: List<TunRoute>
) {
    val isIpv4Only: Boolean =
        ipv6Mode == Ipv6Mode.UNSUPPORTED_DISABLED && ipv6Routes.isEmpty()

    companion object {
        /**
         * Destinations kept out of the TUN when local networks bypass the VPN:
         * RFC 1918, link-local, multicast and limited broadcast. CGNAT
         * (100.64.0.0/10) is deliberately not included.
         */
        val LOCAL_NETWORK_ROUTES: List<TunRoute> = listOf(
            TunRoute("10.0.0.0", 8),
            TunRoute("172.16.0.0", 12),
            TunRoute("192.168.0.0", 16),
            TunRoute("169.254.0.0", 16),
            TunRoute("224.0.0.0", 4),
            TunRoute("255.255.255.255", 32)
        )

        /**
         * With [bypassLocalNetworks] the TUN routes cover the IPv4 space minus
         * [LOCAL_NETWORK_ROUTES], so LAN traffic never enters the VPN. This
         * works on every API level, unlike `VpnService.Builder.excludeRoute`.
         * The TUN subnet itself stays reachable through its interface route.
         */
        fun mvpDefault(bypassLocalNetworks: Boolean = false): TunConfig {
            return TunConfig(
                sessionName = "Proxy Switcher VPN",
                mtu = 9000,
                ipv4Address = TunAddress(
                    address = "172.19.0.1",
                    prefixLength = 30
                ),
                ipv4Routes = if (bypassLocalNetworks) {
                    Ipv4Cidr.complement(LOCAL_NETWORK_ROUTES)
                } else {
                    listOf(
                        TunRoute(destination = "0.0.0.0", prefixLength = 1),
                        TunRoute(destination = "128.0.0.0", prefixLength = 1)
                    )
                },
                dnsServerAddresses = listOf("172.19.0.2"),
                dnsRouteStrategy = DnsRouteStrategy.PROXY_SAFE,
                ipv6Mode = Ipv6Mode.UNSUPPORTED_DISABLED,
                ipv6Routes = emptyList()
            )
        }
    }
}
