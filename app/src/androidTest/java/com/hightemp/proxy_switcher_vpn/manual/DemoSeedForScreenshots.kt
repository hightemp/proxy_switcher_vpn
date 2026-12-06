package com.hightemp.proxy_switcher_vpn.manual

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hightemp.proxy_switcher_vpn.data.local.AppDatabase
import com.hightemp.proxy_switcher_vpn.data.local.ProxyCheckEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.data.local.ProxyType
import com.hightemp.proxy_switcher_vpn.data.repository.RoutingRepository
import com.hightemp.proxy_switcher_vpn.data.settings.SettingsRepository
import com.hightemp.proxy_switcher_vpn.di.SettingsModule
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Not a test: fills a fresh emulator with the README screenshot data. Proxies
 * use reserved TEST-NET addresses and no credentials; check results are
 * sample values. Runs only with `-e seedDemo 1`.
 */
@RunWith(AndroidJUnit4::class)
class DemoSeedForScreenshots {
    @Test
    fun seed() = runTest {
        assumeTrue("Screenshot seeding only", InstrumentationRegistry.getArguments().getString("seedDemo") != null)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.databaseBuilder(context, AppDatabase::class.java, "proxy_switcher_vpn.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
            .build()
        val now = System.currentTimeMillis() - 60_000
        val proxies = listOf(
            ProxyEntity(host = "192.0.2.44", port = 1080, type = ProxyType.SOCKS5, label = "Backup") to
                ProxyCheckEntity(0, now, true, 120, "192.0.2.44", "US"),
            ProxyEntity(
                host = "192.0.2.60", port = 22, type = ProxyType.SSH, username = "demo", label = "Jump host", groupName = "Work",
                hostKey = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAICB8BYL3UC44wKFmebFbQCgtyM5cVbO/fjpf4CKx82rh"
            ) to ProxyCheckEntity(0, now, true, 58, "192.0.2.60", "FI"),
            ProxyEntity(host = "203.0.113.30", port = 3128, type = ProxyType.HTTP, label = "Tokyo", groupName = "Personal") to
                ProxyCheckEntity(0, now, true, 210, "203.0.113.30", "JP"),
            ProxyEntity(host = "192.0.2.10", port = 1080, type = ProxyType.SOCKS5, label = "Amsterdam", groupName = "Work") to
                ProxyCheckEntity(0, now, true, 35, "192.0.2.10", "NL"),
            ProxyEntity(host = "198.51.100.20", port = 8443, type = ProxyType.HTTPS, label = "Frankfurt", groupName = "Work") to
                ProxyCheckEntity(0, now, true, 42, "198.51.100.20", "DE", 87_400_000, now)
        )
        proxies.forEach { (proxy, check) ->
            val id = database.proxyDao().insertProxy(proxy)
            database.proxyCheckDao().upsertCheck(check.copy(proxyId = id))
        }
        val routing = RoutingRepository(database.routingDao())
        routing.addDomainList("Local banks", RouteTarget.Direct, "bank.example\nfull:online.bank.example")
        routing.addDomainList("Ads", RouteTarget.Block, "keyword:adserver\nregexp:^ads\\d*\\.")
        routing.setCountryPreset("RU", true, RouteTarget.Direct)
        routing.setCountryPreset("CN", true, RouteTarget.Block)
        database.close()

        SettingsRepository(SettingsModule.provideSettingsDataStore(context.applicationContext)).apply {
            setSelectedProxyId(null)
            setRoutingEnabled(true)
            setBypassLocalNetworks(true)
        }
    }
}
