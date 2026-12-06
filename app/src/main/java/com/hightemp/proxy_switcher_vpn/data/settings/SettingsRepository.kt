package com.hightemp.proxy_switcher_vpn.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences ->
            val privacyDisclosureAccepted =
                preferences[PRIVACY_DISCLOSURE_ACCEPTED] ?: false
            AppSettings(
                selectedProxyId = preferences[SELECTED_PROXY_ID],
                domainDestinationLoggingEnabled =
                    (preferences[DOMAIN_DESTINATION_LOGGING_ENABLED] ?: false) &&
                        privacyDisclosureAccepted,
                privacyDisclosureAccepted = privacyDisclosureAccepted,
                vpnEnabled = preferences[VPN_ENABLED] ?: false,
                infiniteReconnectEnabled = preferences[INFINITE_RECONNECT_ENABLED] ?: true,
                bypassLocalNetworks = preferences[BYPASS_LOCAL_NETWORKS] ?: true,
                routingEnabled = preferences[ROUTING_ENABLED] ?: false,
                proxyListSort = preferences[PROXY_LIST_SORT],
                proxyListGroup = preferences[PROXY_LIST_GROUP]
            )
        }

    suspend fun setVpnEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[VPN_ENABLED] = enabled
        }
    }

    suspend fun setInfiniteReconnectEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[INFINITE_RECONNECT_ENABLED] = enabled
        }
    }

    suspend fun setBypassLocalNetworks(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[BYPASS_LOCAL_NETWORKS] = enabled
        }
    }

    suspend fun setRoutingEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[ROUTING_ENABLED] = enabled
        }
    }

    suspend fun setProxyListView(sort: String, group: String) {
        dataStore.edit { preferences ->
            preferences[PROXY_LIST_SORT] = sort
            preferences[PROXY_LIST_GROUP] = group
        }
    }

    suspend fun setSelectedProxyId(proxyId: Long?) {
        dataStore.edit { preferences ->
            if (proxyId == null) {
                preferences.remove(SELECTED_PROXY_ID)
            } else {
                preferences[SELECTED_PROXY_ID] = proxyId
            }
        }
    }

    suspend fun setPrivacyDisclosureAccepted(accepted: Boolean) {
        dataStore.edit { preferences ->
            preferences[PRIVACY_DISCLOSURE_ACCEPTED] = accepted
            if (!accepted) {
                preferences[DOMAIN_DESTINATION_LOGGING_ENABLED] = false
            }
        }
    }

    suspend fun setDomainDestinationLoggingEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            val privacyDisclosureAccepted =
                preferences[PRIVACY_DISCLOSURE_ACCEPTED] ?: false
            preferences[DOMAIN_DESTINATION_LOGGING_ENABLED] =
                enabled && privacyDisclosureAccepted
        }
    }

    private companion object {
        val SELECTED_PROXY_ID = longPreferencesKey("selected_proxy_id")
        val DOMAIN_DESTINATION_LOGGING_ENABLED =
            booleanPreferencesKey("domain_destination_logging_enabled")
        val PRIVACY_DISCLOSURE_ACCEPTED =
            booleanPreferencesKey("privacy_disclosure_accepted")
        val VPN_ENABLED = booleanPreferencesKey("vpn_enabled")
        val INFINITE_RECONNECT_ENABLED =
            booleanPreferencesKey("infinite_reconnect_enabled")
        val BYPASS_LOCAL_NETWORKS = booleanPreferencesKey("bypass_local_networks")
        val ROUTING_ENABLED = booleanPreferencesKey("routing_enabled")
        val PROXY_LIST_SORT = stringPreferencesKey("proxy_list_sort")
        val PROXY_LIST_GROUP = stringPreferencesKey("proxy_list_group")
    }
}
