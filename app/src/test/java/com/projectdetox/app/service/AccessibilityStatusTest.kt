package com.projectdetox.app.service

import android.provider.Settings
import com.projectdetox.app.domain.model.MonitoringStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccessibilityStatusTest {

    private val context = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        MonitoringStatusHolder.resetForTests()
        MonitoringStateHolder.resetForTests()
    }

    @After
    fun tearDown() {
        MonitoringStatusHolder.resetForTests()
        MonitoringStateHolder.resetForTests()
    }

    private fun setAccessibilityState(globalEnabled: Int, services: String?) {
        Settings.Secure.putInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            globalEnabled,
        )
        Settings.Secure.putString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            services,
        )
    }

    @Test
    fun isServiceEnabledIsFalseWhenNoAccessibilityServices() {
        setAccessibilityState(globalEnabled = 1, services = "")

        assertFalse(AccessibilityStatus.isServiceEnabled(context))
    }

    @Test
    fun isServiceEnabledIsFalseWhenGlobalSwitchIsOff() {
        // Force-stop pattern: global switch cleared even if string lingers.
        setAccessibilityState(
            globalEnabled = 0,
            services = "com.projectdetox.app/com.projectdetox.app.service.DetoxAccessibilityService",
        )

        assertFalse(AccessibilityStatus.isServiceEnabled(context))
    }

    @Test
    fun isServiceEnabledIsTrueWhenOurComponentIsListed() {
        setAccessibilityState(
            globalEnabled = 1,
            services = "com.projectdetox.app/com.projectdetox.app.service.DetoxAccessibilityService",
        )

        assertTrue(AccessibilityStatus.isServiceEnabled(context))
    }

    @Test
    fun isServiceEnabledIgnoresOtherApps() {
        setAccessibilityState(
            globalEnabled = 1,
            services = "com.other.app/com.other.app.Service",
        )

        assertFalse(AccessibilityStatus.isServiceEnabled(context))
    }

    @Test
    fun isServiceBoundIsFalseWhenMonitoringDisabled() {
        MonitoringStateHolder.setServiceConnected(connected = false)

        assertFalse(AccessibilityStatus.isServiceBound())
    }

    @Test
    fun isServiceBoundIsTrueWhenMonitoringActive() {
        MonitoringStateHolder.setServiceConnected(connected = true)

        assertTrue(AccessibilityStatus.isServiceBound())
    }

    @Test
    fun markInstagramActivityUpdatesTimestamp() {
        assertEquals(0L, MonitoringStatusHolder.lastInstagramActivityAt.value)

        MonitoringStatusHolder.markInstagramActivity(12_345L)

        assertEquals(12_345L, MonitoringStatusHolder.lastInstagramActivityAt.value)
    }

    @Test
    fun updateChangesStatus() {
        MonitoringStatusHolder.update(MonitoringStatus.REELS_DETECTED)
        assertEquals(MonitoringStatus.REELS_DETECTED, MonitoringStatusHolder.status.value)

        MonitoringStatusHolder.update(MonitoringStatus.APP_NOT_ACTIVE)
        assertEquals(MonitoringStatus.APP_NOT_ACTIVE, MonitoringStatusHolder.status.value)
    }
}
