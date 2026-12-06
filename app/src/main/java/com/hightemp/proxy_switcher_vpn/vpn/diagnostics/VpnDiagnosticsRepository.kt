package com.hightemp.proxy_switcher_vpn.vpn.diagnostics

import com.hightemp.proxy_switcher_vpn.R
import com.hightemp.proxy_switcher_vpn.i18n.UserText
import com.hightemp.proxy_switcher_vpn.service.VpnRuntimeSnapshot
import com.hightemp.proxy_switcher_vpn.vpn.background.BackgroundHealth
import com.hightemp.proxy_switcher_vpn.vpn.routing.VpnRouteSelection
import com.hightemp.proxy_switcher_vpn.vpn.singbox.GeneratedSingBoxConfig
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
    private data class PreviewKey(
        val route: VpnRouteSelection?,
        val bypassLocalNetworks: Boolean,
        val plan: RoutingPlan
    )

    /** Diagnostics refresh with every stats tick; the config only changes with route and rules. */
    @Volatile
    private var cachedPreview: Pair<PreviewKey, GeneratedSingBoxConfig?>? = null

    @Volatile
    private var cachedTruncated: Pair<String, String>? = null

    private fun preview(
        routeSelection: VpnRouteSelection?,
        bypassLocalNetworks: Boolean,
        plan: RoutingPlan
    ): GeneratedSingBoxConfig? {
        val key = PreviewKey(routeSelection, bypassLocalNetworks, plan)
        cachedPreview?.takeIf { it.first == key }?.let { return it.second }
        val configGenerator = SingBoxConfigGenerator(
            tunConfig = TunConfig.mvpDefault(bypassLocalNetworks = bypassLocalNetworks)
        )
        val generated = when (routeSelection) {
            VpnRouteSelection.Direct -> runCatching { configGenerator.generateDirect(plan) }.getOrNull()
            is VpnRouteSelection.Proxy -> runCatching {
                configGenerator.generate(routeSelection.proxy, routingPlan = plan)
            }.getOrNull()
            null -> null
        }
        cachedPreview = key to generated
        return generated
    }

    /** Country lists make the config hundreds of KB; the screen shows the start only. */
    private fun truncatePreview(preview: String): String {
        if (preview.length <= PREVIEW_LIMIT) return preview
        cachedTruncated?.takeIf { it.first === preview }?.let { return it.second }
        val truncated = preview.take(PREVIEW_LIMIT) +
            "\n… (truncated: ${preview.length - PREVIEW_LIMIT} of ${preview.length} characters not shown)"
        cachedTruncated = preview to truncated
        return truncated
    }

    companion object {
        const val PREVIEW_LIMIT = 16_000
    }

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
        val generatedConfig = preview(routeSelection, bypassLocalNetworks, routing.plan)
        val udpPolicy = generatedConfig?.udpPolicy ?: VpnDiagnostics().udpPolicy

        return VpnDiagnostics.fromStats(
            stats = stats,
            udpPolicy = udpPolicy,
            maskedConfigPreview = generatedConfig?.maskedPreview?.let(::truncatePreview)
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
