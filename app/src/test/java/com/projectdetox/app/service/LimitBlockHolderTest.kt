package com.projectdetox.app.service

import com.projectdetox.app.domain.LimitStatus
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LimitBlockHolderTest {

    @Before
    fun setUp() {
        LimitBlockHolder.resetForTests()
    }

    @After
    fun tearDown() {
        LimitBlockHolder.resetForTests()
    }

    @Test
    fun defaultStatusIsOkAndCountNotBlocked() {
        assertEquals(LimitStatus.OK, LimitBlockHolder.limitStatus.value)
        assertFalse(LimitBlockHolder.shouldBlockCount())
    }

    @Test
    fun limitReachedBlocksCount() {
        LimitBlockHolder.updateLimitStatus(LimitStatus.LIMIT_REACHED)
        assertTrue(LimitBlockHolder.shouldBlockCount())
    }

    @Test
    fun nearLimitDoesNotBlockCount() {
        LimitBlockHolder.updateLimitStatus(LimitStatus.NEAR_LIMIT)
        assertFalse(LimitBlockHolder.shouldBlockCount())
    }

    @Test
    fun dismissForStoresDate() {
        val day = LocalDate.of(2026, 12, 1)
        LimitBlockHolder.dismissFor(day)
        assertEquals(day, LimitBlockHolder.dismissedDate.value)
        // Dismiss hides overlay only — count stays blocked while LIMIT_REACHED
        LimitBlockHolder.updateLimitStatus(LimitStatus.LIMIT_REACHED)
        assertTrue(LimitBlockHolder.shouldBlockCount())
    }

    @Test
    fun resetClearsState() {
        LimitBlockHolder.updateLimitStatus(LimitStatus.LIMIT_REACHED)
        LimitBlockHolder.dismissFor(LocalDate.of(2026, 12, 1))
        LimitBlockHolder.resetForTests()
        assertEquals(LimitStatus.OK, LimitBlockHolder.limitStatus.value)
        assertEquals(null, LimitBlockHolder.dismissedDate.value)
        assertFalse(LimitBlockHolder.shouldBlockCount())
    }
}
