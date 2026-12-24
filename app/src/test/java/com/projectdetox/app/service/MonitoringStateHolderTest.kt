package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MonitoringStateHolderTest {

    @Before
    fun setUp() {
        MonitoringStateHolder.resetForTests()
        MonitoringStateHolder.setServiceConnected(connected = false)
    }

    @Test
    fun `initial state after service disconnect is DISABLED`() {
        assertEquals(MonitoringState.DISABLED, MonitoringStateHolder.state.value)
        assertFalse(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun `service connect sets state to ACTIVE`() {
        MonitoringStateHolder.setServiceConnected(connected = true)

        assertEquals(MonitoringState.ACTIVE, MonitoringStateHolder.state.value)
        assertTrue(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun `pause from ACTIVE sets state to PAUSED and stops processing`() {
        MonitoringStateHolder.setServiceConnected(connected = true)

        MonitoringStateHolder.pause()

        assertEquals(MonitoringState.PAUSED, MonitoringStateHolder.state.value)
        assertFalse(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun `resume from PAUSED sets state to ACTIVE and enables processing`() {
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()

        MonitoringStateHolder.resume()

        assertEquals(MonitoringState.ACTIVE, MonitoringStateHolder.state.value)
        assertTrue(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun `pause while DISABLED does nothing`() {
        MonitoringStateHolder.pause()

        assertEquals(MonitoringState.DISABLED, MonitoringStateHolder.state.value)
        assertFalse(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun `resume while ACTIVE does nothing`() {
        MonitoringStateHolder.setServiceConnected(connected = true)

        MonitoringStateHolder.resume()

        assertEquals(MonitoringState.ACTIVE, MonitoringStateHolder.state.value)
        assertTrue(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun `service disconnect while PAUSED sets state to DISABLED`() {
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()

        MonitoringStateHolder.setServiceConnected(connected = false)

        assertEquals(MonitoringState.DISABLED, MonitoringStateHolder.state.value)
        assertFalse(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun `service reconnect after disconnect restores PAUSED preference`() {
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()
        MonitoringStateHolder.setServiceConnected(connected = false)

        MonitoringStateHolder.setServiceConnected(connected = true)

        assertEquals(MonitoringState.PAUSED, MonitoringStateHolder.state.value)
        assertFalse(MonitoringStateHolder.isProcessingEnabled())
    }

    @Test
    fun `double pause then reconnect stays PAUSED`() {
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()
        MonitoringStateHolder.pause()
        MonitoringStateHolder.setServiceConnected(connected = false)
        MonitoringStateHolder.setServiceConnected(connected = true)

        assertEquals(MonitoringState.PAUSED, MonitoringStateHolder.state.value)
    }

    @Test
    fun `resume preference survives disconnect reconnect cycle`() {
        MonitoringStateHolder.setServiceConnected(connected = true)
        MonitoringStateHolder.pause()
        MonitoringStateHolder.resume()
        MonitoringStateHolder.setServiceConnected(connected = false)
        MonitoringStateHolder.setServiceConnected(connected = true)

        assertEquals(MonitoringState.ACTIVE, MonitoringStateHolder.state.value)
        assertTrue(MonitoringStateHolder.isProcessingEnabled())
    }
}
