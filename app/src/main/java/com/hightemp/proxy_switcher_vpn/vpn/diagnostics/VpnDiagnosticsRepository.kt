package com.hightemp.proxy_switcher_vpn.vpn.diagnostics

import com.hightemp.proxy_switcher_vpn.R
import com.hightemp.proxy_switcher_vpn.i18n.UserText
import com.hightemp.proxy_switcher_vpn.service.VpnRuntimeSnapshot
import com.hightemp.proxy_switcher_vpn.vpn.background.BackgroundHealth
import com.hightemp.proxy_switcher_vpn.vpn.routing.VpnRouteSelection
import com.hightemp.proxy_switcher_vpn.vpn.singbox.SingBoxConfigGenerator
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingPlan
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingRules
import com.hightemp.proxy_switcher_vpn.vpn.stats.VpnStats
import com.hightemp.proxy_switcher_vpn.vpn.tun.TunConfig
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

/** Routing rules for the diagnostics row and the plan used in the config preview. */
data class RoutingDiagnosticsInput(
    val rules: RoutingRules = RoutingRules(),
    val plan: RoutingPlan = RoutingPlan.EMPTY
)

class VpnDiagnosticsRepository @Inject constructor() {
    fun diagnostics(
        permissionStatus: Flow<VpnPermissionDiagnosticStatus>,
        runtimeState: Flow<VpnRuntimeSnapshot>,
        selectedRoute: Flow<VpnRouteSelection?>,
        stats: Flow<VpnStats>,
        backgroundHealth: Flow<BackgroundHealth> = flowOf(BackgroundHealth()),
        bypassLocalNetworks: Flow<Boolean> = flowOf(false),
        routing: Flow<RoutingDiagnosticsInput> = flowOf(RoutingDiagnosticsInput())
    ): Flow<VpnDiagnostics> {
        val environment = combine(backgroundHealth, bypassLocalNetworks, routing, ::Triple)
        return combine(
            permissionStatus,
            runtimeState,
            selectedRoute,
            stats,
            environment
        ) { permission, runtime, routeSelection, vpnStats, (background, bypass, routingInput) ->
            buildDiagnostics(
                permission = permission,
                runtime = runtime,
                routeSelection = routeSelection,
                stats = vpnStats,
                backgroundHealth = background,
                bypassLocalNetworks = bypass,
                routing = routingInput
            )
        }
    }

    fun buildDiagnostics(
        permission: VpnPermissionDiagnosticStatus,
        runtime: VpnRuntimeSnapshot,
        routeSelection: VpnRouteSelection?,
        stats: VpnStats,
        backgroundHealth: BackgroundHealth = BackgroundHealth(),
        bypassLocalNetworks: Boolean = false,
        routing: RoutingDiagnosticsInput = RoutingDiagnosticsInput()
    ): VpnDiagnostics {
        val configGenerator = SingBoxConfigGenerator(
            tunConfig = TunConfig.mvpDefault(bypassLocalNetworks = bypassLocalNetworks)
        )
        val generatedConfig = when (routeSelection) {
            VpnRouteSelection.Direct -> runCatching { configGenerator.generateDirect(routing.plan) }.getOrNull()
            is VpnRouteSelection.Proxy -> runCatching {
                configGenerator.generate(routeSelection.proxy, routingPlan = routing.plan)
            }.getOrNull()
            null -> null
        }
        val udpPolicy = generatedConfig?.udpPolicy ?: VpnDiagnostics().udpPolicy

        return VpnDiagnostics.fromStats(
            stats = stats,
            udpPolicy = udpPolicy,
            maskedConfigPreview = generatedConfig?.maskedPreview
        ).copy(
            vpnPermission = VpnDiagnostics.permissionField(permission),
            foregroundService = VpnDiagnostics.foregroundServiceField(runtime.status),
            singBoxCore = VpnDiagnostics.singBoxField(runtime.status),
            tunInterface = VpnDiagnostics.tunField(runtime.status),
            selectedProxy = VpnDiagnostics.selectedRouteField(routeSelection),
            ipv4Route = VpnDiagnostics.ipv4RouteField(bypassLocalNetworks),
            routingRules = VpnDiagnostics.routingField(routing.rules),
            batteryOptimization = VpnDiagnostics.batteryOptimizationField(
                backgroundHealth.restrictions
            ),
            backgroundRestriction = VpnDiagnostics.backgroundRestrictionField(
                backgroundHealth.restrictions
            ),
            alwaysOnVpn = VpnDiagnostics.alwaysOnField(backgroundHealth.alwaysOn),
            lastVpnStop = VpnDiagnostics.lastStopField(backgroundHealth.lastStop),
            lastProcessExit = VpnDiagnostics.lastProcessExitField(backgroundHealth.lastProcessExit),
            udp = DiagnosticField(
                label = UserText.of(R.string.diag_udp),
                value = UserText.raw(udpPolicy.diagnosticSummary),
                severity = DiagnosticSeverity.WARNING
            ),
            lastError = stats.lastError?.let(UserText::raw) ?: runtime.lastError
        )
    }
}
