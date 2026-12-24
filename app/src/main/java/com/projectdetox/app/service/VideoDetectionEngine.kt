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
            !sourceClass.contains(RECYCLER_CLASS_MARKER)
        ) {
            return currentState()
        }

        val current = if (signal.toIndex >= 0) signal.toIndex else signal.fromIndex
        if (current < 0 || signal.itemCount <= 0 || current >= signal.itemCount) {
            status = VideoDetectionStatus.DETECTION_UNCERTAIN
            reason = "invalid_item_index"
            return currentState()
        }

        val last = lastIndex
        when {
            last == null -> {
                lastIndex = current
                status = VideoDetectionStatus.WATCHING
                reason = "adopted_index_$current"
            }

            current > last -> {
                lastIndex = current
                if (isLimitBlocked()) {
                    status = VideoDetectionStatus.WATCHING
                    reason = "count_blocked_limit_reached"
                    return currentState()
                }
                sessionCount += 1
                status = VideoDetectionStatus.VIDEO_CHANGED
                reason = "video_changed_${last}_to_$current"
                emitVideoCounted()
            }

            current == last -> {
                status = VideoDetectionStatus.WATCHING
                reason = "duplicate_scroll_ignored"
            }

            last - current > maxRewindSteps -> {
                lastIndex = current
                status = VideoDetectionStatus.WATCHING
                reason = "index_reset_to_$current"
            }

            else -> {
                status = VideoDetectionStatus.WATCHING
                reason = "rewatch_no_count"
            }
        }
        return currentState()
    }

    private fun recompute(now: Long, cause: ChangeCause) {
        val shouldWatch = monitoringState == MonitoringState.ACTIVE &&
            pageStatus == MonitoringStatus.REELS_DETECTED

        when {
            shouldWatch && !watching -> {
                watching = true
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
        const val DEFAULT_REENTRY_DEBOUNCE_MS = 3_000L
        const val DEFAULT_MAX_REWIND_STEPS = 3
    }
}
