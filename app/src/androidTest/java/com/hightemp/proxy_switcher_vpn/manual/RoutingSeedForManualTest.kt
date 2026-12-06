package com.hightemp.proxy_switcher_vpn.manual

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hightemp.proxy_switcher_vpn.data.local.AppDatabase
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
 * Not a test: seeds routing rules into the app's real database and settings
 * for manual checks on an emulator, until the Routing screen exists. Runs only
 * when requested:
 * `am instrument -w -e seedRouting <host-ip> -e hostKey "<key>" -e shell none|direct|proxy|block ...`
 * The emulator image must be fresh (read-only AVD) so the database is empty.
 */
@RunWith(AndroidJUnit4::class)
class RoutingSeedForManualTest {
    @Test
    fun seed() = runTest {
        val args = InstrumentationRegistry.getArguments()
        val labHost = args.getString("seedRouting")
        assumeTrue("Manual seeding only", labHost != null)
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val database = Room.databaseBuilder(context, AppDatabase::class.java, "proxy_switcher_vpn.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
            .build()
        val proxyDao = database.proxyDao()
        val labId = proxyDao.insertProxy(
            ProxyEntity(
                host = labHost!!, port = 28462, type = ProxyType.SSH, username = "tester", password = "test-pass",
                label = "Lab", hostKey = args.getString("hostKey")
            )
        )
        val deadId = proxyDao.insertProxy(ProxyEntity(host = labHost, port = 1, type = ProxyType.SOCKS5, label = "Dead"))

        val routing = RoutingRepository(database.routingDao())
        routing.addDomainList("Direct sites", RouteTarget.Direct, "direct.example")
        routing.addDomainList("Blocked", RouteTarget.Block, "blocked.test")
        routing.addDomainList("Dead", RouteTarget.Proxy(deadId), "dead.example")
        when (args.getString("shell")) {
            "direct" -> routing.setAppTarget("com.android.shell", RouteTarget.Direct)
            "proxy" -> routing.setAppTarget("com.android.shell", RouteTarget.Proxy(labId))
            "block" -> routing.setAppTarget("com.android.shell", RouteTarget.Block)
        }
        database.close()

        // The app process already owns the settings DataStore; reuse that instance.
        val dataStore = SettingsModule.provideSettingsDataStore(context.applicationContext)
        SettingsRepository(dataStore).apply {
            setSelectedProxyId(labId)
            setRoutingEnabled(true)
            setBypassLocalNetworks(false)
        }
    }
}
