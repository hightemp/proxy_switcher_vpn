package com.hightemp.proxy_switcher_vpn.service

import com.hightemp.proxy_switcher_vpn.R
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.i18n.UserText
import com.hightemp.proxy_switcher_vpn.i18n.english
import com.hightemp.proxy_switcher_vpn.proxy.ProxyNetworkResolver
import com.hightemp.proxy_switcher_vpn.proxy.ProxyReachabilityTester
import com.hightemp.proxy_switcher_vpn.utils.AppLogger
import com.hightemp.proxy_switcher_vpn.utils.LogType
import com.hightemp.proxy_switcher_vpn.vpn.engine.VpnEngine
import com.hightemp.proxy_switcher_vpn.vpn.engine.VpnEngineCommandResult
import com.hightemp.proxy_switcher_vpn.vpn.engine.VpnEngineStartRequest
import com.hightemp.proxy_switcher_vpn.vpn.routing.VpnRouteSelection
import com.hightemp.proxy_switcher_vpn.vpn.routing.sensitiveValues
import com.hightemp.proxy_switcher_vpn.vpn.singbox.SingBoxConfigGenerator
import com.hightemp.proxy_switcher_vpn.vpn.singbox.SingBoxProxyEndpoint
import com.hightemp.proxy_switcher_vpn.vpn.routing.RoutingPlan
import com.hightemp.proxy_switcher_vpn.vpn.tun.TunConfig
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

sealed interface VpnRuntimeControllerResult {
    data object Success : VpnRuntimeControllerResult
    data class Failure(
        val message: UserText,
        /** See [com.hightemp.proxy_switcher_vpn.proxy.ProxyTestResult.permanent]. */
        val permanent: Boolean = false
    ) : VpnRuntimeControllerResult
}

