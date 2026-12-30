package io.github.mangi.eta.agent.imagegen

import android.accessibilityservice.AccessibilityService
import android.content.Context
import io.github.mangi.eta.agent.accessibility.AgentAccessibilityService
import io.github.mangi.eta.agent.device.RootAccess
import io.github.mangi.eta.agent.runtime.AgentRunController
import io.github.mangi.eta.agent.virtualdisplay.VirtualDisplayController
import io.github.mangi.eta.agent.virtualdisplay.VirtualDisplaySessionState
import io.github.mangi.eta.config.Prefs
import vn.javis.iii.GeminiPilot

internal class GeminiAppHost : GeminiPilot.Host {
    private var token: VirtualDisplaySessionState.Token? = null
    override fun enabled() = Prefs.isEnabled(Prefs.Keys.AGENT_VIRTUAL_DISPLAY_ENABLED)
    override fun service(): AccessibilityService? = AgentAccessibilityService.current()
    override fun open(ctx: Context): Int {
        RootAccess.awaitOrRetryIfPreviouslyGranted(ctx)
        return VirtualDisplayController.openGeminiSession(ctx) { token = it }
    }
    override fun close(ctx: Context) {
        token?.let { VirtualDisplayController.closeGeminiSession(ctx, it) }
    }
    override fun check(controller: Any?) {
        (controller as? AgentRunController)?.throwIfCancelled()
    }
}
