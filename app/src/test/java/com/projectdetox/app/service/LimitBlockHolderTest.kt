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
    fun grantOverrideTodayUnblocksCount() {
        LimitBlockHolder.updateLimitStatus(LimitStatus.LIMIT_REACHED)
        LimitBlockHolder.grantOverride(LocalDate.now())
        assertEquals(LocalDate.now(), LimitBlockHolder.overrideDate.value)
        assertFalse(LimitBlockHolder.shouldBlockCount())
    }

    @Test
    fun grantOverrideYesterdayStillBlocksToday() {
        LimitBlockHolder.updateLimitStatus(LimitStatus.LIMIT_REACHED)
        LimitBlockHolder.grantOverride(LocalDate.now().minusDays(1))
        assertTrue(LimitBlockHolder.shouldBlockCount())
    }

    @Test
    fun raisingLimitClearsBlockWithoutOverride() {
        LimitBlockHolder.updateLimitStatus(LimitStatus.LIMIT_REACHED)
        assertTrue(LimitBlockHolder.shouldBlockCount())
        LimitBlockHolder.updateLimitStatus(LimitStatus.OK)
        assertFalse(LimitBlockHolder.shouldBlockCount())
    }

    @Test
    fun resetClearsState() {
        LimitBlockHolder.updateLimitStatus(LimitStatus.LIMIT_REACHED)
        LimitBlockHolder.grantOverride(LocalDate.now())
        LimitBlockHolder.resetForTests()
        assertEquals(LimitStatus.OK, LimitBlockHolder.limitStatus.value)
        assertEquals(null, LimitBlockHolder.overrideDate.value)
        assertFalse(LimitBlockHolder.shouldBlockCount())
    }
}
