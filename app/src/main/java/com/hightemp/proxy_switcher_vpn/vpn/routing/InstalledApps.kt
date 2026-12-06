package com.hightemp.proxy_switcher_vpn.vpn.routing

import android.content.Context
import android.content.pm.ApplicationInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean
)

/** Apps the user can route; never includes this app. */
interface InstalledApps {
    suspend fun list(): List<InstalledApp>
}

/** Needs `QUERY_ALL_PACKAGES` on Android 11+ to see every app. */
class AndroidInstalledApps @Inject constructor(
    @ApplicationContext private val context: Context
) : InstalledApps {
    override suspend fun list(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val packageManager = context.packageManager
        packageManager.getInstalledApplications(0)
            .filter { it.packageName != context.packageName }
            .map { info ->
                InstalledApp(
                    packageName = info.packageName,
                    label = info.loadLabel(packageManager).toString().ifBlank { info.packageName },
                    isSystem = info.flags and ApplicationInfo.FLAG_SYSTEM != 0
                )
            }
    }
}
