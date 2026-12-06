package com.hightemp.proxy_switcher_vpn.service

import com.hightemp.proxy_switcher_vpn.i18n.UserText
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VpnRuntimeStateWarningTest {
    @After
    fun tearDown() {
        VpnRuntimeState.markStopped(UserText.raw("reset"))
    }

    @Test
    fun runningStateCarriesAWarningUntilTheNextTransition() {
        VpnRuntimeState.markRunning(UserText.raw("running"), warning = UserText.raw("proxy X unavailable"))
        assertEquals(UserText.raw("proxy X unavailable"), VpnRuntimeState.state.value.warning)

        VpnRuntimeState.markStarting(UserText.raw("switching"))
        assertNull(VpnRuntimeState.state.value.warning)

        VpnRuntimeState.markRunning(UserText.raw("running"))
        assertNull(VpnRuntimeState.state.value.warning)
    }
}
