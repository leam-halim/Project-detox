package com.projectdetox.app.service

import com.projectdetox.app.domain.model.MonitoringState
import com.projectdetox.app.domain.model.MonitoringStatus
import com.projectdetox.app.domain.model.VideoCountEvent
import com.projectdetox.app.domain.model.VideoDetectionState
import com.projectdetox.app.domain.model.VideoDetectionStatus
import java.util.UUID

class VideoDetectionEngine(
    private val reentryDebounceMs: Long = DEFAULT_REENTRY_DEBOUNCE_MS,
    private val maxRewindSteps: Int = DEFAULT_MAX_REWIND_STEPS,
    private val targetPackage: String = InstagramReelsDetector.INSTAGRAM_PACKAGE,
    private val supportedPackages: Set<String> = setOf(targetPackage),
    private val clock: () -> Long = System::currentTimeMillis,
    private val isLimitBlocked: () -> Boolean = { false },
) {

    var onVideoCounted: ((VideoCountEvent) -> Unit)? = null

    data class ScrollSignal(
        val fromIndex: Int,
        val toIndex: Int,
        val itemCount: Int,
        val sourceClass: String?,
        val scrollY: Int = 0,
    )

    private enum class ChangeCause { PAGE, MONITORING }

    var monitoringState: MonitoringState = MonitoringState.DISABLED
        private set
    var pageStatus: MonitoringStatus = MonitoringStatus.APP_NOT_ACTIVE
        private set
    var status: VideoDetectionStatus = VideoDetectionStatus.IDLE
        private set
    var sessionCount: Int = 0
        private set
    var reason: String? = null
        private set

    private var watching = false
    private var lastIndex: Int? = null
    private var lastPageExitAt: Long? = null
    private var activePackage: String = targetPackage
    private var lastScrollY: Int? = null
    private var lastScrollCountedAt: Long = 0L

    fun onMonitoringStateChanged(state: MonitoringState, now: Long): VideoDetectionState {
        if (state == monitoringState) return currentState()
        monitoringState = state
        recompute(now, ChangeCause.MONITORING)
        return currentState()
    }

    fun onPageStatusChanged(
        status: MonitoringStatus,
        now: Long,
        packageName: String? = null,
    ): VideoDetectionState {
        val resolvedPackage = packageName?.takeIf { it in supportedPackages } ?: activePackage
        val packageChanged = resolvedPackage != activePackage
        if (status == pageStatus && !packageChanged) return currentState()
        if (packageChanged) {
            // Switching target apps is not a re-entry debounce case.
            watching = false
            lastIndex = null
            lastPageExitAt = null
            lastScrollY = null
            lastScrollCountedAt = 0L
        }
        activePackage = resolvedPackage
        pageStatus = status
        recompute(now, ChangeCause.PAGE)
        return currentState()
    }

    fun onScrollEvent(signal: ScrollSignal, packageName: String? = null): VideoDetectionState {
        val resolvedPackage = packageName?.takeIf { it in supportedPackages }
        if (resolvedPackage != null && resolvedPackage != activePackage) {
            return currentState()
        }
        if (!watching) return currentState()

        val sourceClass = signal.sourceClass
        if (sourceClass != null && !sourceClass.contains(PAGER_CLASS_MARKER) &&
            !sourceClass.contains(RECYCLER_CLASS_MARKER) &&
            !sourceClass.contains(FRAME_LAYOUT_CLASS_MARKER)
        ) {
            return currentState()
        }

        val current = if (signal.toIndex >= 0) signal.toIndex else signal.fromIndex
        if (current < 0 || signal.itemCount <= 0 || current >= signal.itemCount) {
            if (signal.scrollY == 0) {
                status = VideoDetectionStatus.DETECTION_UNCERTAIN
                reason = "invalid_item_index"
                return currentState()
            }
            return handleIndexlessScroll(signal)
        }

        val last = lastIndex
        when {
            last == null -> {
                lastIndex = current
                lastScrollY = signal.scrollY
                status = VideoDetectionStatus.WATCHING
                reason = "adopted_index_$current"
            }

            current > last -> {
                lastIndex = current
                lastScrollY = signal.scrollY
                if (isLimitBlocked()) {
                    status = VideoDetectionStatus.WATCHING
                    reason = "count_blocked_limit_reached"
                    return currentState()
                }
                sessionCount += 1
                status = VideoDetectionStatus.VIDEO_CHANGED
                reason = "video_changed_${last}_to_$current"
                lastScrollCountedAt = clock()
                emitVideoCounted()
            }

            current == last -> {
                lastScrollY = signal.scrollY
                status = VideoDetectionStatus.WATCHING
                reason = "duplicate_scroll_ignored"
            }

            last - current > maxRewindSteps -> {
                lastIndex = current
                lastScrollY = signal.scrollY
                status = VideoDetectionStatus.WATCHING
                reason = "index_reset_to_$current"
            }

            else -> {
                lastScrollY = signal.scrollY
                status = VideoDetectionStatus.WATCHING
                reason = "rewatch_no_count"
            }
        }
        return currentState()
    }

    /**
     * Some short-video surfaces (e.g. TikTok) report scroll without item indices.
     * Count only a large vertical advance after a cooldown — never a bare scroll event.
     */
    private fun handleIndexlessScroll(signal: ScrollSignal): VideoDetectionState {
        val previousScrollY = lastScrollY
        lastScrollY = signal.scrollY
        if (previousScrollY == null) {
            status = VideoDetectionStatus.WATCHING
            reason = "adopted_scroll_y_${signal.scrollY}"
            return currentState()
        }
        val delta = signal.scrollY - previousScrollY
        if (delta < MIN_SCROLLY_ADVANCE_PX) {
            status = VideoDetectionStatus.WATCHING
            reason = "scroll_y_not_advancing"
            return currentState()
        }
        val now = clock()
        if (now - lastScrollCountedAt < SCROLLY_COUNT_COOLDOWN_MS) {
            status = VideoDetectionStatus.WATCHING
            reason = "scroll_y_cooldown"
            return currentState()
        }
        if (isLimitBlocked()) {
            status = VideoDetectionStatus.WATCHING
            reason = "count_blocked_limit_reached"
            return currentState()
        }
        lastIndex = null
        sessionCount += 1
        status = VideoDetectionStatus.VIDEO_CHANGED
        reason = "scroll_y_advanced_${previousScrollY}_to_${signal.scrollY}"
        lastScrollCountedAt = now
        emitVideoCounted()
        return currentState()
    }

    private fun recompute(now: Long, cause: ChangeCause) {
        val shouldWatch = monitoringState == MonitoringState.ACTIVE &&
            pageStatus == MonitoringStatus.REELS_DETECTED

        when {
            shouldWatch && !watching -> {
                watching = true
                lastScrollY = null
                lastScrollCountedAt = 0L
                if (cause == ChangeCause.PAGE) {
                    val exitAt = lastPageExitAt
                    val quickReentry = exitAt != null && now - exitAt <= reentryDebounceMs
                    if (quickReentry) {
                        reason = "reentry_debounced_no_count"
                    } else if (isLimitBlocked()) {
                        lastIndex = null
                        reason = "count_blocked_limit_reached"
                    } else {
                        lastIndex = null
                        sessionCount += 1
                        reason = "first_video_on_reels_entry"
                        lastScrollCountedAt = now
                        emitVideoCounted()
                    }
                    lastPageExitAt = null
                } else {
                    reason = "monitoring_resumed"
                }
                status = VideoDetectionStatus.WATCHING
            }

            !shouldWatch && watching -> {
                watching = false
                lastScrollY = null
                if (cause == ChangeCause.PAGE) {
                    lastPageExitAt = now
                    reason = "left_reels"
                } else {
                    reason = "monitoring_${monitoringState}"
                }
                status = VideoDetectionStatus.IDLE
                lastIndex?.let { reason = "$reason last_index_$it" }
            }
        }
    }

    private fun emitVideoCounted() {
        onVideoCounted?.invoke(
            VideoCountEvent(
                id = UUID.randomUUID().toString(),
                packageName = activePackage,
                timestampMs = clock(),
            ),
        )
    }

    fun currentState(): VideoDetectionState = VideoDetectionState(
        status = status,
        sessionCount = sessionCount,
        reason = reason,
    )

    companion object {
        const val PAGER_CLASS_MARKER = "ViewPager"
        const val RECYCLER_CLASS_MARKER = "RecyclerView"
        const val FRAME_LAYOUT_CLASS_MARKER = "FrameLayout"
        const val DEFAULT_REENTRY_DEBOUNCE_MS = 3_000L
        const val DEFAULT_MAX_REWIND_STEPS = 3
        const val MIN_SCROLLY_ADVANCE_PX = 400
        const val SCROLLY_COUNT_COOLDOWN_MS = 700L
    }
}
