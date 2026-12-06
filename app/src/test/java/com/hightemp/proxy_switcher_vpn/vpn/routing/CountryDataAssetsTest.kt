package com.hightemp.proxy_switcher_vpn.vpn.routing

import java.io.File
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The committed country data is complete, unmodified and parses with the app's rules. */
class CountryDataAssetsTest {
    private val root = generateSequence(File(System.getProperty("user.dir")!!).absoluteFile) { it.parentFile }
        .flatMap { sequenceOf(it.resolve("src/main/assets/routing"), it.resolve("app/src/main/assets/routing")) }
        .first { it.isDirectory }

    @Test
    fun everyFileMatchesItsProvenanceChecksum() {
        val files = Json.parseToJsonElement(root.resolve("provenance.json").readText())
            .jsonObject.getValue("files").jsonObject
        val onDisk = root.walkTopDown().filter { it.isFile && it.name != "provenance.json" }
            .map { it.relativeTo(root).path }.toSet()

        assertEquals(onDisk, files.keys)
        files.forEach { (path, sum) ->
            val digest = MessageDigest.getInstance("SHA-256").digest(root.resolve(path).readBytes())
            assertEquals(path, sum.jsonPrimitive.content, digest.joinToString("") { "%02x".format(it) })
        }
    }

    @Test
    fun indexListsEveryCountryWithIpDataTldsAndValidDomainFiles() {
        val countries = CountryCatalog.parse(root.resolve("index.json").readText())

        assertTrue(countries.size > 200)
        countries.forEach { country ->
            assertTrue(country.code, root.resolve("ip/${country.code.lowercase()}.srs").isFile)
            assertTrue(country.code, country.tlds.isNotEmpty())
            val parsed = DomainRuleParser.parse(country.tlds.joinToString("\n"))
            assertTrue(country.code, parsed.isUsable)
            country.domainsFile?.let { file ->
                val list = DomainRuleParser.parse(root.resolve(file).readText(), maxRules = Int.MAX_VALUE)
                assertEquals(country.code, emptyList<DomainRuleError>(), list.errors)
                assertTrue(country.code, list.suffixes.size + list.domains.size > 100)
            }
        }
        assertEquals(setOf("CN", "IR", "RU"), countries.filter { it.domainsFile != null }.map { it.code }.toSet())
        assertEquals(listOf("ru", "su", "xn--p1ai"), countries.single { it.code == "RU" }.tlds)
    }

    @Test
    fun srsFilesStartWithTheSingBoxHeader() {
        root.resolve("ip").listFiles()!!.forEach { file ->
            val head = file.readBytes().take(4)
            assertEquals(file.name, listOf('S'.code, 'R'.code, 'S'.code, 2).map { it.toByte() }, head)
        }
    }
}
