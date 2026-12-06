package com.hightemp.proxy_switcher_vpn.vpn.singbox

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hightemp.proxy_switcher_vpn.vpn.engine.LibboxSetup
import com.hightemp.proxy_switcher_vpn.vpn.routing.CountryCatalog
import io.nekohasekai.libbox.Libbox
import java.io.File
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** libbox reads local rule-sets while building the config, so this loads every bundled `.srs` file. */
@RunWith(AndroidJUnit4::class)
class CountryRuleSetCheckTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dir = File(context.cacheDir, "country-check").apply { deleteRecursively(); mkdirs() }

    @Before
    fun setUp() {
        LibboxSetup.ensureInitialized(context)
    }

    @Test
    fun libboxLoadsEveryBundledCountryRuleSet() {
        val countries = CountryCatalog.parse(context.assets.open(CountryCatalog.INDEX_ASSET).reader().readText())
        val files = countries.map { country ->
            File(dir, "${country.code.lowercase()}.srs").also { file ->
                context.assets.open(country.ipAsset).use { input -> file.outputStream().use(input::copyTo) }
            }
        }

        assertEquals(countries.size, files.size)
        Libbox.checkConfig(config(files))
    }

    @Test
    fun libboxRejectsADamagedRuleSet() {
        val file = File(dir, "broken.srs")
        context.assets.open("${CountryCatalog.ASSET_DIR}/ip/de.srs").use { input ->
            val bytes = input.readBytes()
            file.writeBytes(bytes.copyOf(bytes.size / 2))
        }

        assertTrue(runCatching { Libbox.checkConfig(config(listOf(file))) }.isFailure)
    }

    private fun config(files: List<File>): String = buildJsonObject {
        putJsonObject("log") { put("level", "warn") }
        putJsonArray("outbounds") { add(buildJsonObject { put("type", "direct"); put("tag", "direct") }) }
        putJsonObject("route") {
            put("rule_set", JsonArray(files.map { file ->
                buildJsonObject {
                    put("type", "local")
                    put("tag", file.nameWithoutExtension)
                    put("format", "binary")
                    put("path", file.absolutePath)
                }
            }))
            put("rules", buildJsonArray {
                add(buildJsonObject {
                    put("rule_set", JsonArray(files.map { JsonPrimitive(it.nameWithoutExtension) }))
                    put("outbound", "direct")
                })
            })
        }
    }.toString()
}
