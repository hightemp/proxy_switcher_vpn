package com.hightemp.proxy_switcher_vpn.vpn.singbox

import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.vpn.routing.AppRoute
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryRoute
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainRoute
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainRuleParser
import com.hightemp.proxy_switcher_vpn.vpn.routing.PlannedProxy
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingPlan
import com.hightemp.proxy_switcher_vpn.vpn.tun.TunConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SingBoxRoutingConfigTest {
    private val generator = SingBoxConfigGenerator()
    private val main = ProxyEntity(id = 3, host = "proxy.example", port = 1080, type = ProxyType.SOCKS5, username = "u", password = "p")
    private val second = ProxyEntity(id = 7, host = "second.example", port = 8080, type = ProxyType.HTTP, username = "u2", password = "second-secret")
    private val ssh = ProxyEntity(
        id = 8, host = "198.51.100.8", port = 22, type = ProxyType.SSH, username = "me", password = "ssh-secret",
        hostKey = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIKOtmF5LpO2uO7Pu1qnxExCw4REOVUUuofaBmJUB0Tpm"
    )

    @Test
    fun emptyPlanKeepsTodaysConfigByteForByte() {
        val lan = SingBoxConfigGenerator(tunConfig = TunConfig.mvpDefault(bypassLocalNetworks = true))

        assertEquals(golden("proxy.json"), generator.generate(main, routingPlan = RoutingPlan.EMPTY).json)
        assertEquals(golden("direct.json"), generator.generateDirect(RoutingPlan.EMPTY).json)
        assertEquals(golden("proxy-lan.json"), lan.generate(main).json)
        assertEquals(golden("direct-lan.json"), lan.generateDirect().json)
    }

    @Test
    fun userRulesComeAfterSafetyRulesInFixedOrder() {
        val config = root(generator.generate(main, routingPlan = fullPlan()).json)
        val rules = config.route("rules")

        assertEquals("sniff", rules[0]["action"]?.jsonPrimitive?.content)
        assertEquals("hijack-dns", rules[1]["action"]?.jsonPrimitive?.content)
        assertEquals(853, rules[2]["port"]?.jsonPrimitive?.int)
        assertEquals(443, rules[3]["port"]?.jsonPrimitive?.int)
        assertEquals("drop", rules[3]["method"]?.jsonPrimitive?.content)
        // Apps first (grouped by target), then domain lists in their order.
        val user = rules.drop(4)
        assertEquals(listOf("user_id", "user_id", "user_id", "domain", "domain", "domain", "domain"),
            user.map { rule -> if ("user_id" in rule) "user_id" else "domain" })
        assertEquals("proxy", config.getValue("route").jsonObject["final"]?.jsonPrimitive?.content)
    }

    @Test
    fun everyTargetKindMapsToItsOutboundOrReject() {
        val rules = root(generator.generate(main, routingPlan = fullPlan()).json).route("rules").drop(4)
        val byUid = rules.filter { "user_id" in it }.associate { rule ->
            rule.getValue("user_id").jsonArray.map { it.jsonPrimitive.int }.toSet() to
                (rule["outbound"]?.jsonPrimitive?.content ?: rule["action"]?.jsonPrimitive?.content)
        }

        assertEquals(mapOf(setOf(10100, 10101) to "proxy-7", setOf(10200) to "reject", setOf(10300) to "proxy"), byUid)
        val lists = rules.filterNot { "user_id" in it }
        assertEquals(
            listOf("direct", "proxy-8", "reject", "reject"),
            lists.map { it["outbound"]?.jsonPrimitive?.content ?: it["action"]?.jsonPrimitive?.content }
        )
    }

    @Test
    fun outboundsIncludeDirectAndUsedProxiesOnlyWithSecretsMasked() {
        val generated = generator.generate(main, routingPlan = fullPlan())
        val outbounds = root(generated.json).getValue("outbounds").jsonArray.map { it.jsonObject }

        assertEquals(listOf("proxy", "direct", "proxy-7", "proxy-8"), outbounds.map { it["tag"]?.jsonPrimitive?.content })
        assertEquals("ssh", outbounds[3]["type"]?.jsonPrimitive?.content)
        listOf("second-secret", "ssh-secret", "u2").forEach { secret ->
            assertTrue(generated.json.contains(secret))
            assertFalse(secret, generated.maskedPreview.contains(secret))
        }
    }

    @Test
    fun deletedAndUnusableProxiesBlockInsteadOfFallingBack() {
        val sshWithoutKey = ssh.copy(id = 9, hostKey = null)
        val plan = RoutingPlan(
            appRoutes = listOf(AppRoute("org.deleted", listOf(10500), RouteTarget.Proxy(42))),
            domainRoutes = listOf(route("no-key.example", RouteTarget.Proxy(9))),
            proxies = mapOf(9L to PlannedProxy(sshWithoutKey))
        )
        val config = root(generator.generate(main, routingPlan = plan).json)
        val user = config.route("rules").drop(4)

        assertTrue(user.all { it["action"]?.jsonPrimitive?.content == "reject" && "outbound" !in it })
        assertEquals(listOf("proxy"), config.getValue("outbounds").jsonArray.map { it.jsonObject["tag"]?.jsonPrimitive?.content })
        assertEquals("reject", config.dnsRules().single()["action"]?.jsonPrimitive?.content)
    }

    @Test
    fun dnsRulesFollowDomainListsOnlyAndNeverCarryAppOrIpItems() {
        val config = root(generator.generate(main, routingPlan = fullPlan()).json)
        val dnsRules = config.dnsRules()

        assertEquals(listOf("doh-direct", "doh-proxy-8", null, null), dnsRules.map { it["server"]?.jsonPrimitive?.content })
        assertEquals(listOf(null, null, "reject", "reject"), dnsRules.map { it["action"]?.jsonPrimitive?.content })
        dnsRules.forEach { rule ->
            listOf("user_id", "package_name", "rule_set", "ip_cidr", "geoip").forEach { key -> assertFalse(key, key in rule) }
        }
        val servers = config.getValue("dns").jsonObject.getValue("servers").jsonArray.map { it.jsonObject }
        val byTag = servers.associateBy { it["tag"]?.jsonPrimitive?.content }
        assertEquals("proxy", byTag.getValue("doh")["detour"]?.jsonPrimitive?.content)
        assertNull(byTag.getValue("doh-direct")["detour"])
        assertEquals("proxy-8", byTag.getValue("doh-proxy-8")["detour"]?.jsonPrimitive?.content)
        // Every server is DoH or the local bootstrap for proxy host names; no plaintext upstream DNS.
        servers.forEach { server -> assertTrue(server["type"]?.jsonPrimitive?.content in setOf("https", "local")) }
        assertEquals("local", byTag.getValue(DEFAULT_PROXY_HOST_BOOTSTRAP_DNS_TAG)["type"]?.jsonPrimitive?.content)
        assertEquals("doh", config.getValue("dns").jsonObject["final"]?.jsonPrimitive?.content)
    }

    @Test
    fun directMainModeAppliesRulesAndReusesTheMainDnsServerForDirect() {
        val config = root(generator.generateDirect(fullPlan()).json)

        assertEquals(listOf("direct", "proxy-7", "proxy-8"),
            config.getValue("outbounds").jsonArray.map { it.jsonObject["tag"]?.jsonPrimitive?.content })
        assertEquals("direct", config.getValue("route").jsonObject["final"]?.jsonPrimitive?.content)
        // Proxy 3 is the main proxy only in proxy mode; here it is not in the plan, so its app rule blocks.
        val uidTargets = config.route("rules").filter { "user_id" in it }
            .flatMap { rule ->
                val target = (rule["outbound"] ?: rule["action"])!!.jsonPrimitive.content
                rule.getValue("user_id").jsonArray.map { it.jsonPrimitive.int to target }
            }
            .toMap()
        assertEquals(mapOf(10100 to "proxy-7", 10101 to "proxy-7", 10200 to "reject", 10300 to "reject"), uidTargets)
        assertEquals(listOf("doh", "doh-proxy-8", null, null), config.dnsRules().map { it["server"]?.jsonPrimitive?.content })
    }

    @Test
    fun directAppsAreExcludedFromTheTunAndNotRouted() {
        val config = root(generator.generate(main, routingPlan = fullPlan()).json)
        val tun = config.getValue("inbounds").jsonArray.first().jsonObject

        assertEquals(listOf("com.example.bank", "org.example.direct"),
            tun.getValue("exclude_package").jsonArray.map { it.jsonPrimitive.content })
        assertFalse(config.route("rules").any { rule -> rule.toString().contains("com.example.bank") })
    }

    @Test
    fun countryPresetsAddDomainRulesThenIpRuleSetsAfterDomainLists() {
        val plan = fullPlan().copy(
            countryRoutes = listOf(
                CountryRoute("RU", DomainRuleParser.parse("ru\nsu\nxn--p1ai\nfull:gosuslugi.ru"), "/data/geo/ru.srs", RouteTarget.Direct),
                CountryRoute("DE", DomainRuleParser.parse("de"), "/data/geo/de.srs", RouteTarget.Proxy(7)),
                CountryRoute("XX", DomainRuleParser.parse("xx"), "/data/geo/xx.srs", RouteTarget.Proxy(99))
            )
        )
        val config = root(generator.generate(main, routingPlan = plan).json)
        val user = config.route("rules").drop(4)

        // apps (3) → domain lists (4) → country domains (3) → country IP sets (3)
        assertEquals(13, user.size)
        assertEquals(listOf("ru", "su", "xn--p1ai"), user[7].getValue("domain_suffix").jsonArray.map { it.jsonPrimitive.content })
        assertEquals("direct", user[7]["outbound"]?.jsonPrimitive?.content)
        assertEquals("proxy-7", user[8]["outbound"]?.jsonPrimitive?.content)
        assertEquals("reject", user[9]["action"]?.jsonPrimitive?.content)
        assertEquals(
            listOf("geoip-ru" to "direct", "geoip-de" to "proxy-7", "geoip-xx" to "reject"),
            user.drop(10).map { rule ->
                rule.getValue("rule_set").jsonArray.single().jsonPrimitive.content to
                    (rule["outbound"] ?: rule["action"])!!.jsonPrimitive.content
            }
        )
        val ruleSets = config.route("rule_set")
        assertEquals(listOf("geoip-ru", "geoip-de", "geoip-xx"), ruleSets.map { it["tag"]?.jsonPrimitive?.content })
        assertEquals("/data/geo/ru.srs", ruleSets[0]["path"]?.jsonPrimitive?.content)
        assertEquals("binary", ruleSets[0]["format"]?.jsonPrimitive?.content)
        assertEquals("local", ruleSets[0]["type"]?.jsonPrimitive?.content)

        // DNS follows the domain part only; the IP part never reaches DNS rules.
        val dnsRules = config.dnsRules()
        assertEquals(listOf("doh-direct", "doh-proxy-7", null), dnsRules.drop(4).map { it["server"]?.jsonPrimitive?.content })
        dnsRules.forEach { rule -> assertFalse("rule_set" in rule) }
    }

    @Test
    fun countryWithoutIpDataOnlyRoutesItsDomains() {
        val plan = RoutingPlan(countryRoutes = listOf(CountryRoute("RU", DomainRuleParser.parse("ru"), null, RouteTarget.Direct)))
        val config = root(generator.generate(main, routingPlan = plan).json)

        assertEquals(1, config.route("rules").drop(4).size)
        assertFalse("rule_set" in config.getValue("route").jsonObject)
    }

    /** libbox only resolves tags at start, so every reference is checked here. */
    @Test
    fun everyOutboundServerAndDetourReferenceExists() {
        listOf(
            generator.generate(main, routingPlan = fullPlan()).json,
            generator.generateDirect(fullPlan()).json,
            generator.generate(
                main,
                routingPlan = fullPlan().copy(
                    countryRoutes = listOf(CountryRoute("RU", DomainRuleParser.parse("ru"), "/g/ru.srs", RouteTarget.Proxy(8)))
                )
            ).json
        ).forEach { json ->
            val config = root(json)
            val outboundTags = config.getValue("outbounds").jsonArray.map { it.jsonObject["tag"]!!.jsonPrimitive.content }.toSet()
            val dns = config.getValue("dns").jsonObject
            val servers = dns.getValue("servers").jsonArray.map { it.jsonObject }
            val serverTags = servers.map { it["tag"]!!.jsonPrimitive.content }.toSet()

            assertEquals(outboundTags.size, config.getValue("outbounds").jsonArray.size)
            config.route("rules").mapNotNull { it["outbound"]?.jsonPrimitive?.content }
                .forEach { tag -> assertTrue(tag, tag in outboundTags) }
            assertTrue(config.getValue("route").jsonObject["final"]!!.jsonPrimitive.content in outboundTags)
            config.dnsRules().mapNotNull { it["server"]?.jsonPrimitive?.content }
                .forEach { tag -> assertTrue(tag, tag in serverTags) }
            assertTrue(dns["final"]!!.jsonPrimitive.content in serverTags)
            servers.mapNotNull { it["detour"]?.jsonPrimitive?.content }
                .forEach { tag -> assertTrue(tag, tag in outboundTags) }
            config.getValue("outbounds").jsonArray.mapNotNull { it.jsonObject["domain_resolver"]?.jsonPrimitive?.content }
                .forEach { tag -> assertTrue(tag, tag in serverTags) }
            val ruleSetTags = config.getValue("route").jsonObject["rule_set"]?.jsonArray
                ?.map { it.jsonObject["tag"]!!.jsonPrimitive.content }.orEmpty().toSet()
            config.route("rules").flatMap { it["rule_set"]?.jsonArray.orEmpty() }
                .forEach { tag -> assertTrue(tag.jsonPrimitive.content in ruleSetTags) }
        }
    }

    @Test
    fun invalidOrEmptyListsAreSkipped() {
        val plan = RoutingPlan(
            domainRoutes = listOf(
                DomainRoute("broken", DomainRuleParser.parse("bad_name.com"), RouteTarget.Direct),
                DomainRoute("empty", DomainRuleParser.parse("# nothing"), RouteTarget.Direct)
            )
        )

        assertEquals(golden("proxy.json"), generator.generate(main, routingPlan = plan).json)
    }

    private fun fullPlan() = RoutingPlan(
        appRoutes = listOf(
            AppRoute("org.telegram", listOf(10100, 10101), RouteTarget.Proxy(7)),
            AppRoute("com.example.games", listOf(10200), RouteTarget.Block),
            AppRoute("org.example.main", listOf(10300), RouteTarget.Proxy(3)),
            AppRoute("org.example.gone", emptyList(), RouteTarget.Proxy(7))
        ),
        excludedPackages = listOf("org.example.direct", "com.example.bank", "com.example.bank"),
        domainRoutes = listOf(
            route("ru\nfull:gosuslugi.ru", RouteTarget.Direct),
            route("keyword:corp\nregexp:^git\\d+\\.corp\\.net$", RouteTarget.Proxy(8)),
            route("ads.example", RouteTarget.Block),
            route("deleted.example", RouteTarget.Proxy(99))
        ),
        proxies = mapOf(7L to PlannedProxy(second), 8L to PlannedProxy(ssh))
    )

    private fun route(text: String, target: RouteTarget) = DomainRoute(text, DomainRuleParser.parse(text), target)

    private fun golden(name: String): String =
        requireNotNull(javaClass.classLoader!!.getResource("golden/$name")).readText()

    private fun root(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject

    private fun JsonObject.route(key: String) = getValue("route").jsonObject.getValue(key).jsonArray.map { it.jsonObject }

    private fun JsonObject.dnsRules() = getValue("dns").jsonObject.getValue("rules").jsonArray.map { it.jsonObject }
}
