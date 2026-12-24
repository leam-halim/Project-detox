package com.projectdetox.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockPolicyTest {

    private val day = LocalDate.of(2026, 12, 1)

    @Test
    fun shouldBlockCountOnlyWhenLimitReached() {
        assertFalse(BlockPolicy.shouldBlockCount(LimitStatus.OK))
        assertFalse(BlockPolicy.shouldBlockCount(LimitStatus.NEAR_LIMIT))
        assertTrue(BlockPolicy.shouldBlockCount(LimitStatus.LIMIT_REACHED))
    }

    @Test
    fun overlayShowsOnReelsWhenLimitReachedAndFresh() {
        val show = BlockPolicy.shouldShowOverlay(
            limitStatus = LimitStatus.LIMIT_REACHED,
            monitoringActive = true,
            reelsDetected = true,
            dismissedDate = null,
            today = day,
            lastInstagramActivityAtMs = 1_000L,
            nowMs = 1_500L,
        )
        assertTrue(show)
    }

    @Test
    fun overlayHiddenWhenNotLimitReached() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.NEAR_LIMIT,
                monitoringActive = true,
                reelsDetected = true,
                dismissedDate = null,
                today = day,
                lastInstagramActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenNotOnReels() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = false,
                dismissedDate = null,
                today = day,
                lastInstagramActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenMonitoringNotActive() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = false,
                reelsDetected = true,
                dismissedDate = null,
                today = day,
                lastInstagramActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenDismissedToday() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = true,
                dismissedDate = day,
                today = day,
                lastInstagramActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayShowsAgainAfterNewDate() {
        assertTrue(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = true,
                dismissedDate = day.minusDays(1),
                today = day,
                lastInstagramActivityAtMs = 1_000L,
                nowMs = 1_500L,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenIgActivityStale() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = true,
                dismissedDate = null,
                today = day,
                lastInstagramActivityAtMs = 1_000L,
                nowMs = 1_000L + BlockPolicy.DEFAULT_MAX_STALENESS_MS + 1,
            ),
        )
    }

    @Test
    fun overlayHiddenWhenNoIgActivityYet() {
        assertFalse(
            BlockPolicy.shouldShowOverlay(
                limitStatus = LimitStatus.LIMIT_REACHED,
                monitoringActive = true,
                reelsDetected = true,
                dismissedDate = null,
                today = day,
                lastInstagramActivityAtMs = 0L,
                nowMs = 5_000L,
            ),
        )
    }

    @Test
    fun challengeIsDeterministicPerDate() {
        val a = BlockPolicy.challengeFor(day)
        val b = BlockPolicy.challengeFor(day)
        assertEquals(a, b)
        assertEquals(a.answer, a.prompt.split(" + ").sumOf { it.toInt() })
    }

    @Test
    fun challengeAnswerValidation() {
        val challenge = BlockPolicy.challengeFor(day)
        assertTrue(BlockPolicy.isChallengeCorrect(challenge.answer.toString(), challenge.answer))
        assertTrue(BlockPolicy.isChallengeCorrect("  ${challenge.answer} ", challenge.answer))
        assertFalse(BlockPolicy.isChallengeCorrect((challenge.answer + 1).toString(), challenge.answer))
        assertFalse(BlockPolicy.isChallengeCorrect(null, challenge.answer))
        assertFalse(BlockPolicy.isChallengeCorrect("abc", challenge.answer))
        assertFalse(BlockPolicy.isChallengeCorrect("", challenge.answer))
    }
}
