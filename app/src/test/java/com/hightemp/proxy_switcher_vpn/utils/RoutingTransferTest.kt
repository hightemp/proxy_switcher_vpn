package com.hightemp.proxy_switcher_vpn.utils

import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryPresetRule
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainListRule
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingRules
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutingTransferTest {
    private val second = ProxyEntity(id = 7, host = "second.example", port = 1080, type = ProxyType.SOCKS5, username = "u", password = "secret")
    private val proxies = listOf(second)
    private val rules = RoutingRules(
        enabled = true,
        apps = mapOf("org.telegram" to RouteTarget.Proxy(7), "com.example.bank" to RouteTarget.Direct),
        domainLists = listOf(
            DomainListRule(1, "Work", true, RouteTarget.Proxy(7), "corp.example"),
            DomainListRule(2, "Old", false, RouteTarget.Proxy(42), "old.example")
        ),
        countryPresets = listOf(CountryPresetRule("RU", true, RouteTarget.Block))
    )

    @Test
    fun exportWithoutRoutingKeepsThePlainArrayFormat() {
        val plain = ProxyTransfer.export(proxies, includeSecrets = true)

        assertEquals(plain, ProxyTransfer.export(proxies, includeSecrets = true, routing = null))
        assertTrue(Json.parseToJsonElement(plain) is JsonArray)
    }

    @Test
    fun routingRoundTripsWithProxyReferencesAndNoSecrets() {
        val text = ProxyTransfer.export(proxies, includeSecrets = false, routing = RoutingExport(rules, bypassLocalNetworks = false))
        val root = Json.parseToJsonElement(text).jsonObject

        assertTrue("proxies" in root && "routing" in root)
        assertFalse(text.contains("secret"))
        val imported = ProxyTransfer.import(text)
        assertTrue(imported.isSuccess)
        assertEquals(listOf("second.example"), imported.proxies.map { it.host })
        val routing = imported.routing!!
        assertTrue(routing.enabled)
        assertFalse(routing.bypassLocalNetworks)
        val ref = ProxyRef(ProxyType.SOCKS5, "second.example", 1080, "u")
        assertEquals(TransferTarget.Proxy(ref), routing.apps["org.telegram"])
        assertEquals(TransferTarget.Direct, routing.apps["com.example.bank"])
        assertEquals(
            listOf(
                TransferredDomainList("Work", true, TransferTarget.Proxy(ref), "corp.example"),
                TransferredDomainList("Old", false, TransferTarget.Proxy(null), "old.example")
            ),
            routing.domainLists
        )
        assertEquals(listOf(TransferredCountry("RU", true, TransferTarget.Block)), routing.countries)
    }

    @Test
    fun plainArrayImportsWithoutRouting() {
        val imported = ProxyTransfer.import(ProxyTransfer.export(proxies))

        assertTrue(imported.isSuccess)
        assertNull(imported.routing)
    }

    @Test
    fun routingOnlyFileWithoutProxiesStillImports() {
        val text = ProxyTransfer.export(emptyList(), routing = RoutingExport(RoutingRules(enabled = true), bypassLocalNetworks = true))
        val imported = ProxyTransfer.import(text)

        assertTrue(imported.isSuccess)
        assertTrue(imported.proxies.isEmpty())
        assertTrue(imported.routing!!.enabled)
    }
}
