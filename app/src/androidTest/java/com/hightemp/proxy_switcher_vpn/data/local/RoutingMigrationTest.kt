package com.hightemp.proxy_switcher_vpn.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hightemp.proxy_switcher_vpn.data.repository.RoutingRepository
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutingMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migration4To5KeepsProxiesAndCreatesRoutingTables() {
        helper.createDatabase(DB_NAME, 4).apply {
            execSQL(
                "INSERT INTO proxies (id, host, port, type, username, password, label, isEnabled, groupName, " +
                    "privateKey, privateKeyPassphrase, hostKey) VALUES " +
                    "(7, 'proxy.example', 1080, 'SOCKS5', 'user', 'secret', 'Main', 1, 'Work', NULL, NULL, NULL)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 5, true, AppDatabase.MIGRATION_4_5)

        db.query("SELECT host, port, username, groupName FROM proxies WHERE id = 7").use { cursor ->
            cursor.moveToFirst()
            assertEquals("proxy.example", cursor.getString(0))
            assertEquals(1080, cursor.getInt(1))
            assertEquals("user", cursor.getString(2))
            assertEquals("Work", cursor.getString(3))
        }
        listOf("route_app_rules", "route_domain_lists", "route_country_presets").forEach { table ->
            db.query("SELECT COUNT(*) FROM $table").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
        }
    }

    @Test
    fun deletedProxyLeavesBlockingRulesAndCountIsPerProxy() = runTest {
        val database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java
        ).build()
        try {
            val proxyId = database.proxyDao().insertProxy(
                ProxyEntity(host = "proxy.example", port = 1080, type = ProxyType.SOCKS5)
            )
            val repository = RoutingRepository(database.routingDao())
            repository.setAppTarget("org.telegram.messenger", RouteTarget.Proxy(proxyId))
            repository.setAppTarget("com.example.bank", RouteTarget.Direct)
            repository.addDomainList("Work", RouteTarget.Proxy(proxyId), "example.com")
            repository.addDomainList("Ads", RouteTarget.Block, "keyword:ads")
            repository.setCountryPreset("ru", enabled = true, target = RouteTarget.Proxy(proxyId))
            repository.setCountryPreset("DE", enabled = false, target = RouteTarget.Proxy(proxyId + 100))

            assertEquals(3, repository.countRulesUsingProxy(proxyId))
            assertEquals(1, repository.countRulesUsingProxy(proxyId + 100))

            database.proxyDao().deleteProxy(database.proxyDao().getProxyById(proxyId)!!)
            val rules = repository.rules(flowOf(true)).first()

            assertEquals(RouteTarget.Proxy(proxyId), rules.apps["org.telegram.messenger"])
            assertEquals(listOf("Work", "Ads"), rules.domainLists.map { it.name })
            assertEquals(RouteTarget.Proxy(proxyId), rules.countryPresets.single { it.code == "RU" }.target)
            assertEquals(setOf(proxyId), rules.usedProxyIds)
            assertEquals(3, repository.countRulesUsingProxy(proxyId))
        } finally {
            database.close()
        }
    }

    private companion object {
        const val DB_NAME = "routing-migration-test"
    }
}
