package com.hightemp.proxy_switcher_vpn.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutingDao {
    @Query("SELECT * FROM route_app_rules ORDER BY packageName")
    fun appRules(): Flow<List<RouteAppRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppRule(rule: RouteAppRuleEntity)

    @Query("DELETE FROM route_app_rules WHERE packageName = :packageName")
    suspend fun deleteAppRule(packageName: String)

    @Query("SELECT * FROM route_domain_lists ORDER BY position, id")
    fun domainLists(): Flow<List<RouteDomainListEntity>>

    @Query("SELECT * FROM route_domain_lists WHERE id = :id")
    suspend fun domainList(id: Long): RouteDomainListEntity?

    @Query("SELECT COALESCE(MAX(position), -1) FROM route_domain_lists")
    suspend fun maxDomainListPosition(): Int

    @Insert
    suspend fun insertDomainList(list: RouteDomainListEntity): Long

    @Update
    suspend fun updateDomainList(list: RouteDomainListEntity)

    @Update
    suspend fun updateDomainLists(lists: List<RouteDomainListEntity>)

    @Query("DELETE FROM route_domain_lists WHERE id = :id")
    suspend fun deleteDomainList(id: Long)

    @Query("SELECT * FROM route_country_presets ORDER BY code")
    fun countryPresets(): Flow<List<RouteCountryPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCountryPreset(preset: RouteCountryPresetEntity)

    @Query("DELETE FROM route_country_presets WHERE code = :code")
    suspend fun deleteCountryPreset(code: String)

    @Query("DELETE FROM route_app_rules")
    suspend fun clearAppRules()

    @Query("DELETE FROM route_domain_lists")
    suspend fun clearDomainLists()

    @Query("DELETE FROM route_country_presets")
    suspend fun clearCountryPresets()

    @Query(
        "SELECT (SELECT COUNT(*) FROM route_app_rules WHERE targetKind = 'PROXY' AND targetProxyId = :proxyId) + " +
            "(SELECT COUNT(*) FROM route_domain_lists WHERE targetKind = 'PROXY' AND targetProxyId = :proxyId) + " +
            "(SELECT COUNT(*) FROM route_country_presets WHERE targetKind = 'PROXY' AND targetProxyId = :proxyId)"
    )
    suspend fun countRulesUsingProxy(proxyId: Long): Int

    /** Rewrites positions 0..n-1 in the given order. */
    @Transaction
    suspend fun reorderDomainLists(orderedIds: List<Long>, current: List<RouteDomainListEntity>) {
        val byId = current.associateBy { it.id }
        updateDomainLists(
            orderedIds.mapIndexedNotNull { index, id -> byId[id]?.copy(position = index) }
        )
    }
}