class VpnRuntimeController @Inject constructor(
    private val engine: VpnEngine,
    private val proxyTester: ProxyReachabilityTester,
    private val proxyNetworkResolver: ProxyNetworkResolver
) {
    /** Names of proxies used by routing rules that failed their check on the last start. */
    @Volatile
    var unavailableRoutingProxies: List<String> = emptyList()
        private set

    suspend fun start(
        routeSelection: VpnRouteSelection,
        stopEngineOnFailure: Boolean = true,
        bypassLocalNetworks: Boolean = false,
        routingPlan: RoutingPlan = RoutingPlan.EMPTY
    ): VpnRuntimeControllerResult {
        AppLogger.info(
            message = "VPN start requested for ${routeSelection.displayLabel}; " +
                "localNetworksBypass=$bypassLocalNetworks.",
            type = LogType.VPN
        )
        val configGenerator = SingBoxConfigGenerator(
            tunConfig = TunConfig.mvpDefault(bypassLocalNetworks = bypassLocalNetworks)
        )
        unavailableRoutingProxies = emptyList()

        if (routeSelection == VpnRouteSelection.Direct) {
            return startDirect(
                configGenerator = configGenerator,
                routingPlan = probeRoutingProxies(routingPlan),
                stopEngineOnFailure = stopEngineOnFailure
            )
        }

        val selectedProxy = (routeSelection as VpnRouteSelection.Proxy).proxy
        val probe = runCatching {
            proxyTester.test(selectedProxy)
        }.getOrElse {
            return failClosed(
                message = UserText.of(R.string.error_upstream_failed, UserText.of(R.string.proxy_test_failed)),
                selectedProxy = selectedProxy,
                stopEngineOnFailure = stopEngineOnFailure
            )
        }
        if (!probe.success) {
            return failClosed(
                message = UserText.of(R.string.error_upstream_failed, probe.message),
                selectedProxy = selectedProxy,
                stopEngineOnFailure = stopEngineOnFailure
            ).copy(permanent = probe.permanent)
        }

        val proxyEndpoint = probe.resolvedProxyHost
            ?.let { resolvedProxyHost ->
                SingBoxProxyEndpoint.resolved(
                    selectedProxy = selectedProxy,
                    resolvedServer = resolvedProxyHost
                )
            }
            ?: runCatching {
                val target = proxyNetworkResolver.resolve(
                    host = selectedProxy.host,
                    port = selectedProxy.port,
                    preferNonVpnNetwork = false
                )
                check(!target.socketAddress.isUnresolved) {
                    "Proxy host could not be resolved."
                }
                SingBoxProxyEndpoint.resolved(
                    selectedProxy = selectedProxy,
                    resolvedServer = target.serverHost
                )
            }.getOrElse {
                return failClosed(
                    message = UserText.of(
                        R.string.error_upstream_failed,
                        UserText.of(R.string.error_proxy_bootstrap)
                    ),
                    selectedProxy = selectedProxy,
                    stopEngineOnFailure = stopEngineOnFailure
                )
            }

        val generatedConfig = runCatching {
            configGenerator.generate(
                selectedProxy = selectedProxy,
                proxyEndpoint = proxyEndpoint,
                routingPlan = probeRoutingProxies(routingPlan)
            )
        }.getOrElse {
            return failClosed(
                message = UserText.of(R.string.error_config_generation),
                selectedProxy = selectedProxy,
                stopEngineOnFailure = stopEngineOnFailure
            )
        }

        val startResult = runCatching {
            engine.start(
                VpnEngineStartRequest(
                    routeSelection = routeSelection,
                    generatedConfig = generatedConfig.json
                )
            )
        }.getOrElse {
            return failClosed(
                message = UserText.of(R.string.error_engine_start),
                selectedProxy = selectedProxy,
                stopEngineOnFailure = stopEngineOnFailure
            )
        }

        return when (startResult) {
            VpnEngineCommandResult.Success -> {
                AppLogger.info(
                    message = "VPN engine started.",
                    type = LogType.VPN
                )
                VpnRuntimeControllerResult.Success
            }
            is VpnEngineCommandResult.Failure -> {
                failClosed(
                    message = UserText.raw(startResult.message),
                    selectedProxy = selectedProxy,
                    stopEngineOnFailure = stopEngineOnFailure
                )
            }
        }
    }

    private suspend fun startDirect(
        configGenerator: SingBoxConfigGenerator,
        routingPlan: RoutingPlan,
        stopEngineOnFailure: Boolean
    ): VpnRuntimeControllerResult {
        val generatedConfig = runCatching {
            configGenerator.generateDirect(routingPlan)
        }.getOrElse {
            return failClosed(
                message = UserText.of(R.string.error_direct_config_generation),
                routeSelection = VpnRouteSelection.Direct,
                stopEngineOnFailure = stopEngineOnFailure
            )
        }

        val startResult = runCatching {
            engine.start(
                VpnEngineStartRequest(
                    routeSelection = VpnRouteSelection.Direct,
                    generatedConfig = generatedConfig.json
                )
            )
        }.getOrElse {
            return failClosed(
                message = UserText.of(R.string.error_direct_engine_start),
                routeSelection = VpnRouteSelection.Direct,
                stopEngineOnFailure = stopEngineOnFailure
            )
        }

        return when (startResult) {
            VpnEngineCommandResult.Success -> {
                AppLogger.info(
                    message = "Direct VPN engine started.",
                    type = LogType.VPN
                )
                VpnRuntimeControllerResult.Success
            }
            is VpnEngineCommandResult.Failure -> {
                failClosed(
                    message = UserText.raw(startResult.message),
                    routeSelection = VpnRouteSelection.Direct,
                    stopEngineOnFailure = stopEngineOnFailure
                )
            }
        }
    }

    /**
     * Checks every proxy used by routing rules in parallel. A reachable proxy
     * is dialed at the address the check resolved; an unreachable one only
     * produces a warning: its rules keep pointing at it and fail closed.
     */
    private suspend fun probeRoutingProxies(plan: RoutingPlan): RoutingPlan {
        if (plan.proxies.isEmpty()) return plan
        val unavailable = java.util.Collections.synchronizedList(mutableListOf<String>())
        val probed = coroutineScope {
            plan.proxies.map { (id, planned) ->
                async {
                    val probe = runCatching { proxyTester.test(planned.proxy) }.getOrNull()
                    val resolvedHost = probe?.takeIf { it.success }?.resolvedProxyHost
                    if (probe?.success != true) {
                        val rules = plan.appRoutes.count { it.target.proxyIdOrNull == id } +
                            plan.domainRoutes.count { it.target.proxyIdOrNull == id } +
                            plan.countryRoutes.count { it.target.proxyIdOrNull == id }
                        val name = planned.proxy.label?.takeIf { it.isNotBlank() }
                            ?: "${planned.proxy.host}:${planned.proxy.port}"
                        unavailable += name
                        AppLogger.warning(
                            message = "Routing proxy $name ($rules ${if (rules == 1) "rule" else "rules"}) " +
                                "is unavailable: ${probe?.message?.english()?.trimEnd('.') ?: "check failed"}. " +
                                "Its rules stay on this proxy and fail closed.",
                            type = LogType.VPN,
                            sensitiveValues = planned.proxy.sensitiveValues()
                        )
                    }
                    id to if (resolvedHost != null) {
                        planned.copy(endpoint = SingBoxProxyEndpoint.resolved(planned.proxy, resolvedHost))
                    } else {
                        planned
                    }
                }
            }.awaitAll()
        }
        unavailableRoutingProxies = unavailable.sorted()
        return plan.copy(proxies = probed.toMap(LinkedHashMap()))
    }

    suspend fun stop(): VpnRuntimeControllerResult {
        return when (val result = engine.stop()) {
            VpnEngineCommandResult.Success -> {
                AppLogger.info(
                    message = "VPN engine stopped.",
                    type = LogType.VPN
                )
                VpnRuntimeControllerResult.Success
            }
            is VpnEngineCommandResult.Failure -> {
                AppLogger.error(
                    message = "VPN engine stop failed: ${result.message}",
                    type = LogType.VPN
                )
                VpnRuntimeControllerResult.Failure(UserText.raw(result.message))
            }
        }
    }

    private suspend fun failClosed(
        message: UserText,
        selectedProxy: ProxyEntity,
        stopEngineOnFailure: Boolean
    ): VpnRuntimeControllerResult.Failure {
        return failClosed(
            message = message,
            routeSelection = VpnRouteSelection.Proxy(selectedProxy),
            stopEngineOnFailure = stopEngineOnFailure
        )
    }

    private suspend fun failClosed(
        message: UserText,
        routeSelection: VpnRouteSelection,
        stopEngineOnFailure: Boolean
    ): VpnRuntimeControllerResult.Failure {
        if (stopEngineOnFailure) {
            engine.stop()
            AppLogger.error(
                message = "VPN stopped fail-closed: ${message.english()}",
                type = LogType.PROXY,
                sensitiveValues = routeSelection.sensitiveValues()
            )
        } else {
            AppLogger.warning(
                message = "VPN start/reconnect attempt failed: ${message.english()}",
                type = LogType.PROXY,
                sensitiveValues = routeSelection.sensitiveValues()
            )
        }
        return VpnRuntimeControllerResult.Failure(message)
    }
}
