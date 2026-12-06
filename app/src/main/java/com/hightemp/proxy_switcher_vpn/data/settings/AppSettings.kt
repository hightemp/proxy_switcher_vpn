package com.hightemp.proxy_switcher_vpn.data.settings

data class AppSettings(
    val selectedProxyId: Long? = null,
    val domainDestinationLoggingEnabled: Boolean = false,
    val privacyDisclosureAccepted: Boolean = false,
    val vpnEnabled: Boolean = false,
    val infiniteReconnectEnabled: Boolean = true,
    /** Keep RFC 1918, link-local and multicast destinations out of the VPN. */
    val bypassLocalNetworks: Boolean = true,
    /** Master switch for routing rules (apps, domain lists, countries). */
    val routingEnabled: Boolean = false,
    /** Proxy list view: sort and group filter names, decoded by the UI. */
    val proxyListSort: String? = null,
    val proxyListGroup: String? = null
)
