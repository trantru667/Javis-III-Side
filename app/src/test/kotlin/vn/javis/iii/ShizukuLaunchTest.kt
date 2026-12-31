package vn.javis.iii

import android.accessibilityservice.AccessibilityService
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShizukuLaunchTest {
    class Reader : AccessibilityService() {
        override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
        override fun onInterrupt() {}
    }

    private val app = RuntimeEnvironment.getApplication()
    private val service = Robolectric.setupService(Reader::class.java)
    private fun observe(id: Int) = HyperOsLaunchPrompt.observe(app, service, id, "Gemini", SideDisplayProfile.PORTRAIT)

    @Test
    fun launcherWithoutActiveDisplayCannotStartAnApp() {
        val launcher = Robolectric.buildActivity(ShizukuLaunchActivity::class.java).create().get()
        assertTrue(launcher.isFinishing)
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test
    fun missingSecondaryNeverUsesMainAndCanRecoverWithoutRelaunch() {
        val reader = shadowOf(service)
        reader.setWindowsOnDisplay(0, List(3) { AccessibilityWindowInfo() })
        assertEquals(3, observe(0).windows)
        assertTrue(observe(63).windows < 0)
        assertNull(observe(63).actionable())
        reader.setWindowsOnDisplay(63, listOf(AccessibilityWindowInfo()))
        assertEquals(1, observe(63).windows)
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test
    fun onlyExactSystemPromptWithVisibleChoicesOnSelectedDisplayCanBeArmed() {
        val pkg = "com.miui.securitycenter"
        shadowOf(app.packageManager).installPackage(PackageInfo().apply {
            packageName = pkg
            applicationInfo = ApplicationInfo().apply {
                packageName = pkg
                flags = ApplicationInfo.FLAG_SYSTEM
            }
        })
        val source = app.applicationInfo.loadLabel(app.packageManager)
        val root = AccessibilityNodeInfo().apply {
            packageName = pkg
            text = "Đã kích hoạt khởi chạy Cho phép $source mở Gemini?"
        }
        listOf("Cho phép một lần", "Luôn cho phép", "Từ chối").forEachIndexed { index, label ->
            shadowOf(root).addChild(AccessibilityNodeInfo().apply {
                text = label
                isEnabled = true
                isVisibleToUser = true
                isClickable = true
                setBoundsInScreen(Rect(20, 800 + index * 80, 700, 860 + index * 80))
            })
        }
        val window = AccessibilityWindowInfo()
        shadowOf(window).apply {
            setType(AccessibilityWindowInfo.TYPE_APPLICATION)
            setId(14)
            setRoot(root)
            setDisplayId(0)
        }
        shadowOf(service).setWindowsOnDisplay(0, listOf(window))
        assertTrue(observe(0).matched())
        assertNull(observe(0).actionable())
        shadowOf(window).setDisplayId(63)
        shadowOf(service).setWindowsOnDisplay(63, listOf(window))
        val prompt = requireNotNull(observe(63).actionable())
        assertTrue(prompt.hits(service, 300f, 825f))
        assertFalse(prompt.hits(service, 300f, 550f))
        assertNull(HyperOsLaunchPrompt.observe(app, service, 63, "Other", SideDisplayProfile.PORTRAIT).actionable())
        assertNull(HyperOsLaunchPrompt.observe(app, service, 63, "Gemini", null).actionable())
        assertNull(shadowOf(app).nextStartedActivity)
    }
}
