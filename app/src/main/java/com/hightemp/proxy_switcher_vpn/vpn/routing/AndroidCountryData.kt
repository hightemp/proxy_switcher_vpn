package com.hightemp.proxy_switcher_vpn.vpn.routing

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Country presets from `assets/routing`. sing-box needs file paths, so an IP
 * rule-set is copied to `filesDir/routing-<data hash>/` the first time a
 * preset uses it; a data update (new hash) removes the old copies.
 */
@Singleton
class AndroidCountryData @Inject constructor(
    @ApplicationContext private val context: Context
) : CountryData {
    private val countries: List<CountryInfo> by lazy {
        CountryCatalog.parse(readAsset(CountryCatalog.INDEX_ASSET))
    }

    private val installDir: File by lazy {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(readAsset("${CountryCatalog.ASSET_DIR}/provenance.json").toByteArray())
            .take(6).joinToString("") { "%02x".format(it) }
        val dir = File(context.filesDir, "routing-$hash")
        context.filesDir.listFiles { file -> file.isDirectory && file.name.startsWith("routing-") && file != dir }
            ?.forEach { it.deleteRecursively() }
        dir.apply { mkdirs() }
    }

    override fun countries(): List<CountryInfo> = countries

    override fun extendedDomains(country: CountryInfo): String? =
        country.domainsFile?.let { readAsset("${CountryCatalog.ASSET_DIR}/$it") }

    @Synchronized
    override fun ipRuleSetPath(country: CountryInfo): String? {
        val target = File(installDir, "${country.code.lowercase()}.srs")
        if (!target.isFile) {
            val partial = File(installDir, "${target.name}.tmp")
            runCatching {
                context.assets.open(country.ipAsset).use { input -> partial.outputStream().use(input::copyTo) }
                check(partial.renameTo(target))
            }.onFailure { partial.delete() }
        }
        return target.takeIf { it.isFile }?.absolutePath
    }

    private fun readAsset(path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }
}
