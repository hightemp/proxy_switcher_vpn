package com.hightemp.proxy_switcher_vpn.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProxyEntity::class,
        ProxyCheckEntity::class,
        RouteAppRuleEntity::class,
        RouteDomainListEntity::class,
        RouteCountryPresetEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun proxyDao(): ProxyDao

    abstract fun proxyCheckDao(): ProxyCheckDao

    abstract fun routingDao(): RoutingDao

    companion object {
        /** Adds stored proxy check results. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CREATE_PROXY_CHECKS_V2)
            }
        }

        /** Adds the optional proxy group. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(ADD_PROXY_GROUP_V3)
            }
        }

        /** Adds the SSH private key, its passphrase and the confirmed server key. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ADD_SSH_COLUMNS_V4.forEach(db::execSQL)
            }
        }

        /** Adds routing rules (apps, domain lists, country presets). */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                CREATE_ROUTING_TABLES_V5.forEach(db::execSQL)
            }
        }

        /** Matches `app/schemas/.../5.json`. */
        val CREATE_ROUTING_TABLES_V5 = listOf(
            "CREATE TABLE IF NOT EXISTS `route_app_rules` (`packageName` TEXT NOT NULL, " +
                "`targetKind` TEXT NOT NULL, `targetProxyId` INTEGER, PRIMARY KEY(`packageName`))",
            "CREATE TABLE IF NOT EXISTS `route_domain_lists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `targetKind` TEXT NOT NULL, " +
                "`targetProxyId` INTEGER, `rules` TEXT NOT NULL, `position` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `route_country_presets` (`code` TEXT NOT NULL, " +
                "`enabled` INTEGER NOT NULL, `targetKind` TEXT NOT NULL, `targetProxyId` INTEGER, " +
                "PRIMARY KEY(`code`))"
        )

        val ADD_SSH_COLUMNS_V4 = listOf(
            "ALTER TABLE `proxies` ADD COLUMN `privateKey` TEXT",
            "ALTER TABLE `proxies` ADD COLUMN `privateKeyPassphrase` TEXT",
            "ALTER TABLE `proxies` ADD COLUMN `hostKey` TEXT"
        )

        const val ADD_PROXY_GROUP_V3 = "ALTER TABLE `proxies` ADD COLUMN `groupName` TEXT"

        /** Matches `app/schemas/.../2.json`; Room validates it when the database opens. */
        const val CREATE_PROXY_CHECKS_V2 = "CREATE TABLE IF NOT EXISTS `proxy_checks` (" +
            "`proxyId` INTEGER NOT NULL, `checkedAtMillis` INTEGER, `success` INTEGER, " +
            "`latencyMillis` INTEGER, `exitIp` TEXT, `countryCode` TEXT, " +
            "`downloadBitsPerSecond` INTEGER, `speedCheckedAtMillis` INTEGER, PRIMARY KEY(`proxyId`))"
    }
}
