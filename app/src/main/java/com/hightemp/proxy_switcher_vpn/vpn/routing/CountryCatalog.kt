package com.hightemp.proxy_switcher_vpn.vpn.routing

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** One built-in country preset from `assets/routing/index.json`. */
data class CountryInfo(
    /** ISO 3166-1 alpha-2, upper case. */
    val code: String,
    /** National TLDs in punycode, used as domain suffixes. */
    val tlds: List<String>,
    /** Extended domain list (RU, IR, CN), relative to [CountryCatalog.ASSET_DIR], or null. */
    val domainsFile: String? = null
) {
    /** Asset path of the IPv4 rule-set. */
    val ipAsset: String
        get() = "${CountryCatalog.ASSET_DIR}/ip/${code.lowercase()}.srs"
}

object CountryCatalog {
    const val ASSET_DIR = "routing"
    const val INDEX_ASSET = "$ASSET_DIR/index.json"

    fun parse(json: String): List<CountryInfo> {
        return Json.parseToJsonElement(json).jsonObject.getValue("countries").jsonArray.map { element ->
            val country = element.jsonObject
            CountryInfo(
                code = country.getValue("code").jsonPrimitive.content,
                tlds = country.getValue("tlds").jsonArray.map { it.jsonPrimitive.content },
                domainsFile = country["domains"]?.jsonPrimitive?.content
            )
        }
    }
}

/** Built-in country presets. */
interface CountryData {
    fun countries(): List<CountryInfo>

    /** Extended domain list text in the app's list syntax, or null. */
    fun extendedDomains(country: CountryInfo): String?

    /** Absolute path of the country's IPv4 rule-set file, ready for sing-box, or null. */
    fun ipRuleSetPath(country: CountryInfo): String?
}
