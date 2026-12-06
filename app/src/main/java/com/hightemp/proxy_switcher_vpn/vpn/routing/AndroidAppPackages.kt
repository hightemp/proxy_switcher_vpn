package com.hightemp.proxy_switcher_vpn.vpn.routing

import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Installed apps of the primary user, looked up when the VPN starts. */
class AndroidAppPackages @Inject constructor(
    @ApplicationContext private val context: Context
) : AppPackages {
    override val ownPackageName: String = context.packageName

    override fun uidOf(packageName: String): Int? {
        return try {
            context.packageManager.getApplicationInfo(packageName, 0).uid
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
}
