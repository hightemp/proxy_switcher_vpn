package com.hightemp.proxy_switcher_vpn.data.local

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDatabaseSchemaTest {
    /** The hand-written v1 → v2 migration must create exactly the table Room expects. */
    @Test
    fun migrationSqlMatchesExportedSchema() {
        val schema = schema(version = 2)
        val createSql = Regex("\"tableName\": \"proxy_checks\",\\s*\"createSql\": \"([^\"]+)\"")
            .find(schema)!!.groupValues[1]
            .replace("`\${TABLE_NAME}`", "`proxy_checks`")

        assertEquals(createSql, AppDatabase.CREATE_PROXY_CHECKS_V2)
    }

    /** v2 → v3 adds a nullable TEXT column; v3 `proxies` must be v2 plus exactly that column. */
    @Test
    fun groupColumnMigrationMatchesExportedSchema() {
        val v2 = proxiesCreateSql(schema(version = 2))
        val v3 = proxiesCreateSql(schema(version = 3))

        assertEquals(v2.removeSuffix(")") + ", `groupName` TEXT)", v3)
        assertEquals("ALTER TABLE `proxies` ADD COLUMN `groupName` TEXT", AppDatabase.ADD_PROXY_GROUP_V3)
    }

    /** v3 → v4 adds three nullable TEXT columns for SSH. */
    @Test
    fun sshColumnsMigrationMatchesExportedSchema() {
        val v3 = proxiesCreateSql(schema(version = 3))
        val v4 = proxiesCreateSql(schema(version = 4))
        val columns = listOf("privateKey", "privateKeyPassphrase", "hostKey")

        assertEquals(v3.removeSuffix(")") + columns.joinToString("") { ", `$it` TEXT" } + ")", v4)
        assertEquals(
            columns.map { "ALTER TABLE `proxies` ADD COLUMN `$it` TEXT" },
            AppDatabase.ADD_SSH_COLUMNS_V4
        )
    }

    /** v4 → v5 creates the three routing tables and leaves the existing tables as they are. */
    @Test
    fun routingTablesMigrationMatchesExportedSchema() {
        val v4 = schema(version = 4)
        val v5 = schema(version = 5)
        val routingTables = listOf("route_app_rules", "route_domain_lists", "route_country_presets")

        assertEquals(routingTables.map { createSql(v5, it) }, AppDatabase.CREATE_ROUTING_TABLES_V5)
        listOf("proxies", "proxy_checks").forEach { table ->
            assertEquals(createSql(v4, table), createSql(v5, table))
        }
        routingTables.forEach { table ->
            assertFalse(Regex("\"tableName\": \"$table\"").containsMatchIn(v4))
            // No indices or foreign keys: a deleted proxy must leave the dangling id behind.
            val entity = v5.substringAfter("\"tableName\": \"$table\"").substringBefore("\"tableName\"")
            assertTrue(entity.contains("\"foreignKeys\": []"))
        }
    }

    private fun createSql(schema: String, table: String): String {
        return Regex("\"tableName\": \"$table\",\\s*\"createSql\": \"([^\"]+)\"")
            .find(schema)!!.groupValues[1]
            .replace("`\${TABLE_NAME}`", "`$table`")
    }

    private fun proxiesCreateSql(schema: String): String {
        return Regex("\"tableName\": \"proxies\",\\s*\"createSql\": \"([^\"]+)\"")
            .find(schema)!!.groupValues[1]
    }

    private fun schema(version: Int): String {
        val relative = "schemas/com.hightemp.proxy_switcher_vpn.data.local.AppDatabase/$version.json"
        return generateSequence(File(System.getProperty("user.dir")!!).absoluteFile) { it.parentFile }
            .flatMap { dir -> sequenceOf(dir.resolve(relative), dir.resolve("app/$relative")) }
            .first { it.isFile }
            .readText()
    }
}
