package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MonitoringStatePersistenceTest {

    private val context = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        context.getSharedPreferences("detox_monitoring", 0)
            .edit()
            .clear()
            .commit()
        MonitoringStateHolder.resetForTests()
        MonitoringStateHolder.setServiceConnected(connected = false)
    }

    @After
    fun tearDown() {
        MonitoringStateHolder.resetForTests()
    }

    @Test
    fun pauseWritesPreferredActiveFalseToPrefs() {
        MonitoringStateHolder.initialize(context)
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()

        val prefs = context.getSharedPreferences("detox_monitoring", 0)
        assertFalse(prefs.getBoolean("preferred_active", true))
    }

    @Test
    fun resumeWritesPreferredActiveTrueToPrefs() {
        MonitoringStateHolder.initialize(context)
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()
        MonitoringStateHolder.resume()

        val prefs = context.getSharedPreferences("detox_monitoring", 0)
        assertEquals(true, prefs.getBoolean("preferred_active", true))
    }

    @Test
    fun preferredPauseLoadsAfterSimulatedProcessRestart() {
        MonitoringStateHolder.initialize(context)
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()
        MonitoringStateHolder.setServiceConnected(connected = false)

        // Simulate process death: clear in-memory state, reload from prefs.
        MonitoringStateHolder.resetForTests()
        MonitoringStateHolder.initialize(context)
        MonitoringStateHolder.setServiceConnected(connected = true)

        assertEquals(MonitoringState.PAUSED, MonitoringStateHolder.state.value)
        assertFalse(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun defaultPreferredIsActiveWhenPrefsEmpty() {
        MonitoringStateHolder.initialize(context)
        MonitoringStateHolder.setServiceConnected(connected = true)

        assertEquals(MonitoringState.ACTIVE, MonitoringStateHolder.state.value)
    }
}
