package com.hightemp.proxy_switcher_vpn

import com.hightemp.proxy_switcher_vpn.ui.screens.RoutingActions
import com.hightemp.proxy_switcher_vpn.ui.screens.RoutingScreen
import com.hightemp.proxy_switcher_vpn.ui.viewmodel.RoutingViewModel
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hightemp.proxy_switcher_vpn.i18n.AppLanguages
import com.hightemp.proxy_switcher_vpn.service.VpnRuntimeState
import com.hightemp.proxy_switcher_vpn.ui.screens.AddEditProxyScreen
import com.hightemp.proxy_switcher_vpn.ui.screens.HomeScreen
import com.hightemp.proxy_switcher_vpn.ui.screens.ImportProxyLinesScreen
import com.hightemp.proxy_switcher_vpn.ui.screens.ProxyGroupFilter
import com.hightemp.proxy_switcher_vpn.ui.screens.ProxyListQuery
import com.hightemp.proxy_switcher_vpn.ui.screens.ProxySort
import com.hightemp.proxy_switcher_vpn.ui.screens.LogsScreen
import com.hightemp.proxy_switcher_vpn.ui.screens.ProxyListScreen
import com.hightemp.proxy_switcher_vpn.ui.screens.VpnDiagnosticsScreen
import com.hightemp.proxy_switcher_vpn.ui.theme.Proxy_switcher_vpnTheme
import com.hightemp.proxy_switcher_vpn.ui.viewmodel.VpnViewModel
import com.hightemp.proxy_switcher_vpn.utils.AppLogger
import com.hightemp.proxy_switcher_vpn.utils.LogExportHeader
import com.hightemp.proxy_switcher_vpn.vpn.ProxyVpnService
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val viewModel: VpnViewModel by viewModels()
    private val routingViewModel: RoutingViewModel by viewModels()
    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val granted = result.resultCode == Activity.RESULT_OK
        viewModel.onVpnPermissionResult(granted)
        if (granted) {
            startProxyVpnService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Proxy_switcher_vpnTheme {
                val navController = rememberNavController()
                val uiState by viewModel.uiState.collectAsState()
                val settings by viewModel.settings.collectAsState()
                val logs by AppLogger.logs.collectAsState()
                val runtimeState by VpnRuntimeState.state.collectAsState()
                val proxyList by viewModel.proxyList.collectAsState()
                val proxyTestResults by viewModel.proxyTestResults.collectAsState()
                val stats by viewModel.stats.collectAsState()
                val diagnostics by viewModel.diagnostics.collectAsState()
                val canStartVpn by viewModel.canStartVpn.collectAsState()
                val backgroundRestrictions by viewModel.backgroundRestrictions.collectAsState()
                val alwaysOnStatus by viewModel.alwaysOnStatus.collectAsState()
                val proxyChecks by viewModel.proxyChecks.collectAsState()
                val speedTestStates by viewModel.speedTestStates.collectAsState()
                val bulkTestProgress by viewModel.bulkTestProgress.collectAsState()
                val lineImportProgress by viewModel.lineImportProgress.collectAsState()
                val routingRules by viewModel.routingRules.collectAsState()
                var languageTag by remember { mutableStateOf(AppLanguages.current(this)) }
                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable("home") {
                        HomeScreen(
                            uiState = uiState,
                            settings = settings,
                            runtimeState = runtimeState,
                            stats = stats,
                            proxies = proxyList,
                            selectedProxyId = settings.selectedProxyId,
                            lastError = uiState.lastError ?: runtimeState.lastError,
                            canStartVpn = canStartVpn,
                            onStartVpn = ::requestVpnPermission,
                            onStopVpn = ::stopProxyVpnService,
                            onDirectSelected = {
                                viewModel.onDirectSelected()
                                if (runtimeState.isForegroundServiceActive) {
                                    switchProxyVpnRoute(proxyId = null)
                                }
                            },
                            onProxySelected = { proxy ->
                                viewModel.onProxySelected(proxy)
                                if (runtimeState.isForegroundServiceActive) {
                                    switchProxyVpnRoute(proxyId = proxy.id)
                                }
                            },
                            onManageProxies = { navController.navigate("proxy_list") },
                            onViewLogs = { navController.navigate("logs") },
                            onViewDiagnostics = { navController.navigate("diagnostics") },
                            onPrivacyDisclosureAccepted =
                                viewModel::onPrivacyDisclosureAccepted,
                            onDomainDestinationLoggingEnabled =
                                viewModel::onDomainDestinationLoggingEnabled,
                            onInfiniteReconnectEnabled =
                                viewModel::onInfiniteReconnectEnabled,
                            onBypassLocalNetworks = { enabled ->
                                viewModel.onBypassLocalNetworks(enabled) {
                                    if (VpnRuntimeState.state.value.isForegroundServiceActive) {
                                        reapplyProxyVpnRoute()
                                    }
                                }
                            },
                            backgroundRestrictions = backgroundRestrictions,
                            alwaysOnStatus = alwaysOnStatus,
                            onFixBackgroundRestrictions = ::openBackgroundSettings,
                            onOpenVpnSettings = ::openVpnSettings,
                            languageTag = languageTag,
                            onLanguageSelected = { tag ->
                                languageTag = tag
                                AppLanguages.apply(this@MainActivity, tag)
                            },
                            onOpenRouting = { navController.navigate("routing") },
                            routingRuleCount = routingRules.activeRuleCount.takeIf { routingRules.enabled }
                        )
                    }
                    composable("routing") {
                        val routingState by routingViewModel.state.collectAsState()
                        // Saved first, then a running VPN re-applies its route with the new rules.
                        val reapply = {
                            if (VpnRuntimeState.state.value.isForegroundServiceActive) reapplyProxyVpnRoute()
                        }
                        RoutingScreen(
                            state = routingState,
                            actions = RoutingActions(
                                onBack = { navController.popBackStack() },
                                onEnabled = { routingViewModel.setEnabled(it, reapply) },
                                onQuery = routingViewModel::setQuery,
                                onShowSystemApps = routingViewModel::setShowSystemApps,
                                onAppTarget = { pkg, target -> routingViewModel.setAppTarget(pkg, target, reapply) },
                                onSaveList = { routingViewModel.saveDomainList(it, reapply) },
                                onDeleteList = { routingViewModel.deleteDomainList(it, reapply) },
                                onMoveList = { id, up -> routingViewModel.moveDomainList(id, up, reapply) },
                                onCountryQuery = routingViewModel::setCountryQuery,
                                onCountryTarget = { code, target -> routingViewModel.setCountryTarget(code, target, reapply) }
                            )
                        )
                    }
                    composable("logs") {
                        LogsScreen(
                            logs = logs,
                            onBack = { navController.popBackStack() },
                            onClearLogs = AppLogger::clear,
                            onBuildReport = { hideAddresses, onReady ->
                                viewModel.buildLogReport(logExportHeader(), hideAddresses, onReady)
                            }
                        )
                    }
                    composable("diagnostics") {
                        VpnDiagnosticsScreen(
                            diagnostics = diagnostics,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("proxy_list") {
                        ProxyListScreen(
                            proxies = proxyList,
                            selectedProxyId = settings.selectedProxyId,
                            proxyTestResults = proxyTestResults,
                            onBack = { navController.popBackStack() },
                            onAddProxy = { navController.navigate("add_proxy") },
                            onEditProxy = { proxy ->
                                navController.navigate("edit_proxy/${proxy.id}")
                            },
                            onSelectProxy = { proxy ->
                                viewModel.onProxySelected(proxy)
                                if (runtimeState.isForegroundServiceActive) {
                                    switchProxyVpnRoute(proxyId = proxy.id)
                                }
                            },
                            // A running VPN keeps a deleted rule proxy until its route is re-applied.
                            onDeleteProxy = { proxy, onDeleted ->
                                val usedByRules = viewModel.routingRuleCount(proxy) > 0
                                viewModel.onProxyDeleted(proxy) { deleted ->
                                    onDeleted(deleted)
                                    if (usedByRules && VpnRuntimeState.state.value.isForegroundServiceActive) {
                                        reapplyProxyVpnRoute()
                                    }
                                }
                            },
                            proxyDeleteCheck = viewModel::proxyDeleteCheck,
                            routingRuleCount = viewModel::routingRuleCount,
                            onUndoDeleteProxy = { deleted ->
                                viewModel.onProxyDeleteUndone(deleted) {
                                    if (viewModel.routingRuleCount(deleted.proxy) > 0 &&
                                        VpnRuntimeState.state.value.isForegroundServiceActive
                                    ) {
                                        reapplyProxyVpnRoute()
                                    }
                                }
                            },
                            proxyChecks = proxyChecks,
                            speedTestStates = speedTestStates,
                            bulkTestProgress = bulkTestProgress,
                            onTestAllProxies = viewModel::onTestAllProxies,
                            onSpeedTestProxy = viewModel::onProxySpeedTestRequested,
                            onTestProxy = viewModel::onProxyTestRequested,
                            onExportProxies = viewModel::exportProxiesToText,
                            onImportProxies = viewModel::importProxiesFromText,
                            onApplyRoutingImport = { replace, onDone ->
                                viewModel.applyRoutingImport(replace) { unmatched ->
                                    onDone(unmatched)
                                    if (VpnRuntimeState.state.value.isForegroundServiceActive) reapplyProxyVpnRoute()
                                }
                            },
                            onImportLines = { navController.navigate("import_lines") },
                            sort = ProxySort.entries.firstOrNull { it.name == settings.proxyListSort }
                                ?: ProxySort.NEWEST,
                            groupFilter = ProxyGroupFilter.decode(settings.proxyListGroup),
                            onListViewChanged = viewModel::onProxyListViewChanged
                        )
                    }
                    composable("import_lines") {
                        ImportProxyLinesScreen(
                            proxies = proxyList,
                            progress = lineImportProgress,
                            onBack = { navController.popBackStack() },
                            onImport = viewModel::onImportProxyLines
                        )
                    }
                    composable("add_proxy") {
                        AddEditProxyScreen(
                            proxy = null,
                            isEdit = false,
                            onBack = { navController.popBackStack() },
                            onSave = { proxy ->
                                viewModel.onProxySaved(proxy)
                                navController.popBackStack()
                            },
                            onDetectProtocol = viewModel::detectProxyProtocol,
                            groups = ProxyListQuery.groups(proxyList),
                            onFetchSshHostKey = viewModel::fetchSshHostKey
                        )
                    }
                    composable(
                        route = "edit_proxy/{proxyId}",
                        arguments = listOf(
                            navArgument("proxyId") { type = NavType.LongType }
                        )
                    ) { backStackEntry ->
                        val proxyId = backStackEntry.arguments?.getLong("proxyId")
                        val proxy = proxyList.firstOrNull { it.id == proxyId }
                        AddEditProxyScreen(
                            proxy = proxy,
                            isEdit = true,
                            onBack = { navController.popBackStack() },
                            onSave = { updatedProxy ->
                                viewModel.onProxySaved(updatedProxy)
                                navController.popBackStack()
                            },
                            onDetectProtocol = viewModel::detectProxyProtocol,
                            groups = ProxyListQuery.groups(proxyList),
                            onFetchSshHostKey = viewModel::fetchSshHostKey
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshBackgroundHealth()
    }

    /**
     * Asks Android to exempt the app from battery optimization, or opens the
     * app's settings when background activity is restricted there.
     */
    private fun openBackgroundSettings() {
        val restrictions = viewModel.backgroundRestrictions.value
        val appDetails = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        )
        val intents = if (restrictions.batteryOptimizationIgnored == false) {
            listOf(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                ),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                appDetails
            )
        } else {
            listOf(appDetails)
        }
        startFirstAvailable(intents)
    }

    private fun logExportHeader(): LogExportHeader {
        @Suppress("DEPRECATION")
        val packageInfo = packageManager.getPackageInfo(packageName, 0)
        @Suppress("DEPRECATION")
        val versionCode = packageInfo.versionCode
        return LogExportHeader(
            appVersion = "${packageInfo.versionName} ($versionCode)",
            androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            device = "${Build.MANUFACTURER} ${Build.MODEL}",
            language = AppLanguages.current(this).ifEmpty { "system" },
            generatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun openVpnSettings() {
        startFirstAvailable(
            listOf(Intent(Settings.ACTION_VPN_SETTINGS), Intent(Settings.ACTION_SETTINGS))
        )
    }

    private fun startFirstAvailable(intents: List<Intent>) {
        val started = intents.any { intent ->
            runCatching { startActivity(intent) }.isSuccess
        }
        if (!started) {
            AppLogger.warning(message = "System settings screen is not available.")
        }
    }

    private fun requestVpnPermission() {
        if (!viewModel.canStartVpnNow()) {
            viewModel.onStartVpnBlockedNoSelectedProxy()
            return
        }
        viewModel.onStartVpnClicked()
        val permissionIntent: Intent? = VpnService.prepare(this)
        if (permissionIntent == null) {
            viewModel.onVpnPermissionAlreadyGranted()
            startProxyVpnService()
        } else {
            viewModel.onVpnPermissionRequired()
            vpnPermissionLauncher.launch(permissionIntent)
        }
    }

    private fun startProxyVpnService() {
        val intent = Intent(this, ProxyVpnService::class.java).apply {
            action = ProxyVpnService.ACTION_START
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopProxyVpnService() {
        viewModel.onStopVpnClicked()
        val intent = Intent(this, ProxyVpnService::class.java).apply {
            action = ProxyVpnService.ACTION_STOP
        }
        startService(intent)
    }

    /** Restarts the running VPN on the saved route so changed settings take effect. */
    private fun reapplyProxyVpnRoute() {
        val intent = Intent(this, ProxyVpnService::class.java).apply {
            action = ProxyVpnService.ACTION_SWITCH_ROUTE
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun switchProxyVpnRoute(proxyId: Long?) {
        val intent = Intent(this, ProxyVpnService::class.java).apply {
            action = ProxyVpnService.ACTION_SWITCH_ROUTE
            putExtra(
                ProxyVpnService.EXTRA_PROXY_ID,
                proxyId ?: ProxyVpnService.EXTRA_PROXY_ID_DIRECT
            )
        }
        ContextCompat.startForegroundService(this, intent)
    }
}
