package io.github.mangi.eta.agent.tool.device

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import io.github.mangi.eta.core.AndroidAgentLogger
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import vn.javis.iii.GeminiRules

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppLaunchFallbackTest {
    @Test
    fun missingBackendNeverMovesGeminiOrItsLinkToThePhone() {
        val app = RuntimeEnvironment.getApplication()
        val pm = shadowOf(app.packageManager)
        val target = ComponentName(GeminiRules.APP, "TestActivity")
        pm.addActivityIfNotPresent(target).exported = true
        pm.addIntentFilterForActivity(target, IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        })
        pm.addIntentFilterForActivity(target, IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addDataScheme("example")
        })
        var display = 17
        val tools = AppLaunchTools(
            logger = AndroidAgentLogger, requireContext = { app }, rootAvailable = { false },
            virtualDisplayEnabled = { true }, lsposedAvailable = { false },
            activeDisplayId = { display }, setActiveDisplayId = { display = it }, checkCancellation = {},
        )
        fun checkBlocked(raw: String) {
            val result = JSONObject(raw)
            assertEquals("backend_unavailable", result.getString("canvas_reason"))
            assertNull(raw, shadowOf(app).nextStartedActivity)
            assertEquals(17, display)
            assertFalse(result.getBoolean("ok"))
            assertFalse(result.getBoolean("main_fallback"))
        }
        val args = JSONObject().put("package_name", target.packageName)
        checkBlocked(tools.launchApp(args.put("display", "virtual")))
        checkBlocked(tools.launchApp(args.put("display", "auto")))
        checkBlocked(tools.openUri(JSONObject().put("uri", "example://app")))
        val result = JSONObject(tools.launchApp(args.put("display", "main")))
        assertEquals("requested_main", result.getString("canvas_reason"))
        assertEquals(target, shadowOf(app).nextStartedActivity.component)
        assertEquals(0, display)
    }
}
